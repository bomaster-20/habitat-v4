package com.habitat.companion.v4.feature.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.SpendPhase
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory
import com.habitat.companion.v4.core.domain.timebank.CategoryCapStatus
import com.habitat.companion.v4.core.domain.timebank.TimeBankCapsAndPiggyBank
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LedgerFilter(val label: String) {
    ALL("All"),
    BUM_TIME("Bum Time"),
    PROOFS("Proofs"),
    TASKS("Tasks"),
    FOCUS("Focus"),
}

data class LedgerUiState(
    val settings: AppSettings = AppSettings(),
    val summary: TimeBankSummary = TimeBankSummary(),
    val verifiedProofCount: Int = 0,
    val selectedFilter: LedgerFilter = LedgerFilter.ALL,
    val entries: List<TimeBankEntry> = emptyList(),
    val categoryCaps: List<CategoryCapStatus> = emptyList(),
    val feedbackMessage: String? = null,
)

class LedgerViewModel(
    private val timeBankRepository: TimeBankRepository,
    private val settingsRepository: SettingsRepository,
    proofRepository: ProofRepository,
    private val curboxRepository: CurboxRepository? = null,
) : ViewModel() {
    private val filterFlow = MutableStateFlow(LedgerFilter.ALL)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LedgerUiState> = combine(
        settingsRepository.settings,
        timeBankRepository.summary,
        timeBankRepository.allEntries,
        proofRepository.proofs,
        filterFlow,
    ) { settings, summary, entries, proofs, filter ->
        val filtered = when (filter) {
            LedgerFilter.ALL -> entries
            LedgerFilter.BUM_TIME -> entries.filter { it.type == TimeBankEntryType.SPEND_UNLOCK || it.type == TimeBankEntryType.REFUND_EARLY_RELOCK || it.type == TimeBankEntryType.EXPIRED }
            LedgerFilter.PROOFS -> entries.filter { it.type == TimeBankEntryType.EARN && ("proof" in it.label.lowercase() || "quick" in it.label.lowercase() || "deep" in it.label.lowercase() || "heavy" in it.label.lowercase()) }
            LedgerFilter.TASKS -> entries.filter { "subtask" in it.label.lowercase() || "task" in it.label.lowercase() }
            LedgerFilter.FOCUS -> entries.filter { "focus" in it.label.lowercase() || "lock" in it.label.lowercase() }
        }
        val dayStart = TimeBankCapsAndPiggyBank.startOfDayEpochMs(System.currentTimeMillis())
        val earnedToday = entries.filter { it.deltaMinutes > 0 && it.createdAtEpochMs >= dayStart }
        val caps = BumTimeCategory.entries.map { cat ->
            val earnedCat = earnedToday.filter { TimeBankCapsAndPiggyBank.classifyCategory(it.label) == cat }.sumOf { it.deltaMinutes }
            CategoryCapStatus(cat, earnedCat, TimeBankCapsAndPiggyBank.capFor(cat, settings))
        }
        LedgerUiState(
            settings = settings,
            summary = summary,
            verifiedProofCount = proofs.count { it.status == ProofStatus.SAVED_PASS },
            selectedFilter = filter,
            entries = filtered,
            categoryCaps = caps,
        )
    }.combine(feedbackFlow) { state, msg -> state.copy(feedbackMessage = msg) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerUiState())

    fun selectFilter(filter: LedgerFilter) { filterFlow.value = filter }

    fun unlockMinutes(minutes: Int) {
        viewModelScope.launch {
            val mode = settingsRepository.settings.first().curboxMode
            val res = if (mode == CurboxMode.FOCUS_BACKUP && curboxRepository != null) {
                curboxRepository.spendAndUnlockBackupMode(minutes, "Bum Time (${minutes}m)")
            } else {
                val tx = TwoPhaseSpendCoordinator.begin("unlock_${System.currentTimeMillis()}_$minutes", minutes)
                val spend = timeBankRepository.spendForUnlock(minutes, "Quick Unlock (${minutes}m)", tx.txId)
                if (spend is SpendResult.Approved) {
                    val settled = TwoPhaseSpendCoordinator.resolveFromCurboxResult(tx, "OK")
                    if (settled.phase == SpendPhase.COMMITTED) {
                        curboxRepository?.startLocalUnlockTimer(minutes, "Bum Time Unlock", CurboxMode.UNLOCK_PROVIDER, null)
                    }
                }
                spend
            }
            feedbackFlow.value = when (res) {
                is SpendResult.Approved -> "Unlocked ${minutes}m! Balance: ${res.remainingBalance}m."
                is SpendResult.InsufficientBalance -> "Need ${res.requiredMinutes - res.balanceMinutes}m more."
                is SpendResult.Rejected -> res.reason
            }
        }
    }

    fun earlyRelock() {
        viewModelScope.launch {
            val res = curboxRepository?.cancelUnlockAndRelock() ?: timeBankRepository.refundEarlyRelock()
            feedbackFlow.value = when (res) {
                is RefundResult.Refunded -> "Re-locked! Refunded +${res.minutesRefunded}m (balance ${res.newBalance}m)."
                is RefundResult.AlreadyRefundedOrNone -> res.reason
            }
        }
    }

    fun updateCategoryCap(category: BumTimeCategory, minutes: Int) {
        viewModelScope.launch {
            val clamped = minutes.coerceIn(10, 240)
            when (category) {
                BumTimeCategory.LABS -> settingsRepository.setCapLabsMinutes(clamped)
                BumTimeCategory.LECTURES -> settingsRepository.setCapLecturesMinutes(clamped)
                BumTimeCategory.TASKS -> settingsRepository.setCapTasksMinutes(clamped)
                BumTimeCategory.ANKI -> settingsRepository.setCapAnkiMinutes(clamped)
            }
        }
    }

    fun clearFeedback() { feedbackFlow.value = null }

    companion object {
        fun factory(
            timeBankRepository: TimeBankRepository,
            settingsRepository: SettingsRepository,
            proofRepository: ProofRepository,
            curboxRepository: CurboxRepository? = null,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                LedgerViewModel(timeBankRepository, settingsRepository, proofRepository, curboxRepository) as T
        }
    }
}
