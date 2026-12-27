package com.habitat.companion.v4.feature.tasks

import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportPreview
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.flow.first

/** Extracted Tasks.org probe/pull/backup-import delegate keeping TasksViewModel concise. */
internal class TasksOrgImportDelegate(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val singleFlight: SingleFlightAction,
) {
    suspend fun probeReport(): TasksOrgProbeReport {
        val enabled = settingsRepository.settings.first().tasksOrgSyncEnabled
        return taskRepository.probeTasksOrgReport(enabled)
    }

    suspend fun pullLive(): Pair<Boolean, String>? =
        singleFlight.runExclusive("tasks_org_pull") {
            val s = settingsRepository.settings.first()
            val res = taskRepository.pullFromTasksOrg(
                skipDuplicates = true,
                selectedAuthorities = s.tasksSelectedProviders,
                conflictWinner = s.tasksConflictWinner,
            )
            res.isFailure to res.fold({ it.message }, { it.message ?: "Tasks.org pull failed." })
        }

    fun previewBackupJson(rawJson: String, existing: List<TaskItem>): Pair<TasksOrgImportPreview?, String?> {
        val res = TasksOrgBackupParser.parseBackupJson(
            rawJson = rawJson,
            existingRemoteIds = existing.mapNotNull { it.tasksOrgRemoteId }.toSet(),
            existingTitlesLower = existing.map { it.title.trim().lowercase() }.toSet(),
        )
        return res.getOrNull() to res.exceptionOrNull()?.let { "Invalid JSON: ${it.message}" }
    }

    suspend fun confirmImport(preview: TasksOrgImportPreview, skipDuplicates: Boolean): String =
        taskRepository.importTasksBatch(preview.tasks, skipDuplicates).message
}
