package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.tasks.DuplicatePreviewSummary
import com.habitat.companion.v4.core.domain.tasks.DuplicateResolutionMode
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TaskSyncAdapter
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import kotlinx.coroutines.flow.Flow

data class TaskImportOutcome(
    val insertedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int,
    val message: String,
)

interface TaskRepository {
    val tasks: Flow<List<TaskItem>>
    val syncAdapter: TaskSyncAdapter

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

    suspend fun previewImportDuplicates(items: List<TasksOrgImportedTask>): DuplicatePreviewSummary
    suspend fun importTasksBatch(
        items: List<TasksOrgImportedTask>,
        skipDuplicates: Boolean = true,
        resolutionMode: DuplicateResolutionMode = if (skipDuplicates) DuplicateResolutionMode.SKIP else DuplicateResolutionMode.MERGE,
        conflictWinner: TasksConflictWinner = TasksConflictWinner.NEWER_TIMESTAMP,
    ): TaskImportOutcome

    suspend fun refineWithGemini(rawDump: String): GeminiTaskRefineResult
}
