package com.habitat.companion.v4.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.onboarding.SetupReadinessInput
import com.habitat.companion.v4.core.domain.onboarding.SetupReadinessReport
import com.habitat.companion.v4.core.domain.onboarding.SetupWizardReadiness
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SetupWizardUiState(
    val settings: AppSettings = AppSettings(),
    val curbox: CurboxSnapshot = CurboxSnapshot(),
    val stepIndex: Int = 0,
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val tasksOrgInstalled: Boolean = false,
    val tasksOrgReadGranted: Boolean = false,
    val localTaskCount: Int = 0,
    val hasApiKey: Boolean = false,
    val statusMessage: String? = null,
    val busy: Boolean = false,
    val report: SetupReadinessReport = SetupWizardReadiness.evaluate(
        SetupReadinessInput(false, false, false, false, false, false, false, false, 0),
    ),
)

class SetupWizardViewModel(
    private val settingsRepository: SettingsRepository,
    private val curboxRepository: CurboxRepository,
    private val proofRepository: ProofRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val local = MutableStateFlow(LocalWizardState(hasApiKey = proofRepository.hasApiKey()))

    val uiState: StateFlow<SetupWizardUiState> = combine(
        settingsRepository.settings,
        curboxRepository.snapshot,
        taskRepository.tasks,
        local,
    ) { settings, curbox, tasks, ui ->
        val curboxInstalled = curbox.connection.status != CurboxConnectionStatus.NOT_INSTALLED
        val curboxGranted = curbox.connection.isGranted
        val groupSelected = !settings.earlyRelockFocusGroupId.isNullOrBlank() || curbox.focusGroups.isNotEmpty()
        val report = SetupWizardReadiness.evaluate(
            SetupReadinessInput(
                cameraGranted = ui.cameraGranted,
                notificationsGranted = ui.notificationsGranted,
                curboxInstalled = curboxInstalled,
                curboxPermissionGranted = curboxGranted,
                curboxGroupSelected = groupSelected,
                geminiKeyPresent = ui.hasApiKey,
                tasksOrgInstalled = ui.tasksOrgInstalled,
                tasksOrgReadGranted = ui.tasksOrgReadGranted,
                tasksImportedCount = tasks.size,
            ),
        )
        SetupWizardUiState(
            settings = settings,
            curbox = curbox,
            stepIndex = ui.stepIndex,
            cameraGranted = ui.cameraGranted,
            notificationsGranted = ui.notificationsGranted,
            tasksOrgInstalled = ui.tasksOrgInstalled,
            tasksOrgReadGranted = ui.tasksOrgReadGranted,
            localTaskCount = tasks.size,
            hasApiKey = ui.hasApiKey,
            statusMessage = ui.statusMessage,
            busy = ui.busy,
            report = report,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SetupWizardUiState())

    fun selectStep(index: Int) = local.update { it.copy(stepIndex = index.coerceIn(0, 4), statusMessage = null) }

    fun updateOsStatus(camera: Boolean, notifications: Boolean, tasksInstalled: Boolean, tasksRead: Boolean) {
        local.update {
            it.copy(
                cameraGranted = camera,
                notificationsGranted = notifications,
                tasksOrgInstalled = tasksInstalled,
                tasksOrgReadGranted = tasksRead,
                hasApiKey = proofRepository.hasApiKey(),
            )
        }
    }

    fun discoverCurbox() {
        viewModelScope.launch {
            val saved = settingsRepository.settings.first().selectedCurboxPackage
            curboxRepository.discoverAndConnect(saved)
            local.update { it.copy(statusMessage = "Probing Curbox Option C services...") }
        }
    }

    fun selectFocusGroup(id: String) {
        viewModelScope.launch {
            settingsRepository.setEarlyRelockFocusGroupId(id)
            local.update { it.copy(statusMessage = "Saved default Focus Group.") }
        }
    }

    fun saveApiKeyAndPing(rawKey: String) {
        if (rawKey.isBlank()) return
        proofRepository.saveApiKey(rawKey)
        local.update { it.copy(hasApiKey = proofRepository.hasApiKey(), busy = true, statusMessage = "Testing Gemini connection...") }
        viewModelScope.launch {
            val modelId = settingsRepository.settings.first().geminiModelId
            when (val res = proofRepository.testConnection(modelId)) {
                is GeminiPingResult.Ok -> local.update { it.copy(busy = false, statusMessage = "Gemini OK • ${res.modelId} (${res.latencyMs}ms)") }
                is GeminiPingResult.Failed -> local.update { it.copy(busy = false, statusMessage = res.error.userMessage) }
            }
        }
    }

    fun pullTasksOrg() {
        viewModelScope.launch {
            local.update { it.copy(busy = true, statusMessage = "Pulling from Tasks.org...") }
            val msg = taskRepository.pullFromTasksOrg().fold(
                onSuccess = { outcome ->
                    "Imported ${outcome.insertedCount} new, ${outcome.updatedCount} updated, ${outcome.skippedCount} skipped."
                },
                onFailure = { err -> err.message ?: "Tasks.org pull failed." },
            )
            local.update { it.copy(busy = false, statusMessage = msg) }
        }
    }

    fun finishWizard(onDone: () -> Unit) {
        viewModelScope.launch {
            settingsRepository.setOnboardingComplete(true)
            onDone()
        }
    }

    private data class LocalWizardState(
        val stepIndex: Int = 0,
        val cameraGranted: Boolean = false,
        val notificationsGranted: Boolean = false,
        val tasksOrgInstalled: Boolean = false,
        val tasksOrgReadGranted: Boolean = false,
        val hasApiKey: Boolean = false,
        val statusMessage: String? = null,
        val busy: Boolean = false,
    )

    companion object {
        fun factory(
            settingsRepository: SettingsRepository,
            curboxRepository: CurboxRepository,
            proofRepository: ProofRepository,
            taskRepository: TaskRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SetupWizardViewModel(settingsRepository, curboxRepository, proofRepository, taskRepository) as T
        }
    }
}
