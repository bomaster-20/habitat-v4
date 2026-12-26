package com.habitat.companion.v4.feature.proof

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AssistChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.coroutines.delay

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

    var pendingCapturePath by remember { mutableStateOf<String?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { saved ->
        val path = pendingCapturePath
        if (saved && path != null) {
            viewModel.onPhotoSelected(path, isLocalFile = true)
        } else if (path != null) {
            photoStore.deletePhoto(path)
        }
        pendingCapturePath = null
    }
    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) viewModel.onPhotoSelected(uri.toString(), isLocalFile = false)
    }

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
                    Text("Submit Proof", style = MaterialTheme.typography.headlineSmall)
                }
                OutlinedButton(onClick = onOpenGallery, modifier = Modifier.testTag("proof_open_gallery")) {
                    Text("Vault (${state.proofs.size})", style = MaterialTheme.typography.labelLarge.tabular())
                }
            }

            if (!state.hasApiKey && state.settings.proofVerificationEnabled) {
                HabitatSurfaceCard(useContainerHigh = true) {
                    Text("No Gemini API key yet", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        "Photos still save safely to Pending Retry, or add your BYOK key in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.testTag("proof_open_settings_key")) {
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
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .habitatHitImpact(roastWobbleKey),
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
                Text("Tier (${state.settings.economyMode.label} economy)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            val (file, uri) = photoStore.createCaptureTarget()
                            pendingCapturePath = file.absolutePath
                            takePictureLauncher.launch(uri)
                        },
                        modifier = Modifier.weight(1f).testTag("proof_take_photo"),
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Take Photo")
                    }
                    OutlinedButton(
                        onClick = {
                            pickMediaLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("proof_pick_photo"),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Pick Photo")
                    }
                }

                state.selectedPhotoSource?.let { src ->
                    Spacer(Modifier.height(10.dp))
                    if (state.selectedIsLocalFile) {
                        LocalDownscaledImage(
                            path = src,
                            maxEdgePx = ProofPhotoStore.PREVIEW_EDGE_PX,
                            contentDescription = "Selected proof preview",
                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)),
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Photo attached from gallery. Ready to compress (<=1280px) & verify.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        hapticSnap()
                        viewModel.submitProof()
                    },
                    enabled = !state.submitting,
                    modifier = Modifier.fillMaxWidth().testTag("proof_submit_button"),
                ) {
                    if (state.submitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.size(8.dp))
                        Text("Grading...")
                    } else {
                        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(if (state.settings.proofVerificationEnabled) "Verify & Bank Minutes" else "Save Unverified Proof")
                    }
                }
            }

            VerdictCardSection(result = state.lastResult, feedback = state.feedbackMessage)
            Spacer(Modifier.height(20.dp))
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::clearCelebration,
        )
    }
}
