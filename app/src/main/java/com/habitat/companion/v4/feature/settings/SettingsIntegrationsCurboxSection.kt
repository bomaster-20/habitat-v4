package com.habitat.companion.v4.feature.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver
import com.habitat.companion.v4.integration.curbox.CurboxBinderClient

/**
 * Clean 4-Section Curbox Control Center (replaces the old cluttered settings wall):
 * 1. Status Hero Card (mode pill, human group name, honest badge, active countdown, 1-tap Re-Bind)
 * 2. Mode & Setup Card (Unlock Key Primary vs Focus Backup, group picker, checklist / exitable warning)
 * 3. Watchdog & Real Teeth Card ([SettingsCurboxWatchdogCard])
 * 4. Collapsed Diagnostics Drawer ([SettingsCurboxDiagnosticsDrawer])
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsIntegrationsCurboxSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onLaunchCurboxPermission: (Intent) -> Unit,
) {
    val snap = state.curbox
    val conn = snap.connection
    val settings = state.settings
    var diagExpanded by rememberSaveable { mutableStateOf(false) }

    val modes = remember { CurboxMode.entries }
    val selectedBackupGroup = remember(snap.focusGroups, settings.backupFocusGroupId) {
        snap.focusGroups.firstOrNull { it.id == settings.backupFocusGroupId }
    }
    val selectedBlockerGroup = remember(snap.appBlockerGroups, settings.watchedAppBlockerGroupId) {
        snap.appBlockerGroups.firstOrNull { it.id == settings.watchedAppBlockerGroupId }
    }
    val curboxState = remember(conn.status, conn.isGranted, conn.isBound, snap.integrityReport.hasTamper, snap.activeUnlockEndsAtMs, snap.unlockConditionRegistered, settings.curboxMode) {
        IntegrationStateResolver.resolveCurbox(
            status = conn.status,
            isGranted = conn.isGranted,
            isBound = conn.isBound,
            hasTamper = snap.integrityReport.hasTamper,
            activeUnlock = snap.activeUnlockEndsAtMs > 0L,
            unlockKeyRegistered = snap.unlockConditionRegistered,
            mode = settings.curboxMode,
        )
    }
    val canRegister = conn.isGranted && CurboxCommandGuard.supportsUnlockConditions(conn.apiVersion)
    val humanGroupLabel = when (settings.curboxMode) {
        CurboxMode.UNLOCK_PROVIDER -> selectedBlockerGroup?.name ?: "No watched group picked"
        CurboxMode.FOCUS_BACKUP -> selectedBackupGroup?.name ?: "No Focus Group picked"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section 1: Status Hero Card
        HabitatSurfaceCard(useContainerHigh = true) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    HabitatLeadingIconBadge(
                        icon = if (conn.isGranted && !snap.integrityReport.hasTamper) Icons.Outlined.Shield else Icons.Outlined.Link,
                        tint = if (snap.integrityReport.hasTamper) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                        containerColor = if (snap.integrityReport.hasTamper) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                        active = conn.isGranted,
                        passiveKey = conn.status,
                        motionKind = IconMotionKind.PULSE_LOCK,
                    )
                    Column {
                        Text(settings.curboxMode.pillLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(humanGroupLabel, style = MaterialTheme.typography.titleMedium)
                    }
                }
                ReadinessDotPill(curboxState.label, curboxState.tone, onClick = viewModel::refreshCurbox)
            }
            if (snap.activeUnlockEndsAtMs > 0L) {
                Spacer(Modifier.height(6.dp))
                LiveCountdownText(endsAtEpochMs = snap.activeUnlockEndsAtMs, prefix = "Unlocked · re-locks in ", style = MaterialTheme.typography.labelMedium.tabular(), color = MaterialTheme.colorScheme.primary)
            }
            conn.statusNote?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (conn.installations.size > 1 || conn.status == CurboxConnectionStatus.PICK_INSTALLATION) {
                Spacer(Modifier.height(8.dp))
                Text("Select Curbox build (Release vs Debug):", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    conn.installations.forEach { install ->
                        FilterChip(
                            selected = conn.selectedPackage == install.packageName,
                            onClick = { viewModel.selectCurboxInstallation(install.packageName) },
                            label = { Text(install.label) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (conn.status == CurboxConnectionStatus.PERMISSION_NEEDED && conn.selectedPackage != null) {
                    Button(
                        onClick = {
                            try {
                                onLaunchCurboxPermission(Intent(CurboxBinderClient.ACTION_REQUEST_PERMISSION).setPackage(conn.selectedPackage))
                            } catch (_: ActivityNotFoundException) {
                                viewModel.discoverCurbox()
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("settings_curbox_request_access"),
                    ) { Text("Grant Access") }
                } else {
                    OutlinedButton(
                        onClick = viewModel::discoverCurbox,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("settings_curbox_discover"),
                    ) { Text("Re-Bind") }
                }
                HabitatIconButton(
                    onClick = viewModel::refreshCurbox,
                    idleIcon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh Curbox",
                    motionKind = IconMotionKind.SPIN_SETTLE,
                    modifier = Modifier.testTag("settings_curbox_refresh"),
                )
            }
        }

        // Section 2: Mode & Setup Card
        HabitatSurfaceCard {
            Text("Mode & Setup", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            HabitatLiquidButtonGroup(
                options = modes.map { it.label },
                selectedIndex = modes.indexOf(settings.curboxMode).coerceAtLeast(0),
                onSelect = { viewModel.modules.setCurboxMode(modes[it]) },
                modifier = Modifier.fillMaxWidth().testTag("settings_curbox_mode_group"),
            )
            Spacer(Modifier.height(6.dp))
            Text(CurboxDualModeEngine.modeSummary(settings.curboxMode, selectedBackupGroup), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (settings.curboxMode == CurboxMode.UNLOCK_PROVIDER) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "1. Tap Register / Verify Key below.\n2. In Curbox, open your App Blocker group -> Warning Screen.\n3. Pick Require another app -> Habitat Time Bank (once; API cannot auto-attach).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = canRegister,
                        onClick = { if (snap.unlockConditionRegistered) viewModel.modules.verifyUnlockKey() else viewModel.registerUnlockCondition() },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("settings_curbox_register_id"),
                    ) { Text(if (snap.unlockConditionRegistered) "Verify Key" else "Register Key") }
                    OutlinedButton(
                        enabled = canRegister && snap.unlockConditionRegistered,
                        onClick = viewModel::removeUnlockCondition,
                        shape = CircleShape,
                        modifier = Modifier.testTag("settings_curbox_remove_id"),
                    ) { Text("Remove") }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "ID: ${settings.curboxUnlockConditionId} · API v${conn.apiVersion}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                snap.lastMessage?.takeIf { it.isNotBlank() }?.let { raw ->
                    val isOk = raw.endsWith("OK", ignoreCase = true) || raw.contains("verified", ignoreCase = true)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = raw,
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = if (isOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("settings_curbox_registration_status"),
                    )
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text("Backup Mode (Focus Group): keeps Change Delay on separate App Blocker rules.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                if (snap.focusGroups.isEmpty()) {
                    Text("No Focus Groups found. Create one inside Curbox first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        snap.focusGroups.forEach { group ->
                            FilterChip(
                                selected = settings.backupFocusGroupId == group.id,
                                onClick = { viewModel.modules.setBackupFocusGroupId(group.id) },
                                label = { Text("${group.name} (${group.appsCount}a·${group.websitesCount}w)") },
                            )
                        }
                    }
                }
                val exitCheck = CurboxDualModeEngine.checkFocusGroupExitable(selectedBackupGroup)
                if (!exitCheck.allowedToStop) {
                    Spacer(Modifier.height(6.dp))
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            HabitatMorphIcon(Icons.Outlined.WarningAmber, null, tint = MaterialTheme.colorScheme.onErrorContainer, motionKind = IconMotionKind.WIGGLE_BELL, iconSize = 18.dp, modifier = Modifier.size(20.dp))
                            Text(exitCheck.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Keep Habitat excluded from every Curbox blocker group.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }

        // Section 3: Integrity Watchdog & Real Teeth
        SettingsCurboxWatchdogCard(state = state, viewModel = viewModel)

        // Section 4: Collapsed Diagnostics Drawer
        SettingsCurboxDiagnosticsDrawer(
            state = state,
            viewModel = viewModel,
            expanded = diagExpanded,
            onToggleExpanded = { diagExpanded = !diagExpanded },
        )
    }
}
