package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.habitatBoatTilt
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary

/** Home Hero Card obeying Studio-selected HeroCardPreset + Boat-Tilt (zero switchers on Home). */
@Composable
internal fun TodayHeroCard(
    bank: TimeBankSummary,
    curbox: CurboxSnapshot,
    selectedFocusGroupId: String?,
    onSelectFocusGroup: (String) -> Unit,
    onOpenBumTimeBank: () -> Unit,
    onOpenFocusDial: () -> Unit,
    onEarlyRelock: () -> Unit,
    onStopFocus: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenSetupWizard: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    var groupMenuOpen by remember { mutableStateOf(false) }
    val focusState = curbox.focusState
    val focusActive = focusState.active
    val activeGroup = curbox.focusGroups.firstOrNull { it.id == focusState.groupId }
    val selectedGroup = curbox.focusGroups.firstOrNull { it.id == selectedFocusGroupId } ?: curbox.focusGroups.firstOrNull()
    val focusEndsAt = focusState.endsAtEpochMs.takeIf { it > 0L }

    HabitatSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .habitatBoatTilt(strengthOverride = tokens.boatTiltStrength)
            .testTag("home_bum_time_hero"),
        useContainerHigh = true,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.Lock, contentDescription = null, tint = cs.primary, motionKind = IconMotionKind.PULSE_LOCK, passiveKey = focusActive, iconSize = 14.dp)
                    Text("BUM TIME BANK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp), color = cs.primary)
                }
                Surface(
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenBumTimeBank).testTag("home_exchange_chip"),
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh,
                    border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HabitatMorphIcon(idleIcon = Icons.Outlined.SwapHoriz, contentDescription = null, tint = cs.onSurface, iconSize = 14.dp)
                        Text("Exchange", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            when (tokens.heroCardPreset) {
                HeroCardPreset.LIVING_VAULT_ARC -> HeroLivingVaultArcContent(bank, onOpenBumTimeBank)
                HeroCardPreset.EDITORIAL_SERIF_TICKET -> HeroEditorialSerifTicketContent(bank, onOpenBumTimeBank)
                HeroCardPreset.COMPACT_SPLIT_BENTO -> HeroCompactSplitBentoContent(bank, onOpenBumTimeBank)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = cs.surfaceContainerLow,
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.65f)),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        val localUnlockEndsAt = curbox.activeUnlockEndsAtMs.takeIf { it > 0L }
                        val isBlocking = CurboxDualModeEngine.isActuallyBlocking(focusState)
                        val isBreakPhase = focusActive && !isBlocking
                        Text(
                            when {
                                curbox.integrityReport.hasTamper -> "Tamper Detected · Watchdog Alert"
                                isBreakPhase -> "Pomodoro Break · ${focusState.groupName.ifBlank { "Curbox" }} (unblocked)"
                                isBlocking -> "Focus Active · ${focusState.groupName.ifBlank { "Curbox" }}"
                                localUnlockEndsAt != null || bank.activeSession != null -> "Unlocked · Bum Time running"
                                curbox.connection.status == CurboxConnectionStatus.CONNECTED -> "Curbox Ready · ${selectedGroup?.name ?: "Pick group"}"
                                else -> "Curbox Not Linked"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (curbox.integrityReport.hasTamper) cs.error else cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val endsAt = if (focusActive) focusEndsAt else (localUnlockEndsAt ?: bank.activeSession?.endsAtEpochMs)
                        if (endsAt != null) {
                            LiveCountdownText(endsAtEpochMs = endsAt, prefix = "Ends in ", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        } else {
                            Text(
                                if (curbox.focusGroups.isNotEmpty()) "Tap group to switch · ${CurboxDualModeEngine.focusPhaseLabel(focusState)}"
                                else "Tap Setup Wizard to link Curbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box {
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable { if (curbox.focusGroups.isNotEmpty()) groupMenuOpen = true else onOpenSetupWizard() },
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                        ) {
                            Text(selectedGroup?.name?.take(12) ?: "Link", style = MaterialTheme.typography.labelSmall, color = cs.primary, maxLines = 1, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                        DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                            curbox.focusGroups.forEach { g -> DropdownMenuItem(text = { Text(g.name) }, onClick = { onSelectFocusGroup(g.id); groupMenuOpen = false }) }
                        }
                    }
                }
            }

            if (bank.activeSession != null) {
                HabitatLiquidButton(onClick = onEarlyRelock, modifier = Modifier.fillMaxWidth().testTag("home_early_relock_btn")) { Text("Early Re-Lock & Refund Unused", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            } else if (focusActive && activeGroup?.exitable == true) {
                HabitatLiquidButton(onClick = onStopFocus, modifier = Modifier.fillMaxWidth().testTag("home_stop_focus_btn")) { Text("Stop Exitable Focus", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
            } else {
                HabitatLiquidButton(onClick = onOpenFocusDial, modifier = Modifier.fillMaxWidth().testTag("home_start_focus_btn")) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.PlayArrow, contentDescription = null, tint = cs.onPrimary, iconSize = 18.dp)
                    Text("Start Focus · 25m", maxLines = 1, softWrap = false)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitatLiquidButton(onClick = onOpenBumTimeBank, outlined = true, modifier = Modifier.weight(1f).testTag("home_use_bum_time_btn")) { Text("Use Bum", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) }
                HabitatLiquidButton(onClick = onOpenTasksTab, tonal = true, modifier = Modifier.weight(1f).testTag("home_finish_tasks_btn")) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.TaskAlt, contentDescription = null, tint = cs.onSecondaryContainer, iconSize = 16.dp)
                    Text("Finish Tasks", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
