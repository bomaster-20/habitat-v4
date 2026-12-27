package com.habitat.companion.v4.feature.proof

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphChip
import com.habitat.companion.v4.core.design.components.morph.HabitatMorphTextButton
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LastFiveFilter(val label: String) {
    ALL("All"),
    APPROVED("Approved"),
    PENDING("Pending"),
    FAILED("Failed"),
}

/** Pure filter helper capping strictly to last 5 proofs (tested by FloatingProofOverlayTest). */
object ProofLastFiveFilterMath {
    const val MAX_ITEMS = 5

    fun filterLastFive(proofs: List<ProofRecord>, filter: LastFiveFilter): List<ProofRecord> =
        proofs.filter { record ->
            when (filter) {
                LastFiveFilter.ALL -> true
                LastFiveFilter.APPROVED -> record.status == ProofStatus.SAVED_PASS
                LastFiveFilter.PENDING -> record.status == ProofStatus.PENDING_RETRY
                LastFiveFilter.FAILED -> record.status == ProofStatus.FAILED
            }
        }.sortedByDescending { it.createdAtEpochMs }.take(MAX_ITEMS)
}

/**
 * Last-5 Proofs drag-up snippet inside ProofFloatingOverlay.
 * Full history lives in Settings -> Data & Proof Log.
 */
@Composable
fun ProofLastFiveSnippet(
    proofs: List<ProofRecord>,
    onOpenFullProofLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    var activeFilter by remember { mutableStateOf(LastFiveFilter.ALL) }
    val shown = remember(proofs, activeFilter) { ProofLastFiveFilterMath.filterLastFive(proofs, activeFilter) }
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).testTag("proof_last_five_snippet"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Recent Proofs (${shown.size}/5)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            HabitatMorphTextButton(actionId = HabitatActionId.SETTINGS_OPEN, onClick = onOpenFullProofLog, modifier = Modifier.testTag("proof_open_full_log_btn")) {
                Text("Full Log", maxLines = 1, softWrap = false)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LastFiveFilter.entries.forEach { f ->
                HabitatMorphChip(
                    label = f.label,
                    selected = activeFilter == f,
                    onClick = { activeFilter = f },
                    modifier = Modifier.testTag("proof_last5_filter_${f.name.lowercase()}"),
                )
            }
        }
        if (shown.isEmpty()) {
            Text("No matching proofs yet.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
        } else {
            shown.forEach { proof ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("proof_last5_row_${proof.id}"),
                ) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (proof.photoPath.isNotBlank()) {
                            LocalDownscaledImage(proof.photoPath, 240, proof.taskTitle, Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(proof.taskTitle.ifBlank { "Quick Proof" }, style = MaterialTheme.typography.labelLarge, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                proof.verdictNote.ifBlank { dateFmt.format(Date(proof.createdAtEpochMs)) },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = when (proof.status) {
                                ProofStatus.SAVED_PASS -> cs.primaryContainer
                                ProofStatus.PENDING_RETRY -> cs.tertiaryContainer
                                ProofStatus.FAILED -> cs.errorContainer
                            },
                        ) {
                            Text(
                                text = when (proof.status) {
                                    ProofStatus.SAVED_PASS -> "+${proof.awardedMinutes}m"
                                    ProofStatus.PENDING_RETRY -> "Pending"
                                    ProofStatus.FAILED -> "Failed"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold),
                                color = when (proof.status) {
                                    ProofStatus.SAVED_PASS -> cs.onPrimaryContainer
                                    ProofStatus.PENDING_RETRY -> cs.onTertiaryContainer
                                    ProofStatus.FAILED -> cs.onErrorContainer
                                },
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
