package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.ModuleRegistry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MotionAndChromeCard(
    config: HabitatThemeConfig,
    onMotionScale: (Float) -> Unit,
    onSimpleMode: (Boolean) -> Unit,
    onNavBarStyle: (HabitatNavBarStyle) -> Unit,
    onCelebrationStyle: (CelebrationStyle) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onPreviewCelebration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    HabitatSurfaceCard(modifier = modifier) {
        Text("Motion, Chrome & Feedback", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text("Motion Scale", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_MOTION_SCALES.forEach { scale ->
                val label = if (scale == 0f) "0x" else "${scale}x"
                FilterChip(
                    selected = kotlin.math.abs(config.motionScale - scale) < 0.01f,
                    onClick = { onMotionScale(scale) },
                    modifier = Modifier.testTag("setting_motion_$label"),
                    label = { Text(label, style = MaterialTheme.typography.labelLarge.tabular()) },
                )
            }
        }
        SettingSwitchRow(
            title = "Simple Mode",
            subtitle = "Collapses expressive springs to instant snap().",
            checked = config.simpleMode,
            onCheckedChange = onSimpleMode,
            testTag = "setting_simple_mode",
        )
        SettingSwitchRow(
            title = "Haptics",
            subtitle = "Subtle snap ticks on navigation & Easter egg.",
            checked = config.hapticsEnabled,
            onCheckedChange = onHaptics,
            testTag = "setting_haptics",
        )
        Spacer(Modifier.height(4.dp))
        Text("Phone Nav Bar Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatNavBarStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.navBarStyle == style,
                    onClick = { onNavBarStyle(style) },
                    modifier = Modifier.testTag("setting_nav_${style.name.lowercase()}"),
                    label = { Text(style.label) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Celebration Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CelebrationStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.celebrationStyle == style,
                    onClick = { onCelebrationStyle(style) },
                    modifier = Modifier.testTag("setting_celebration_${style.name.lowercase()}"),
                    label = { Text(style.label) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                hapticSnap()
                onPreviewCelebration()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setting_preview_celebration"),
        ) {
            Text("Preview Celebration")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EconomyModulesAndBackupCard(
    settings: AppSettings,
    onEconomyMode: (EconomyMode) -> Unit,
    onToggleModule: (ModuleId, Boolean) -> Unit,
    onOpenBackupSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HabitatSurfaceCard(modifier = modifier) {
        Text("Economy & Backup", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EconomyMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.economyMode == mode,
                    onClick = { onEconomyMode(mode) },
                    modifier = Modifier.testTag("setting_economy_${mode.name.lowercase()}"),
                    label = { Text(mode.label) },
                )
            }
        }
        Text(
            text = settings.economyMode.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenBackupSheet,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("setting_open_backup"),
        ) {
            Text("Export / Import Settings JSON")
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))
        Text("Module Registry Toggles", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Single source of truth. Upcoming slices remain inactive until implemented.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        ModuleRegistry.all.forEachIndexed { idx, spec ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            SettingSwitchRow(
                title = "${spec.title} (${spec.sliceLabel})",
                subtitle = spec.summary,
                checked = spec.id in settings.enabledModules,
                onCheckedChange = { onToggleModule(spec.id, it) },
                testTag = "setting_module_${spec.id.name.lowercase()}",
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
