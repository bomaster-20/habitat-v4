package com.habitat.companion.v4.integration.tasks

import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.tasks.DetectedTaskProvider
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskSourceAdapter
import com.habitat.companion.v4.core.domain.tasks.TasksOrgDiagnostic
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.tasks.TasksOrgQuerySpec
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.HabitatResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * Dual-authority Tasks.org ContentProvider bridge implementing [TaskSourceAdapter].
 * Delegates dynamic schema-aware cursor reads to [TasksOrgCursorReader] (zero bare `deleted` SQL).
 */
class TasksOrgBridgeImpl(
    private val context: Context,
    private val clock: HabitatClock = FakeClock(),
) : TasksOrgBridge, TaskSourceAdapter {

    override val providerId: String = "tasks_org"

    @Volatile
    var lastDiagnostic: TasksOrgDiagnostic = TasksOrgDiagnostic()
        private set

    private fun isTasksOrgInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(TASKS_ORG_PACKAGE, 0)
        true
    }.getOrDefault(false) || runCatching {
        context.packageManager.getPackageInfo(DMFS_TASKS_PACKAGE, 0)
        true
    }.getOrDefault(false)

    private fun availableAuthorities(): List<String> = CANDIDATE_AUTHORITIES.filter { auth ->
        runCatching { context.packageManager.resolveContentProvider(auth, 0) }.getOrNull() != null
    }

    private fun hasPermission(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    override suspend fun discoverProviders(): List<DetectedTaskProvider> = withContext(Dispatchers.IO) {
        val canRead = hasPermission(PERM_READ_TASKS)
        val today = clock.today(ZoneId.systemDefault())
        CANDIDATE_AUTHORITIES.map { auth ->
            val resolved = runCatching { context.packageManager.resolveContentProvider(auth, 0) }.getOrNull() != null
            when {
                !resolved -> DetectedTaskProvider(auth, labelForAuthority(auth), reachable = false, 0, emptyList())
                !canRead -> DetectedTaskProvider(auth, labelForAuthority(auth), reachable = true, 0, listOf("Grant READ_TASKS"))
                else -> {
                    val stats = TasksOrgCursorReader.readAuthority(context.contentResolver, auth, labelForAuthority(auth), today)
                    val count = stats.getOrNull()?.openRows ?: 0
                    val listNames = if (auth == TasksOrgQuerySpec.AUTH_OPENTASKS) probeOpenTaskLists(auth) else listOf("Tasks.org Default")
                    DetectedTaskProvider(auth, labelForAuthority(auth), reachable = true, count, listNames)
                }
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
            context.contentResolver.query(uri, TasksOrgQuerySpec.minimalProjection(), null, null, null)?.use {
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
        lastDiagnostic = lastDiagnostic.copy(installed = installed, resolvedAuthority = authority, permissionGranted = canRead)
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
            val installed = isTasksOrgInstalled()
            val found = availableAuthorities()
            val canRead = hasPermission(PERM_READ_TASKS)
            if (!canRead) {
                lastDiagnostic = TasksOrgDiagnostic(installed, found.joinToString(" + ").ifBlank { null }, false, lastError = "PermissionMissing: READ_TASKS")
                return@withContext Result.failure(SecurityException("Tasks.org read permission not granted."))
            }
            val targets = if (selectedAuthorities.isEmpty()) found else found.filter { it in selectedAuthorities }
            if (targets.isEmpty()) {
                lastDiagnostic = TasksOrgDiagnostic(installed, null, true, lastError = "ProviderUnavailable: no Tasks.org authority resolved")
                return@withContext Result.failure(IllegalStateException("No Tasks.org provider resolved. Check that Tasks.org is installed."))
            }
            val out = mutableListOf<TasksOrgImportedTask>()
            var rawTotal = 0
            var openTotal = 0
            var overdueTotal = 0
            var lastErr: String? = null
            val today = clock.today(ZoneId.systemDefault())
            for (authority in targets) {
                when (val res = TasksOrgCursorReader.readAuthority(context.contentResolver, authority, labelForAuthority(authority), today)) {
                    is HabitatResult.Ok -> {
                        rawTotal += res.value.rawRows
                        openTotal += res.value.openRows
                        overdueTotal += res.value.overdueRows
                        out += res.value.tasks
                    }
                    is HabitatResult.PermissionMissing -> {
                        lastDiagnostic = TasksOrgDiagnostic(installed, targets.joinToString(" + "), false, lastError = res.userMessage())
                        return@withContext Result.failure(SecurityException(res.userMessage()))
                    }
                    else -> lastErr = res.userMessage()
                }
            }
            if (out.isEmpty() && lastErr != null) {
                lastDiagnostic = TasksOrgDiagnostic(installed, targets.joinToString(" + "), true, lastError = lastErr)
                return@withContext Result.failure(IllegalStateException(lastErr))
            }
            lastDiagnostic = TasksOrgDiagnostic(installed, targets.joinToString(" + "), true, rawTotal, openTotal, overdueTotal, out.size, lastErr)
            Result.success(out)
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
                val notesCol = if (authority == TasksOrgQuerySpec.AUTH_OPENTASKS) COL_DESCRIPTION else COL_NOTES
                val values = ContentValues().apply { put(COL_TITLE, task.title); put(notesCol, buildMetadataNotes(task)) }
                if (existingId != null) {
                    context.contentResolver.update(Uri.withAppendedPath(uri, existingId), values, null, null)
                    TasksOrgSyncResult(TasksOrgSyncStatus.SYNCED, "$authority:$existingId", "Updated in Tasks.org (#$existingId).")
                } else {
                    val remoteId = context.contentResolver.insert(uri, values)?.lastPathSegment
                    if (remoteId != null) TasksOrgSyncResult(TasksOrgSyncStatus.SYNCED, "$authority:$remoteId", "Pushed to Tasks.org (#$remoteId).")
                    else TasksOrgSyncResult(TasksOrgSyncStatus.ERROR, message = "Tasks.org returned no ID.")
                }
            } catch (_: SecurityException) { TasksOrgSyncResult(TasksOrgSyncStatus.PERMISSION_REQUIRED, message = "Tasks.org denied write access.") }
            catch (_: Exception) { TasksOrgSyncResult(TasksOrgSyncStatus.ERROR, message = "Tasks.org bridge unavailable.") }
        }

    private fun labelForAuthority(auth: String): String =
        if (auth == TasksOrgQuerySpec.AUTH_OPENTASKS) "OpenTasks (Google/DAV)" else "Tasks.org Provider"

    private fun findMatchingRemoteId(uri: Uri, title: String): String? =
        context.contentResolver.query(uri, TasksOrgQuerySpec.minimalProjection(), "$COL_TITLE = ?", arrayOf(title), null)?.use { c ->
            if (c.moveToFirst()) c.getLong(0).toString() else null
        }

    private fun buildMetadataNotes(task: TaskItem): String = buildString {
        if (task.notes.isNotBlank()) appendLine(task.notes.trim())
        append("habitat:cat=${task.category};prio=${task.priority.name};tier=${task.suggestedTier.name}")
        if (task.tags.isNotEmpty()) append(";tags=${task.tags.joinToString(",")}")
    }

    companion object {
        const val TASKS_ORG_PACKAGE = "org.tasks"
        const val DMFS_TASKS_PACKAGE = "org.dmfs.tasks"
        const val PERM_READ_TASKS = "org.tasks.permission.READ_TASKS"
        const val PERM_WRITE_TASKS = "org.tasks.permission.WRITE_TASKS"
        private val CANDIDATE_AUTHORITIES = listOf(TasksOrgQuerySpec.AUTH_TASKS_PROVIDER, TasksOrgQuerySpec.AUTH_OPENTASKS)
        private const val COL_ID = "_id"
        private const val COL_TITLE = "title"
        private const val COL_NOTES = "notes"
        private const val COL_DESCRIPTION = "description"
    }
}
