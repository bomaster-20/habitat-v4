package com.habitat.companion.v4.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.data.backup.BackupManager
import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val canUndoTheme: Boolean = false,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val curboxRepository: CurboxRepository,
    private val proofRepository: ProofRepository,
    private val backupManager: BackupManager,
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
            canUndoTheme = local.themeUndoStack.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setBaseMode(mode: HabitatBaseMode) { viewModelScope.launch { settingsRepository.setBaseMode(mode) } }
    fun setColorScope(scope: HabitatColorScope) { viewModelScope.launch { settingsRepository.setColorScope(scope) } }
    fun setPresetId(preset: HabitatPresetId) { viewModelScope.launch { settingsRepository.setPresetId(preset) } }
    fun setCornerStyle(style: HabitatCornerStyle) { viewModelScope.launch { settingsRepository.setCornerStyle(style) } }
    fun setDensity(density: HabitatDensity) { viewModelScope.launch { settingsRepository.setDensity(density) } }
    fun setFontPairing(pairing: HabitatFontPairing) { viewModelScope.launch { settingsRepository.setFontPairing(pairing) } }
    fun setMotionScale(scale: Float) { viewModelScope.launch { settingsRepository.setMotionScale(scale) } }
    fun setSimpleMode(enabled: Boolean) { viewModelScope.launch { settingsRepository.setSimpleMode(enabled) } }
    fun setNavBarStyle(style: HabitatNavBarStyle) { viewModelScope.launch { settingsRepository.setNavBarStyle(style) } }
    fun setCelebrationStyle(style: CelebrationStyle) { viewModelScope.launch { settingsRepository.setCelebrationStyle(style) } }
    fun setPageTransitionStyle(style: PageTransitionStyle) { viewModelScope.launch { settingsRepository.setPageTransitionStyle(style) } }
    fun setIconAnimationsEnabled(enabled: Boolean) { viewModelScope.launch { settingsRepository.setIconAnimationsEnabled(enabled) } }
    fun setPassiveStatusMorphEnabled(enabled: Boolean) { viewModelScope.launch { settingsRepository.setPassiveStatusMorphEnabled(enabled) } }
    fun setHapticsEnabled(enabled: Boolean) { viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) } }
    fun setThemeRotationMode(mode: ThemeRotationMode) { viewModelScope.launch { settingsRepository.setThemeRotationMode(mode) } }
    fun setAnimatedGradientEnabled(enabled: Boolean) { viewModelScope.launch { settingsRepository.setAnimatedGradientEnabled(enabled) } }
    fun setGradientIntensity(intensity: Int) { viewModelScope.launch { settingsRepository.setGradientIntensity((intensity / 100f).coerceIn(0f, 1f)) } }
    fun setSmartChromeAutoHide(enabled: Boolean) { viewModelScope.launch { settingsRepository.setSmartChromeAutoHide(enabled) } }
    fun toggleThemeLocked() { viewModelScope.launch { settingsRepository.setThemeLocked(!uiState.value.settings.themeConfig.themeLocked) } }
    fun setEconomyMode(mode: EconomyMode) { viewModelScope.launch { settingsRepository.setEconomyMode(mode) } }
    fun setModuleEnabled(id: ModuleId, enabled: Boolean) { viewModelScope.launch { settingsRepository.setModuleEnabled(id, enabled) } }
    fun setEarlyRelockSnapFocus(enabled: Boolean) { viewModelScope.launch { settingsRepository.setEarlyRelockSnapFocusEnabled(enabled) } }
    fun setAutoDndOnHardLock(enabled: Boolean) { viewModelScope.launch { settingsRepository.setAutoDndOnHardLock(enabled) } }
    fun setTamperNotifications(enabled: Boolean) { viewModelScope.launch { settingsRepository.setTamperNotificationsEnabled(enabled) } }
    fun setTasksOrgSync(enabled: Boolean) { viewModelScope.launch { settingsRepository.setTasksOrgSyncEnabled(enabled) } }
    fun setVoiceAiRefine(enabled: Boolean) { viewModelScope.launch { settingsRepository.setVoiceAiRefineEnabled(enabled) } }
    fun setCompanionHost(enabled: Boolean) { viewModelScope.launch { settingsRepository.setCompanionHostEnabled(enabled); curboxRepository.setCompanionHosting(enabled) } }
    fun discoverCurbox() { viewModelScope.launch { curboxRepository.discoverAndConnect(settingsRepository.settings.first().selectedCurboxPackage) } }
    fun selectCurboxInstallation(pkg: String) = curboxRepository.selectInstallation(pkg)
    fun refreshCurbox() { viewModelScope.launch { curboxRepository.refreshAll() } }

    fun setCustomSeedHex(hex: String) {
        val current = uiState.value.settings.themeConfig
        val activeHex = current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId)
        val normalized = HabitatSeedPaletteGenerator.parseHex(hex)?.let(HabitatSeedPaletteGenerator::formatHex) ?: return
        if (normalized == activeHex) return
        pushThemeUndo(activeHex, current.harmonyStyle)
        viewModelScope.launch { settingsRepository.setCustomSeedHex(normalized) }
    }
    fun setHarmonyStyle(style: HarmonyStyle) {
        val current = uiState.value.settings.themeConfig
        if (style == current.harmonyStyle) return
        pushThemeUndo(current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId), current.harmonyStyle)
        viewModelScope.launch { settingsRepository.setHarmonyStyle(style) }
    }
    fun rerollTheme() {
        val current = uiState.value.settings.themeConfig
        if (current.themeLocked) return
        val activeHex = current.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(current.presetId)
        val nextHex = HabitatSeedPaletteGenerator.rerollSeedHex(activeHex)
        pushThemeUndo(activeHex, current.harmonyStyle)
        viewModelScope.launch { settingsRepository.setCustomSeedHex(nextHex) }
    }

    fun undoTheme() {
        val last = localState.value.themeUndoStack.lastOrNull() ?: return
        localState.update { it.copy(themeUndoStack = it.themeUndoStack.dropLast(1)) }
        viewModelScope.launch {
            settingsRepository.setCustomSeedHex(last.first)
            settingsRepository.setHarmonyStyle(last.second)
        }
    }

    fun requestDailyCap(category: BumTimeCategory, next: Int) {
        val s = uiState.value.settings
        val (current, apply) = when (category) {
            BumTimeCategory.LABS -> s.capLabsMinutes to suspend { settingsRepository.setCapLabsMinutes(next) }
            BumTimeCategory.LECTURES -> s.capLecturesMinutes to suspend { settingsRepository.setCapLecturesMinutes(next) }
            BumTimeCategory.TASKS -> s.capTasksMinutes to suspend { settingsRepository.setCapTasksMinutes(next) }
            BumTimeCategory.ANKI -> s.capAnkiMinutes to suspend { settingsRepository.setCapAnkiMinutes(next) }
        }
        guardPayout("${category.label} daily cap", current, next, apply)
    }

    fun registerUnlockCondition() {
        viewModelScope.launch {
            val id = settingsRepository.settings.first().curboxUnlockConditionId
            val res = curboxRepository.registerUnlockCondition(id, "Habitat Time Bank")
            reportExportResult("Unlock condition '$id': $res", isError = res != "OK")
        }
    }
    fun removeUnlockCondition() {
        viewModelScope.launch {
            val id = settingsRepository.settings.first().curboxUnlockConditionId
            val res = curboxRepository.removeUnlockCondition(id)
            reportExportResult("Removed '$id': $res", isError = res != "OK")
        }
    }
    fun saveApiKey(rawKey: String) {
        proofRepository.saveApiKey(rawKey)
        localState.update { it.copy(hasApiKey = proofRepository.hasApiKey(), pingMessage = "Key encrypted in vault.", pingIsError = false) }
    }
    fun clearApiKey() {
        proofRepository.clearApiKey()
        localState.update { it.copy(hasApiKey = false, pingMessage = "API key cleared.", pingIsError = false) }
    }
    fun setGeminiModelId(raw: String) {
        val safe = GeminiModelPresets.sanitizeModelId(raw)
        viewModelScope.launch {
            settingsRepository.setGeminiModelId(safe)
            localState.update { it.copy(pingMessage = "Active model: $safe", pingIsError = false) }
        }
    }

    fun testGeminiConnection() {
        viewModelScope.launch {
            val modelId = settingsRepository.settings.first().geminiModelId
            localState.update { it.copy(pingInProgress = true, pingMessage = null, pingIsError = false) }
            when (val res = proofRepository.testConnection(modelId)) {
                is GeminiPingResult.Ok -> localState.update { it.copy(pingInProgress = false, pingMessage = "OK • ${res.modelId} (${res.latencyMs}ms)", pingIsError = false) }
                is GeminiPingResult.Failed -> localState.update { it.copy(pingInProgress = false, pingMessage = res.error.userMessage, pingIsError = true) }
            }
        }
    }

    fun requestQuickMinutes(next: Int) = guardPayout("Quick", uiState.value.settings.proofQuickMinutes, next) { settingsRepository.setProofQuickMinutes(next) }
    fun requestDeepMinutes(next: Int) = guardPayout("Deep", uiState.value.settings.proofDeepMinutes, next) { settingsRepository.setProofDeepMinutes(next) }
    fun requestHeavyMinutes(next: Int) = guardPayout("Heavy", uiState.value.settings.proofHeavyMinutes, next) { settingsRepository.setProofHeavyMinutes(next) }
    fun requestSubtaskPayoutMinutes(next: Int) = guardPayout("Subtask", uiState.value.settings.subtaskMicroPayoutMinutes, next) { settingsRepository.setSubtaskMicroPayoutMinutes(next) }

    fun requestSubtaskPayoutEnabled(enabled: Boolean) {
        if (enabled && !uiState.value.settings.subtaskMicroPayoutEnabled) {
            askFriction("Enabling subtask micro-payouts grants Time Bank minutes without photo proof.") { settingsRepository.setSubtaskMicroPayoutEnabled(true) }
        } else viewModelScope.launch { settingsRepository.setSubtaskMicroPayoutEnabled(enabled) }
    }

    fun requestFailMinutes(next: Int) {
        val current = uiState.value.settings.proofFailMinutes
        if (next > current || (next > 0 && current == 0)) askFriction("Granting ${next}m on FAIL weakens the gatekeeper.") { settingsRepository.setProofFailMinutes(next) }
        else viewModelScope.launch { settingsRepository.setProofFailMinutes(next) }
    }

    fun requestProofStrictness(next: ProofStrictness) {
        val current = uiState.value.settings.proofStrictness
        if (next.rank < current.rank) askFriction("Lowering strictness from ${current.label} to ${next.label}.") { settingsRepository.setProofStrictness(next) }
        else viewModelScope.launch { settingsRepository.setProofStrictness(next) }
    }

    fun requestProofVerificationEnabled(enabled: Boolean) {
        if (!enabled) askFriction("Disabling Gemini proof verification lets unverified proofs bank minutes.") { settingsRepository.setProofVerificationEnabled(false) }
        else viewModelScope.launch { settingsRepository.setProofVerificationEnabled(true) }
    }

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

    fun openBackupSheet() {
        viewModelScope.launch {
            val json = backupManager.exportJson()
            localState.update { it.copy(backupSheetOpen = true, exportedJsonDraft = json, statusMessage = null, statusIsError = false) }
        }
    }

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            backupManager.importJson(rawJson).fold(
                onSuccess = {
                    val refreshed = backupManager.exportJson()
                    localState.update { it.copy(exportedJsonDraft = refreshed, statusMessage = "Settings backup imported (schema v1 verified).", statusIsError = false) }
                },
                onFailure = { error -> localState.update { it.copy(statusMessage = error.message ?: "Backup import failed.", statusIsError = true) } },
            )
        }
    }

    private fun pushThemeUndo(hex: String, harmony: HarmonyStyle) {
        localState.update { it.copy(themeUndoStack = (it.themeUndoStack + (hex to harmony)).takeLast(12)) }
    }

    private fun guardPayout(label: String, current: Int, next: Int, apply: suspend () -> Unit) {
        if (next > current) askFriction("Raising $label from ${current}m to ${next}m.") { apply() }
        else viewModelScope.launch { apply() }
    }

    private fun askFriction(summary: String, apply: suspend () -> Unit) {
        localState.update { it.copy(pendingFrictionChange = PendingFrictionChange(summary, summary.hashCode() + it.celebrationTrigger, apply)) }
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
        val themeUndoStack: List<Pair<String, HarmonyStyle>> = emptyList(),
    )

    companion object {
        fun factory(settingsRepository: SettingsRepository, curboxRepository: CurboxRepository, proofRepository: ProofRepository, backupManager: BackupManager): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SettingsViewModel(settingsRepository, curboxRepository, proofRepository, backupManager) as T
            }
    }
}
