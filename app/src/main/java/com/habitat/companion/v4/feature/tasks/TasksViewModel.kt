package com.habitat.companion.v4.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.tasks.LocalTaskDumpParser
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    HIGH_PRIORITY("High Priority"),
    DONE("Done"),
}

data class TasksUiState(
    val settings: AppSettings = AppSettings(),
    val allTasks: List<TaskItem> = emptyList(),
    val filteredTasks: List<TaskItem> = emptyList(),
    val activeFilter: TaskFilter = TaskFilter.ALL,
    val searchQuery: String = "",
    val dumpDraft: String = "",
    val parsedPreview: ParsedTaskDump? = null,
    val refinedNote: String = "",
    val refiningWithAi: Boolean = false,
    val expandedTaskIds: Set<String> = emptySet(),
    val editingTask: TaskItem? = null,
    val syncStatus: TasksOrgSyncStatus = TasksOrgSyncStatus.DISABLED,
    val feedbackMessage: String? = null,
    val undoCandidate: TaskItem? = null,
    val celebrationTrigger: Int = 0,
)

class TasksViewModel(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalTasksUiState())

    val uiState: StateFlow<TasksUiState> = combine(
        settingsRepository.settings,
        taskRepository.tasks,
        local,
    ) { settings, allTasks, ui ->
        val filtered = filterAndSort(allTasks, ui.activeFilter, ui.searchQuery)
        val syncStatus = taskRepository.probeTasksOrgStatus(settings.tasksOrgSyncEnabled)
        TasksUiState(
            settings = settings,
            allTasks = allTasks,
            filteredTasks = filtered,
            activeFilter = ui.activeFilter,
            searchQuery = ui.searchQuery,
            dumpDraft = ui.dumpDraft,
            parsedPreview = ui.parsedPreview,
            refinedNote = ui.refinedNote,
            refiningWithAi = ui.refiningWithAi,
            expandedTaskIds = ui.expandedTaskIds,
            editingTask = ui.editingTask,
            syncStatus = syncStatus,
            feedbackMessage = ui.feedbackMessage,
            undoCandidate = ui.undoCandidate,
            celebrationTrigger = ui.celebrationTrigger,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun onFilterSelected(filter: TaskFilter) = local.update { it.copy(activeFilter = filter) }
    fun onSearchQueryChanged(query: String) = local.update { it.copy(searchQuery = query) }
    fun clearFeedback() = local.update { it.copy(feedbackMessage = null) }
    fun clearCelebration() = local.update { it.copy(celebrationTrigger = 0) }
    fun openEditDialog(task: TaskItem) = local.update { it.copy(editingTask = task) }
    fun dismissEditDialog() = local.update { it.copy(editingTask = null) }
    fun clearUndoCandidate() = local.update { it.copy(undoCandidate = null) }

    fun onDumpDraftChanged(raw: String) {
        val preview = if (raw.isBlank()) null else LocalTaskDumpParser.parse(raw)
        local.update { it.copy(dumpDraft = raw, parsedPreview = preview, refinedNote = "") }
    }

    fun onVoiceTranscriptReceived(transcript: String) {
        val merged = if (local.value.dumpDraft.isBlank()) transcript else "${local.value.dumpDraft.trim()}\n$transcript"
        onDumpDraftChanged(merged)
    }

    fun reportMessage(message: String) = local.update { it.copy(feedbackMessage = message) }

    fun saveDump() {
        val draft = local.value.parsedPreview ?: run {
            val raw = local.value.dumpDraft.trim()
            if (raw.isEmpty()) return
            LocalTaskDumpParser.parse(raw)
        }
        val notes = local.value.refinedNote
        viewModelScope.launch {
            val created = taskRepository.createFromDump(draft, notes)
            local.update {
                it.copy(
                    dumpDraft = "",
                    parsedPreview = null,
                    refinedNote = "",
                    expandedTaskIds = if (created.subtasks.isNotEmpty()) it.expandedTaskIds + created.id else it.expandedTaskIds,
                    feedbackMessage = if (created.isBumFiller) {
                        "0m • ${created.bumRoast.orEmpty()}"
                    } else {
                        "Saved \"${created.title}\"" + if (created.subtasks.isNotEmpty()) " (${created.subtasks.size} steps)." else "."
                    },
                )
            }
        }
    }

    fun refineDumpWithGemini() {
        val raw = local.value.dumpDraft.trim()
        if (raw.isEmpty() || local.value.refiningWithAi) return
        viewModelScope.launch {
            local.update { it.copy(refiningWithAi = true, feedbackMessage = null) }
            when (val res = taskRepository.refineWithGemini(raw)) {
                is GeminiTaskRefineResult.Success -> {
                    val s = res.suggestion
                    val current = local.value.parsedPreview ?: LocalTaskDumpParser.parse(raw)
                    val merged = current.copy(
                        title = s.cleanTitle,
                        category = s.category,
                        tags = s.tags,
                        priority = s.priority,
                        suggestedTier = s.suggestedTier,
                        subtasks = if (s.subtasks.isNotEmpty()) s.subtasks else current.subtasks,
                    )
                    local.update {
                        it.copy(
                            refiningWithAi = false,
                            parsedPreview = merged,
                            refinedNote = s.note,
                            feedbackMessage = "Gemini refined title, tags & ${merged.subtasks.size} step(s).",
                        )
                    }
                }
                is GeminiTaskRefineResult.Failure -> local.update {
                    it.copy(refiningWithAi = false, feedbackMessage = "${res.error.userMessage} Using local parser.")
                }
            }
        }
    }

    fun toggleExpanded(taskId: String) = local.update { current ->
        val next = if (taskId in current.expandedTaskIds) current.expandedTaskIds - taskId else current.expandedTaskIds + taskId
        current.copy(expandedTaskIds = next)
    }

    fun toggleTaskDone(task: TaskItem) {
        val nextStatus = if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
        viewModelScope.launch {
            taskRepository.setTaskStatus(task.id, nextStatus)
            if (nextStatus == TaskStatus.DONE && !task.isBumFiller) {
                local.update { it.copy(celebrationTrigger = it.celebrationTrigger + 1) }
            }
        }
    }

    fun toggleSubtask(subtaskId: String, nextDone: Boolean) {
        viewModelScope.launch {
            val paid = taskRepository.toggleSubtask(subtaskId, nextDone)
            if (paid) {
                local.update { it.copy(feedbackMessage = "Subtask micro-payout banked!") }
            }
        }
    }

    fun addSubtask(parentTaskId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.addSubtask(parentTaskId, title)
            local.update { it.copy(expandedTaskIds = it.expandedTaskIds + parentTaskId) }
        }
    }

    fun deleteSubtask(subtaskId: String) {
        viewModelScope.launch { taskRepository.deleteSubtask(subtaskId) }
    }

    fun updateTaskDetails(taskId: String, title: String, notes: String, category: String, priority: TaskPriority) {
        viewModelScope.launch {
            taskRepository.updateTask(taskId, title, notes, category, priority)
            local.update { it.copy(editingTask = null, feedbackMessage = "Task updated.") }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            val deleted = taskRepository.deleteTask(taskId) ?: return@launch
            local.update { it.copy(editingTask = null, undoCandidate = deleted, feedbackMessage = "Deleted \"${deleted.title}\".") }
        }
    }

    fun undoDelete() {
        val item = local.value.undoCandidate ?: return
        local.update { it.copy(undoCandidate = null) }
        viewModelScope.launch { taskRepository.restoreTask(item) }
    }

    fun syncTaskNow(taskId: String) {
        viewModelScope.launch {
            val res = taskRepository.syncTaskToTasksOrg(taskId)
            local.update { it.copy(feedbackMessage = res.message) }
        }
    }

    private fun filterAndSort(tasks: List<TaskItem>, filter: TaskFilter, query: String): List<TaskItem> {
        val q = query.trim().lowercase()
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        return tasks.filter { task ->
            val matchesFilter = when (filter) {
                TaskFilter.ALL -> task.status != TaskStatus.DONE
                TaskFilter.TODAY -> {
                    val dueDate = task.dueEpochMs?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                    task.status != TaskStatus.DONE && (dueDate == null || !dueDate.isAfter(today))
                }
                TaskFilter.HIGH_PRIORITY -> task.status != TaskStatus.DONE && task.priority == TaskPriority.HIGH
                TaskFilter.DONE -> task.status == TaskStatus.DONE
            }
            val matchesQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.category.lowercase().contains(q) ||
                task.tags.any { it.lowercase().contains(q) } ||
                task.subtasks.any { it.title.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }.sortedWith(
            compareByDescending<TaskItem> { it.priority.sortRank }
                .thenByDescending { it.updatedAtEpochMs },
        )
    }

    private data class LocalTasksUiState(
        val activeFilter: TaskFilter = TaskFilter.ALL,
        val searchQuery: String = "",
        val dumpDraft: String = "",
        val parsedPreview: ParsedTaskDump? = null,
        val refinedNote: String = "",
        val refiningWithAi: Boolean = false,
        val expandedTaskIds: Set<String> = emptySet(),
        val editingTask: TaskItem? = null,
        val feedbackMessage: String? = null,
        val undoCandidate: TaskItem? = null,
        val celebrationTrigger: Int = 0,
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            taskRepository: TaskRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TasksViewModel(settingsRepository, taskRepository) as T
        }
    }
}
