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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.integration.curbox.CurboxBinderClient

/**
 * Curbox Option C binding, package pinning, and unlock condition card extracted from
 * SettingsIntegrationsScreen to keep both files comfortably under 300 lines.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsIntegrationsCurboxSection(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    onLaunchCurboxPermission: (Intent) -> Unit,
) {
    val conn = state.curbox.connection
    val canRegister = conn.isGranted && CurboxCommandGuard.supportsUnlockConditions(conn.apiVersion)

    HabitatSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitatLeadingIconBadge(
                    icon = if (conn.isGranted) Icons.Outlined.Shield else Icons.Outlined.Link,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    active = conn.isGranted,
                    passiveKey = conn.status,
                    motionKind = IconMotionKind.PULSE_LOCK,
                )
                Column {
                    Text("Curbox Option C", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = when (conn.status) {
                            CurboxConnectionStatus.NOT_INSTALLED -> "Not installed"
                            CurboxConnectionStatus.PICK_INSTALLATION -> "Pick installation"
                            CurboxConnectionStatus.CONNECTING -> "Connecting..."
                            CurboxConnectionStatus.PERMISSION_NEEDED -> "Permission needed"
                            CurboxConnectionStatus.CONNECTED -> "Connected v${conn.apiVersion}"
                            CurboxConnectionStatus.BINDER_DIED -> "Binder died — reconnect"
                        },
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            HabitatIconButton(
                onClick = viewModel::refreshCurbox,
                idleIcon = Icons.Outlined.Refresh,
                contentDescription = "Refresh Curbox",
                motionKind = IconMotionKind.SPIN_SETTLE,
                modifier = Modifier.testTag("settings_curbox_refresh"),
            )
        }

        conn.selectedPackage?.let {
            Text("Pinned package: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        conn.statusNote?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (conn.installations.size > 1 || conn.status == CurboxConnectionStatus.PICK_INSTALLATION) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                conn.installations.forEach { install ->
                    FilterChip(
                        selected = conn.selectedPackage == install.packageName,
                        onClick = { viewModel.selectCurboxInstallation(install.packageName) },
                        label = { Text("${install.label} (${install.packageName})") },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (conn.status == CurboxConnectionStatus.PERMISSION_NEEDED && conn.selectedPackage != null) {
                Button(
                    onClick = {
                        try {
                            onLaunchCurboxPermission(
                                Intent(CurboxBinderClient.ACTION_REQUEST_PERMISSION).setPackage(conn.selectedPackage),
                            )
                        } catch (_: ActivityNotFoundException) {
                            viewModel.discoverCurbox()
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("settings_curbox_request_access"),
                ) { Text("Request Access") }
            } else {
                OutlinedButton(
                    onClick = viewModel::discoverCurbox,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("settings_curbox_discover"),
                ) { Text(if (conn.status == CurboxConnectionStatus.BINDER_DIED) "Reconnect" else "Discover / Bind") }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = canRegister,
                onClick = viewModel::registerUnlockCondition,
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("settings_curbox_register_id"),
            ) { Text(if (state.curbox.unlockConditionRegistered) "Re-Verify ID" else "Register ID") }
            OutlinedButton(
                enabled = canRegister,
                onClick = viewModel::removeUnlockCondition,
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("settings_curbox_remove_id"),
            ) { Text("Remove") }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "ID: ${state.settings.curboxUnlockConditionId} (${if (state.curbox.unlockConditionRegistered) "Registered" else "Not registered"})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "1. Curbox -> Warning Screen Configuration\n2. Choose Require effort to unlock -> Require another app\n3. Pick Habitat Time Bank.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().testTag("curbox_diagnostic_console"),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Live Diagnostic Console", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("pkg=${conn.selectedPackage ?: "none"} · granted=${conn.isGranted} · api=v${conn.apiVersion}", style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurface)
                Text("status=${conn.status.name} · unlockReg=${state.curbox.unlockConditionRegistered} · hostCompanion=${state.settings.companionHostEnabled}", style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HabitatMorphIcon(
                    idleIcon = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    motionKind = IconMotionKind.WIGGLE_BELL,
                    passiveKey = conn.status,
                    iconSize = 18.dp,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "Never add Habitat (com.habitat.companion.v4) to any Curbox blocker group.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}
