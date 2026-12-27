package com.habitat.companion.v4.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.FrictionWarningDialog
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.habitatSheetBackdropDepth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    initialSection: String? = null,
    onOpenSetupWizard: () -> Unit = {},
    onSubRouteChanged: (String?) -> Unit = {},
    proofLogSlot: @Composable () -> Unit = {},
    calendarSettingsSlot: @Composable () -> Unit = {},
    tasksDiagnosticSlot: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = viewModel.buildExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not open output stream.")
                }
            }
            result.fold(
                onSuccess = { viewModel.reportExportResult("Saved backup JSON file.", isError = false) },
                onFailure = { viewModel.reportExportResult(it.message ?: "Export failed.", isError = true) },
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val rawResult = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.bufferedReader(Charsets.UTF_8).readText() }
                        ?: error("Could not open selected file.")
                }
            }
            rawResult.fold(
                onSuccess = viewModel::importJson,
                onFailure = { viewModel.reportExportResult(it.message ?: "Read failed.", isError = true) },
            )
        }
    }

    LaunchedEffect(state.backupStatusMessage, state.backupSheetOpen) {
        val message = state.backupStatusMessage ?: return@LaunchedEffect
        if (!state.backupSheetOpen) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearStatusMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SettingsNavHost(
            state = state,
            viewModel = viewModel,
            initialSection = initialSection,
            onExportFile = { exportLauncher.launch("habitat-v4-settings.json") },
            onImportFile = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            onOpenSetupWizard = onOpenSetupWizard,
            onSubRouteChanged = onSubRouteChanged,
            proofLogSlot = proofLogSlot,
            calendarSettingsSlot = calendarSettingsSlot,
            tasksDiagnosticSlot = tasksDiagnosticSlot,
            modifier = Modifier.habitatSheetBackdropDepth(if (state.backupSheetOpen) 1f else 0f),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
        )

        if (state.backupSheetOpen) {
            SettingsBackupSheet(
                exportedJson = state.exportedJsonDraft,
                statusMessage = state.backupStatusMessage,
                statusIsError = state.backupStatusIsError,
                onExportFile = { exportLauncher.launch("habitat-v4-settings.json") },
                onImportFile = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                onImportJsonText = viewModel::importJson,
                onCopiedNotice = { viewModel.reportExportResult(it, isError = false) },
                onDismiss = viewModel::dismissBackupSheet,
            )
        }

        state.pendingFrictionChange?.let { pending ->
            FrictionWarningDialog(
                changeSummary = pending.summary,
                seed = pending.seed,
                onConfirm = viewModel::confirmPendingFriction,
                onDismiss = viewModel::dismissPendingFriction,
            )
        }
    }
}
