package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import com.habitat.companion.v4.feature.settings.HsvColorWheel

/** Section 1 · Theme & Colors: 24-Theme Gallery trigger, Mode, Scope, Rotation, HSV Wheel & #HEX. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioThemeColorsSection(
    config: HabitatThemeConfig,
    canUndo: Boolean,
    onOpenGallery: () -> Unit,
    onBaseMode: (HabitatBaseMode) -> Unit,
    onColorScope: (HabitatColorScope) -> Unit,
    onRotationMode: (ThemeRotationMode) -> Unit,
    onHarmony: (HarmonyStyle) -> Unit,
    onSeedHex: (String) -> Unit,
    onReroll: () -> Unit,
    onUndo: () -> Unit,
    onToggleLock: () -> Unit,
    onReset: () -> Unit,
) {
    val activeHex = config.customSeedHex ?: HabitatSeedPaletteGenerator.presetSeedHex(config.presetId)
    var hexDraft by remember(activeHex) { mutableStateOf(activeHex) }
    LaunchedEffect(activeHex) { hexDraft = activeHex }

    StudioAccordionSection(
        title = "1 · Theme & Colors",
        subtitle = "${config.baseMode.label} · ${config.harmonyStyle.label} · $activeHex",
        testTag = "studio_sec_theme_colors",
        onResetSection = onReset,
    ) {
        Button(
            onClick = onOpenGallery,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().testTag("studio_open_theme_gallery"),
        ) {
            Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("  24 Themes Gallery (AA Cards)", maxLines = 1, softWrap = false)
        }
        Text("Display Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatBaseMode.entries.forEach { mode ->
                FilterChip(selected = config.baseMode == mode, onClick = { onBaseMode(mode) }, label = { Text(mode.label, maxLines = 1, softWrap = false) })
            }
        }
        Text("Color Scope & Rotation", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatColorScope.entries.forEach { scope ->
                FilterChip(selected = config.colorScope == scope, onClick = { onColorScope(scope) }, label = { Text(scope.label, maxLines = 1, softWrap = false) })
            }
            ThemeRotationMode.entries.forEach { mode ->
                FilterChip(selected = config.themeRotationMode == mode, onClick = { onRotationMode(mode) }, label = { Text(mode.label, maxLines = 1, softWrap = false) })
            }
        }
        Text("Harmony Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HarmonyStyle.entries.forEach { style ->
                FilterChip(selected = config.harmonyStyle == style, onClick = { onHarmony(style) }, label = { Text(style.label, maxLines = 1, softWrap = false) })
            }
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            HsvColorWheel(seedHex = activeHex, enabled = !config.themeLocked, onPickHex = onSeedHex, modifier = Modifier.size(164.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = hexDraft,
                onValueChange = { raw ->
                    hexDraft = raw.take(7)
                    if (HabitatSeedPaletteGenerator.parseHex(raw) != null) onSeedHex(raw)
                },
                label = { Text("#HEX") },
                singleLine = true,
                enabled = !config.themeLocked,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onReroll, enabled = !config.themeLocked, shape = CircleShape) {
                Icon(Icons.Outlined.Shuffle, contentDescription = "Reroll", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = onUndo, enabled = canUndo, shape = CircleShape) {
                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo", modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = onToggleLock, shape = CircleShape) {
                Icon(if (config.themeLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, contentDescription = "Lock", modifier = Modifier.size(16.dp))
            }
        }
    }
}
