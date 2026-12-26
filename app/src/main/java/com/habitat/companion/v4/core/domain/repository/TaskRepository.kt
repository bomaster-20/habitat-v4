package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import kotlinx.coroutines.flow.Flow

interface TasksOrgBridge {
    fun probeStatus(syncEnabled: Boolean): TasksOrgSyncStatus
    suspend fun pushTask(task: TaskItem, syncEnabled: Boolean): TasksOrgSyncResult
}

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
    suspend fun addSubtask(parentTaskId: String, title: String)
    suspend fun toggleSubtask(subtaskId: String, isDone: Boolean): Boolean
    suspend fun deleteSubtask(subtaskId: String)
    suspend fun deleteTask(taskId: String): TaskItem?

    suspend fun syncTaskToTasksOrg(taskId: String): TasksOrgSyncResult
    fun probeTasksOrgStatus(syncEnabled: Boolean): TasksOrgSyncStatus

    suspend fun refineWithGemini(rawDump: String): GeminiTaskRefineResult
}
