package com.habitat.companion.v4.feature.focus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusPhase

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HardFocusLockCard(
    state: FocusUiState,
    onSelectGroup: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onTogglePomodoro: (Boolean) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onStartFocus: () -> Unit,
    onStopFocus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = state.curbox.focusState
    val selectedGroup = state.curbox.focusGroups.firstOrNull { it.id == state.selectedFocusGroupId }
    val activeGroup = state.curbox.focusGroups.firstOrNull { it.id == focus.groupId }
    val isPomodoroCapable = CurboxCommandGuard.supportsPomodoroAndDetails(state.curbox.connection.apiVersion)

    HabitatSurfaceCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Lane 2 — Hard Focus Lock", style = MaterialTheme.typography.titleMedium)
        }

        if (focus.active) {
            Spacer(Modifier.height(10.dp))
            val phaseLabel = when (focus.focusPhase) {
                CurboxFocusPhase.BREAK -> "POMODORO BREAK (not blocking)"
                CurboxFocusPhase.FOCUS -> "POMODORO FOCUS (blocking)"
                CurboxFocusPhase.NONE -> "ACTIVE FOCUS"
            }
            Text(phaseLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                text = "${focus.remainingMinutes}m left • ${focus.groupName.ifBlank { focus.groupId }}",
                style = MaterialTheme.typography.headlineMedium.tabular(),
            )
            if (activeGroup?.exitable == true) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onStopFocus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_stop_button"),
                ) {
                    Text("Stop Exitable Session")
                }
            } else {
                Text(
                    "Unbreakable until timer ends (exitable = false). STOP_FOCUS hidden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Focus Group (FOCUS_GROUPS only)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.curbox.focusGroups.isEmpty()) {
            Text(
                "No Focus Groups found yet. Create one inside Curbox.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.curbox.focusGroups.forEach { g ->
                    FilterChip(
                        selected = g.id == state.selectedFocusGroupId,
                        onClick = { onSelectGroup(g.id) },
                        label = {
                            Text(if (g.exitable) g.name else "${g.name} (Hard)")
                        },
                    )
                }
            }
            if (selectedGroup != null && !selectedGroup.exitable) {
                Text(
                    "Warning: Unbreakable until timer ends (exitable = false).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 25, 45, 60, 90).forEach { mins ->
                FilterChip(
                    selected = state.selectedDurationMinutes == mins,
                    onClick = { onSelectDuration(mins) },
                    label = { Text("${mins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                )
            }
        }

        if (isPomodoroCapable) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pomodoro Cycle (v7+)", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${state.pomodoroRounds} rounds • ${state.pomodoroBreakMinutes}m breaks",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = state.pomodoroEnabled, onCheckedChange = onTogglePomodoro)
            }
            if (state.pomodoroEnabled) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 4, 6, 8, 12).forEach { r ->
                        FilterChip(
                            selected = state.pomodoroRounds == r,
                            onClick = { onSelectRounds(r) },
                            label = { Text("$r rds", style = MaterialTheme.typography.labelLarge.tabular()) },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            enabled = state.curbox.connection.isGranted && state.curbox.focusGroups.isNotEmpty(),
            onClick = onStartFocus,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("focus_start_button"),
        ) {
            Text("START_FOCUS (${state.selectedDurationMinutes}m)")
        }
    }
}

@Composable
internal fun StatsAndTamperWatchCard(
    state: FocusUiState,
    onSnapshotBaselines: () -> Unit,
    onToggleHistory: () -> Unit,
    onDismissAlert: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    HabitatSurfaceCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Stats & Tamper Watch", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        val screenText = state.curbox.screenTimeTodayMinutes?.let { "${it}m" } ?: "—"
        val reelsText = state.curbox.reelsToday?.toString() ?: "—"
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                Text("Screen time today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(screenText, style = MaterialTheme.typography.headlineMedium.tabular())
            }
            Column {
                Text("Reels today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(reelsText, style = MaterialTheme.typography.headlineMedium.tabular())
            }
        }

        Spacer(Modifier.height(10.dp))
        if (state.tamperAlerts.isNotEmpty()) {
            state.tamperAlerts.forEach { alert ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(alert.callout, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(alert.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { onDismissAlert(alert.id) }) {
                            Text("Acknowledge")
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = state.curbox.connection.isGranted,
                onClick = onSnapshotBaselines,
                modifier = Modifier
                    .weight(1f)
                    .testTag("focus_snapshot_baselines"),
            ) {
                Text("Snapshot Baselines (${state.curbox.baselineCount})")
            }
        }
        Text(
            "Focus groups use exact SHA-256 package/website hashing (v7+). Standalone blocker/keyword/grayscale groups track counts and active state only.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (state.curbox.usageHistory.isNotEmpty()) {
            TextButton(onClick = onToggleHistory) {
                Text(if (state.historyExpanded) "Hide 28-Day History" else "Show 28-Day History (${state.curbox.usageHistory.size}d)")
            }
            AnimatedVisibility(visible = state.historyExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.curbox.usageHistory.take(14).forEach { day ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(day.date, style = MaterialTheme.typography.bodySmall.tabular())
                            Text(
                                "${day.screenTimeMs / 60_000L}m",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}
