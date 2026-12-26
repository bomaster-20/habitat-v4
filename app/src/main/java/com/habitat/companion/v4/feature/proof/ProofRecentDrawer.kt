package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus

/**
 * Collapsible recent proofs drawer with explicit tap handle and centralized expand/collapse motion
 * so it never conflicts with outer sheet scroll or dismiss gestures.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProofRecentDrawer(
    state: ProofUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onSelectTab: (ProofStatus) -> Unit,
    onOpenDetail: (ProofRecord) -> Unit,
    onRetryProof: (String) -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    HabitatSurfaceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .testTag("proof_gallery_drawer_toggle"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent Proofs (${state.savedCount} saved • ${state.pendingCount} pending)",
                style = MaterialTheme.typography.titleSmall.tabular(),
            )
            HabitatMorphIcon(
                idleIcon = Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse drawer" else "Expand drawer",
                expanded = expanded,
                motionKind = IconMotionKind.CHEVRON_TURN,
                iconSize = 22.dp,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = HabitatPageTransitions.taskExpandEnter(reduced, tokens.motionScale),
            exit = HabitatPageTransitions.taskCollapseExit(reduced, tokens.motionScale),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProofStatus.entries.forEach { tab ->
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.label) },
                        )
                    }
                }
                val items = state.proofs.filter { it.status == state.selectedTab }.take(4)
                if (items.isEmpty()) {
                    Text(
                        "No ${state.selectedTab.label.lowercase()} proofs yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    items.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(rec) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LocalDownscaledImage(
                                path = rec.photoPath,
                                maxEdgePx = ProofPhotoStore.THUMB_EDGE_PX,
                                contentDescription = rec.taskTitle,
                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.taskTitle, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                Text(rec.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (rec.status == ProofStatus.PENDING_RETRY) {
                                TextButton(onClick = { onRetryProof(rec.id) }) { Text("Retry") }
                            }
                        }
                    }
                }
            }
        }
    }
}
