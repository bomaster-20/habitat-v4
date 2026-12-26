package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePolarityCard(
    config: HabitatThemeConfig,
    onBaseMode: (HabitatBaseMode) -> Unit,
    onColorScope: (HabitatColorScope) -> Unit,
    onPreset: (HabitatPresetId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalHabitatDesignTokens.current.isDark
    HabitatSurfaceCard(modifier = modifier) {
        Text("Theme & Color Scope", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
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
        Spacer(Modifier.height(8.dp))
        Text("Preset Palette", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatPresetId.entries.forEach { preset ->
                val selected = config.presetId == preset
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.small)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            shape = MaterialTheme.shapes.small,
                        )
                        .clickable { onPreset(preset) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("setting_preset_${preset.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(HabitatPalette.swatchFor(preset, isDark)),
                    )
                    Text(preset.label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShapeTypographyCard(
    config: HabitatThemeConfig,
    onCorner: (HabitatCornerStyle) -> Unit,
    onDensity: (HabitatDensity) -> Unit,
    onFont: (HabitatFontPairing) -> Unit,
    modifier: Modifier = Modifier,
) {
    HabitatSurfaceCard(modifier = modifier) {
        Text("Shape, Density & Type", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text("Corner Roundness", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatCornerStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.cornerStyle == style,
                    onClick = { onCorner(style) },
                    modifier = Modifier.testTag("setting_corner_${style.name.lowercase()}"),
                    label = { Text(style.label) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Density", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatDensity.entries.forEach { d ->
                FilterChip(
                    selected = config.density == d,
                    onClick = { onDensity(d) },
                    modifier = Modifier.testTag("setting_density_${d.name.lowercase()}"),
                    label = { Text(d.label) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Font Pairing (Offline Safe)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatFontPairing.entries.forEach { f ->
                FilterChip(
                    selected = config.fontPairing == f,
                    onClick = { onFont(f) },
                    modifier = Modifier.testTag("setting_font_${f.name.lowercase()}"),
                    label = { Text(f.label) },
                )
            }
        }
    }
}
