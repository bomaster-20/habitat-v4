package com.habitat.companion.v4.feature.wrapped

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalDownscaledImage
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.wrapped.WrappedPeriod
import com.habitat.companion.v4.core.domain.wrapped.WrappedRecap

@Composable
fun WrappedRecapSheet(
    viewModel: WrappedViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 4 })

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = tokens.screenHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HabitatIconButton(
                    onClick = onBack,
                    idleIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    motionKind = IconMotionKind.ARROW_NUDGE,
                    forwardArrow = false,
                    modifier = Modifier.testTag("wrapped_back"),
                )
                Text("Habitat Wrapped", style = MaterialTheme.typography.headlineSmall)
            }
            Text(state.recap.periodLabel, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WrappedPeriod.entries.forEach { period ->
                FilterChip(
                    selected = state.period == period,
                    onClick = { viewModel.selectPeriod(period) },
                    modifier = Modifier.weight(1f).testTag("wrapped_period_${period.name.lowercase()}"),
                    label = { Text(period.label) },
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            pageSpacing = 12.dp,
        ) { page ->
            when (page) {
                0 -> CollageStoryCard(state.recap)
                1 -> NumbersStoryCard(state.recap)
                2 -> CategoriesStoryCard(state.recap)
                else -> VerdictStoryCard(
                    recap = state.recap,
                    onShare = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, state.recap.shareText)
                        }
                        context.startActivity(Intent.createChooser(send, "Share Habitat Wrapped"))
                    },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (active) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                )
            }
        }
    }
}

@Composable
private fun CollageStoryCard(recap: WrappedRecap) {
    HabitatSurfaceCard(useContainerHigh = true, modifier = Modifier.fillMaxSize()) {
        Text("PROOF COLLAGE", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text("${recap.savedPassCount} saved receipt(s)", style = MaterialTheme.typography.headlineMedium.tabular())
        Spacer(Modifier.height(10.dp))
        if (recap.collagePhotoPaths.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(220.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                    Text(
                        "No saved proofs in this window yet. Snap your first task proof to build a collage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            val rows = recap.collagePhotoPaths.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { path ->
                            LocalDownscaledImage(
                                path = path,
                                maxEdgePx = ProofPhotoStore.THUMB_EDGE_PX,
                                contentDescription = "Proof collage item",
                                modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumbersStoryCard(recap: WrappedRecap) {
    HabitatSurfaceCard(useContainerHigh = true, modifier = Modifier.fillMaxSize()) {
        Text("TIME BANK LEDGER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text("${recap.passRatePercent}% pass rate", style = MaterialTheme.typography.displaySmall.tabular())
        Spacer(Modifier.height(14.dp))
        MetricRow("Earned", "+${recap.earnedMinutes}m")
        MetricRow("Spent", "-${recap.spentMinutes}m")
        MetricRow("Net balance", "${recap.netBalanceMinutes}m")
        MetricRow("Best streak", "${recap.bestStreakDays}d")
        MetricRow("Failed proofs", "${recap.failedCount}")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoriesStoryCard(recap: WrappedRecap) {
    HabitatSurfaceCard(useContainerHigh = true, modifier = Modifier.fillMaxSize()) {
        Text("TOP CATEGORIES & TAGS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(recap.topCategory, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(10.dp))
        recap.topCategories.forEach { item ->
            MetricRow(item.label, "${item.count} proofs")
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            recap.topTags.forEach { tag ->
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        "#${tag.label} (${tag.count})",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VerdictStoryCard(recap: WrappedRecap, onShare: () -> Unit) {
    HabitatSurfaceCard(useContainerHigh = true, modifier = Modifier.fillMaxSize()) {
        Text("HABITAT VERDICT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(recap.headline, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text(recap.summaryLine, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onShare, modifier = Modifier.fillMaxWidth().testTag("wrapped_share_button")) {
            HabitatMorphIcon(idleIcon = Icons.Outlined.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, iconSize = 18.dp)
            Spacer(Modifier.size(8.dp))
            Text("Share Wrapped Text")
        }
    }
}

@Composable
private fun MetricRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium.tabular())
    }
}
