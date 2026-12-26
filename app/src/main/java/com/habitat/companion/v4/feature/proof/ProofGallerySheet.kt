package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.HabitatEmptyStateCard
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus

@Composable
fun ProofGallerySheet(
    viewModel: ProofViewModel,
    onOpenSubmitProof: () -> Unit,
    onOpenWrapped: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val visibleItems = state.proofs.filter { it.status == state.selectedTab }

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("proof_gallery_back")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text("Proof Vault", style = MaterialTheme.typography.headlineSmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onOpenWrapped, modifier = Modifier.testTag("proof_gallery_open_wrapped")) {
                    Icon(Icons.Outlined.AutoStories, contentDescription = "Habitat Wrapped")
                }
                IconButton(onClick = viewModel::toggleFolderExpanded, modifier = Modifier.testTag("proof_gallery_toggle_folder")) {
                    Icon(
                        if (state.folderExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "Toggle vault folders",
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.folderExpanded) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.selectedTab == ProofStatus.SAVED_PASS,
                    onClick = { viewModel.onSelectTab(ProofStatus.SAVED_PASS) },
                    modifier = Modifier.weight(1f).testTag("proof_tab_saved"),
                    label = { Text("Saved (${state.savedCount})", style = MaterialTheme.typography.labelMedium.tabular()) },
                )
                FilterChip(
                    selected = state.selectedTab == ProofStatus.PENDING_RETRY,
                    onClick = { viewModel.onSelectTab(ProofStatus.PENDING_RETRY) },
                    modifier = Modifier.weight(1f).testTag("proof_tab_pending"),
                    label = { Text("Pending (${state.pendingCount})", style = MaterialTheme.typography.labelMedium.tabular()) },
                )
                FilterChip(
                    selected = state.selectedTab == ProofStatus.FAILED,
                    onClick = { viewModel.onSelectTab(ProofStatus.FAILED) },
                    modifier = Modifier.weight(1f).testTag("proof_tab_failed"),
                    label = { Text("Failed (${state.failedCount})", style = MaterialTheme.typography.labelMedium.tabular()) },
                )
            }
        }

        if (state.selectedTab == ProofStatus.PENDING_RETRY && state.pendingCount > 0) {
            Button(
                onClick = viewModel::retryAllPending,
                enabled = !state.retryingAll && !state.submitting,
                modifier = Modifier.fillMaxWidth().testTag("proof_retry_all_pending"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (state.retryingAll) "Retrying..." else "Retry All Pending (${state.pendingCount})")
            }
        }

        state.feedbackMessage?.let { msg ->
            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        if (visibleItems.isEmpty()) {
            HabitatEmptyStateCard(
                icon = Icons.Outlined.AutoStories,
                badge = "PROOF VAULT • ${state.selectedTab.label.uppercase()}",
                title = "No ${state.selectedTab.label.lowercase()} proofs yet",
                description = "Saved photos stay in filesDir/proofs/ so nothing disappears on cache clears.",
            )
            Button(
                onClick = onOpenSubmitProof,
                modifier = Modifier.fillMaxWidth().testTag("proof_empty_submit"),
            ) {
                Text("Submit Proof")
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(visibleItems, key = { it.id }) { record ->
                    ProofThumbCard(
                        record = record,
                        onOpen = { viewModel.openDetail(record) },
                        onRetry = { viewModel.retryProof(record.id) },
                    )
                }
            }
        }
    }

    state.activeDetail?.let { record ->
        ProofDetailDialog(
            record = record,
            onRetry = { viewModel.retryProof(record.id) },
            onDelete = { viewModel.deleteProof(record.id) },
            onDismiss = viewModel::dismissDetail,
        )
    }
}

@Composable
private fun ProofThumbCard(
    record: ProofRecord,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
) {
    HabitatSurfaceCard(onClick = onOpen) {
        LocalDownscaledImage(
            path = record.photoPath,
            maxEdgePx = ProofPhotoStore.THUMB_EDGE_PX,
            contentDescription = record.taskTitle,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp)),
        )
        Spacer(Modifier.height(6.dp))
        Text(record.taskTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                Text(
                    text = if (record.status == ProofStatus.SAVED_PASS) "+${record.awardedMinutes}m" else record.status.label,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(record.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        if (record.status == ProofStatus.PENDING_RETRY) {
            Spacer(Modifier.height(4.dp))
            OutlinedButton(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().testTag("proof_retry_${record.id}"),
            ) {
                Text("Retry")
            }
        }
    }
}
