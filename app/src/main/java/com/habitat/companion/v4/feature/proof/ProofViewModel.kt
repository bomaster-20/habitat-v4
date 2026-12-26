package com.habitat.companion.v4.feature.proof

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.AntiCheatChallengePool
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProofUiState(
    val settings: AppSettings = AppSettings(),
    val proofs: List<ProofRecord> = emptyList(),
    val selectedTab: ProofStatus = ProofStatus.SAVED_PASS,
    val folderExpanded: Boolean = true,
    val taskTitle: String = "",
    val selectedTier: ProofTier = ProofTier.QUICK,
    val selectedPhotoSource: String? = null,
    val selectedIsLocalFile: Boolean = false,
    val submitting: Boolean = false,
    val retryingAll: Boolean = false,
    val lastResult: ProofSubmissionResult? = null,
    val activeDetail: ProofRecord? = null,
    val feedbackMessage: String? = null,
    val celebrationTrigger: Int = 0,
    val hasApiKey: Boolean = false,
    val antiCheatChallenge: String = AntiCheatChallengePool.challenges.first(),
) {
    val savedCount: Int get() = proofs.count { it.status == ProofStatus.SAVED_PASS }
    val pendingCount: Int get() = proofs.count { it.status == ProofStatus.PENDING_RETRY }
    val failedCount: Int get() = proofs.count { it.status == ProofStatus.FAILED }
}

