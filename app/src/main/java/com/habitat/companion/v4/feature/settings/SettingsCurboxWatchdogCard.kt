package com.habitat.companion.v4.feature.settings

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
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicyEngine
import com.habitat.companion.v4.core.domain.friction.FrictionDirection
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry

/**
 * Section 3 of the Curbox Control Center:
 * - Integrity Watchdog baseline summary (X apps · Y sites · OK or exact drift details)
 * - 1-tap Restore Group (API v7+ non-weakening union)
 * - Re-Snapshot Baseline guarded by monotonic 30s Friction Gate when baseline already exists
 * - Watched-app selector for Option 3 USAGE_HISTORY diffing
 * - Real Teeth policy toggle (Standard | Strict) with live next-rollover countdown
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsCurboxWatchdogCard(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    val snap = state.curbox
    val report = snap.integrityReport
    val frictionGate = LocalFrictionGate.current
    val settings = state.settings
    val policies = remember { RealTeethPolicy.entries }

    val availableApps = remember(snap.usageHistory) {
        snap.usageHistory.firstOrNull()?.apps
            ?.distinctBy { it.packageName }
            ?.sortedByDescending { it.ms }
            ?.take(10)
            .orEmpty()
    }

    HabitatSurfaceCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Watchdog & Real Teeth", style = MaterialTheme.typography.titleMedium)
            Text(
                text = report.status,
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = if (report.hasTamper) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (report.status == "UNCONFIGURED") {
                "No baseline snapshot yet. Capture one after setting up Curbox groups."
            } else {
                "${report.totalAppsWatched} apps · ${report.totalSitesWatched} sites · ${report.findings.size} finding(s)"
            },
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (report.findings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            report.findings.forEach { finding ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(finding.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        if (finding.canAutoRestore) {
                            OutlinedButton(
                                onClick = { viewModel.modules.restoreFocusGroup(finding.groupId) },
                                shape = CircleShape,
                                modifier = Modifier.testTag("curbox_restore_group_${finding.groupId}"),
                            ) { Text("Restore Group") }
                        }
                    }
                }
            }
        }

        if (settings.curboxMode == CurboxMode.UNLOCK_PROVIDER && snap.appBlockerGroups.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Watched App Blocker Group (count-only API)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                snap.appBlockerGroups.forEach { g ->
                    FilterChip(
                        selected = settings.watchedAppBlockerGroupId == g.id,
                        onClick = { viewModel.modules.setWatchedAppBlockerGroupId(g.id) },
                        label = { Text("${g.name} (${g.itemCount})") },
                    )
                }
            }
        }

        if (availableApps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Watched apps for unapproved usage check (tolerance ${settings.usageToleranceMinutes}m)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                availableApps.forEach { app ->
                    val watched = app.packageName in snap.watchedPackages
                    FilterChip(
                        selected = watched,
                        onClick = {
                            val next = if (watched) snap.watchedPackages - app.packageName else snap.watchedPackages + app.packageName
                            viewModel.modules.setWatchedPackages(next)
                        },
                        label = { Text(app.label.ifBlank { app.packageName.substringAfterLast('.') }) },
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            enabled = snap.connection.isGranted,
            onClick = {
                if (snap.baselineCount > 0 && frictionGate != null) {
                    frictionGate.request(
                        ruleId = FrictionRuleRegistry.LOCKDOWN_POLICY,
                        direction = FrictionDirection.LOOSENING,
                        beforeValue = "${snap.baselineCount} baseline(s)",
                        afterValue = "Overwrite baseline",
                        titleOverride = "Re-snapshot Curbox baseline",
                    ) { viewModel.modules.snapshotCurboxBaselines() }
                } else {
                    viewModel.modules.snapshotCurboxBaselines()
                }
            },
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().testTag("settings_curbox_snapshot_baseline"),
        ) { Text(if (snap.baselineCount > 0) "Snapshot Baseline (30s Gate)" else "Snapshot Baseline") }

        Spacer(Modifier.height(10.dp))
        Text("Real Teeth Policy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        HabitatLiquidButtonGroup(
            options = policies.map { it.label },
            selectedIndex = policies.indexOf(settings.realTeethPolicy).coerceAtLeast(0),
            onSelect = { idx ->
                val target = policies[idx]
                if (target == RealTeethPolicy.STANDARD && settings.realTeethPolicy == RealTeethPolicy.STRICT && frictionGate != null) {
                    frictionGate.request(
                        ruleId = FrictionRuleRegistry.FRICTION_POLICY,
                        direction = FrictionDirection.LOOSENING,
                        beforeValue = "Strict (active)",
                        afterValue = "Standard (at ${settings.rolloverHour.toString().padStart(2, '0')}:00)",
                        titleOverride = "Queue switch to Standard",
                    ) { viewModel.modules.requestRealTeethPolicy(target) }
                } else {
                    viewModel.modules.requestRealTeethPolicy(target)
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("settings_curbox_real_teeth_group"),
        )
        Text(settings.realTeethPolicy.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (settings.pendingRealTeethPolicy != null && settings.pendingRealTeethEffectiveAtMs > 0L) {
            val countdown = RealTeethPolicyEngine.formatRolloverCountdown(settings.pendingRealTeethEffectiveAtMs, System.currentTimeMillis())
            Text(
                "Queued: ${settings.pendingRealTeethPolicy.label} starts in $countdown (staying Strict until then).",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Tip: Match Curbox's delay inside Curbox -> Reducers -> Advanced -> Tamper protection -> \"When should a looser rule start?\".",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
// slice-a-sync
