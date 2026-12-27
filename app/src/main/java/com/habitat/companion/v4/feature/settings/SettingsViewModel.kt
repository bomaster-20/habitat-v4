package com.habitat.companion.v4.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.data.backup.BackupManager
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.tasks.DetectedTaskProvider
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PendingFrictionChange(val summary: String, val seed: Int, val applyAction: suspend () -> Unit)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val celebrationTrigger: Int = 0,
    val backupSheetOpen: Boolean = false,
    val exportedJsonDraft: String = "",
    val backupStatusMessage: String? = null,
    val backupStatusIsError: Boolean = false,
    val hasApiKey: Boolean = false,
    val pingInProgress: Boolean = false,
    val pingMessage: String? = null,
    val pingIsError: Boolean = false,
    val pendingFrictionChange: PendingFrictionChange? = null,
    val curbox: CurboxSnapshot = CurboxSnapshot(),
    val tasksProviders: List<DetectedTaskProvider> = emptyList(),
    val canUndoTheme: Boolean = false,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    curboxRepository: CurboxRepository,
    proofRepository: ProofRepository,
    private val backupManager: BackupManager,
    taskRepository: TaskRepository? = null,
    singleFlight: SingleFlightAction = SingleFlightAction(),
) : ViewModel() {

    private val localState = MutableStateFlow(LocalSettingsState(hasApiKey = proofRepository.hasApiKey()))

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        curboxRepository.snapshot,
        localState,
    ) { settings, curbox, local ->
        SettingsUiState(
            settings = settings,
            celebrationTrigger = local.celebrationTrigger,
            backupSheetOpen = local.backupSheetOpen,
            exportedJsonDraft = local.exportedJsonDraft,
            backupStatusMessage = local.statusMessage,
            backupStatusIsError = local.statusIsError,
            hasApiKey = local.hasApiKey,
            pingInProgress = local.pingInProgress,
            pingMessage = local.pingMessage,
            pingIsError = local.pingIsError,
            pendingFrictionChange = local.pendingFrictionChange,
            curbox = curbox,
            tasksProviders = local.tasksProviders,
            canUndoTheme = local.themeUndoStack.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    val studio = SettingsStudioDelegate(
        settingsRepository = settingsRepository,
        scope = viewModelScope,
        currentConfig = { uiState.value.settings.themeConfig },
        pushUndo = { hex, harmony ->
            localState.update { it.copy(themeUndoStack = (it.themeUndoStack + (hex to harmony)).takeLast(12)) }
        },
        popUndo = {
            val last = localState.value.themeUndoStack.lastOrNull()
            if (last != null) localState.update { it.copy(themeUndoStack = it.themeUndoStack.dropLast(1)) }
            last
        },
        onStatus = ::reportExportResult,
    )

    val modules = SettingsModulesDelegate(
        settingsRepository = settingsRepository,
        curboxRepository = curboxRepository,
        proofRepository = proofRepository,
        taskRepository = taskRepository,
        singleFlight = singleFlight,
        scope = viewModelScope,
        onPingState = { running, msg, err ->
            localState.update { it.copy(pingInProgress = running, pingMessage = msg, pingIsError = err) }
        },
        onKeyState = { has -> localState.update { it.copy(hasApiKey = has) } },
        onStatus = ::reportExportResult,
        onProvidersDiscovered = { list -> localState.update { it.copy(tasksProviders = list) } },
    )

    // Back-compat concise forwarders used by existing screens
    fun setEconomyMode(mode: com.habitat.companion.v4.core.domain.model.EconomyMode) = modules.setEconomyMode(mode)
    fun setModuleEnabled(id: com.habitat.companion.v4.core.domain.model.ModuleId, on: Boolean) = modules.setModuleEnabled(id, on)
    fun setEarlyRelockSnapFocus(on: Boolean) = modules.setEarlyRelockSnapFocus(on)
    fun setAutoDndOnHardLock(on: Boolean) = modules.setAutoDndOnHardLock(on)
    fun setTamperNotifications(on: Boolean) = modules.setTamperNotifications(on)
    fun setTasksOrgSync(on: Boolean) = modules.setTasksOrgSync(on)
    fun setVoiceAiRefine(on: Boolean) = modules.setVoiceAiRefine(on)
    fun setCompanionHost(on: Boolean) = modules.setCompanionHost(on)
    fun discoverCurbox() = modules.discoverCurbox()
    fun selectCurboxInstallation(pkg: String) = modules.selectCurboxInstallation(pkg)
    fun refreshCurbox() = modules.refreshCurbox()
    fun registerUnlockCondition() = modules.registerUnlockCondition()
    fun removeUnlockCondition() = modules.removeUnlockCondition()
    fun saveApiKey(raw: String) = modules.saveApiKey(raw)
    fun clearApiKey() = modules.clearApiKey()
    fun setGeminiModelId(raw: String) = modules.setGeminiModelId(raw)
    fun testGeminiConnection() = modules.testGeminiConnection()

    fun applyDailyCap(category: BumTimeCategory, next: Int) = viewModelScope.launch {
        when (category) {
            BumTimeCategory.LABS -> settingsRepository.setCapLabsMinutes(next)
            BumTimeCategory.LECTURES -> settingsRepository.setCapLecturesMinutes(next)
            BumTimeCategory.TASKS -> settingsRepository.setCapTasksMinutes(next)
            BumTimeCategory.ANKI -> settingsRepository.setCapAnkiMinutes(next)
        }
    }

    fun applyQuickMinutes(next: Int) = viewModelScope.launch { settingsRepository.setProofQuickMinutes(next) }
    fun applyDeepMinutes(next: Int) = viewModelScope.launch { settingsRepository.setProofDeepMinutes(next) }
    fun applyHeavyMinutes(next: Int) = viewModelScope.launch { settingsRepository.setProofHeavyMinutes(next) }
    fun applyFailMinutes(next: Int) = viewModelScope.launch { settingsRepository.setProofFailMinutes(next) }
    fun applyProofStrictness(next: ProofStrictness) = viewModelScope.launch { settingsRepository.setProofStrictness(next) }
    fun applyProofVerificationEnabled(on: Boolean) = viewModelScope.launch { settingsRepository.setProofVerificationEnabled(on) }
    fun applySubtaskPayoutEnabled(on: Boolean) = viewModelScope.launch { settingsRepository.setSubtaskMicroPayoutEnabled(on) }
    fun applySubtaskPayoutMinutes(next: Int) = viewModelScope.launch { settingsRepository.setSubtaskMicroPayoutMinutes(next) }

    fun confirmPendingFriction() {
        val pending = localState.value.pendingFrictionChange ?: return
        localState.update { it.copy(pendingFrictionChange = null) }
        viewModelScope.launch { pending.applyAction() }
    }
    fun dismissPendingFriction() = localState.update { it.copy(pendingFrictionChange = null) }
    fun triggerCelebrationPreview() = localState.update { it.copy(celebrationTrigger = it.celebrationTrigger + 1) }
    fun clearCelebration() = localState.update { it.copy(celebrationTrigger = 0) }
    fun dismissBackupSheet() = localState.update { it.copy(backupSheetOpen = false) }
    fun clearStatusMessage() = localState.update { it.copy(statusMessage = null, statusIsError = false) }
    fun reportExportResult(message: String, isError: Boolean) = localState.update { it.copy(statusMessage = message, statusIsError = isError) }
    suspend fun buildExportJson(): String = backupManager.exportJson()

    fun openBackupSheet() = viewModelScope.launch {
        val json = backupManager.exportJson()
        localState.update { it.copy(backupSheetOpen = true, exportedJsonDraft = json, statusMessage = null, statusIsError = false) }
    }

    fun importJson(rawJson: String) = viewModelScope.launch {
        backupManager.importJson(rawJson).fold(
            onSuccess = {
                val refreshed = backupManager.exportJson()
                localState.update { it.copy(exportedJsonDraft = refreshed, statusMessage = "Settings backup imported (schema v2 verified).", statusIsError = false) }
            },
            onFailure = { error -> localState.update { it.copy(statusMessage = error.message ?: "Backup import failed.", statusIsError = true) } },
        )
    }

    private data class LocalSettingsState(
        val celebrationTrigger: Int = 0,
        val backupSheetOpen: Boolean = false,
        val exportedJsonDraft: String = "",
        val statusMessage: String? = null,
        val statusIsError: Boolean = false,
        val hasApiKey: Boolean = false,
        val pingInProgress: Boolean = false,
        val pingMessage: String? = null,
        val pingIsError: Boolean = false,
        val pendingFrictionChange: PendingFrictionChange? = null,
        val tasksProviders: List<DetectedTaskProvider> = emptyList(),
        val themeUndoStack: List<Pair<String, HarmonyStyle>> = emptyList(),
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            curboxRepository: CurboxRepository,
            proofRepository: ProofRepository,
            backupManager: BackupManager,
            taskRepository: TaskRepository? = null,
            singleFlight: SingleFlightAction = SingleFlightAction(),
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(settingsRepository, curboxRepository, proofRepository, backupManager, taskRepository, singleFlight) as T
        }
    }
}
