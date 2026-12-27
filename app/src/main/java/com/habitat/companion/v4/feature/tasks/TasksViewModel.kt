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
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportPreview
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class TasksViewModel(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val clock: HabitatClock = FakeClock(),
    private val singleFlight: SingleFlightAction = SingleFlightAction(),
) : ViewModel() {

    private val local = MutableStateFlow(LocalTasksState())

    init {
        refreshTasksOrgProbe()
    }

    val uiState: StateFlow<TasksUiState> = combine(
        settingsRepository.settings,
        taskRepository.tasks,
        local,
    ) { settings, allTasks, ui ->
        val today = clock.today(ZoneId.systemDefault())
        val zone = ZoneId.systemDefault()
        val activeTasks = allTasks.filter { it.status != TaskStatus.DONE }
        val filtered = filterAndSortTasks(allTasks, ui.activeFilter, ui.selectedList, ui.searchQuery, today, zone)
        val liveDetail = ui.detailTaskId?.let { id -> allTasks.firstOrNull { it.id == id } }
        val todayCount = activeTasks.count { taskDueDateOf(it, zone)?.let { d -> !d.isAfter(today) } == true }
        val overdueTasks = if (ui.activeFilter == TaskFilter.TODAY) filtered.filter { taskDueDateOf(it, zone)?.isBefore(today) == true } else emptyList()
        val dueTodayTasks = if (ui.activeFilter == TaskFilter.TODAY) filtered.filter { taskDueDateOf(it, zone)?.isBefore(today) != true } else emptyList()
        val overdueCount = activeTasks.count { taskDueDateOf(it, zone)?.isBefore(today) == true }
        val upcomingCount = activeTasks.count { taskDueDateOf(it, zone)?.let { d -> d.isAfter(today) } == true }
        val lists = listOf("All") + allTasks.map { it.sourceList.ifBlank { "Local" } }.distinct().sorted()
        TasksUiState(
            settings = settings,
            allTasks = allTasks,
            filteredTasks = filtered,
            overdueTasks = overdueTasks,
            dueTodayTasks = dueTodayTasks,
            todayCount = todayCount,
            overdueCount = overdueCount,
            upcomingCount = upcomingCount,
            availableLists = lists,
            selectedList = if (ui.selectedList in lists) ui.selectedList else "All",
            activeFilter = ui.activeFilter,
            searchQuery = ui.searchQuery,
            searchOpen = ui.searchOpen,
            dumpDraft = ui.dumpDraft,
            parsedPreview = ui.parsedPreview,
            refinedNote = ui.refinedNote,
            refiningWithAi = ui.refiningWithAi,
            dumpSheetOpen = ui.dumpSheetOpen,
            importSheetOpen = ui.importSheetOpen,
            detailTask = liveDetail,
            syncReport = ui.syncReport,
            importPreview = ui.importPreview,
            importing = ui.importing,
            feedbackMessage = ui.feedbackMessage,
            undoCandidate = ui.undoCandidate,
            celebrationTrigger = ui.celebrationTrigger,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun refreshTasksOrgProbe() {
        viewModelScope.launch {
            val enabled = settingsRepository.settings.first().tasksOrgSyncEnabled
            val report = taskRepository.probeTasksOrgReport(enabled)
            local.update { it.copy(syncReport = report) }
        }
    }

    fun onFilterSelected(f: TaskFilter) = local.update { it.copy(activeFilter = f) }
    fun onListSelected(listName: String) = local.update { it.copy(selectedList = listName) }
    fun onSearchQueryChanged(q: String) = local.update { it.copy(searchQuery = q) }
    fun toggleSearchOpen() = local.update { it.copy(searchOpen = !it.searchOpen, searchQuery = if (it.searchOpen) "" else it.searchQuery) }
    fun openDumpSheet() = local.update { it.copy(dumpSheetOpen = true) }
    fun dismissDumpSheet() = local.update { it.copy(dumpSheetOpen = false) }
    fun openImportSheet() { local.update { it.copy(importSheetOpen = true, importPreview = null) }; refreshTasksOrgProbe() }
    fun dismissImportSheet() = local.update { it.copy(importSheetOpen = false, importPreview = null) }
    fun openTaskDetail(task: TaskItem) = local.update { it.copy(detailTaskId = task.id) }
    fun dismissTaskDetail() = local.update { it.copy(detailTaskId = null) }
    fun clearFeedback() = local.update { it.copy(feedbackMessage = null) }
    fun clearCelebration() = local.update { it.copy(celebrationTrigger = 0) }
    fun clearUndoCandidate() = local.update { it.copy(undoCandidate = null) }
    fun reportMessage(msg: String) = local.update { it.copy(feedbackMessage = msg) }

    fun onDumpDraftChanged(raw: String) {
        val preview = if (raw.isBlank()) null else LocalTaskDumpParser.parse(raw, clock.wallNowMs())
        local.update { it.copy(dumpDraft = raw, parsedPreview = preview, refinedNote = "") }
    }

    fun onVoiceTranscriptReceived(t: String) = onDumpDraftChanged(if (local.value.dumpDraft.isBlank()) t else "${local.value.dumpDraft.trim()}\n$t")

    fun saveDump() {
        val draft = local.value.parsedPreview
            ?: local.value.dumpDraft.trim().takeIf { it.isNotEmpty() }?.let { LocalTaskDumpParser.parse(it, clock.wallNowMs()) }
            ?: return
        val notes = local.value.refinedNote
        viewModelScope.launch {
            val created = taskRepository.createFromDump(draft, notes)
            local.update {
                it.copy(
                    dumpDraft = "", parsedPreview = null, refinedNote = "", dumpSheetOpen = false,
                    feedbackMessage = if (created.isBumFiller) "0m · ${created.bumRoast.orEmpty()}" else "Added \"${created.title}\"",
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
                    val cur = local.value.parsedPreview ?: LocalTaskDumpParser.parse(raw, clock.wallNowMs())
                    local.update {
                        it.copy(
                            refiningWithAi = false,
                            parsedPreview = cur.copy(
                                title = s.cleanTitle, category = s.category, tags = s.tags,
                                priority = s.priority, suggestedTier = s.suggestedTier,
                                subtasks = s.subtasks.ifEmpty { cur.subtasks },
                            ),
                            refinedNote = s.note,
                            feedbackMessage = "Gemini refined title & tags.",
                        )
                    }
                }
                is GeminiTaskRefineResult.Failure -> local.update {
                    it.copy(refiningWithAi = false, feedbackMessage = "${res.error.userMessage} Using local parser.")
                }
            }
        }
    }

    fun toggleTaskDone(task: TaskItem) {
        val next = if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
        viewModelScope.launch {
            taskRepository.setTaskStatus(task.id, next)
            if (next == TaskStatus.DONE && !task.isBumFiller) local.update { it.copy(celebrationTrigger = it.celebrationTrigger + 1) }
        }
    }

    fun setFrog(task: TaskItem) = viewModelScope.launch {
        taskRepository.setFrog(task.id, !task.isFrog)
        local.update { it.copy(feedbackMessage = if (!task.isFrog) "Pinned as today's Frog." else "Unpinned Frog.") }
    }

    fun setAiProofRequired(task: TaskItem, required: Boolean) = viewModelScope.launch {
        taskRepository.setAiProofRequired(task.id, required)
        local.update { it.copy(feedbackMessage = if (required) "AI Proof enabled." else "AI Proof turned off.") }
    }

    fun snoozeToTomorrow(task: TaskItem) = viewModelScope.launch {
        taskRepository.snoozeToTomorrow(task.id)
        local.update { it.copy(detailTaskId = null, feedbackMessage = "Moved \"${task.title.take(28)}\" to tomorrow.") }
    }

    fun updateTaskDetails(id: String, title: String, notes: String, cat: String, prio: TaskPriority) = viewModelScope.launch {
        taskRepository.updateTask(id, title, notes, cat, prio)
        local.update { it.copy(feedbackMessage = "Task updated.") }
    }

    fun addSubtask(parentId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { taskRepository.addSubtask(parentId, title) }
    }

    fun toggleSubtask(subId: String, nextDone: Boolean) = viewModelScope.launch {
        if (taskRepository.toggleSubtask(subId, nextDone)) local.update { it.copy(feedbackMessage = "Subtask micro-payout banked!") }
    }

    fun deleteSubtask(subId: String) = viewModelScope.launch { taskRepository.deleteSubtask(subId) }

    fun deleteTask(taskId: String) = viewModelScope.launch {
        val deleted = taskRepository.deleteTask(taskId) ?: return@launch
        local.update { it.copy(detailTaskId = null, undoCandidate = deleted, feedbackMessage = "Deleted \"${deleted.title}\".") }
    }

    fun undoDelete() {
        val item = local.value.undoCandidate ?: return
        local.update { it.copy(undoCandidate = null) }
        viewModelScope.launch { taskRepository.restoreTask(item) }
    }

    fun pullLiveFromTasksOrg() = viewModelScope.launch {
        singleFlight.runExclusive("tasks_org_pull") {
            local.update { it.copy(importing = true) }
            val s = settingsRepository.settings.first()
            val res = taskRepository.pullFromTasksOrg(
                skipDuplicates = true,
                selectedAuthorities = s.tasksSelectedProviders,
                conflictWinner = s.tasksConflictWinner,
            )
            local.update {
                it.copy(
                    importing = false,
                    importSheetOpen = res.isFailure,
                    feedbackMessage = res.fold({ o -> o.message }, { e -> e.message ?: "Tasks.org pull failed." }),
                )
            }
            refreshTasksOrgProbe()
        }
    }

    fun previewJsonBackup(rawJson: String) {
        val existing = uiState.value.allTasks
        val res = TasksOrgBackupParser.parseBackupJson(
            rawJson = rawJson,
            existingRemoteIds = existing.mapNotNull { it.tasksOrgRemoteId }.toSet(),
            existingTitlesLower = existing.map { it.title.trim().lowercase() }.toSet(),
        )
        local.update {
            it.copy(
                importPreview = res.getOrNull(),
                feedbackMessage = res.exceptionOrNull()?.let { e -> "Invalid JSON: ${e.message}" },
            )
        }
    }

    fun confirmJsonImport(skipDuplicates: Boolean = true) {
        val preview = local.value.importPreview ?: return
        viewModelScope.launch {
            local.update { it.copy(importing = true) }
            val outcome = taskRepository.importTasksBatch(preview.tasks, skipDuplicates)
            local.update { it.copy(importing = false, importPreview = null, importSheetOpen = false, feedbackMessage = outcome.message) }
        }
    }

    private data class LocalTasksState(
        val activeFilter: TaskFilter = TaskFilter.TODAY,
        val selectedList: String = "All",
        val searchQuery: String = "",
        val searchOpen: Boolean = false,
        val dumpDraft: String = "",
        val parsedPreview: ParsedTaskDump? = null,
        val refinedNote: String = "",
        val refiningWithAi: Boolean = false,
        val dumpSheetOpen: Boolean = false,
        val importSheetOpen: Boolean = false,
        val detailTaskId: String? = null,
        val syncReport: TasksOrgProbeReport? = null,
        val importPreview: TasksOrgImportPreview? = null,
        val importing: Boolean = false,
        val feedbackMessage: String? = null,
        val undoCandidate: TaskItem? = null,
        val celebrationTrigger: Int = 0,
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            taskRepository: TaskRepository,
            clock: HabitatClock = FakeClock(),
            singleFlight: SingleFlightAction = SingleFlightAction(),
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TasksViewModel(settingsRepository, taskRepository, clock, singleFlight) as T
            }
    }
}
