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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.PlayArrow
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FocusLauncherCard(
    state: FocusUiState,
    onSelectGroup: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onTogglePomodoro: (Boolean) -> Unit,
    onSelectRounds: (Int) -> Unit,
    onStartFocus: () -> Unit,
    onOpenIntegrations: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedGroup = state.curbox.focusGroups.firstOrNull { it.id == state.selectedFocusGroupId }
    val isPomodoroCapable = CurboxCommandGuard.supportsPomodoroAndDetails(state.curbox.connection.apiVersion)

    HabitatSurfaceCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Quick Focus Launcher", style = MaterialTheme.typography.titleMedium)
            }
            if (!state.curbox.connection.isGranted) {
                TextButton(onClick = onOpenIntegrations) {
                    Text("Setup")
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Focus group", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (state.curbox.focusGroups.isEmpty()) {
            Text(
                "Connect Curbox in Settings and create at least one Focus Group inside Curbox.",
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
                    "Unbreakable until timer ends (exitable = false).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Duration", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pomodoro Cycle", style = MaterialTheme.typography.bodyMedium)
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
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("focus_start_button"),
        ) {
            Text("Start ${state.selectedDurationMinutes}m Focus")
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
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

        OutlinedButton(
            enabled = state.curbox.connection.isGranted,
            onClick = onSnapshotBaselines,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("focus_snapshot_baselines"),
        ) {
            Text("Snapshot Baselines (${state.curbox.baselineCount})")
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Focus groups use exact SHA-256 hashing. Standalone groups track counts and active state only.",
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
