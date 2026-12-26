package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProofDetailDialog(
    record: ProofRecord,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(record.taskTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LocalDownscaledImage(
                    path = record.photoPath,
                    maxEdgePx = ProofPhotoStore.PREVIEW_EDGE_PX,
                    contentDescription = record.taskTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp)),
                )
                Text(
                    text = "${record.status.label} • ${record.tier.label} • ${if (record.awardedMinutes > 0) "+${record.awardedMinutes}m" else "0m"}",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(record.verdictNote, style = MaterialTheme.typography.bodyMedium)
                if (record.tags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        record.tags.forEach { tag -> AssistChip(onClick = {}, label = { Text("#$tag") }) }
                    }
                }
            }
        },
        confirmButton = {
            if (record.status == ProofStatus.PENDING_RETRY) {
                Button(onClick = onRetry, modifier = Modifier.testTag("proof_detail_retry")) {
                    Text("Retry Now")
                }
            } else {
                Button(onClick = onDismiss) { Text("Done") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDelete, modifier = Modifier.testTag("proof_detail_delete")) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        },
    )
}
