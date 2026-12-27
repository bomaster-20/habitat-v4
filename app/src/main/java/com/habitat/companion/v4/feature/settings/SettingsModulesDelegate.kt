package com.habitat.companion.v4.feature.settings

import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.copy.HabitatPersonality
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.SpeechLanguageMode
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.tasks.DetectedTaskProvider
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Extracted delegate owning Curbox, Gemini BYOK, Tasks.org dual-provider discovery,
 * speech preferences, focus dial config, and module toggles.
 */
class SettingsModulesDelegate(
    private val settingsRepository: SettingsRepository,
    private val curboxRepository: CurboxRepository,
    private val proofRepository: ProofRepository,
    private val taskRepository: TaskRepository?,
    private val singleFlight: SingleFlightAction,
    private val scope: CoroutineScope,
    private val onPingState: (Boolean, String?, Boolean) -> Unit,
    private val onKeyState: (Boolean) -> Unit,
    private val onStatus: (String, Boolean) -> Unit,
    private val onProvidersDiscovered: (List<DetectedTaskProvider>) -> Unit,
) {
    fun setEconomyMode(mode: EconomyMode) = scope.launch { settingsRepository.setEconomyMode(mode) }
    fun setPersonality(p: HabitatPersonality) = scope.launch { settingsRepository.setPersonality(p) }
    fun setModuleEnabled(id: ModuleId, enabled: Boolean) = scope.launch { settingsRepository.setModuleEnabled(id, enabled) }
    fun setEarlyRelockSnapFocus(enabled: Boolean) = scope.launch { settingsRepository.setEarlyRelockSnapFocusEnabled(enabled) }
    fun setAutoDndOnHardLock(enabled: Boolean) = scope.launch { settingsRepository.setAutoDndOnHardLock(enabled) }
    fun setTamperNotifications(enabled: Boolean) = scope.launch { settingsRepository.setTamperNotificationsEnabled(enabled) }
    fun setTasksOrgSync(enabled: Boolean) = scope.launch { settingsRepository.setTasksOrgSyncEnabled(enabled) }
    fun setTasksConflictWinner(winner: TasksConflictWinner) = scope.launch { settingsRepository.setTasksConflictWinner(winner) }
    fun setVoiceAiRefine(enabled: Boolean) = scope.launch { settingsRepository.setVoiceAiRefineEnabled(enabled) }
    fun setSpeechLanguageMode(mode: SpeechLanguageMode) = scope.launch { settingsRepository.setSpeechLanguageMode(mode) }
    fun setSpeechAutoRestart(enabled: Boolean) = scope.launch { settingsRepository.setSpeechAutoRestart(enabled) }
    fun setDialCapMinutes(minutes: Int) = scope.launch { settingsRepository.setDialCapMinutes(minutes) }
    fun setDialTickStepMinutes(step: Int) = scope.launch { settingsRepository.setDialTickStepMinutes(step) }

    fun toggleTasksProvider(authority: String) = scope.launch {
        settingsRepository.updateSettings { s ->
            val next = if (authority in s.tasksSelectedProviders) s.tasksSelectedProviders - authority
            else s.tasksSelectedProviders + authority
            s.copy(tasksSelectedProviders = next)
        }
    }

    fun probeAllTasksProviders() = scope.launch {
        val repo = taskRepository ?: return@launch
        val providers = singleFlight.runExclusive("tasks_probe") { repo.discoverTasksOrgProviders() } ?: return@launch
        onProvidersDiscovered(providers)
    }

    fun setCompanionHost(enabled: Boolean) = scope.launch {
        settingsRepository.setCompanionHostEnabled(enabled)
        curboxRepository.setCompanionHosting(enabled)
    }

    fun discoverCurbox() = scope.launch {
        singleFlight.runExclusive("curbox_discover") {
            curboxRepository.discoverAndConnect(settingsRepository.settings.first().selectedCurboxPackage)
        }
    }

    fun selectCurboxInstallation(pkg: String) = curboxRepository.selectInstallation(pkg)
    fun refreshCurbox() = scope.launch { curboxRepository.refreshAll() }

    fun registerUnlockCondition() = scope.launch {
        val id = settingsRepository.settings.first().curboxUnlockConditionId
        val res = curboxRepository.registerUnlockCondition(id, "Habitat Time Bank")
        onStatus("Unlock condition '$id': $res", res != "OK")
    }

    fun removeUnlockCondition() = scope.launch {
        val id = settingsRepository.settings.first().curboxUnlockConditionId
        val res = curboxRepository.removeUnlockCondition(id)
        onStatus("Removed '$id': $res", res != "OK")
    }

    fun saveApiKey(rawKey: String) {
        proofRepository.saveApiKey(rawKey)
        onKeyState(proofRepository.hasApiKey())
        onPingState(false, "Key encrypted in vault.", false)
    }

    fun clearApiKey() {
        proofRepository.clearApiKey()
        onKeyState(false)
        onPingState(false, "API key cleared.", false)
    }

    fun setGeminiModelId(raw: String) = scope.launch {
        val safe = GeminiModelPresets.sanitizeModelId(raw)
        settingsRepository.setGeminiModelId(safe)
        onPingState(false, "Active model: $safe", false)
    }

    fun testGeminiConnection() = scope.launch {
        singleFlight.runExclusive("gemini_ping") {
            val modelId = settingsRepository.settings.first().geminiModelId
            onPingState(true, null, false)
            when (val res = proofRepository.testConnection(modelId)) {
                is GeminiPingResult.Ok -> onPingState(false, "OK • ${res.modelId} (${res.latencyMs}ms)", false)
                is GeminiPingResult.Failed -> onPingState(false, res.error.userMessage, true)
            }
        }
    }
}
