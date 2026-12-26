package com.habitat.companion.v4.integration.tasks

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional Tasks.org ContentProvider bridge.
 * Enforces explicit non-null column projection and Cursor.use{} closing on every query.
 * Gracefully degrades to local-only when Tasks.org is missing or denies access (no unconfirmed manifest perms).
 */
class TasksOrgBridgeImpl(
    private val context: Context,
) : TasksOrgBridge {

    override fun probeStatus(syncEnabled: Boolean): TasksOrgSyncStatus {
        if (!syncEnabled) return TasksOrgSyncStatus.DISABLED
        val provider = runCatching {
            context.packageManager.resolveContentProvider(PROVIDER_AUTHORITY, 0)
        }.getOrNull() ?: return TasksOrgSyncStatus.NOT_INSTALLED
        return try {
            val uri = Uri.parse("content://${provider.authority}/tasks")
            context.contentResolver.query(uri, EXPLICIT_PROJECTION, null, null, null)?.use {
                TasksOrgSyncStatus.SYNCED
            } ?: TasksOrgSyncStatus.ERROR
        } catch (_: SecurityException) {
            TasksOrgSyncStatus.PERMISSION_REQUIRED
        } catch (_: IllegalArgumentException) {
            TasksOrgSyncStatus.ERROR
        } catch (_: Exception) {
            TasksOrgSyncStatus.ERROR
        }
    }

    override suspend fun pushTask(task: TaskItem, syncEnabled: Boolean): TasksOrgSyncResult =
        withContext(Dispatchers.IO) {
            if (!syncEnabled) {
                return@withContext TasksOrgSyncResult(
                    status = TasksOrgSyncStatus.DISABLED,
                    message = "Tasks.org sync is OFF — saved locally in habitat.db.",
                )
            }
            val provider = runCatching {
                context.packageManager.resolveContentProvider(PROVIDER_AUTHORITY, 0)
            }.getOrNull() ?: return@withContext TasksOrgSyncResult(
                status = TasksOrgSyncStatus.NOT_INSTALLED,
                message = "Tasks.org is not installed — keeping task locally.",
            )
            try {
                val uri = Uri.parse("content://${provider.authority}/tasks")
                val existingId = task.tasksOrgRemoteId?.takeIf(String::isNotBlank)
                    ?: findMatchingRemoteId(uri, task.title)
                val values = ContentValues().apply {
                    put(COL_TITLE, task.title)
                    put(COL_NOTES, buildMetadataNotes(task))
                }
                if (existingId != null) {
                    val target = Uri.withAppendedPath(uri, existingId)
                    context.contentResolver.update(target, values, null, null)
                    TasksOrgSyncResult(
                        status = TasksOrgSyncStatus.SYNCED,
                        remoteId = existingId,
                        message = "Updated in Tasks.org (#$existingId).",
                    )
                } else {
                    val inserted = context.contentResolver.insert(uri, values)
                    val remoteId = inserted?.lastPathSegment
                    if (remoteId != null) {
                        TasksOrgSyncResult(
                            status = TasksOrgSyncStatus.SYNCED,
                            remoteId = remoteId,
                            message = "Pushed to Tasks.org (#$remoteId).",
                        )
                    } else {
                        TasksOrgSyncResult(
                            status = TasksOrgSyncStatus.ERROR,
                            message = "Tasks.org returned no ID — kept safely in habitat.db.",
                        )
                    }
                }
            } catch (_: SecurityException) {
                TasksOrgSyncResult(
                    status = TasksOrgSyncStatus.PERMISSION_REQUIRED,
                    message = "Tasks.org denied read/write access — kept locally.",
                )
            } catch (_: Exception) {
                TasksOrgSyncResult(
                    status = TasksOrgSyncStatus.ERROR,
                    message = "Tasks.org bridge unavailable — kept locally.",
                )
            }
        }

    private fun findMatchingRemoteId(uri: Uri, title: String): String? =
        context.contentResolver.query(
            uri,
            EXPLICIT_PROJECTION,
            "$COL_TITLE = ?",
            arrayOf(title),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0).toString() else null
        }

    private fun buildMetadataNotes(task: TaskItem): String = buildString {
        if (task.notes.isNotBlank()) appendLine(task.notes.trim())
        append("habitat:cat=${task.category};prio=${task.priority.name};tier=${task.suggestedTier.name}")
        if (task.tags.isNotEmpty()) append(";tags=${task.tags.joinToString(",")}")
    }

    companion object {
        private const val PROVIDER_AUTHORITY = "org.tasks.tasksprovider"
        private const val COL_ID = "_id"
        private const val COL_TITLE = "title"
        private const val COL_NOTES = "notes"
        private val EXPLICIT_PROJECTION: Array<String> = arrayOf(COL_ID, COL_TITLE)
    }
}
