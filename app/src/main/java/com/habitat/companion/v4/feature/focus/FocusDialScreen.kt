package com.habitat.companion.v4.feature.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.copy.PersonalityCopy
import com.habitat.companion.v4.core.domain.focus.FocusDialMath

/**
 * Full-screen morphing Focus Dial (default 5..90m, configurable cap/ticks),
 * connected quick chips, squircle group chip, Pomodoro stepper, wavy Earn preview,
 * and single-line Lock In CTA with lock morph trigger.
 */
@Composable
fun FocusDialScreen(
    viewModel: FocusViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val copy = remember(state.settings.personality) { PersonalityCopy.forTone(state.settings.personality) }
    var groupMenuOpen by remember { mutableStateOf(false) }
    var lockTrigger by remember { mutableIntStateOf(0) }
    val cap = state.settings.dialCapMinutes
    val tickStep = state.settings.dialTickStepMinutes
    val selectedMinutes = state.selectedDurationMinutes.coerceIn(FocusDialMath.MIN_MINUTES, cap)
    val earnPreview = remember(selectedMinutes) { FocusDialMath.estimateEarnMinutes(selectedMinutes) }
    val quickChips = remember(cap) { FocusDialMath.quickChipsForCap(cap) }

    val focusState = state.curbox.focusState
    val focusActive = focusState.active
    val activeGroup = state.curbox.focusGroups.firstOrNull { it.id == focusState.groupId }
    val selectedGroup = state.curbox.focusGroups.firstOrNull { it.id == state.selectedFocusGroupId }
        ?: state.curbox.focusGroups.firstOrNull()
    val focusEndsAt = focusState.endsAtEpochMs.takeIf { it > 0L }

    Box(modifier = modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = tokens.screenHorizontalPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HabitatIconButton(
                    onClick = onBack,
                    idleIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    motionKind = IconMotionKind.ARROW_NUDGE,
                    forwardArrow = false,
                    modifier = Modifier.testTag("focus_dial_back"),
                )
                Text("Focus Dial", style = MaterialTheme.typography.titleLarge)
                Box {
                    Surface(
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { if (state.curbox.focusGroups.isNotEmpty()) groupMenuOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            selectedGroup?.name?.take(12) ?: "No group",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                        state.curbox.focusGroups.forEach { g ->
                            DropdownMenuItem(text = { Text(g.name) }, onClick = { viewModel.selectFocusGroup(g.id); groupMenuOpen = false })
                        }
                    }
                }
            }

            if (focusActive && focusEndsAt != null) {
                HabitatSurfaceCard(modifier = Modifier.fillMaxWidth(), useContainerHigh = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "LOCKED IN · ${focusState.groupName.ifBlank { "CURBOX" }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.9.sp),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        LiveCountdownText(
                            endsAtEpochMs = focusEndsAt,
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 48.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        HabitatProgressBar(progress = 0.6f, height = 8.dp)
                        if (activeGroup?.exitable == true) {
                            OutlinedButton(onClick = viewModel::stopFocusIfExitable, modifier = Modifier.fillMaxWidth()) {
                                Text("Stop Exitable Session", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Text("Unbreakable lock active — wait until timer completes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        FocusDialMath.formatDurationLabel(selectedMinutes),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("focus_dial_duration_text"),
                    )
                    Text(
                        if (state.pomodoroEnabled) "${state.pomodoroRounds} rounds · ${state.pomodoroBreakMinutes}m break"
                        else "Drag arc · haptic tick every ${tickStep}m · max ${cap}m",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    HabitatWigglyDialCanvas(
                        selectedMinutes = selectedMinutes,
                        maxMinutes = cap,
                        tickStepMinutes = tickStep,
                        onMinutesChange = viewModel::selectDuration,
                        modifier = Modifier.testTag("focus_wiggly_dial"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    quickChips.forEach { mins ->
                        val selected = selectedMinutes == mins
                        Surface(
                            modifier = Modifier.clip(CircleShape).clickable { viewModel.selectDuration(mins) }.testTag("focus_chip_$mins"),
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(tokens.hairlineWidth, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                FocusDialMath.formatDurationLabel(mins),
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            HabitatSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Estimated Earn", style = MaterialTheme.typography.labelLarge)
                        Text("+${earnPreview}m Bum Time", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(), color = MaterialTheme.colorScheme.primary)
                    }
                    HabitatProgressBar(
                        progress = FocusDialMath.minutesToFraction(selectedMinutes, cap),
                        height = 8.dp,
                    )
                }
            }

            HabitatSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pomodoro Rounds", style = MaterialTheme.typography.titleMedium)
                            Text("Checks focus_phase so breaks aren't treated as locks", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.pomodoroEnabled, onCheckedChange = viewModel::setPomodoroEnabled)
                    }
                    if (state.pomodoroEnabled) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Rounds: ${state.pomodoroRounds}", style = MaterialTheme.typography.labelLarge.tabular())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { viewModel.setPomodoroRounds(state.pomodoroRounds - 1) }) { Text("−") }
                                OutlinedButton(onClick = { viewModel.setPomodoroRounds(state.pomodoroRounds + 1) }) { Text("+") }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (selectedGroup?.exitable == false) "Unbreakable Group" else "Exitable Group",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "Controlled by selected Curbox Focus Group (${selectedGroup?.name ?: "none"}).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!state.feedbackMessage.isNullOrBlank()) {
                Text(state.feedbackMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            Button(
                onClick = {
                    lockTrigger++
                    viewModel.startFocus()
                },
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("focus_lock_in_button"),
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.LockOpen,
                    activeIcon = Icons.Filled.Lock,
                    active = focusActive || lockTrigger > 0,
                    trigger = lockTrigger,
                    motionKind = IconMotionKind.PULSE_LOCK,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    contentDescription = null,
                    iconSize = 18.dp,
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(
                    copy.focusCtaLabel(selectedMinutes),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
