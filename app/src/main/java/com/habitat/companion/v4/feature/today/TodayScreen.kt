package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusCluster
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.CelebrationBurstOverlay
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.tasks.TaskItem

/**
 * Fused Slice 3.7 Home Cockpit (4 crisp cards, zero duplicate clutter).
 */
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onOpenBumTimeBank: () -> Unit,
    onOpenFocusDial: () -> Unit,
    onOpenProofCamera: (TaskItem?) -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenProofsTab: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = tokens.screenHorizontalPadding,
                end = tokens.screenHorizontalPadding,
                top = 6.dp,
                bottom = 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
        ) {
            item(key = "home_greeting", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.greeting.headline, style = MaterialTheme.typography.headlineMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            state.secretReaction ?: state.feedbackMessage ?: state.greeting.subtext,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HabitatInlineStatusCluster(showBankPill = false)
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable(onClick = viewModel::onBadgeTapped).testTag("home_mode_badge"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = state.settings.economyMode.name.replace('_', ' ').take(10),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            item(key = "hero_bum_time_bank", contentType = "hero") {
                TodayHeroCard(
                    bank = state.timeBank,
                    curbox = state.curbox,
                    selectedFocusGroupId = state.selectedFocusGroupId,
                    onSelectFocusGroup = viewModel::selectFocusGroup,
                    onOpenBumTimeBank = onOpenBumTimeBank,
                    onOpenFocusDial = onOpenFocusDial,
                    onEarlyRelock = viewModel::earlyRelockAndRefund,
                    onStopFocus = viewModel::stopFocusIfExitable,
                    onSnapProof = { onOpenProofCamera(state.frogTask) },
                    onOpenSetupWizard = onOpenSetupWizard,
                )
            }

            item(key = "earn_right_now", contentType = "earn") {
                HabitatSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("home_earn_now_card")) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("EARN BUM TIME RIGHT NOW", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EarnChip("Snap Proof +${state.settings.proofQuickMinutes}m", onClick = { onOpenProofCamera(state.frogTask) })
                            EarnChip("Focus Dial", onClick = onOpenFocusDial)
                            EarnChip("Proof Vault (${state.savedProofCount})", onClick = onOpenProofsTab)
                            if (state.pendingProofCount > 0) EarnChip("Retry (${state.pendingProofCount})", onClick = onOpenProofsTab)
                        }
                    }
                }
            }

            item(key = "eat_frog", contentType = "frog") {
                EatTheFrogCard(
                    frog = state.frogTask,
                    onSnapProof = { onOpenProofCamera(it) },
                    onStartFocus = onOpenFocusDial,
                    onComplete = viewModel::completeTask,
                    onOpenTasks = onOpenTasksTab,
                )
            }

            item(key = "up_next", contentType = "up_next") {
                TodayUpNextCard(
                    tasks = state.upNextTasks,
                    activeCount = state.activeTaskCount,
                    onOpenTasks = onOpenTasksTab,
                    onSnapProof = { onOpenProofCamera(it) },
                )
            }

            item(key = "bottom_space", contentType = "spacer") { Spacer(Modifier.height(8.dp)) }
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}
