package com.habitat.companion.v4.feature.focus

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.timebank.EarlyRelockCalculator

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CurboxConnectionCard(
    state: FocusUiState,
    onSelectPackage: (String) -> Unit,
    onRequestAccess: (String) -> Unit,
    onReconnect: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val conn = state.curbox.connection
    val statusText = when (conn.status) {
        CurboxConnectionStatus.NOT_INSTALLED -> "Not Installed"
        CurboxConnectionStatus.PICK_INSTALLATION -> "Pick Installation"
        CurboxConnectionStatus.CONNECTING -> "Connecting..."
        CurboxConnectionStatus.PERMISSION_NEEDED -> "Permission Needed"
        CurboxConnectionStatus.CONNECTED -> "Connected v${conn.apiVersion}"
        CurboxConnectionStatus.BINDER_DIED -> "Binder Died — Reconnect"
    }

    HabitatSurfaceCard(modifier = modifier, useContainerHigh = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Curbox Option C", style = MaterialTheme.typography.titleMedium)
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("focus_refresh_button")) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Curbox")
            }
        }

        Spacer(Modifier.height(8.dp))
        conn.selectedPackage?.let { pkg ->
            Text(
                "Pinned package: $pkg",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        conn.statusNote?.let { note ->
            Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (conn.installations.size > 1 || conn.status == CurboxConnectionStatus.PICK_INSTALLATION) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                conn.installations.forEach { install ->
                    FilterChip(
                        selected = conn.selectedPackage == install.packageName,
                        onClick = { onSelectPackage(install.packageName) },
                        label = { Text("${install.label} (${install.packageName})") },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (conn.status == CurboxConnectionStatus.PERMISSION_NEEDED && conn.selectedPackage != null) {
                Button(
                    onClick = { onRequestAccess(conn.selectedPackage) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("focus_request_access_button"),
                ) {
                    Text("Request Curbox Access")
                }
            } else {
                OutlinedButton(
                    onClick = onReconnect,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("focus_reconnect_button"),
                ) {
                    Text(if (conn.status == CurboxConnectionStatus.BINDER_DIED) "Reconnect" else "Discover / Bind")
                }
            }
        }

        Spacer(Modifier.height(10.dp))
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
                Icon(
                    Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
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

@Composable
internal fun TimeBankGatekeeperCard(
    state: FocusUiState,
    onRegister: () -> Unit,
    onRemove: () -> Unit,
    onOpenFrictionSheet: () -> Unit,
    onDevCredit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = state.timeBank.activeSession
    val canRegister = state.curbox.connection.isGranted &&
        CurboxCommandGuard.supportsUnlockConditions(state.curbox.connection.apiVersion)

    HabitatSurfaceCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.LockClock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Lane 1 — Time Bank Gatekeeper", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "${state.timeBank.balanceMinutes}m",
            style = MaterialTheme.typography.headlineLarge.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Earned today: +${state.timeBank.earnedTodayMinutes}m • Spent: -${state.timeBank.spentTodayMinutes}m",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (active != null) {
            val refundPreview = EarlyRelockCalculator.unusedWholeMinutes(active, System.currentTimeMillis())
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Active unlock: ${active.plannedMinutes}m session • Early re-lock refunds +${refundPreview}m",
                style = MaterialTheme.typography.labelLarge.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onOpenFrictionSheet,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_early_relock_button"),
            ) {
                Text("Early Re-Lock & Refund (+${refundPreview}m)")
            }
        } else {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenFrictionSheet,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("focus_open_friction_gate"),
            ) {
                Text("Open Blunt Friction Gate")
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = canRegister,
                onClick = onRegister,
                modifier = Modifier
                    .weight(1f)
                    .testTag("focus_register_condition"),
            ) {
                Text(if (state.curbox.unlockConditionRegistered) "Re-Verify ID" else "Register ID")
            }
            OutlinedButton(
                enabled = canRegister,
                onClick = onRemove,
                modifier = Modifier
                    .weight(1f)
                    .testTag("focus_remove_condition"),
            ) {
                Text("Remove")
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "ID: ${state.settings.curboxUnlockConditionId} (${if (state.curbox.unlockConditionRegistered) "Registered" else "Not registered"})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "1. Curbox -> Warning Screen Configuration\n2. Choose Require effort to unlock -> Require another app\n3. Pick Habitat Time Bank (keeps blockers honest).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onDevCredit,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("focus_dev_credit_button"),
        ) {
            Text("Dev Test: +10m (MANUAL_ADJUSTMENT_DEV)")
        }
    }
}
