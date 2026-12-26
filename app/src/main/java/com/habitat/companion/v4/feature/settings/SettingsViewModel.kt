package com.habitat.companion.v4.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.data.backup.BackupManager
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
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val celebrationTrigger: Int = 0,
    val backupSheetOpen: Boolean = false,
    val exportedJsonDraft: String = "",
    val backupStatusMessage: String? = null,
    val backupStatusIsError: Boolean = false,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val curboxRepository: CurboxRepository,
    private val backupManager: BackupManager,
) : ViewModel() {

    private val localState = MutableStateFlow(LocalSettingsState())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        localState,
    ) { settings, local ->
        SettingsUiState(
            settings = settings,
            celebrationTrigger = local.celebrationTrigger,
            backupSheetOpen = local.backupSheetOpen,
            exportedJsonDraft = local.exportedJsonDraft,
            backupStatusMessage = local.statusMessage,
            backupStatusIsError = local.statusIsError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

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
    fun setHapticsEnabled(enabled: Boolean) { viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) } }
    fun setEconomyMode(mode: EconomyMode) { viewModelScope.launch { settingsRepository.setEconomyMode(mode) } }
    fun setModuleEnabled(id: ModuleId, enabled: Boolean) { viewModelScope.launch { settingsRepository.setModuleEnabled(id, enabled) } }
    fun setEarlyRelockSnapFocus(enabled: Boolean) { viewModelScope.launch { settingsRepository.setEarlyRelockSnapFocusEnabled(enabled) } }
    fun setAutoDndOnHardLock(enabled: Boolean) { viewModelScope.launch { settingsRepository.setAutoDndOnHardLock(enabled) } }
    fun setTamperNotifications(enabled: Boolean) { viewModelScope.launch { settingsRepository.setTamperNotificationsEnabled(enabled) } }

    fun setCompanionHost(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCompanionHostEnabled(enabled)
            curboxRepository.setCompanionHosting(enabled)
        }
    }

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
                onFailure = { error ->
                    localState.update { it.copy(statusMessage = error.message ?: "Backup import failed.", statusIsError = true) }
                },
            )
        }
    }

    private data class LocalSettingsState(
        val celebrationTrigger: Int = 0,
        val backupSheetOpen: Boolean = false,
        val exportedJsonDraft: String = "",
        val statusMessage: String? = null,
        val statusIsError: Boolean = false,
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            curboxRepository: CurboxRepository,
            backupManager: BackupManager,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(settingsRepository, curboxRepository, backupManager) as T
        }
    }
}
