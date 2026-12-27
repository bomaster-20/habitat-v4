package com.habitat.companion.v4.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.greeting.MidnightOilGreeting
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.MetaRepository
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

class TodayViewModel(
    private val settingsRepository: SettingsRepository,
    private val metaRepository: MetaRepository,
    private val timeBankRepository: TimeBankRepository,
    private val curboxRepository: CurboxRepository,
    proofRepository: ProofRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalHomeState())

    init {
        viewModelScope.launch {
            val savedPkg = settingsRepository.settings.first().selectedCurboxPackage
            curboxRepository.discoverAndConnect(savedPkg)
            metaRepository.setValue(META_KEY_LAST_SLICE, "slice_3_7", System.currentTimeMillis())
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        settingsRepository.settings,
        timeBankRepository.summary,
        curboxRepository.snapshot,
        proofRepository.proofs,
    ) { settings, bank, curbox, proofs ->
        BaseHomeSlice(
            settings = settings,
            bank = bank,
            curbox = curbox,
            savedCount = proofs.count { it.status == ProofStatus.SAVED_PASS },
            pendingCount = proofs.count { it.status == ProofStatus.PENDING_RETRY },
        )
    }.combine(taskRepository.tasks) { base, allTasks ->
        val active = allTasks
            .filter { it.status != TaskStatus.DONE }
            .sortedWith(compareByDescending<TaskItem> { it.isFrog }.thenByDescending { it.priority.sortRank }.thenBy { it.dueEpochMs ?: Long.MAX_VALUE })
        val frog = active.firstOrNull { it.isFrog } ?: active.firstOrNull()
        val upNext = active.filterNot { it.id == frog?.id }.take(3)
        base.copy(frog = frog, upNext = upNext, activeCount = active.size)
    }.combine(local) { base, ui ->
        val cal = Calendar.getInstance()
        val greeting = MidnightOilGreeting.forHourMinute(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        val activeGroup = ui.selectedGroupId ?: base.settings.earlyRelockFocusGroupId ?: base.curbox.focusGroups.firstOrNull()?.id
        val todayLocal = java.time.Instant.ofEpochMilli(cal.timeInMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val occasion = com.habitat.companion.v4.core.domain.wrapped.WrappedOccasionPolicy.evaluate(
            today = todayLocal,
            currentStreakDays = 0,
            totalPassedProofs = base.savedCount,
            dismissedKeys = base.settings.dismissedWrappedKeys,
        )
        TodayUiState(
            settings = base.settings,
            greeting = greeting,
            timeBank = base.bank,
            curbox = base.curbox,
            selectedFocusGroupId = activeGroup,
            savedProofCount = base.savedCount,
            pendingProofCount = base.pendingCount,
            frogTask = base.frog,
            upNextTasks = base.upNext,
            activeTaskCount = base.activeCount,
            activeWrappedOccasion = occasion,
            badgeTapCount = ui.badgeTaps,
            secretReaction = ui.reaction,
            feedbackMessage = ui.feedback,
            celebrationTrigger = ui.celebrationTrigger,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun dismissWrappedOccasion(key: String) {
        viewModelScope.launch { settingsRepository.dismissWrappedOccasion(key) }
    }

    fun selectFocusGroup(groupId: String) {
        local.update { it.copy(selectedGroupId = groupId) }
        viewModelScope.launch { settingsRepository.setEarlyRelockFocusGroupId(groupId) }
    }

    fun stopFocusIfExitable() {
        viewModelScope.launch {
            val res = curboxRepository.stopFocusIfExitable()
            local.update { it.copy(feedback = "Focus stop: $res") }
        }
    }

    fun earlyRelockAndRefund() {
        viewModelScope.launch {
            when (val res = timeBankRepository.refundEarlyRelock()) {
                is RefundResult.Refunded -> local.update {
                    it.copy(
                        celebrationTrigger = it.celebrationTrigger + 1,
                        feedback = "Re-locked! Refunded +${res.minutesRefunded}m (balance ${res.newBalance}m).",
                    )
                }
                is RefundResult.AlreadyRefundedOrNone -> local.update { it.copy(feedback = res.reason) }
            }
        }
    }

    fun completeTask(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.setTaskStatus(task.id, TaskStatus.DONE)
            local.update { it.copy(feedback = "Completed: ${task.title.take(32)}") }
        }
    }

    fun onBadgeTapped() {
        local.update { current ->
            val next = current.badgeTaps + 1
            if (next >= 5) {
                val idx = current.reactionIndex % DEADPAN_REACTIONS.size
                current.copy(badgeTaps = 0, reactionIndex = idx + 1, reaction = DEADPAN_REACTIONS[idx], celebrationTrigger = current.celebrationTrigger + 1)
            } else current.copy(badgeTaps = next)
        }
    }

    fun onCelebrationFinished() = local.update { it.copy(celebrationTrigger = 0) }
    fun clearFeedback() = local.update { it.copy(feedback = null) }

    private data class BaseHomeSlice(
        val settings: com.habitat.companion.v4.core.domain.model.AppSettings,
        val bank: com.habitat.companion.v4.core.domain.timebank.TimeBankSummary,
        val curbox: com.habitat.companion.v4.core.domain.repository.CurboxSnapshot,
        val savedCount: Int,
        val pendingCount: Int,
        val frog: TaskItem? = null,
        val upNext: List<TaskItem> = emptyList(),
        val activeCount: Int = 0,
    )

    private data class LocalHomeState(
        val selectedGroupId: String? = null,
        val badgeTaps: Int = 0,
        val reactionIndex: Int = 0,
        val reaction: String? = null,
        val feedback: String? = null,
        val celebrationTrigger: Int = 0,
    )

    companion object {
        private const val META_KEY_LAST_SLICE = "active_slice_marker"
        private val DEADPAN_REACTIONS = listOf(
            "Cosmetic confetti only. Zero free Time Bank minutes awarded.",
            "Five taps logged. Productivity unchanged. Good dedication though.",
            "No cheat codes live inside this badge. Nice try.",
        )

        fun factory(
            settingsRepository: SettingsRepository,
            metaRepository: MetaRepository,
            timeBankRepository: TimeBankRepository,
            curboxRepository: CurboxRepository,
            proofRepository: ProofRepository,
            taskRepository: TaskRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TodayViewModel(settingsRepository, metaRepository, timeBankRepository, curboxRepository, proofRepository, taskRepository) as T
        }
    }
}
