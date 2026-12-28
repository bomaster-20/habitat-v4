package com.habitat.companion.v4.integration.tasks

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import com.habitat.companion.v4.core.data.provider.CursorProbeSnapshot
import com.habitat.companion.v4.core.data.provider.DropStats
import com.habitat.companion.v4.core.data.provider.SafeCursorProbe
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgQuerySpec
import com.habitat.companion.v4.core.domain.util.HabitatResult
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.ZoneId

internal data class TasksOrgReadStats(
    val tasks: List<TasksOrgImportedTask>,
    val rawRows: Int,
    val openRows: Int,
    val overdueRows: Int,
    val dropStats: DropStats = DropStats(raw = rawRows, open = openRows, overdue = overdueRows, imported = tasks.size),
    val sampleSnapshot: CursorProbeSnapshot? = null,
)

/**
 * Schema-aware cursor reader for Tasks.org dual-authority providers (Part A #4 / Part C #2):
 * - Snapshots `cursor.columnNames` once via [SafeCursorProbe]
 * - Computes exact [DropStats] + first 3 raw sample rows (zero silent mass drops!)
 * - Permissive missing-column defaults (`-1` => open & not removed)
 * - Zero bare `deleted` SQL column refs.
 */
internal object TasksOrgCursorReader {
    private val SAMPLE_COLS = listOf(
        "_id", "title", "status", "completed", "_deleted",
        "due", "dueDate", "dtstart", "is_allday", "list_id", "parent_id", "description", "notes", "priority",
    )

