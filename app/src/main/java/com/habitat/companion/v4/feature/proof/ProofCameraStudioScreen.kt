package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.model.CameraProofSnapMath
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.coroutines.launch

/**
 * Dynamic Drag-Height 1:1 CameraX Proof Window.
 * Smooth vertical drag + velocity snap across COMPACT / SQUARE_1_1 / FULL with hardware snap haptics.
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
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var cameraError by remember { mutableStateOf<String?>(null) }
    var metaSheetOpen by remember { mutableStateOf(false) }
    var currentDetent by remember(state.settings.themeConfig.cameraDefaultDetent) {
        mutableStateOf(state.settings.themeConfig.cameraDefaultDetent)
    }

    val bumRoast = remember(state.taskTitle) { BumTaskRoast.roastOrNull(state.taskTitle) }
    val capturedPath = state.selectedPhotoSource
    val previewMins = remember(state.taskTitle, state.selectedTier, state.settings.economyMode, state.settings.proofPayoutConfig) {
        ProofPayoutCalculator.calculatePayout(state.taskTitle, state.selectedTier, true, state.settings.economyMode, state.settings.proofPayoutConfig)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (currentDetent == CameraSnapDetent.FULL) 1f else 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val cw = maxWidth.value
        val ch = maxHeight.value
        val defaultH = CameraProofSnapMath.heightForDetent(currentDetent, cw, ch)
        val windowHeight = remember { Animatable(defaultH) }

        LaunchedEffect(currentDetent, cw, ch) {
            val target = CameraProofSnapMath.heightForDetent(currentDetent, cw, ch)
            windowHeight.animateTo(target, HabitatPageTransitions.springSpec(0.80f, 440f, reduced, tokens.motionScale))
        }

        ProofVaultDragHandle(
            proofCount = state.proofs.size,
            onOpenGallery = onOpenGallery,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
        )

        val isFull = currentDetent == CameraSnapDetent.FULL
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = if (isFull) 0.dp else 12.dp, vertical = if (isFull) 0.dp else 10.dp)
                .height(windowHeight.value.dp)
                .testTag("proof_floating_window"),
            shape = if (isFull) RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) else RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val topHeaderContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(cw, ch) {
                                val tracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = { tracker.resetTracking() },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                        val deltaDp = with(density) { -dragAmount.toDp().value }
                                        val minH = CameraProofSnapMath.MIN_HEIGHT_DP
                                        val maxH = CameraProofSnapMath.fullHeightDp(ch)
                                        scope.launch { windowHeight.snapTo((windowHeight.value + deltaDp).coerceIn(minH, maxH)) }
                                    },
                                    onDragEnd = {
                                        val velUpDp = with(density) { -tracker.calculateVelocity().y.toDp().value }
                                        val snapped = CameraProofSnapMath.snapDetent(windowHeight.value, velUpDp, cw, ch)
                                        if (snapped != currentDetent) haptics.cameraSnap()
                                        currentDetent = snapped
                                        val target = CameraProofSnapMath.heightForDetent(snapped, cw, ch)
                                        scope.launch { windowHeight.animateTo(target, HabitatPageTransitions.springSpec(0.80f, 440f, reduced, tokens.motionScale)) }
                                    },
                                )
                            }
                            .testTag("proof_window_drag_handle"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .width(42.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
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
                                onClick = {
                                    haptics.cameraSnap()
                                    currentDetent = when (currentDetent) {
                                        CameraSnapDetent.COMPACT -> CameraSnapDetent.SQUARE_1_1
                                        CameraSnapDetent.SQUARE_1_1 -> CameraSnapDetent.FULL
                                        CameraSnapDetent.FULL -> CameraSnapDetent.SQUARE_1_1
                                    }
                                },
                                idleIcon = Icons.Outlined.OpenInFull, activeIcon = Icons.Outlined.CloseFullscreen, active = isFull,
                                contentDescription = "Cycle camera window size", motionKind = IconMotionKind.SPRING_POP,
                                tint = MaterialTheme.colorScheme.onSurface,
                                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                modifier = Modifier.testTag("proof_expand_toggle"),
                            )
                        }
                    }
                }
                val bottomBannerContent: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!state.hasApiKey && state.settings.proofVerificationEnabled && state.lastResult == null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings),
                            ) {
                                Text("No Gemini key yet — saves to Pending Retry. Tap for Settings.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                        cameraError?.let { err ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(10.dp))
                            }
                        }
                    }
                }

                if (capturedPath == null && state.lastResult == null) {
                    ProofCameraView(
                        photoStore = photoStore,
                        antiCheatChallenge = state.antiCheatChallenge,
                        onSwapChallenge = viewModel::swapChallenge,
                        onCaptured = { path -> cameraError = null; haptics.cameraSnap(); viewModel.onPhotoSelected(path, true) },
                        onCaptureError = { cameraError = it },
                        doubleTapFlipEnabled = state.settings.themeConfig.cameraDoubleTapFlipEnabled,
                        fullscreen = true,
                        topChromeOverlay = topHeaderContent,
                        bottomBannerOverlay = bottomBannerContent,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    if (capturedPath != null) {
                        LocalDownscaledImage(capturedPath, ProofPhotoStore.PREVIEW_EDGE_PX, "Captured live proof", Modifier.fillMaxSize())
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 72.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            VerdictCardSection(state.lastResult, state.feedbackMessage)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onOpenGallery, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Open Vault", maxLines = 1) }
                                Button(onClick = viewModel::resetSubmission, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Snap Another", maxLines = 1) }
                            }
                        }
                    }
                    Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) { topHeaderContent() }
                    Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bottomBannerContent()
                        if (capturedPath != null) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                                ProofCaptureActionBar(
                                    bumRoast = bumRoast, submitting = state.submitting, verificationEnabled = state.settings.proofVerificationEnabled,
                                    onRetake = { photoStore.deletePhoto(capturedPath); viewModel.clearSelectedPhoto() },
                                    onSubmit = { haptics.cameraSnap(); if (state.taskTitle.isBlank()) metaSheetOpen = true else viewModel.submitProof() },
                                )
                            }
                        }
                    }
                }
            }
        }

        CelebrationBurstOverlay(state.celebrationTrigger, state.settings.themeConfig.celebrationStyle, viewModel::clearCelebration)
    }

    if (metaSheetOpen) {
        ProofMetaEditorSheet(state.taskTitle, state.selectedTier, viewModel::onTaskTitleChange, viewModel::onSelectTier) { metaSheetOpen = false }
    }
}
