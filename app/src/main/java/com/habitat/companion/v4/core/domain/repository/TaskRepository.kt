package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.tasks.DetectedTaskProvider
import com.habitat.companion.v4.core.domain.tasks.DuplicatePreviewSummary
import com.habitat.companion.v4.core.domain.tasks.DuplicateResolutionMode
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import kotlinx.coroutines.flow.Flow

interface TasksOrgBridge {
    fun probeStatus(syncEnabled: Boolean): TasksOrgSyncStatus
    suspend fun probeReport(syncEnabled: Boolean): TasksOrgProbeReport
    suspend fun discoverProviders(): List<DetectedTaskProvider>
    suspend fun pullTasks(selectedAuthorities: Set<String> = emptySet()): Result<List<TasksOrgImportedTask>>
    suspend fun pushTask(task: TaskItem, syncEnabled: Boolean): TasksOrgSyncResult
}

data class TaskImportOutcome(
    val insertedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val message: String,
)

interface TaskRepository {
    val tasks: Flow<List<TaskItem>>

    suspend fun createFromDump(dump: ParsedTaskDump, notes: String = ""): TaskItem
    suspend fun restoreTask(task: TaskItem)
    suspend fun updateTask(
        taskId: String,
        title: String,
        notes: String,
        category: String,
        priority: TaskPriority,
    )
    suspend fun setTaskStatus(taskId: String, status: TaskStatus)
    suspend fun setFrog(taskId: String, isFrog: Boolean)
    suspend fun setAiProofRequired(taskId: String, required: Boolean)
    suspend fun snoozeToTomorrow(taskId: String)
    suspend fun addSubtask(parentTaskId: String, title: String)
    suspend fun toggleSubtask(subtaskId: String, isDone: Boolean): Boolean
    suspend fun deleteSubtask(subtaskId: String)
    suspend fun deleteTask(taskId: String): TaskItem?

    suspend fun syncTaskToTasksOrg(taskId: String): TasksOrgSyncResult
    suspend fun discoverTasksOrgProviders(): List<DetectedTaskProvider>
    suspend fun previewImportDuplicates(items: List<TasksOrgImportedTask>): DuplicatePreviewSummary
    suspend fun importTasksBatch(
        items: List<TasksOrgImportedTask>,
        skipDuplicates: Boolean = true,
        resolutionMode: DuplicateResolutionMode = if (skipDuplicates) DuplicateResolutionMode.SKIP else DuplicateResolutionMode.MERGE,
        conflictWinner: TasksConflictWinner = TasksConflictWinner.NEWER_TIMESTAMP,
    ): TaskImportOutcome
    suspend fun pullFromTasksOrg(
        skipDuplicates: Boolean = true,
        selectedAuthorities: Set<String> = emptySet(),
        conflictWinner: TasksConflictWinner = TasksConflictWinner.NEWER_TIMESTAMP,
    ): Result<TaskImportOutcome>
    suspend fun probeTasksOrgReport(syncEnabled: Boolean): TasksOrgProbeReport
    fun probeTasksOrgStatus(syncEnabled: Boolean): TasksOrgSyncStatus

    suspend fun refineWithGemini(rawDump: String): GeminiTaskRefineResult
}
