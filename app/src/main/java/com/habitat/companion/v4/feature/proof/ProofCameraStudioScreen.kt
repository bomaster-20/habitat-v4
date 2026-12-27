package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier

/**
 * Floating-window CameraX Proof Studio (replaces forced full-screen takeover).
 * Defaults to a bottom-anchored floating viewfinder card with Expand/Shrink morph toggle
 * and a hidden drag-up handle ("Drag up for Proofs · N") into the Proof Vault.
 */
@Composable
fun ProofCameraStudioScreen(
    viewModel: ProofViewModel,
    photoStore: ProofPhotoStore,
    onOpenGallery: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTitle: String? = null,
    initialTier: ProofTier? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(initialTitle, initialTier) { viewModel.prefillIfProvided(initialTitle, initialTier) }
    val tokens = LocalHabitatDesignTokens.current
    val hapticSnap = rememberHabitatHapticSnap()
    var cameraError by remember { mutableStateOf<String?>(null) }
    var metaSheetOpen by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    val bumRoast = remember(state.taskTitle) { BumTaskRoast.roastOrNull(state.taskTitle) }
    val capturedPath = state.selectedPhotoSource
    val previewMins = remember(state.taskTitle, state.selectedTier, state.settings.economyMode, state.settings.proofPayoutConfig) {
        ProofPayoutCalculator.calculatePayout(
            taskTitle = state.taskTitle,
            tier = state.selectedTier,
            passed = true,
            economyMode = state.settings.economyMode,
            config = state.settings.proofPayoutConfig,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (expanded) 1f else 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Hidden drag-up handle to reveal Proof Vault (kept unobtrusive)
        ProofVaultDragHandle(
            proofCount = state.proofs.size,
            onOpenGallery = onOpenGallery,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
        )

        val windowMod = if (expanded) {
            Modifier.fillMaxSize().padding(top = 44.dp)
        } else {
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .height(480.dp)
        }

        Surface(
            modifier = windowMod.testTag("proof_floating_window"),
            shape = if (expanded) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (capturedPath == null && state.lastResult == null) {
                    ProofCameraView(
                        photoStore = photoStore,
                        antiCheatChallenge = state.antiCheatChallenge,
                        onSwapChallenge = viewModel::swapChallenge,
                        onCaptured = { path ->
                            cameraError = null
                            hapticSnap()
                            viewModel.onPhotoSelected(path, isLocalFile = true)
                        },
                        onCaptureError = { cameraError = it },
                        fullscreen = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (capturedPath != null) {
                    LocalDownscaledImage(
                        path = capturedPath,
                        maxEdgePx = ProofPhotoStore.PREVIEW_EDGE_PX,
                        contentDescription = "Captured live proof",
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 68.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VerdictCardSection(result = state.lastResult, feedback = state.feedbackMessage)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(onClick = onOpenGallery, shape = CircleShape, modifier = Modifier.weight(1f)) {
                                Text("Open Vault", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                            Button(onClick = viewModel::resetSubmission, shape = CircleShape, modifier = Modifier.weight(1f)) {
                                Text("Snap Another", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Floating header bar inside the camera window
                Row(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HabitatIconButton(
                        onClick = onBack, idleIcon = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Close proof window",
                        motionKind = IconMotionKind.ARROW_NUDGE, forwardArrow = false, tint = MaterialTheme.colorScheme.onSurface,
                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("proof_submit_back"),
                    )
                    Surface(
                        modifier = Modifier.weight(1f, fill = false).padding(horizontal = 6.dp).clip(CircleShape).clickable { metaSheetOpen = true }.testTag("proof_task_tier_pill"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(state.taskTitle.ifBlank { "Set task title" }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("· ${previewMins}m", style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                        }
                    }
                    HabitatIconButton(
                        onClick = { expanded = !expanded },
                        idleIcon = Icons.Outlined.OpenInFull,
                        activeIcon = Icons.Outlined.CloseFullscreen,
                        active = expanded,
                        contentDescription = if (expanded) "Shrink camera window" else "Expand camera window",
                        motionKind = IconMotionKind.SPRING_POP,
                        tint = MaterialTheme.colorScheme.onSurface,
                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("proof_expand_toggle"),
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!state.hasApiKey && state.settings.proofVerificationEnabled && state.lastResult == null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings),
                        ) {
                            Text(
                                "No Gemini key yet — saves to Pending Retry. Tap for Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    cameraError?.let { err ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (capturedPath != null) {
                        ProofCaptureActionBar(
                            bumRoast = bumRoast,
                            submitting = state.submitting,
                            verificationEnabled = state.settings.proofVerificationEnabled,
                            onRetake = { photoStore.deletePhoto(capturedPath); viewModel.clearSelectedPhoto() },
                            onSubmit = {
                                hapticSnap()
                                if (state.taskTitle.isBlank()) metaSheetOpen = true else viewModel.submitProof()
                            },
                        )
                    }
                }
            }
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
        )
    }

    if (metaSheetOpen) {
        ProofMetaEditorSheet(
            taskTitle = state.taskTitle,
            selectedTier = state.selectedTier,
            onTitleChange = viewModel::onTaskTitleChange,
            onSelectTier = viewModel::onSelectTier,
            onDismiss = { metaSheetOpen = false },
        )
    }
}
