package com.habitat.companion.v4.integration.tasks

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgQuerySpec
import com.habitat.companion.v4.core.domain.util.HabitatResult
import java.time.LocalDate
import java.time.ZoneId

internal data class TasksOrgReadStats(
    val tasks: List<TasksOrgImportedTask>,
    val rawRows: Int,
    val openRows: Int,
    val overdueRows: Int,
)

/**
 * Dynamic schema-aware cursor reader for Tasks.org dual-authority providers.
 * Probes actual `cursor.columnNames` first so provider schema differences never crash SQL queries
 * with `no such column`, and returns typed [HabitatResult].
 */
internal object TasksOrgCursorReader {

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
            } else {
                desired
            }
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
                resolver.query(uri, TasksOrgQuerySpec.minimalProjection(), null, null, null)
            }
            if (cursor == null) {
                return HabitatResult.ProviderUnavailable(authority, "Provider $authority returned a null cursor.")
            }
            cursor.use { c ->
                HabitatResult.Ok(parseCursor(c, authority, sourceLabel, isOpenTasks, today, zoneId))
            }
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

    private fun probeColumns(resolver: ContentResolver, uri: Uri): Set<String> = runCatching {
        resolver.query(uri, TasksOrgQuerySpec.minimalProjection(), "1 = 0", null, null)?.use { c ->
            c.columnNames.toSet()
        }.orEmpty()
    }.getOrDefault(emptySet())

    private fun parseCursor(
        c: Cursor,
        authority: String,
        sourceLabel: String,
        isOpenTasks: Boolean,
        today: LocalDate,
        zoneId: ZoneId,
    ): TasksOrgReadStats {
        val cols = c.columnNames
        val idIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "_id", "id")
        val titleIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "title")
        val notesIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "description" else "notes", "notes", "description")
        val dueIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "due" else "dueDate", "dueDate", "due")
        val prioIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "priority" else "importance", "importance", "priority")
        val doneIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, if (isOpenTasks) "status" else "completed", "completed", "status")
        val allDayIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "is_allday", "all_day")
        val deletedFlagIdx = TasksOrgQuerySpec.resolveColumnIndex(cols, "_deleted")

        val out = mutableListOf<TasksOrgImportedTask>()
        var rawRows = 0
        var openRows = 0
        var overdueRows = 0
        while (c.moveToNext()) {
            rawRows++
            if (deletedFlagIdx >= 0 && !c.isNull(deletedFlagIdx) && c.getInt(deletedFlagIdx) != 0) continue
            val title = if (titleIdx >= 0) c.getString(titleIdx)?.trim().orEmpty() else ""
            if (title.isEmpty()) continue
            val rawId = if (idIdx >= 0 && !c.isNull(idIdx)) c.getLong(idIdx).toString() else title.lowercase().hashCode().toString()
            val notes = if (notesIdx >= 0) c.getString(notesIdx)?.trim().orEmpty() else ""
            val dueRaw = if (dueIdx >= 0 && !c.isNull(dueIdx)) c.getLong(dueIdx) else null
            val dueMs = TasksOrgQuerySpec.normalizeDueEpochMs(dueRaw)
            val isAllDay = allDayIdx >= 0 && !c.isNull(allDayIdx) && c.getInt(allDayIdx) == 1
            val hasDueTime = dueMs != null && !isAllDay && (dueMs % 60_000L) > 0L
            val prio = if (prioIdx >= 0 && !c.isNull(prioIdx)) {
                if (isOpenTasks) mapOpenTasksPriority(c.getInt(prioIdx))
                else TasksOrgBackupParser.mapTasksOrgPriority(c.getInt(prioIdx))
            } else TaskPriority.NONE
            val completed = if (doneIdx >= 0 && !c.isNull(doneIdx)) {
                if (isOpenTasks) c.getInt(doneIdx) == 2 else c.getLong(doneIdx) > 0L
            } else false
            if (!completed) {
                openRows++
                val dueDate = TasksOrgQuerySpec.dueLocalDate(dueMs, isAllDay || !hasDueTime, zoneId)
                if (dueDate != null && dueDate.isBefore(today)) overdueRows++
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
        }
        return TasksOrgReadStats(out, rawRows, openRows, overdueRows)
    }

    private fun mapOpenTasksPriority(raw: Int): TaskPriority = when (raw) {
        in 1..4 -> TaskPriority.HIGH
        5 -> TaskPriority.MEDIUM
        in 6..9 -> TaskPriority.LOW
        else -> TaskPriority.NONE
    }
}
