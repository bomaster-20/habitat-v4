package com.habitat.companion.v4.feature.focus

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatArcGauge
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusPhase
import com.habitat.companion.v4.core.domain.timebank.EarlyRelockCalculator

/**
 * Widget #1 above the fold on Focus: Bum Time balance / live unlock or focus countdown,
 * expressive arc gauge, Pomodoro phase badge, and quick action controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusHeroCard(
    state: FocusUiState,
    onRefresh: () -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    onOpenFrictionSheet: () -> Unit,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
    onOpenIntegrations: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = state.curbox.focusState
    val unlock = state.timeBank.activeSession
    val conn = state.curbox.connection
    val activeGroup = state.curbox.focusGroups.firstOrNull { it.id == focus.groupId }
    val refundPreview = unlock?.let { EarlyRelockCalculator.unusedWholeMinutes(it, System.currentTimeMillis()) } ?: 0

    val statusText = when {
        focus.active && focus.focusPhase == CurboxFocusPhase.BREAK -> "BREAK • Not blocking"
        focus.active && focus.focusPhase == CurboxFocusPhase.FOCUS -> "FOCUS • Blocking"
        focus.active -> "HARD FOCUS ACTIVE"
        unlock != null -> "UNLOCK ACTIVE"
        conn.isGranted -> "Protected"
        conn.status == CurboxConnectionStatus.PERMISSION_NEEDED -> "Grant Access"
        else -> "Connect Curbox"
    }
    val dotColor = when {
        unlock != null -> MaterialTheme.colorScheme.error
        focus.active && focus.focusPhase == CurboxFocusPhase.BREAK -> MaterialTheme.colorScheme.tertiary
        focus.active || conn.isGranted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    val gaugeValue = when {
        focus.active -> (focus.remainingMinutes / state.selectedDurationMinutes.coerceAtLeast(1).toFloat()).coerceIn(0.06f, 1f)
        unlock != null -> (refundPreview / unlock.plannedMinutes.coerceAtLeast(1).toFloat()).coerceIn(0.06f, 1f)
        else -> (state.timeBank.balanceMinutes / 60f).coerceIn(0.06f, 1f)
    }
    val centerBig = when {
        focus.active -> "${focus.remainingMinutes}m"
        unlock != null -> "${refundPreview}m"
        else -> "${state.timeBank.balanceMinutes}m"
    }
    val centerLabel = when {
        focus.active && focus.focusPhase == CurboxFocusPhase.BREAK -> "Break left"
        focus.active -> "Focus left"
        unlock != null -> "Refundable"
        else -> "Bum Time"
    }

    HabitatSurfaceCard(modifier = modifier, useContainerHigh = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            HabitatIconButton(
                onClick = onRefresh,
                idleIcon = Icons.Outlined.Refresh,
                contentDescription = "Refresh status",
                motionKind = IconMotionKind.SPIN_SETTLE,
                modifier = Modifier.testTag("focus_refresh_button"),
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            HabitatArcGauge(
                progress = gaugeValue,
                size = 180.dp,
                strokeWidth = 14.dp,
                useErrorTint = unlock != null || (focus.active && activeGroup?.exitable == false),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = centerBig,
                        style = MaterialTheme.typography.displaySmall.tabular().copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = centerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HeroStatChip("Balance", "${state.timeBank.balanceMinutes}m")
            HeroStatChip("Earned", "+${state.timeBank.earnedTodayMinutes}m")
            HeroStatChip("Spent", "-${state.timeBank.spentTodayMinutes}m")
        }

        Spacer(Modifier.height(16.dp))

        FocusHeroActions(
            hasActiveUnlock = unlock != null,
            focusActive = focus.active,
            activeGroupExitable = activeGroup?.exitable == true,
            curboxGranted = conn.isGranted,
            hasFocusGroups = state.curbox.focusGroups.isNotEmpty(),
            refundPreview = refundPreview,
            focusRemainingMinutes = focus.remainingMinutes,
            selectedDurationMinutes = state.selectedDurationMinutes,
            onOpenFrictionSheet = onOpenFrictionSheet,
            onStopFocus = onStopFocus,
            onStartFocus = onStartFocus,
            onOpenIntegrations = onOpenIntegrations,
            onOpenSubmitProof = onOpenSubmitProof,
            onOpenProofGallery = onOpenProofGallery,
        )
    }
}
