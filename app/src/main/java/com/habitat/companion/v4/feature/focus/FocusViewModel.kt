package com.habitat.companion.v4.feature.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FocusUiState(
    val settings: AppSettings = AppSettings(),
    val curbox: CurboxSnapshot = CurboxSnapshot(),
    val timeBank: TimeBankSummary = TimeBankSummary(),
    val tamperAlerts: List<CurboxTamperAlert> = emptyList(),
    val selectedFocusGroupId: String? = null,
    val selectedDurationMinutes: Int = 25,
    val pomodoroEnabled: Boolean = false,
    val pomodoroRounds: Int = 4,
    val pomodoroBreakMinutes: Int = 5,
    val frictionSheetOpen: Boolean = false,
    val historyExpanded: Boolean = false,
    val celebrationTrigger: Int = 0,
    val feedbackMessage: String? = null,
)

class FocusViewModel(
    private val settingsRepository: SettingsRepository,
    private val curboxRepository: CurboxRepository,
    private val timeBankRepository: TimeBankRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalFocusState())

    init {
        viewModelScope.launch {
            val savedPkg = settingsRepository.settings.first().selectedCurboxPackage
            curboxRepository.discoverAndConnect(savedPkg)
        }
    }

    val uiState: StateFlow<FocusUiState> = combine(
        settingsRepository.settings,
        curboxRepository.snapshot,
        timeBankRepository.summary,
        curboxRepository.activeTamperAlerts,
        local,
    ) { settings, curbox, bank, alerts, ui ->
        val fallbackGroup = curbox.focusGroups.firstOrNull()?.id
        FocusUiState(
            settings = settings,
            curbox = curbox,
            timeBank = bank,
            tamperAlerts = alerts,
            selectedFocusGroupId = ui.selectedGroupId ?: fallbackGroup,
            selectedDurationMinutes = ui.durationMinutes,
            pomodoroEnabled = ui.pomodoroEnabled,
            pomodoroRounds = ui.pomodoroRounds,
            pomodoroBreakMinutes = ui.pomodoroBreakMinutes,
            frictionSheetOpen = ui.frictionSheetOpen,
            historyExpanded = ui.historyExpanded,
            celebrationTrigger = ui.celebrationTrigger,
            feedbackMessage = ui.feedbackMessage ?: curbox.lastMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState(),
    )

    fun reconnectCurbox() {
        viewModelScope.launch {
            val savedPkg = settingsRepository.settings.first().selectedCurboxPackage
            curboxRepository.discoverAndConnect(savedPkg)
        }
    }

    fun selectInstallation(packageName: String) {
        curboxRepository.selectInstallation(packageName)
    }

    fun refreshAll() {
        viewModelScope.launch { curboxRepository.refreshAll() }
    }

    fun registerUnlockCondition() {
        viewModelScope.launch {
            val id = settingsRepository.settings.first().curboxUnlockConditionId
            val res = curboxRepository.registerUnlockCondition(id, "Habitat Time Bank")
            setFeedback("Unlock requirement '$id': $res")
        }
    }

    fun removeUnlockCondition() {
        viewModelScope.launch {
            val id = settingsRepository.settings.first().curboxUnlockConditionId
            val res = curboxRepository.removeUnlockCondition(id)
            setFeedback("Removed '$id': $res")
        }
    }

    fun selectFocusGroup(groupId: String) = local.update { it.copy(selectedGroupId = groupId) }
    fun selectDuration(minutes: Int) = local.update { it.copy(durationMinutes = minutes) }
    fun setPomodoroEnabled(enabled: Boolean) = local.update { it.copy(pomodoroEnabled = enabled) }
    fun setPomodoroRounds(rounds: Int) = local.update { it.copy(pomodoroRounds = rounds.coerceIn(2, 12)) }
    fun toggleHistoryExpanded() = local.update { it.copy(historyExpanded = !it.historyExpanded) }
    fun openFrictionSheet() = local.update { it.copy(frictionSheetOpen = true) }
    fun dismissFrictionSheet() = local.update { it.copy(frictionSheetOpen = false) }
    fun clearCelebration() = local.update { it.copy(celebrationTrigger = 0) }
    fun clearFeedback() = local.update { it.copy(feedbackMessage = null) }

    fun startFocus() {
        viewModelScope.launch {
            val snap = uiState.value
            val targetId = snap.selectedFocusGroupId ?: run {
                setFeedback("Create a Focus Group inside Curbox first.")
                return@launch
            }
            val res = curboxRepository.startFocus(
                groupId = targetId,
                minutes = snap.selectedDurationMinutes,
                pomodoroRounds = if (snap.pomodoroEnabled) snap.pomodoroRounds else 0,
                pomodoroBreakMinutes = snap.pomodoroBreakMinutes,
            )
            if (res == "OK" && snap.settings.autoDndOnHardLock) {
                curboxRepository.setDnd(true)
            }
            setFeedback("Start focus: $res")
        }
    }

    fun stopFocusIfExitable() {
        viewModelScope.launch {
            val res = curboxRepository.stopFocusIfExitable()
            setFeedback("Stop focus: $res")
        }
    }

    fun earlyRelockAndRefund() {
        viewModelScope.launch {
            val res = curboxRepository.cancelUnlockAndRelock()
            val settings = settingsRepository.settings.first()
            when (res) {
                is RefundResult.Refunded -> {
                    if (settings.earlyRelockSnapFocusEnabled) {
                        val snapGroup = settings.earlyRelockFocusGroupId ?: uiState.value.curbox.focusGroups.firstOrNull { it.exitable }?.id
                        if (snapGroup != null && settings.curboxMode != com.habitat.companion.v4.core.domain.curbox.CurboxMode.FOCUS_BACKUP) {
                            curboxRepository.startFocus(snapGroup, 15)
                        }
                    }
                    local.update {
                        it.copy(
                            frictionSheetOpen = false,
                            celebrationTrigger = it.celebrationTrigger + 1,
                            feedbackMessage = "Re-locked cleanly. Refunded +${res.minutesRefunded}m (balance ${res.newBalance}m).",
                        )
                    }
                }
                is RefundResult.AlreadyRefundedOrNone -> {
                    local.update { it.copy(frictionSheetOpen = false, feedbackMessage = res.reason) }
                }
            }
        }
    }

    fun addDevEarnedMinutes(minutes: Int = 10) {
        viewModelScope.launch {
            val added = timeBankRepository.credit(
                minutes = minutes,
                type = TimeBankEntryType.MANUAL_ADJUSTMENT_DEV,
                label = "Dev test credit (+${minutes}m)",
                idempotencyKey = "dev:${System.currentTimeMillis()}",
            )
            setFeedback(if (added) "Dev adjustment: +${minutes}m added to Time Bank." else "Credit ignored.")
        }
    }

    fun snapshotBaselines() {
        viewModelScope.launch {
            val count = curboxRepository.snapshotBaselines()
            setFeedback("Saved $count tamper-watch baseline(s).")
        }
    }

    fun dismissTamperAlert(id: Long) {
        viewModelScope.launch { curboxRepository.dismissTamperAlert(id) }
    }

    private fun setFeedback(msg: String) = local.update { it.copy(feedbackMessage = msg) }

    private data class LocalFocusState(
        val selectedGroupId: String? = null,
        val durationMinutes: Int = 25,
        val pomodoroEnabled: Boolean = false,
        val pomodoroRounds: Int = 4,
        val pomodoroBreakMinutes: Int = 5,
        val frictionSheetOpen: Boolean = false,
        val historyExpanded: Boolean = false,
        val celebrationTrigger: Int = 0,
        val feedbackMessage: String? = null,
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            curboxRepository: CurboxRepository,
            timeBankRepository: TimeBankRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FocusViewModel(settingsRepository, curboxRepository, timeBankRepository) as T
        }
    }
}
