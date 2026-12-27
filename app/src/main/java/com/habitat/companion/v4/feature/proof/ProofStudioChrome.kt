package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatIndeterminateBar
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofTier

@Composable
internal fun ProofVaultDragHandle(
    proofCount: Int,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onOpenGallery)
            .pointerInput(onOpenGallery) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -18f) onOpenGallery()
                }
            }
            .testTag("proof_drag_up_vault_handle"),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                Icons.Outlined.KeyboardArrowUp,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Drag up for Proofs · $proofCount",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
internal fun ProofCaptureActionBar(
    bumRoast: String?,
    submitting: Boolean,
    verificationEnabled: Boolean,
    onRetake: () -> Unit,
    onSubmit: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (bumRoast != null) {
                Text("0m • $bumRoast", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
            if (submitting) {
                HabitatIndeterminateBar()
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRetake,
                    shape = CircleShape,
                    modifier = Modifier.weight(0.4f).testTag("proof_retake_photo"),
                ) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.Refresh, contentDescription = null, iconSize = 16.dp)
                    Spacer(Modifier.size(4.dp))
                    Text("Retake", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onSubmit,
                    enabled = !submitting,
                    shape = CircleShape,
                    modifier = Modifier.weight(0.6f).testTag("proof_submit_button"),
                ) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.Upload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        iconSize = 16.dp,
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        when {
                            submitting -> "Verifying..."
                            verificationEnabled -> "Verify Proof"
                            else -> "Save Proof"
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ProofMetaEditorSheet(
    taskTitle: String,
    selectedTier: ProofTier,
    onTitleChange: (String) -> Unit,
    onSelectTier: (ProofTier) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Proof Task & Tier", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = taskTitle,
                onValueChange = onTitleChange,
                label = { Text("What did you finish?") },
                placeholder = { Text("e.g., Finished circuits lab report") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("proof_task_title_input"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProofTier.entries.forEach { tier ->
                    FilterChip(
                        selected = selectedTier == tier,
                        onClick = { onSelectTier(tier) },
                        modifier = Modifier.testTag("proof_tier_${tier.name.lowercase()}"),
                        label = { Text(tier.label, maxLines = 1, softWrap = false) },
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}