class ProofViewModel(
    private val settingsRepository: SettingsRepository,
    private val proofRepository: ProofRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalProofState(hasApiKey = proofRepository.hasApiKey()))

    val uiState: StateFlow<ProofUiState> = combine(
        settingsRepository.settings,
        proofRepository.proofs,
        local,
    ) { settings, proofs, ui ->
        ProofUiState(
            settings = settings,
            proofs = proofs,
            selectedTab = ui.selectedTab,
            folderExpanded = ui.folderExpanded,
            taskTitle = ui.taskTitle,
            selectedTier = ui.selectedTier,
            selectedPhotoSource = ui.selectedPhotoSource,
            selectedIsLocalFile = ui.selectedIsLocalFile,
            submitting = ui.submitting,
            retryingAll = ui.retryingAll,
            lastResult = ui.lastResult,
            activeDetail = ui.activeDetail,
            feedbackMessage = ui.feedbackMessage,
            celebrationTrigger = ui.celebrationTrigger,
            hasApiKey = proofRepository.hasApiKey(),
            antiCheatChallenge = ui.antiCheatChallenge,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProofUiState(),
    )

    fun onTaskTitleChange(value: String) = local.update { it.copy(taskTitle = value, lastResult = null) }
    fun onSelectTier(tier: ProofTier) = local.update { it.copy(selectedTier = tier) }
    fun prefillIfProvided(title: String?, tier: ProofTier?) {
        if (title.isNullOrBlank() && tier == null) return
        local.update { current ->
            current.copy(
                taskTitle = if (current.taskTitle.isBlank() && !title.isNullOrBlank()) title.trim().take(180) else current.taskTitle,
                selectedTier = tier ?: current.selectedTier,
            )
        }
    }
    fun onSelectTab(status: ProofStatus) = local.update { it.copy(selectedTab = status) }
    fun toggleFolderExpanded() = local.update { it.copy(folderExpanded = !it.folderExpanded) }
    fun openDetail(record: ProofRecord) = local.update { it.copy(activeDetail = record) }
    fun dismissDetail() = local.update { it.copy(activeDetail = null) }
    fun clearFeedback() = local.update { it.copy(feedbackMessage = null) }
    fun clearCelebration() = local.update { it.copy(celebrationTrigger = 0) }
    fun resetSubmission() = local.update {
        it.copy(taskTitle = "", selectedPhotoSource = null, selectedIsLocalFile = false, lastResult = null)
    }

    fun swapChallenge() = local.update {
        val nextSeed = it.challengeSeed + 1
        it.copy(
            challengeSeed = nextSeed,
            antiCheatChallenge = AntiCheatChallengePool.pickNext(it.antiCheatChallenge, nextSeed),
        )
    }

    fun onPhotoSelected(source: String, isLocalFile: Boolean) {
        local.update { it.copy(selectedPhotoSource = source, selectedIsLocalFile = isLocalFile, lastResult = null) }
    }

    fun clearSelectedPhoto() {
        local.update { it.copy(selectedPhotoSource = null, selectedIsLocalFile = false) }
    }

    fun submitProof() {
        val current = local.value
        val photo = current.selectedPhotoSource ?: run {
            local.update { it.copy(feedbackMessage = "Snap a live proof photo first.") }
            return
        }
        if (current.taskTitle.isBlank()) {
            local.update { it.copy(feedbackMessage = "Enter what task you completed.") }
            return
        }
        viewModelScope.launch {
            local.update { it.copy(submitting = true, feedbackMessage = null, lastResult = null) }
            val result = proofRepository.submitProof(
                taskTitle = current.taskTitle,
                tier = current.selectedTier,
                sourceUriString = photo,
                isPreSavedLocalPath = current.selectedIsLocalFile,
                antiCheatChallenge = current.antiCheatChallenge,
            )
            applyResult(result)
        }
    }

    fun retryProof(proofId: String) {
        viewModelScope.launch {
            local.update { it.copy(submitting = true) }
            val result = proofRepository.retryProof(proofId)
            applyResult(result)
        }
    }

    fun retryAllPending() {
        viewModelScope.launch {
            local.update { it.copy(retryingAll = true) }
            val resolved = proofRepository.retryAllPending()
            local.update {
                it.copy(
                    retryingAll = false,
                    feedbackMessage = if (resolved > 0) "Resolved $resolved pending proof(s)." else "No pending proofs cleared yet.",
                )
            }
        }
    }

    fun deleteProof(proofId: String) {
        viewModelScope.launch {
            proofRepository.deleteProof(proofId)
            local.update { it.copy(activeDetail = null, feedbackMessage = "Proof deleted.") }
        }
    }

    private fun applyResult(result: ProofSubmissionResult) {
        local.update { current ->
            when (result) {
                is ProofSubmissionResult.VerifiedPass -> current.copy(
                    submitting = false,
                    lastResult = result,
                    selectedPhotoSource = null,
                    selectedIsLocalFile = false,
                    celebrationTrigger = current.celebrationTrigger + 1,
                    feedbackMessage = "PASS • +${result.record.awardedMinutes}m added to Time Bank.",
                )
                is ProofSubmissionResult.VerifiedFail -> current.copy(
                    submitting = false,
                    lastResult = result,
                    selectedPhotoSource = null,
                    selectedIsLocalFile = false,
                    feedbackMessage = "FAIL • ${result.record.verdictNote}",
                )
                is ProofSubmissionResult.SavedPendingRetry -> current.copy(
                    submitting = false,
                    lastResult = result,
                    selectedPhotoSource = null,
                    selectedIsLocalFile = false,
                    feedbackMessage = result.reason,
                )
                is ProofSubmissionResult.Error -> current.copy(
                    submitting = false,
                    lastResult = result,
                    feedbackMessage = result.message,
                )
            }
        }
    }

    private data class LocalProofState(
        val selectedTab: ProofStatus = ProofStatus.SAVED_PASS,
        val folderExpanded: Boolean = true,
        val taskTitle: String = "",
        val selectedTier: ProofTier = ProofTier.QUICK,
        val selectedPhotoSource: String? = null,
        val selectedIsLocalFile: Boolean = false,
        val submitting: Boolean = false,
        val retryingAll: Boolean = false,
        val lastResult: ProofSubmissionResult? = null,
        val activeDetail: ProofRecord? = null,
        val feedbackMessage: String? = null,
        val celebrationTrigger: Int = 0,
        val hasApiKey: Boolean = false,
        val challengeSeed: Int = (System.currentTimeMillis() and 0x7FFF).toInt(),
        val antiCheatChallenge: String = AntiCheatChallengePool.pickNext(
            current = null,
            seed = (System.currentTimeMillis() and 0x7FFF).toInt(),
        ),
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            proofRepository: ProofRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProofViewModel(settingsRepository, proofRepository) as T
        }
    }
}
