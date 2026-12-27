package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle

/** Section 5 · Motion, Dial, Boat-Tilt & Haptics (Icon Morph is permanently ON — NO toggle). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioMotionHapticsSection(
    config: HabitatThemeConfig,
    dialCapMinutes: Int,
    dialTickStepMinutes: Int,
    onIconMorphCurve: (IconMorphCurve) -> Unit,
    onIconMorphSkew: (Float) -> Unit,
    onProgressStyle: (HabitatProgressStyle) -> Unit,
    onDialCap: (Int) -> Unit,
    onDialTick: (Int) -> Unit,
    onBoatTilt: (BoatTiltStrength) -> Unit,
    onMotionScale: (Float) -> Unit,
    onSimpleMode: (Boolean) -> Unit,
    onPageTransition: (PageTransitionStyle) -> Unit,
    onHapticStrength: (HapticStrength) -> Unit,
    onHapticChannels: (HapticChannelConfig) -> Unit,
    onReset: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    StudioAccordionSection(
        title = "5 · Motion, Dial, Boat-Tilt & Haptics",
        subtitle = "${config.iconMorphCurve.label} · Tilt ${config.boatTiltStrength.label} · ${config.hapticStrength.label}",
        testTag = "studio_sec_motion",
        onResetSection = onReset,
    ) {
        Text("Icon Morph Engine (Always ON)", style = MaterialTheme.typography.labelMedium, color = cs.primary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconMorphCurve.entries.forEach { curve ->
                FilterChip(selected = config.iconMorphCurve == curve, onClick = { onIconMorphCurve(curve) }, label = { Text(curve.label, maxLines = 1, softWrap = false) })
            }
        }
        StudioSliderRow("Skew Strength", "${(config.iconMorphSkewStrength * 100).toInt()}%", config.iconMorphSkewStrength, 0f..1.5f, onIconMorphSkew)
        StudioIconMorphStage()

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        Text("Global Progress Bar Style (6)", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatProgressStyle.entries.forEach { style ->
                FilterChip(selected = config.progressStyle == style, onClick = { onProgressStyle(style) }, label = { Text(style.label, maxLines = 1, softWrap = false) })
            }
        }
        HabitatProgressBar(progress = 0.72f, styleOverride = config.progressStyle, height = 10.dp)

        Text("Focus Dial Cap & Tick Step", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_DIAL_CAPS.forEach { cap ->
                FilterChip(selected = dialCapMinutes == cap, onClick = { onDialCap(cap) }, label = { Text("${cap}m cap", maxLines = 1, softWrap = false) })
            }
            HabitatThemeConfig.SUPPORTED_TICK_STEPS.forEach { step ->
                FilterChip(selected = dialTickStepMinutes == step, onClick = { onDialTick(step) }, label = { Text("${step}m step", maxLines = 1, softWrap = false) })
            }
        }

        Text("3D Boat-Tilt Strength", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BoatTiltStrength.entries.forEach { tilt ->
                FilterChip(selected = config.boatTiltStrength == tilt, onClick = { onBoatTilt(tilt) }, label = { Text(tilt.label, maxLines = 1, softWrap = false) })
            }
        }

        Text("Motion Scale & Page Transitions", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_MOTION_SCALES.forEach { scale ->
                FilterChip(selected = config.motionScale == scale, onClick = { onMotionScale(scale) }, label = { Text("${scale}x", maxLines = 1, softWrap = false) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageTransitionStyle.entries.forEach { t ->
                FilterChip(selected = config.pageTransitionStyle == t, onClick = { onPageTransition(t) }, label = { Text(t.label, maxLines = 1, softWrap = false) })
            }
        }
        StudioSwitchRow("Simple Mode", "Collapse springs to instant snap()", config.simpleMode, onSimpleMode)

        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
        StudioHapticsPanel(config, onHapticStrength, onHapticChannels)
    }
}
