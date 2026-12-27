package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.TaskItem

/**
 * Adaptive Home Cockpit (Slice 4.5):
 * - ZERO big greeting header! Starts cleanly directly under transparent floating status icons.
 * - Pull-to-refresh anywhere + concise single-line buttons + zero Proof V clip.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onOpenBumTimeBank: () -> Unit,
    onOpenFocusDial: () -> Unit,
    onOpenProofCamera: (TaskItem?) -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenProofLog: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenWrapped: (() -> Unit)? = null,
    todayAgendaSlot: (@Composable () -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = modifier.fillMaxSize().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        val isTwoCol = maxWidth >= 600.dp
        PullToRefreshBox(
            isRefreshing = false,
            onRefresh = { viewModel.onBadgeTapped() },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = if (isTwoCol) 1100.dp else 720.dp),
                contentPadding = PaddingValues(start = tokens.screenHorizontalPadding, end = tokens.screenHorizontalPadding, top = 52.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
            ) {
                state.activeWrappedOccasion?.let { occasion ->
                    item(key = "wrapped_occasion_${occasion.key}", contentType = "occasion") {
                        HabitatSurfaceCard(useContainerHigh = true, modifier = Modifier.fillMaxWidth().testTag("home_wrapped_occasion_card")) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(occasion.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                                    Text(occasion.subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    HabitatLiquidButton(onClick = { viewModel.dismissWrappedOccasion(occasion.key) }, outlined = true) { Text("Hide", maxLines = 1, softWrap = false) }
                                    onOpenWrapped?.let { open ->
                                        HabitatLiquidButton(onClick = open, tonal = true, modifier = Modifier.testTag("home_open_wrapped_occasion")) { Text("Open", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false) }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isTwoCol) {
                    item(key = "home_tablet_grid", contentType = "grid") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap), verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1.08f), verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
                                TodayHeroCard(state.timeBank, state.curbox, state.selectedFocusGroupId, viewModel::selectFocusGroup, onOpenBumTimeBank, onOpenFocusDial, viewModel::earlyRelockAndRefund, viewModel::stopFocusIfExitable, onOpenTasksTab, onOpenSetupWizard)
                                EarnRightNowCard(state, { onOpenProofCamera(state.frogTask) }, onOpenFocusDial, onOpenProofLog)
                                todayAgendaSlot?.invoke()
                            }
                            Column(modifier = Modifier.weight(0.92f), verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
                                EatTheFrogCard(state.frogTask, { onOpenProofCamera(it) }, onOpenFocusDial, viewModel::completeTask, onOpenTasksTab)
                                TodayUpNextCard(state.upNextTasks, state.activeTaskCount, onOpenTasksTab, { onOpenProofCamera(it) })
                            }
                        }
                    }
                } else {
                    item(key = "hero_bum_time_bank", contentType = "hero") {
                        TodayHeroCard(state.timeBank, state.curbox, state.selectedFocusGroupId, viewModel::selectFocusGroup, onOpenBumTimeBank, onOpenFocusDial, viewModel::earlyRelockAndRefund, viewModel::stopFocusIfExitable, onOpenTasksTab, onOpenSetupWizard)
                    }
                    if (todayAgendaSlot != null) {
                        item(key = "today_agenda", contentType = "agenda") { todayAgendaSlot() }
                    }
                    item(key = "earn_right_now", contentType = "earn") {
                        EarnRightNowCard(state, { onOpenProofCamera(state.frogTask) }, onOpenFocusDial, onOpenProofLog)
                    }
                    item(key = "eat_frog", contentType = "frog") {
                        EatTheFrogCard(state.frogTask, { onOpenProofCamera(it) }, onOpenFocusDial, viewModel::completeTask, onOpenTasksTab)
                    }
                    item(key = "up_next", contentType = "up_next") {
                        TodayUpNextCard(state.upNextTasks, state.activeTaskCount, onOpenTasksTab, { onOpenProofCamera(it) })
                    }
                }

                item(key = "bottom_space", contentType = "spacer") { Spacer(Modifier.height(8.dp)) }
            }
        }

        CelebrationBurstOverlay(
            triggerId = state.celebrationTrigger,
            style = state.settings.themeConfig.celebrationStyle,
            onFinished = viewModel::onCelebrationFinished,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun EarnRightNowCard(
    state: TodayUiState,
    onSnapProof: () -> Unit,
    onOpenFocusDial: () -> Unit,
    onOpenProofLog: () -> Unit,
) {
    HabitatSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("home_earn_now_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("EARN BUM TIME", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EarnChip("Prove +${state.settings.proofQuickMinutes}m", onSnapProof)
                EarnChip("Focus", onOpenFocusDial)
                EarnChip("Log (${state.savedProofCount})", onOpenProofLog)
                if (state.pendingProofCount > 0) EarnChip("Retry (${state.pendingProofCount})", onOpenProofLog)
            }
        }
    }
}

@Composable
private fun EarnChip(label: String, onClick: () -> Unit) {
    val tokens = LocalHabitatDesignTokens.current
    Surface(
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}
