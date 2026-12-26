package com.habitat.companion.v4.feature.focus

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.habitatSheetBackdropDepth
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.integration.curbox.CurboxBinderClient

@Composable
fun FocusScreen(
    viewModel: FocusViewModel,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val hapticSnap = rememberHabitatHapticSnap()
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshAll()
    }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    val requestAccess: (String) -> Unit = { pkg ->
        try {
            permissionLauncher.launch(
                Intent(CurboxBinderClient.ACTION_REQUEST_PERMISSION).setPackage(pkg),
            )
        } catch (_: ActivityNotFoundException) {
            viewModel.reconnectCurbox()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .habitatSheetBackdropDepth(if (state.frictionSheetOpen) 1f else 0f),
        ) {
            val isTablet = maxWidth >= 840.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = tokens.screenHorizontalPadding, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
            ) {
                Text("Focus", style = MaterialTheme.typography.headlineMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenSubmitProof,
                        modifier = Modifier.weight(1f).testTag("focus_open_submit_proof"),
                    ) { Text("Verify Proof") }
                    OutlinedButton(
                        onClick = onOpenProofGallery,
                        modifier = Modifier.weight(1f).testTag("focus_open_proof_gallery"),
                    ) { Text("Proof Vault") }
                }
                if (isTablet) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        ) {
                            CurboxConnectionCard(
                                state = state,
                                onSelectPackage = viewModel::selectInstallation,
                                onRequestAccess = requestAccess,
                                onReconnect = viewModel::reconnectCurbox,
                                onRefresh = viewModel::refreshAll,
                            )
                            TimeBankGatekeeperCard(
                                state = state,
                                onRegister = viewModel::registerUnlockCondition,
                                onRemove = viewModel::removeUnlockCondition,
                                onOpenFrictionSheet = viewModel::openFrictionSheet,
                                onDevCredit = viewModel::addDevEarnedMinutes,
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                        ) {
                            HardFocusLockCard(
                                state = state,
                                onSelectGroup = viewModel::selectFocusGroup,
                                onSelectDuration = viewModel::selectDuration,
                                onTogglePomodoro = viewModel::setPomodoroEnabled,
                                onSelectRounds = viewModel::setPomodoroRounds,
                                onStartFocus = viewModel::startFocus,
                                onStopFocus = viewModel::stopFocusIfExitable,
                            )
                            StatsAndTamperWatchCard(
                                state = state,
                                onSnapshotBaselines = viewModel::snapshotBaselines,
                                onToggleHistory = viewModel::toggleHistoryExpanded,
                                onDismissAlert = viewModel::dismissTamperAlert,
                            )
                        }
                    }
                } else {
                    CurboxConnectionCard(
                        state = state,
                        onSelectPackage = viewModel::selectInstallation,
                        onRequestAccess = requestAccess,
                        onReconnect = viewModel::reconnectCurbox,
                        onRefresh = viewModel::refreshAll,
                    )
                    TimeBankGatekeeperCard(
                        state = state,
                        onRegister = viewModel::registerUnlockCondition,
                        onRemove = viewModel::removeUnlockCondition,
                        onOpenFrictionSheet = viewModel::openFrictionSheet,
                        onDevCredit = viewModel::addDevEarnedMinutes,
                    )
                    HardFocusLockCard(
                        state = state,
                        onSelectGroup = viewModel::selectFocusGroup,
                        onSelectDuration = viewModel::selectDuration,
                        onTogglePomodoro = viewModel::setPomodoroEnabled,
                        onSelectRounds = viewModel::setPomodoroRounds,
                        onStartFocus = viewModel::startFocus,
                        onStopFocus = viewModel::stopFocusIfExitable,
                    )
                    StatsAndTamperWatchCard(
                        state = state,
                        onSnapshotBaselines = viewModel::snapshotBaselines,
                        onToggleHistory = viewModel::toggleHistoryExpanded,
                        onDismissAlert = viewModel::dismissTamperAlert,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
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

        if (state.frictionSheetOpen) {
            FrictionGateSheet(
                hasActiveUnlock = state.timeBank.activeSession != null,
                seed = state.timeBank.balanceMinutes + state.celebrationTrigger,
                onRelockAndRefund = {
                    hapticSnap()
                    viewModel.earlyRelockAndRefund()
                },
                onDismiss = viewModel::dismissFrictionSheet,
            )
        }
    }
}
