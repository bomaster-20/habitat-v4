package com.habitat.companion.v4.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary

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
    onSnapProof: () -> Unit,
    onOpenSetupWizard: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    var groupMenuOpen by remember { mutableStateOf(false) }
    val focusState = curbox.focusState
    val focusActive = focusState.active
    val activeGroup = curbox.focusGroups.firstOrNull { it.id == focusState.groupId }
    val selectedGroup = curbox.focusGroups.firstOrNull { it.id == selectedFocusGroupId }
        ?: curbox.focusGroups.firstOrNull()
    val focusEndsAt = focusState.endsAtEpochMs.takeIf { it > 0L }

    HabitatSurfaceCard(modifier = Modifier.fillMaxWidth().testTag("home_bum_time_hero"), useContainerHigh = true) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HabitatMorphIcon(
                        idleIcon = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        motionKind = IconMotionKind.PULSE_LOCK,
                        passiveKey = focusActive,
                        iconSize = 14.dp,
                    )
                    Text("BUM TIME BANK", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp), color = MaterialTheme.colorScheme.primary)
                }
                Surface(
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenBumTimeBank).testTag("home_exchange_chip"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HabitatMorphIcon(idleIcon = Icons.Outlined.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, iconSize = 14.dp)
                        Text("Exchange", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${bank.balanceMinutes}",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 42.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text("min available", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 6.dp))
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        "Piggy ${bank.piggyBankMinutes}m",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Today +${bank.earnedTodayMinutes}m", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.primary)
                Text("·", color = MaterialTheme.colorScheme.outlineVariant)
                Text("-${bank.spentTodayMinutes}m spent", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (bank.expiredTodayMinutes > 0) {
                    Text("·", color = MaterialTheme.colorScheme.outlineVariant)
                    Text("${bank.expiredTodayMinutes}m exp", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.error)
                }
            }

            HabitatProgressBar(
                progress = (bank.balanceMinutes.toFloat() / 90f).coerceIn(0f, 1f),
                height = 7.dp,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            when {
                                focusActive -> "Focus Active · ${focusState.groupName.ifBlank { "Curbox" }}"
                                bank.activeSession != null -> "Unlocked · Bum Time running"
                                curbox.connection.status == CurboxConnectionStatus.CONNECTED -> "Curbox Ready · ${selectedGroup?.name ?: "Pick group"}"
                                else -> "Curbox Not Linked"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val endsAt = if (focusActive) focusEndsAt else bank.activeSession?.endsAtEpochMs
                        if (endsAt != null) {
                            LiveCountdownText(endsAtEpochMs = endsAt, prefix = "Ends in ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Text(
                                if (curbox.focusGroups.isNotEmpty()) "Tap group to switch · Option C" else "Tap Setup Wizard to link Curbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box {
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable {
                                if (curbox.focusGroups.isNotEmpty()) groupMenuOpen = true else onOpenSetupWizard()
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(
                                selectedGroup?.name?.take(12) ?: "Link",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                        DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                            curbox.focusGroups.forEach { g ->
                                DropdownMenuItem(text = { Text(g.name) }, onClick = { onSelectFocusGroup(g.id); groupMenuOpen = false })
                            }
                        }
                    }
                }
            }

            if (bank.activeSession != null) {
                Button(onClick = onEarlyRelock, modifier = Modifier.fillMaxWidth().testTag("home_early_relock_btn")) {
                    Text("Early Re-Lock & Refund Unused")
                }
            } else if (focusActive && activeGroup?.exitable == true) {
                Button(onClick = onStopFocus, modifier = Modifier.fillMaxWidth().testTag("home_stop_focus_btn")) {
                    Text("Stop Exitable Focus")
                }
            } else {
                Button(onClick = onOpenFocusDial, modifier = Modifier.fillMaxWidth().testTag("home_start_focus_btn")) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, iconSize = 18.dp)
                    Text("  Start Focus · 25m", maxLines = 1)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onOpenBumTimeBank, modifier = Modifier.weight(1f).testTag("home_use_bum_time_btn")) {
                    Text("Use Bum Time", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onSnapProof, modifier = Modifier.weight(1f).testTag("home_snap_proof_btn")) {
                    HabitatMorphIcon(idleIcon = Icons.Outlined.PhotoCamera, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, iconSize = 16.dp)
                    Text("  Snap Proof", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
