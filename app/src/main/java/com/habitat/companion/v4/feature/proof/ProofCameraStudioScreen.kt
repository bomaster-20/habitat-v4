package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier

/**
 * Full-screen edge-to-edge CameraX Proof Studio replacing SubmitProofSheet.
 * Preserves live-only capture (filesDir/proofs/), EXIF anti-cheat challenge, dual-boolean PASS check,
 * whatISaw receipt, and celebratory burst.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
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
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .verticalScroll(rememberScrollState()).padding(horizontal = tokens.screenHorizontalPadding, vertical = 72.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VerdictCardSection(result = state.lastResult, feedback = state.feedbackMessage)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onOpenGallery, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Open Vault") }
                    Button(onClick = viewModel::resetSubmission, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Snap Another") }
                }
            }
        }

        // Floating top bar
        Row(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HabitatIconButton(
                onClick = onBack, idleIcon = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back",
                motionKind = IconMotionKind.ARROW_NUDGE, forwardArrow = false, tint = MaterialTheme.colorScheme.onSurface,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                modifier = Modifier.testTag("proof_submit_back"),
            )
            Surface(
                modifier = Modifier.clip(CircleShape).clickable { metaSheetOpen = true }.testTag("proof_task_tier_pill"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(state.taskTitle.ifBlank { "Set task title" }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("· ${state.selectedTier.label} ${previewMins}m", style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                }
            }
            HabitatIconButton(
                onClick = onOpenGallery, idleIcon = Icons.Outlined.PhotoLibrary, contentDescription = "Open Proof Vault",
                motionKind = IconMotionKind.DROP_PRESS, tint = MaterialTheme.colorScheme.onSurface,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                modifier = Modifier.testTag("proof_open_gallery"),
            )
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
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
                        "No Gemini key yet — saves to Pending Retry. Tap to open Settings.",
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
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                    border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (bumRoast != null) {
                            Text("0m • $bumRoast", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { photoStore.deletePhoto(capturedPath); viewModel.clearSelectedPhoto() },
                                shape = CircleShape,
                                modifier = Modifier.weight(0.4f).testTag("proof_retake_photo"),
                            ) {
                                HabitatMorphIcon(idleIcon = Icons.Outlined.Refresh, contentDescription = null, iconSize = 16.dp)
                                Spacer(Modifier.size(4.dp))
                                Text("Retake")
                            }
                            Button(
                                onClick = {
                                    hapticSnap()
                                    if (state.taskTitle.isBlank()) metaSheetOpen = true else viewModel.submitProof()
                                },
                                enabled = !state.submitting,
                                shape = CircleShape,
                                modifier = Modifier.weight(0.6f).testTag("proof_submit_button"),
                            ) {
                                if (state.submitting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    Spacer(Modifier.size(6.dp))
                                    Text("Verifying...")
                                } else {
                                    HabitatMorphIcon(idleIcon = Icons.Outlined.Upload, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, iconSize = 16.dp)
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (state.settings.proofVerificationEnabled) "Verify Proof" else "Save Proof")
                                }
                            }
                        }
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
        ModalBottomSheet(
            onDismissRequest = { metaSheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Proof Task & Tier", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    value = state.taskTitle,
                    onValueChange = viewModel::onTaskTitleChange,
                    label = { Text("What did you finish?") },
                    placeholder = { Text("e.g., Finished circuits lab report") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proof_task_title_input"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProofTier.entries.forEach { tier ->
                        FilterChip(
                            selected = state.selectedTier == tier,
                            onClick = { viewModel.onSelectTier(tier) },
                            modifier = Modifier.testTag("proof_tier_${tier.name.lowercase()}"),
                            label = { Text(tier.label) },
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { metaSheetOpen = false }) { Text("Done") }
                }
            }
        }
    }
}
