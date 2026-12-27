package com.habitat.companion.v4.integration.tasks

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.tasks.DetectedTaskProvider
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskSourceAdapter
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dual-authority Tasks.org ContentProvider bridge implementing [TaskSourceAdapter].
 * Probes BOTH org.tasks.tasksprovider and org.tasks.opentasks so users can select
 * accounts/providers independently. Explicit non-null projections everywhere.
 */
class TasksOrgBridgeImpl(
    private val context: Context,
) : TasksOrgBridge, TaskSourceAdapter {

    override val providerId: String = "tasks_org"

    private fun isTasksOrgInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(TASKS_ORG_PACKAGE, 0)
        true
    }.getOrDefault(false)

    private fun availableAuthorities(): List<String> = CANDIDATE_AUTHORITIES.filter { auth ->
        runCatching { context.packageManager.resolveContentProvider(auth, 0) }.getOrNull() != null
    }

    private fun hasPermission(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    override suspend fun discoverProviders(): List<DetectedTaskProvider> = withContext(Dispatchers.IO) {
        val canRead = hasPermission(PERM_READ_TASKS)
        CANDIDATE_AUTHORITIES.map { auth ->
            val resolved = runCatching { context.packageManager.resolveContentProvider(auth, 0) }.getOrNull() != null
            if (!resolved) {
                DetectedTaskProvider(auth, labelForAuthority(auth), reachable = false, 0, emptyList())
            } else if (!canRead) {
                DetectedTaskProvider(auth, labelForAuthority(auth), reachable = true, 0, listOf("Grant READ_TASKS"))
            } else {
                val count = runCatching {
                    val uri = Uri.parse("content://$auth/tasks")
                    context.contentResolver.query(uri, MINIMAL_PROJECTION, null, null, null)?.use { it.count } ?: 0
                }.getOrDefault(0)
                val listNames = if (auth == AUTH_OPENTASKS) probeOpenTaskLists(auth) else listOf("Tasks.org Default")
                DetectedTaskProvider(auth, labelForAuthority(auth), reachable = true, count, listNames)
            }
        }
    }

    override suspend fun pullFromProviders(selectedAuthorities: Set<String>): Result<List<TasksOrgImportedTask>> =
        pullTasks(selectedAuthorities)

    override fun probeStatus(syncEnabled: Boolean): TasksOrgSyncStatus {
        val installed = isTasksOrgInstalled()
        val authorities = availableAuthorities()
        if (!installed && authorities.isEmpty()) return TasksOrgSyncStatus.NOT_INSTALLED
        if (!syncEnabled) return TasksOrgSyncStatus.DISABLED
        if (!hasPermission(PERM_READ_TASKS)) return TasksOrgSyncStatus.PERMISSION_REQUIRED
        val targetAuth = authorities.firstOrNull() ?: return TasksOrgSyncStatus.ERROR
        return try {
            val uri = Uri.parse("content://$targetAuth/tasks")
            context.contentResolver.query(uri, MINIMAL_PROJECTION, null, null, null)?.use {
                TasksOrgSyncStatus.SYNCED
            } ?: TasksOrgSyncStatus.ERROR
        } catch (_: SecurityException) {
            TasksOrgSyncStatus.PERMISSION_REQUIRED
        } catch (_: Exception) {
            TasksOrgSyncStatus.ERROR
        }
    }

    override suspend fun probeReport(syncEnabled: Boolean): TasksOrgProbeReport = withContext(Dispatchers.IO) {
        val installed = isTasksOrgInstalled()
        val authorities = availableAuthorities()
        val authority = authorities.joinToString(" + ").ifBlank { null }
        val canRead = hasPermission(PERM_READ_TASKS)
        val canWrite = hasPermission(PERM_WRITE_TASKS)
        val status = when {
            !installed && authorities.isEmpty() -> TasksOrgSyncStatus.NOT_INSTALLED
            !canRead -> TasksOrgSyncStatus.PERMISSION_REQUIRED
            !syncEnabled -> TasksOrgSyncStatus.DISABLED
            else -> probeStatus(true)
        }
        val msg = when (status) {
            TasksOrgSyncStatus.NOT_INSTALLED -> "Tasks.org not installed. Use JSON backup import instead."
            TasksOrgSyncStatus.PERMISSION_REQUIRED -> "Grant Tasks.org read/write permission to pull live tasks."
            TasksOrgSyncStatus.DISABLED -> "Bridge ready ($authority). Enable sync or pull tasks anytime."
            TasksOrgSyncStatus.SYNCED -> "Connected to $authority (R:${if (canRead) "ok" else "no"} W:${if (canWrite) "ok" else "no"})."
            TasksOrgSyncStatus.ERROR -> "Provider $authority returned an error. Try JSON backup import."
        }
        TasksOrgProbeReport(status, installed, authority, canRead, canWrite, msg)
    }

    override suspend fun pullTasks(selectedAuthorities: Set<String>): Result<List<TasksOrgImportedTask>> =
        withContext(Dispatchers.IO) {
            if (!hasPermission(PERM_READ_TASKS)) {
                return@withContext Result.failure(SecurityException("Tasks.org read permission not granted."))
            }
            val found = availableAuthorities()
            val targets = if (selectedAuthorities.isEmpty()) found else found.filter { it in selectedAuthorities }
            if (targets.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No selected Tasks.org provider found."))
            }
            runCatching {
                val out = mutableListOf<TasksOrgImportedTask>()
                for (authority in targets) {
                    out += readTasksFromAuthority(authority)
                }
                out
            }
        }

    private fun readTasksFromAuthority(authority: String): List<TasksOrgImportedTask> {
        val uri = Uri.parse("content://$authority/tasks")
        val projection = if (authority == AUTH_OPENTASKS) OPENTASKS_PROJECTION else TASKS_PROVIDER_PROJECTION
        val out = mutableListOf<TasksOrgImportedTask>()
        context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
            val idIdx = c.getColumnIndex(COL_ID)
            val titleIdx = c.getColumnIndex(COL_TITLE)
            val notesIdx = c.getColumnIndex(if (authority == AUTH_OPENTASKS) COL_DESCRIPTION else COL_NOTES)
            val dueIdx = c.getColumnIndex(if (authority == AUTH_OPENTASKS) COL_DUE_OT else COL_DUE_TP)
            val prioIdx = c.getColumnIndex(if (authority == AUTH_OPENTASKS) COL_PRIORITY_OT else COL_IMPORTANCE_TP)
            val doneIdx = c.getColumnIndex(if (authority == AUTH_OPENTASKS) COL_STATUS_OT else COL_COMPLETED_TP)
            while (c.moveToNext()) {
                val title = if (titleIdx >= 0) c.getString(titleIdx)?.trim().orEmpty() else ""
                if (title.isEmpty()) continue
                val rawId = if (idIdx >= 0) c.getLong(idIdx).toString() else title.lowercase().hashCode().toString()
                val remoteId = "$authority:$rawId"
                val notes = if (notesIdx >= 0) c.getString(notesIdx)?.trim().orEmpty() else ""
                val dueRaw = if (dueIdx >= 0 && !c.isNull(dueIdx)) c.getLong(dueIdx) else 0L
                val dueMs = dueRaw.takeIf { it > 0L }
                val hasDueTime = dueMs != null && (dueMs % 60_000L) > 0L
                val prio = if (prioIdx >= 0 && !c.isNull(prioIdx)) {
                    if (authority == AUTH_OPENTASKS) mapOpenTasksPriority(c.getInt(prioIdx))
                    else TasksOrgBackupParser.mapTasksOrgPriority(c.getInt(prioIdx))
                } else TaskPriority.NONE
                val completed = if (doneIdx >= 0 && !c.isNull(doneIdx)) {
                    if (authority == AUTH_OPENTASKS) c.getInt(doneIdx) == 2 else c.getLong(doneIdx) > 0L
                } else false
                out += TasksOrgImportedTask(
                    remoteId = remoteId,
                    title = title.take(160),
                    notes = notes.take(400),
                    priority = prio,
                    dueEpochMs = dueMs,
                    hasDueTime = hasDueTime,
                    completed = completed,
                    sourceList = labelForAuthority(authority),
                    category = "Tasks",
                )
            }
        }
        return out
    }

    private fun probeOpenTaskLists(authority: String): List<String> = runCatching {
        val uri = Uri.parse("content://$authority/tasklists")
        val lists = mutableListOf<String>()
        context.contentResolver.query(uri, arrayOf(COL_ID, "list_name"), null, null, null)?.use { c ->
            val nameIdx = c.getColumnIndex("list_name")
            while (c.moveToNext() && lists.size < 12) {
                val n = if (nameIdx >= 0) c.getString(nameIdx)?.trim().orEmpty() else ""
                if (n.isNotEmpty()) lists += n
            }
        }
        lists.ifEmpty { listOf("OpenTasks Default") }
    }.getOrDefault(listOf("OpenTasks Default"))

    override suspend fun pushTask(task: TaskItem, syncEnabled: Boolean): TasksOrgSyncResult =
        withContext(Dispatchers.IO) {
            if (!syncEnabled) return@withContext TasksOrgSyncResult(TasksOrgSyncStatus.DISABLED, message = "Sync off — saved locally.")
            if (!hasPermission(PERM_WRITE_TASKS)) return@withContext TasksOrgSyncResult(TasksOrgSyncStatus.PERMISSION_REQUIRED, message = "Grant Tasks.org write permission.")
            val authority = availableAuthorities().firstOrNull()
                ?: return@withContext TasksOrgSyncResult(TasksOrgSyncStatus.NOT_INSTALLED, message = "Tasks.org is not installed.")
            try {
                val uri = Uri.parse("content://$authority/tasks")
                val strippedId = task.tasksOrgRemoteId?.substringAfter(':')?.takeIf(String::isNotBlank)
                val existingId = strippedId ?: findMatchingRemoteId(uri, task.title)
                val notesCol = if (authority == AUTH_OPENTASKS) COL_DESCRIPTION else COL_NOTES
                val values = ContentValues().apply {
                    put(COL_TITLE, task.title)
                    put(notesCol, buildMetadataNotes(task))
                }
                if (existingId != null) {
                    context.contentResolver.update(Uri.withAppendedPath(uri, existingId), values, null, null)
                    TasksOrgSyncResult(TasksOrgSyncStatus.SYNCED, "$authority:$existingId", "Updated in Tasks.org (#$existingId).")
                } else {
                    val remoteId = context.contentResolver.insert(uri, values)?.lastPathSegment
                    if (remoteId != null) TasksOrgSyncResult(TasksOrgSyncStatus.SYNCED, "$authority:$remoteId", "Pushed to Tasks.org (#$remoteId).")
                    else TasksOrgSyncResult(TasksOrgSyncStatus.ERROR, message = "Tasks.org returned no ID.")
                }
            } catch (_: SecurityException) {
                TasksOrgSyncResult(TasksOrgSyncStatus.PERMISSION_REQUIRED, message = "Tasks.org denied write access.")
            } catch (_: Exception) {
                TasksOrgSyncResult(TasksOrgSyncStatus.ERROR, message = "Tasks.org bridge unavailable.")
            }
        }

    private fun labelForAuthority(auth: String): String =
        if (auth == AUTH_OPENTASKS) "OpenTasks (Google/DAV)" else "Tasks.org Provider"

    private fun mapOpenTasksPriority(raw: Int): TaskPriority = when (raw) {
        in 1..4 -> TaskPriority.HIGH; 5 -> TaskPriority.MEDIUM; in 6..9 -> TaskPriority.LOW; else -> TaskPriority.NONE
    }

    private fun findMatchingRemoteId(uri: Uri, title: String): String? =
        context.contentResolver.query(uri, MINIMAL_PROJECTION, "$COL_TITLE = ?", arrayOf(title), null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0).toString() else null
        }

    private fun buildMetadataNotes(task: TaskItem): String = buildString {
        if (task.notes.isNotBlank()) appendLine(task.notes.trim())
        append("habitat:cat=${task.category};prio=${task.priority.name};tier=${task.suggestedTier.name}")
        if (task.tags.isNotEmpty()) append(";tags=${task.tags.joinToString(",")}")
    }

    companion object {
        const val TASKS_ORG_PACKAGE = "org.tasks"
        const val PERM_READ_TASKS = "org.tasks.permission.READ_TASKS"
        const val PERM_WRITE_TASKS = "org.tasks.permission.WRITE_TASKS"
        private const val AUTH_TASKS_PROVIDER = "org.tasks.tasksprovider"
        private const val AUTH_OPENTASKS = "org.tasks.opentasks"
        private val CANDIDATE_AUTHORITIES = listOf(AUTH_TASKS_PROVIDER, AUTH_OPENTASKS)
        private const val COL_ID = "_id"
        private const val COL_TITLE = "title"
        private const val COL_NOTES = "notes"
        private const val COL_DESCRIPTION = "description"
        private const val COL_DUE_TP = "dueDate"
        private const val COL_DUE_OT = "due"
        private const val COL_IMPORTANCE_TP = "importance"
        private const val COL_PRIORITY_OT = "priority"
        private const val COL_COMPLETED_TP = "completed"
        private const val COL_STATUS_OT = "status"
        private val MINIMAL_PROJECTION = arrayOf(COL_ID, COL_TITLE)
        private val TASKS_PROVIDER_PROJECTION = arrayOf(COL_ID, COL_TITLE, COL_NOTES, COL_DUE_TP, COL_IMPORTANCE_TP, COL_COMPLETED_TP)
        private val OPENTASKS_PROJECTION = arrayOf(COL_ID, COL_TITLE, COL_DESCRIPTION, COL_DUE_OT, COL_PRIORITY_OT, COL_STATUS_OT)
    }
}
