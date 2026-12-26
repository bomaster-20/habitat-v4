package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator

/**
 * Interactive Theme Studio: Live Preview Card, Canvas HSV Color Wheel, #HEX input,
 * 12 curated themes, Reroll/Lock/Undo, HarmonyStyle, ThemeRotationMode,
 * Animated Gradient controls, and Smart Auto-Hide Chrome toggle.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsThemeStudioCard(
    config: HabitatThemeConfig,
    canUndo: Boolean,
    onBaseMode: (HabitatBaseMode) -> Unit,
    onColorScope: (HabitatColorScope) -> Unit,
    onSeedHex: (String) -> Unit,
    onHarmony: (HarmonyStyle) -> Unit,
    onReroll: () -> Unit,
    onToggleLock: () -> Unit,
    onUndo: () -> Unit,
    onRotationMode: (ThemeRotationMode) -> Unit,
    onAnimatedGradient: (Boolean) -> Unit,
    onGradientIntensity: (Int) -> Unit,
    onSmartChromeAutoHide: (Boolean) -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val activeSeedHex = config.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(config.presetId)
    var hexDraft by remember(activeSeedHex) { mutableStateOf(activeSeedHex) }
    val previewPalette = remember(activeSeedHex, config.harmonyStyle, config.baseMode, tokens.isDark) {
        HabitatSeedPaletteGenerator.generate(activeSeedHex, config.harmonyStyle, config.baseMode, tokens.isDark)
    }

    HabitatSurfaceCard(useContainerHigh = true) {
        Text("Theme Studio", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        // Live preview mini card
        Surface(
            shape = RoundedCornerShape(tokens.cardCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(tokens.hairlineWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${activeSeedHex} · ${config.harmonyStyle.label}",
                        style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "Contrast ${"%.1f".format(previewPalette.primaryContrastRatio)}:1 · ${config.baseMode.label}",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Text(
                        "Sample",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Base Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatBaseMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.baseMode == mode,
                    onClick = { onBaseMode(mode) },
                    modifier = Modifier.testTag("setting_base_mode_${mode.name.lowercase()}"),
                    label = { Text(mode.label) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Color Scope", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatColorScope.entries.forEach { scope ->
                FilterChip(
                    selected = config.colorScope == scope,
                    onClick = { onColorScope(scope) },
                    modifier = Modifier.testTag("setting_color_scope_${scope.name.lowercase()}"),
                    label = { Text(scope.label) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            HsvColorWheel(
                seedHex = activeSeedHex,
                enabled = !config.themeLocked,
                onPickHex = onSeedHex,
                modifier = Modifier.size(128.dp).testTag("theme_studio_color_wheel"),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        hexDraft = raw.take(7)
                        if (HabitatSeedPaletteGenerator.parseHex(raw) != null && !config.themeLocked) {
                            onSeedHex(raw.trim().uppercase())
                        }
                    },
                    label = { Text("Seed #HEX") },
                    singleLine = true,
                    enabled = !config.themeLocked,
                    modifier = Modifier.fillMaxWidth().testTag("theme_studio_hex_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onReroll,
                        enabled = !config.themeLocked,
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).testTag("theme_studio_reroll"),
                    ) {
                        HabitatMorphIcon(idleIcon = Icons.Outlined.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, iconSize = 16.dp)
                        Spacer(Modifier.width(4.dp))
                        Text("Reroll", maxLines = 1)
                    }
                    HabitatIconButton(
                        onClick = onToggleLock,
                        idleIcon = Icons.Outlined.LockOpen,
                        activeIcon = Icons.Outlined.Lock,
                        active = config.themeLocked,
                        contentDescription = if (config.themeLocked) "Unlock theme" else "Lock theme",
                        motionKind = IconMotionKind.PULSE_LOCK,
                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.testTag("theme_studio_lock"),
                    )
                    HabitatIconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        idleIcon = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "Undo theme change",
                        motionKind = IconMotionKind.ARROW_NUDGE,
                        forwardArrow = false,
                        badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.testTag("theme_studio_undo"),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Curated Themes (12)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HabitatSeedPaletteGenerator.curatedThemes.forEach { spec ->
                val selected = activeSeedHex.equals(spec.seedHex, ignoreCase = true)
                OutlinedButton(
                    onClick = {
                        if (!config.themeLocked) {
                            onSeedHex(spec.seedHex)
                            onHarmony(spec.harmony)
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("theme_curated_${spec.id}"),
                ) {
                    Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(HabitatPalette.swatchForHex(spec.seedHex)))
                    Spacer(Modifier.width(6.dp))
                    Text(spec.label, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Harmony & Rotation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HarmonyStyle.entries.forEach { h ->
                FilterChip(
                    selected = config.harmonyStyle == h,
                    onClick = { onHarmony(h) },
                    label = { Text(h.label) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeRotationMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.themeRotationMode == mode,
                    onClick = { onRotationMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Animated Gradient Backdrop", style = MaterialTheme.typography.bodyMedium)
                Text("Calm drifting radial wash; pauses on ON_STOP.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = config.animatedGradientEnabled, onCheckedChange = onAnimatedGradient, modifier = Modifier.testTag("setting_animated_gradient"))
        }
        if (config.animatedGradientEnabled) {
            val pct = (config.gradientIntensity * 100f).toInt().coerceIn(0, 100)
            Text("Gradient Intensity ($pct%)", style = MaterialTheme.typography.labelSmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = pct.toFloat(),
                onValueChange = { onGradientIntensity(it.toInt().coerceIn(0, 100)) },
                valueRange = 10f..100f,
                modifier = Modifier.testTag("setting_gradient_intensity"),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Smart Auto-Hide Chrome", style = MaterialTheme.typography.bodyMedium)
                Text("Tucks top strip & nav pill smoothly while scrolling.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = config.smartChromeAutoHide, onCheckedChange = onSmartChromeAutoHide, modifier = Modifier.testTag("setting_smart_chrome_hide"))
        }
    }
}
