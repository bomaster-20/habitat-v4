package com.habitat.companion.v4.feature.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.integration.curbox.CheckRequirementActivity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Section 4 of the Curbox Control Center (collapsed by default):
 * Raw binder metadata, HOST_COMPANION toggle, focus_phase readout, last 10 wire logs,
 * quick probes, and dry-run Unlock Gate Preview (0m spent).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsCurboxDiagnosticsDrawer(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
) {
    val context = LocalContext.current
    val conn = state.curbox.connection
    val snap = state.curbox
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm:ss")

    HabitatSurfaceCard(modifier = Modifier.testTag("curbox_diagnostic_console")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpanded)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Diagnostics & Wire Logs", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (expanded) "Tap to collapse" else "pkg, apiVersion, HOST_COMPANION, last ${snap.wireLogs.size}/10 calls",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "Collapse diagnostics" else "Expand diagnostics",
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Text(
                    "pkg=${conn.selectedPackage ?: "none"} · api=v${conn.apiVersion} · granted=${conn.isGranted} · bound=${conn.isBound} · alive=${conn.isBinderAlive}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                )
                Text(
                    "phase=${CurboxDualModeEngine.focusPhaseLabel(snap.focusState)} · unlockKeyReg=${snap.unlockConditionRegistered}",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Host Companion Service (v6+)", style = MaterialTheme.typography.bodyMedium)
                        Text("Allows Curbox to bind Habitat's companion service.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = state.settings.companionHostEnabled,
                        onCheckedChange = viewModel::setCompanionHost,
                        modifier = Modifier.testTag("settings_curbox_companion_toggle"),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { viewModel.modules.runCurboxDiagnostics("STATUS") }, shape = CircleShape) { Text("Test Status") }
                    OutlinedButton(onClick = { viewModel.modules.runCurboxDiagnostics("FOCUS_GROUPS") }, shape = CircleShape) { Text("List Groups") }
                    OutlinedButton(onClick = { viewModel.modules.runCurboxDiagnostics("UNLOCK_CONDITIONS") }, shape = CircleShape) { Text("Check Unlock Keys") }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(context, CheckRequirementActivity::class.java)
                                    .putExtra(CheckRequirementActivity.EXTRA_DRY_RUN_PREVIEW, true),
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("settings_curbox_dryrun_preview"),
                    ) { Text("Test Unlock Preview (0m)") }
                }

                Spacer(Modifier.height(2.dp))
                Text("Last 10 Wire Entries", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (snap.wireLogs.isEmpty()) {
                    Text("No Binder calls recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f), shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            snap.wireLogs.forEach { entry ->
                                val ts = Instant.ofEpochMilli(entry.timestampEpochMs).atZone(ZoneId.systemDefault()).toLocalTime().format(timeFmt)
                                val argPart = if (entry.argsSummary.isNotBlank()) "(${entry.argsSummary})" else ""
                                Text(
                                    "$ts ${entry.command}$argPart -> ${entry.response}",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
// slice-a-sync
