package com.habitat.companion.v4.feature.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.habitatHitImpact
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusPhase
import com.habitat.companion.v4.core.domain.model.ModuleRegistry
import com.habitat.companion.v4.core.domain.model.ModuleSpec

@Composable
internal fun GreetingHeroCard(state: TodayUiState, onBadgeTap: () -> Unit) {
    HabitatSurfaceCard(useContainerHigh = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (state.greeting.isMidnightOil) "02:00–05:00" else "SLICE 3 • M1 LIVE",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = state.greeting.headline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = state.greeting.subtext,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .habitatHitImpact(state.badgeTapCount + state.celebrationTrigger)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(onClick = onBadgeTap)
                    .testTag("today_habitat_badge"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_habitat_badge),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        AnimatedVisibility(
            visible = state.secretReaction != null,
            enter = fadeIn(HabitatExpressiveMotion.effectsFast()),
            exit = fadeOut(HabitatExpressiveMotion.effectsFast()),
        ) {
            state.secretReaction?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp).testTag("today_secret_reaction"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageSpineCard(state: TodayUiState, onOpenFocus: () -> Unit) {
    val focus = state.curbox.focusState
    val unlock = state.timeBank.activeSession
    val statusPill = when {
        focus.active && focus.focusPhase == CurboxFocusPhase.BREAK -> "Pomodoro Break (${focus.remainingMinutes}m)"
        focus.active -> "Focus Active (${focus.remainingMinutes}m)"
        unlock != null -> "Unlock Active (${unlock.plannedMinutes}m)"
        state.curbox.connection.isGranted -> "Curbox v${state.curbox.connection.apiVersion}"
        else -> "Connect Curbox"
    }
    HabitatSurfaceCard(onClick = onOpenFocus) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.LockClock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text("Time Bank & Curbox", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column {
                Text("Balance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${state.timeBank.balanceMinutes}m", style = MaterialTheme.typography.headlineMedium.tabular())
            }
            Column {
                Text("Screen time", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(state.curbox.screenTimeTodayMinutes?.let { "${it}m" } ?: "—", style = MaterialTheme.typography.headlineMedium.tabular())
            }
            Column {
                Text("Reels", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(state.curbox.reelsToday?.toString() ?: "—", style = MaterialTheme.typography.headlineMedium.tabular())
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip(onClick = onOpenFocus, label = { Text(statusPill, style = MaterialTheme.typography.labelLarge.tabular()) })
            AssistChip(onClick = onOpenFocus, label = { Text("Room v4 • habitat.db", style = MaterialTheme.typography.labelSmall.tabular()) })
        }
    }
}

@Composable
internal fun ProofVaultQuickCard(
    state: TodayUiState,
    onOpenSubmitProof: () -> Unit,
    onOpenProofGallery: () -> Unit,
    onOpenWrapped: () -> Unit,
) {
    HabitatSurfaceCard {
        Text("Proofs & Wrapped", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "${state.savedProofCount} saved • ${state.pendingProofCount} pending retry • ${state.settings.proofStrictness.label} bar",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenSubmitProof,
                modifier = Modifier.weight(1f).testTag("today_open_submit_proof"),
            ) { Text("Verify Proof") }
            OutlinedButton(
                onClick = onOpenProofGallery,
                modifier = Modifier.weight(1f).testTag("today_open_proof_gallery"),
            ) { Text("Vault") }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = onOpenWrapped,
            modifier = Modifier.fillMaxWidth().testTag("today_open_wrapped"),
        ) { Text("Open Habitat Wrapped") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SummaryChipsCard(state: TodayUiState, onOpenSettings: () -> Unit) {
    val t = state.settings.themeConfig
    val weekendLabel = state.settings.weekendDays.joinToString("–") { it.shortLabel }
    HabitatSurfaceCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Active Setup", style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("today_open_settings_button")) {
                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.nav_settings))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AssistChip(onClick = onOpenSettings, label = { Text(t.baseMode.label) })
            AssistChip(onClick = onOpenSettings, label = { Text(t.colorScope.label) })
            AssistChip(onClick = onOpenSettings, label = { Text(t.presetId.label) })
            AssistChip(onClick = onOpenSettings, label = { Text("Economy: ${state.settings.economyMode.label}") })
            AssistChip(onClick = onOpenSettings, label = { Text("Weekend: $weekendLabel") })
            AssistChip(onClick = onOpenSettings, label = { Text("${t.motionScale}x", style = MaterialTheme.typography.labelLarge.tabular()) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ModuleRegistryCard(state: TodayUiState, onSelect: (ModuleSpec) -> Unit) {
    HabitatSurfaceCard {
        Text("Module Registry", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Single source of truth for vertical slices. Tap any chip for honest status.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ModuleRegistry.all.forEach { spec ->
                val enabled = spec.id in state.settings.enabledModules
                FilterChip(
                    selected = enabled,
                    onClick = { onSelect(spec) },
                    modifier = Modifier.testTag("today_module_chip_${spec.id.name.lowercase()}"),
                    label = { Text("${spec.title} • ${spec.sliceLabel}") },
                    leadingIcon = if (enabled) {
                        { Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModuleInfoBottomSheet(
    spec: ModuleSpec,
    enabled: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(spec.title, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close_sheet))
                }
            }
            Text("${spec.sliceLabel} • Default toggle: ${if (enabled) "ON" else "OFF"}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(spec.summary, style = MaterialTheme.typography.bodyLarge)
            Text(spec.requiresPermissionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().testTag("module_sheet_open_settings")) {
                Text("Manage Toggle in Settings")
            }
        }
    }
}
