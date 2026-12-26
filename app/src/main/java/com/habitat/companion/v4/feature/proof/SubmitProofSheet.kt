package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier

/** Live CameraX-only anti-cheat proof submission screen (zero gallery/external camera intents). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubmitProofSheet(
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
    var drawerExpanded by remember { mutableStateOf(false) }

    val bumRoast = remember(state.taskTitle) { BumTaskRoast.roastOrNull(state.taskTitle) }
    val roastWobbleKey = if (bumRoast != null) state.taskTitle.length else 0

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.ime)
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("proof_submit_back")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Text("Live Proof", style = MaterialTheme.typography.headlineSmall)
                }
                OutlinedButton(
                    onClick = onOpenGallery,
                    shape = CircleShape,
                    modifier = Modifier.testTag("proof_open_gallery"),
                ) {
                    Text("Vault (${state.proofs.size})", style = MaterialTheme.typography.labelLarge.tabular())
                }
            }

            if (!state.hasApiKey && state.settings.proofVerificationEnabled) {
                HabitatSurfaceCard(useContainerHigh = true) {
                    Text("No Gemini API key yet", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Photos save safely to Pending Retry, or add your BYOK key in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onOpenSettings, shape = CircleShape, modifier = Modifier.testTag("proof_open_settings_key")) {
                        Text("Open Gemini Settings")
                    }
                }
            }

            HabitatSurfaceCard {
                OutlinedTextField(
                    value = state.taskTitle,
                    onValueChange = viewModel::onTaskTitleChange,
                    label = { Text("What did you finish?") },
                    placeholder = { Text("e.g., Finished anatomy chapter 4 notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("proof_task_title_input"),
                )
                AnimatedVisibility(visible = bumRoast != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.padding(top = 8.dp).habitatHitImpact(roastWobbleKey),
                    ) {
                        Text(
                            text = "0m • ${bumRoast.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Tier (${state.settings.economyMode.label} economy)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProofTier.entries.forEach { tier ->
                        val previewMins = ProofPayoutCalculator.calculatePayout(
                            taskTitle = state.taskTitle,
                            tier = tier,
                            passed = true,
                            economyMode = state.settings.economyMode,
                            config = state.settings.proofPayoutConfig,
                        )
                        FilterChip(
                            selected = state.selectedTier == tier,
                            onClick = { viewModel.onSelectTier(tier) },
                            modifier = Modifier.testTag("proof_tier_${tier.name.lowercase()}"),
                            label = { Text("${tier.label} ${previewMins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                val capturedPath = state.selectedPhotoSource
                if (capturedPath == null) {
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
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LocalDownscaledImage(
                            path = capturedPath,
                            maxEdgePx = ProofPhotoStore.PREVIEW_EDGE_PX,
                            contentDescription = "Captured live proof",
                            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(tokens.cardCornerRadius)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Challenge: ${state.antiCheatChallenge}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    photoStore.deletePhoto(capturedPath)
                                    viewModel.clearSelectedPhoto()
                                },
                                modifier = Modifier.testTag("proof_retake_photo"),
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retake")
                            }
                        }
                    }
                }

                cameraError?.let { err ->
                    Spacer(Modifier.height(6.dp))
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        hapticSnap()
                        viewModel.submitProof()
                    },
                    enabled = !state.submitting && capturedPath != null,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("proof_submit_button"),
                ) {
                    if (state.submitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.size(8.dp))
                        Text("Verifying...")
                    } else {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (state.settings.proofVerificationEnabled) "Verify & Bank Minutes" else "Save Unverified Proof")
                    }
                }
            }

            VerdictCardSection(result = state.lastResult, feedback = state.feedbackMessage)

            ProofRecentDrawer(
                state = state,
                expanded = drawerExpanded,
                onToggleExpand = { drawerExpanded = !drawerExpanded },
                onSelectTab = viewModel::onSelectTab,
                onOpenDetail = viewModel::openDetail,
                onRetryProof = viewModel::retryProof,
            )

            Spacer(Modifier.height(24.dp))
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
        )

        state.activeDetail?.let { record ->
            ProofDetailDialog(
                record = record,
                onRetry = { viewModel.retryProof(record.id) },
                onDelete = { viewModel.deleteProof(record.id) },
                onDismiss = viewModel::dismissDetail,
            )
        }
    }
}
