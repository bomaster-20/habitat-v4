package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode

/** Section 2 · Background & Seasonal: independent Corner Mesh, Drifting Aurora, Card Opacity & Seasonal Corners. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioBackdropSeasonalSection(
    config: HabitatThemeConfig,
    onCornerMeshEnabled: (Boolean) -> Unit,
    onCornerMeshIntensity: (Float) -> Unit,
    onAuroraEnabled: (Boolean) -> Unit,
    onAuroraIntensity: (Float) -> Unit,
    onAuroraSpeed: (Float) -> Unit,
    onCardOpacity: (Float) -> Unit,
    onSeasonalMode: (SeasonalEffectMode) -> Unit,
    onSeasonalIntensity: (Float) -> Unit,
    onReset: () -> Unit,
) {
    val activeSummary = buildString {
        if (config.cornerMeshEnabled) append("Mesh ")
        if (config.auroraEnabled) append("Aurora ")
        append("· ${config.seasonalEffectMode.label}")
    }
    StudioAccordionSection(
        title = "2 · Background & Seasonal",
        subtitle = activeSummary,
        testTag = "studio_sec_backdrop",
        onResetSection = onReset,
    ) {
        StudioSwitchRow(
            title = "Corner Mesh Glow",
            subtitle = "Ambient radial corner washes drawn on GPU Canvas",
            checked = config.cornerMeshEnabled,
            onCheckedChange = onCornerMeshEnabled,
            testTag = "studio_mesh_switch",
        )
        StudioSliderRow(
            label = "Mesh Intensity",
            valueLabel = "${(config.cornerMeshIntensity * 100).toInt()}%",
            value = config.cornerMeshIntensity,
            range = 0f..1f,
            onValueChange = onCornerMeshIntensity,
            enabled = config.cornerMeshEnabled,
        )
        StudioSwitchRow(
            title = "Drifting Aurora Wash",
            subtitle = "Slow undulating sweep blended independently of Mesh",
            checked = config.auroraEnabled,
            onCheckedChange = onAuroraEnabled,
            testTag = "studio_aurora_switch",
        )
        StudioSliderRow(
            label = "Aurora Intensity",
            valueLabel = "${(config.auroraIntensity * 100).toInt()}%",
            value = config.auroraIntensity,
            range = 0f..1f,
            onValueChange = onAuroraIntensity,
            enabled = config.auroraEnabled,
        )
        StudioSliderRow(
            label = "Aurora Speed",
            valueLabel = "${"%.2f".format(config.auroraSpeed)}x",
            value = config.auroraSpeed,
            range = 0.25f..2.0f,
            onValueChange = onAuroraSpeed,
            enabled = config.auroraEnabled,
        )
        StudioSliderRow(
            label = "Card Surface Opacity",
            valueLabel = "${(config.cardOpacity * 100).toInt()}%",
            value = config.cardOpacity,
            range = 0.55f..1.0f,
            onValueChange = onCardOpacity,
        )
        Text("Seasonal Corner Effects", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SeasonalEffectMode.entries.forEach { mode ->
                FilterChip(
                    selected = config.seasonalEffectMode == mode,
                    onClick = { onSeasonalMode(mode) },
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("studio_seasonal_${mode.name.lowercase()}"),
                )
            }
        }
        StudioSliderRow(
            label = "Seasonal Intensity",
            valueLabel = "${(config.seasonalIntensity * 100).toInt()}%",
            value = config.seasonalIntensity,
            range = 0f..1f,
            onValueChange = onSeasonalIntensity,
            enabled = config.seasonalEffectMode != SeasonalEffectMode.OFF,
        )
    }
}
