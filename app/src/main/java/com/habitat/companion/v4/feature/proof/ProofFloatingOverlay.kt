package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import kotlinx.coroutines.launch

/** Pure resize math for the transparent floating CameraX proof window. */
object FloatingProofWindowMath {
    const val MIN_HEIGHT_DP = 160f
    const val MAX_HEIGHT_FRACTION = 0.78f

    fun clampHeightDp(rawDp: Float, containerHeightDp: Float): Float {
        val maxDp = (containerHeightDp * MAX_HEIGHT_FRACTION).coerceAtLeast(320f)
        return rawDp.coerceIn(MIN_HEIGHT_DP, maxDp)
    }

    fun shouldDismissOnSwipeDown(velocityDownPxPerSec: Float, offsetDownDp: Float): Boolean =
        velocityDownPxPerSec > 1100f || offsetDownDp > 140f
}

/**
 * True root floating CameraX proof window:
 * - Transparent backdrop (live screen underneath remains 100% visible!)
 * - X button to close ONLY (NO corner bubble, NO diagonal Expand button!)
 * - Continuous drag-to-resize (~160dp <-> 1:1 <-> ~78% height) + free repositioning + swipe-down dismiss
 * - Drag-up vault handle reveals ProofLastFiveSnippet (last 5 proofs filtered by All/Approved/Pending/Failed).
 */
@Composable
fun ProofFloatingOverlay(
    viewModel: ProofViewModel,
    photoStore: ProofPhotoStore,
    onOpenFullProofLog: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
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
    var showLastFive by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val bumRoast = remember(state.taskTitle) { BumTaskRoast.roastOrNull(state.taskTitle) }
    val capturedPath = state.selectedPhotoSource
    val previewMins = remember(state.taskTitle, state.selectedTier, state.settings.economyMode, state.settings.proofPayoutConfig) {
        ProofPayoutCalculator.calculatePayout(state.taskTitle, state.selectedTier, true, state.settings.economyMode, state.settings.proofPayoutConfig)
    }
    val rareQuip = remember(state.antiCheatChallenge, state.settings.themeConfig.playfulVibesEnabled) {
        PlayfulVibesCatalog.rareProofSubtitle(state.antiCheatChallenge.hashCode(), state.settings.themeConfig.playfulVibesEnabled)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("proof_floating_backdrop"),
    ) {
        val cw = maxWidth.value
        val ch = maxHeight.value
        val initialSquare = (cw - 24f).coerceIn(260f, ch * FloatingProofWindowMath.MAX_HEIGHT_FRACTION)
        val windowHeight = remember { Animatable(initialSquare) }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .graphicsLayer {
                    translationX = offsetX
                    translationY = offsetY
                }
                .height(windowHeight.value.dp)
                .testTag("proof_floating_window"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val topHeaderContent: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(ch) {
                                val tracker = VelocityTracker()
                                detectVerticalDragGestures(
                                    onDragStart = { tracker.resetTracking() },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        tracker.addPosition(change.uptimeMillis, change.position)
                                        val deltaDp = with(density) { -dragAmount.toDp().value }
                                        scope.launch { windowHeight.snapTo(FloatingProofWindowMath.clampHeightDp(windowHeight.value + deltaDp, ch)) }
                                    },
                                    onDragEnd = {
                                        val velDown = tracker.calculateVelocity().y
                                        if (FloatingProofWindowMath.shouldDismissOnSwipeDown(velDown, if (windowHeight.value <= FloatingProofWindowMath.MIN_HEIGHT_DP + 4f) 160f else 0f)) {
                                            haptics.click()
                                            onClose()
                                        }
                                    },
                                )
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    offsetX = (offsetX + dragAmount.x).coerceIn(-160f, 160f)
                                    offsetY = (offsetY + dragAmount.y).coerceIn(-420f, 120f)
                                }
                            }
                            .testTag("proof_window_drag_handle"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .width(44.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp).clip(CircleShape).clickable { metaSheetOpen = true }.testTag("proof_task_tier_pill"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(state.taskTitle.ifBlank { "Quick Proof" }, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("· +${previewMins}m", style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                                }
                            }
                            Surface(
                                modifier = Modifier.clip(CircleShape).clickable { showLastFive = !showLastFive }.testTag("proof_last5_toggle"),
                                shape = CircleShape,
                                color = if (showLastFive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                            ) {
                                Text(if (showLastFive) "Camera" else "Last 5", style = MaterialTheme.typography.labelSmall, color = if (showLastFive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                            HabitatIconButton(
                                onClick = onClose, idleIcon = Icons.Outlined.Close, contentDescription = "Close proof camera",
                                motionKind = IconMotionKind.SPRING_POP, tint = MaterialTheme.colorScheme.onSurface,
                                badgeColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f),
                                modifier = Modifier.testTag("proof_close_x_btn"),
                            )
                        }
                    }
                }

                val bottomBannerContent: @Composable () -> Unit = {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        rareQuip?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!state.hasApiKey && state.settings.proofVerificationEnabled && state.lastResult == null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings),
                            ) {
                                Text("No Gemini key yet — saves to Pending. Tap for Settings.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                        }
                        cameraError?.let { err ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }

                if (showLastFive) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        topHeaderContent()
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            ProofLastFiveSnippet(proofs = state.proofs, onOpenFullProofLog = { onClose(); onOpenFullProofLog() })
                        }
                    }
                } else if (capturedPath == null && state.lastResult == null) {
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
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 68.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            VerdictCardSection(state.lastResult, state.feedbackMessage)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { showLastFive = true }, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Recent 5", maxLines = 1, softWrap = false) }
                                Button(onClick = viewModel::resetSubmission, shape = CircleShape, modifier = Modifier.weight(1f)) { Text("Snap Again", maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                    Box(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) { topHeaderContent() }
                    Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bottomBannerContent()
                        if (capturedPath != null) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp)) {
                                ProofCaptureActionBar(bumRoast, state.submitting, state.settings.proofVerificationEnabled, { photoStore.deletePhoto(capturedPath); viewModel.clearSelectedPhoto() }) {
                                    haptics.cameraSnap(); if (state.taskTitle.isBlank()) metaSheetOpen = true else viewModel.submitProof()
                                }
                            }
                        }
                    }
                }
            }
        }
        CelebrationBurstOverlay(state.celebrationTrigger, state.settings.themeConfig.celebrationStyle, viewModel::clearCelebration)
    }
    if (metaSheetOpen) ProofMetaEditorSheet(state.taskTitle, state.selectedTier, viewModel::onTaskTitleChange, viewModel::onSelectTier) { metaSheetOpen = false }
}