    fun readAuthority(
        resolver: ContentResolver,
        authority: String,
        sourceLabel: String,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): HabitatResult<TasksOrgReadStats> {
        val uri = Uri.parse("content://$authority/tasks")
        val isOpenTasks = authority == TasksOrgQuerySpec.AUTH_OPENTASKS
        return try {
            val schemaCols = probeColumns(resolver, uri)
            val hasUnderscoreDeleted = schemaCols.any { it.equals("_deleted", ignoreCase = true) }
            val desired = TasksOrgQuerySpec.projectionFor(authority)
            val safeProjection = if (schemaCols.isNotEmpty()) {
                TasksOrgQuerySpec.filterAvailableColumns(desired, schemaCols)
            } else desired
            val selection = when {
                isOpenTasks && schemaCols.any { it.equals("status", ignoreCase = true) } ->
                    TasksOrgQuerySpec.openTasksSelection(hasUnderscoreDeleted)
                !isOpenTasks -> TasksOrgQuerySpec.tasksProviderSelection(hasUnderscoreDeleted)
                hasUnderscoreDeleted -> "(_deleted IS NULL OR _deleted = 0)"
                else -> null
            }

            val cursor = try {
                resolver.query(uri, safeProjection, selection, null, null)
            } catch (_: IllegalArgumentException) {
                // Permissive fallback without selection so missing columns never drop all rows
                resolver.query(uri, TasksOrgQuerySpec.minimalProjection(), null, null, null)
            }
            if (cursor == null) {
                return HabitatResult.ProviderUnavailable(authority, "Provider $authority returned a null cursor.")
            }
            cursor.use { c ->
                val snapshot = SafeCursorProbe.captureSampleRows(c, maxRows = 3, preferredColumns = SAMPLE_COLS)
                HabitatResult.Ok(parseCursor(c, authority, sourceLabel, isOpenTasks, today, zoneId, snapshot))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (se: SecurityException) {
            HabitatResult.PermissionMissing(
                permissions = listOf(TasksOrgBridgeImpl.PERM_READ_TASKS),
                message = "Tasks.org read permission denied: ${se.message ?: "missing READ_TASKS"}",
            )
        } catch (ex: Exception) {
            HabitatResult.IoFailure(
                message = "Failed reading $authority: ${ex.message ?: ex.javaClass.simpleName}",
                causeSummary = ex.javaClass.simpleName,
            )
        }
    }

    private fun probeColumns(resolver: ContentResolver, uri: Uri): Set<String> = try {
        resolver.query(uri, TasksOrgQuerySpec.minimalProjection(), "1 = 0", null, null)?.use { c ->
            c.columnNames.toSet()
        }.orEmpty()
    } catch (_: Exception) {
        emptySet()
    }

    internal fun parseCursor(
        c: Cursor,
        authority: String,
        sourceLabel: String,
        isOpenTasks: Boolean,
        today: LocalDate,
        zoneId: ZoneId,
        snapshot: CursorProbeSnapshot? = null,
    ): TasksOrgReadStats {
        val cols = c.columnNames
        val idIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "_id", "id")
        val titleIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "title", "summary")
        val notesIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "description" else "notes", "notes", "description")
        val dueIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "due" else "dueDate", "dueDate", "due")
        val prioIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "priority" else "importance", "importance", "priority")
        val statusIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "status")
        val completedIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "completed")
        val allDayIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "is_allday", "all_day")
        val deletedFlagIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "_deleted")

        val out = mutableListOf<TasksOrgImportedTask>()
        var raw = 0; var droppedDel = 0; var droppedStatus = 0; var droppedBlank = 0; var droppedParse = 0
        var open = 0; var overdue = 0

        while (c.moveToNext()) {
            raw++
            try {
                // Missing _deleted (-1) or NULL is permissively treated as NOT removed
                val delVal = SafeCursorProbe.readIntSafe(c, deletedFlagIdx)
                if (delVal != null && delVal != 0) {
                    droppedDel++
                    continue
                }
                val title = SafeCursorProbe.readStringSafe(c, titleIdx)?.trim().orEmpty()
                if (title.isEmpty()) {
                    droppedBlank++
                    continue
                }
                val rawStatus = SafeCursorProbe.readIntSafe(c, statusIdx)
                val rawCompletedTs = SafeCursorProbe.readLongSafe(c, completedIdx)
                val isCancelled = isOpenTasks && rawStatus == 3
                if (isCancelled) {
                    droppedStatus++
                    continue
                }
                val completed = when {
                    rawStatus == 2 -> true
                    rawCompletedTs != null && rawCompletedTs > 0L -> true
                    else -> false
                }
                val rawId = SafeCursorProbe.readLongSafe(c, idIdx)?.toString() ?: title.lowercase().hashCode().toString()
                val notes = SafeCursorProbe.readStringSafe(c, notesIdx)?.trim().orEmpty()
                val dueMs = SafeCursorProbe.normalizeEpochMs(SafeCursorProbe.readLongSafe(c, dueIdx))
                val isAllDay = SafeCursorProbe.readIntSafe(c, allDayIdx) == 1
                val hasDueTime = dueMs != null && !isAllDay && (dueMs % 60_000L) > 0L
                val rawPrio = SafeCursorProbe.readIntSafe(c, prioIdx)
                val prio = if (rawPrio != null) {
                    if (isOpenTasks) mapOpenTasksPriority(rawPrio)
                    else TasksOrgBackupParser.mapTasksOrgPriority(rawPrio)
                } else TaskPriority.NONE

                if (!completed) {
                    open++
                    val dueDate = TasksOrgQuerySpec.dueLocalDate(dueMs, isAllDay || !hasDueTime, zoneId)
                    if (dueDate != null && dueDate.isBefore(today)) overdue++
                }
                out += TasksOrgImportedTask(
                    remoteId = "$authority:$rawId",
                    title = title.take(160),
                    notes = notes.take(400),
                    priority = prio,
                    dueEpochMs = dueMs,
                    hasDueTime = hasDueTime,
                    completed = completed,
                    sourceList = sourceLabel,
                    category = "Tasks",
                )
            } catch (_: Exception) {
                droppedParse++
            }
        }
        val stats = DropStats(
            raw = raw,
            droppedDeleted = droppedDel,
            droppedStatus = droppedStatus,
            droppedBlankTitle = droppedBlank,
            droppedParseError = droppedParse,
            open = open,
            overdue = overdue,
            imported = out.size,
        )
        return TasksOrgReadStats(out, raw, open, overdue, stats, snapshot)
    }

    private fun mapOpenTasksPriority(raw: Int): TaskPriority = when (raw) {
        in 1..4 -> TaskPriority.HIGH
        5 -> TaskPriority.MEDIUM
        in 6..9 -> TaskPriority.LOW
        else -> TaskPriority.NONE
    }
}
