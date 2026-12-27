package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.BackdropPattern
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle

/** Sections 4, 5, 6: Backdrop pattern/intensity, Navigation & Chrome, Motion & Haptics. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioBackdropNavMotionSection(
    config: HabitatThemeConfig,
    onAnimatedGradient: (Boolean) -> Unit,
    onGradientIntensity: (Int) -> Unit,
    onBackdropPattern: (BackdropPattern) -> Unit,
    onNavBarStyle: (HabitatNavBarStyle) -> Unit,
    onShowLedgerTab: (Boolean) -> Unit,
    onGearGesture: (GearGesture) -> Unit,
    onAutoHideStatus: (Boolean) -> Unit,
    onAutoHideBottomNav: (Boolean) -> Unit,
    onMotionScale: (Float) -> Unit,
    onSimpleMode: (Boolean) -> Unit,
    onHapticStrength: (HapticStrength) -> Unit,
    onPageTransition: (PageTransitionStyle) -> Unit,
    onIconAnimations: (Boolean) -> Unit,
) {
    StudioAccordionSection(
        title = "4 · Animated Backdrop",
        subtitle = "${config.backdropPattern.label} · ${(config.gradientIntensity * 100).toInt()}%",
        testTag = "studio_sec_backdrop",
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Enable Animated Backdrop", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.animatedGradientEnabled, onCheckedChange = onAnimatedGradient)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BackdropPattern.entries.forEach { pattern ->
                FilterChip(
                    selected = config.backdropPattern == pattern,
                    onClick = { onBackdropPattern(pattern) },
                    label = { Text(pattern.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Text("Intensity: ${(config.gradientIntensity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.tabular())
        Slider(
            value = config.gradientIntensity,
            onValueChange = { onGradientIntensity((it * 100).toInt()) },
            valueRange = 0f..1f,
        )
    }

    StudioAccordionSection(
        title = "5 · Navigation & Chrome",
        subtitle = "${config.navBarStyle.label} · ${if (config.showLedgerTab) "4 tabs" else "3 tabs"}",
        testTag = "studio_sec_nav",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatNavBarStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.navBarStyle == style,
                    onClick = { onNavBarStyle(style) },
                    label = { Text(style.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Show Ledger tab in pill", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.showLedgerTab, onCheckedChange = onShowLedgerTab)
        }
        Text("Detached Gear Search Gesture", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GearGesture.entries.forEach { gesture ->
                FilterChip(
                    selected = config.gearGesture == gesture,
                    onClick = { onGearGesture(gesture) },
                    label = { Text(gesture.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-hide bottom nav on scroll", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.autoHideBottomNav, onCheckedChange = onAutoHideBottomNav)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-hide inline status cluster", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.autoHideStatusCluster, onCheckedChange = onAutoHideStatus)
        }
    }

    StudioAccordionSection(
        title = "6 · Motion & Haptics",
        subtitle = "${config.motionScale}x · Haptics: ${config.hapticStrength.label}",
        testTag = "studio_sec_motion",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatThemeConfig.SUPPORTED_MOTION_SCALES.forEach { scale ->
                FilterChip(
                    selected = config.motionScale == scale,
                    onClick = { onMotionScale(scale) },
                    label = { Text("${scale}x", maxLines = 1, softWrap = false) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HapticStrength.entries.forEach { strength ->
                FilterChip(
                    selected = config.hapticStrength == strength,
                    onClick = { onHapticStrength(strength) },
                    label = { Text(strength.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageTransitionStyle.entries.forEach { transition ->
                FilterChip(
                    selected = config.pageTransitionStyle == transition,
                    onClick = { onPageTransition(transition) },
                    label = { Text(transition.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Icon morph animations", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.iconAnimationsEnabled, onCheckedChange = onIconAnimations)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Simple mode (snap animations)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = config.simpleMode, onCheckedChange = onSimpleMode)
        }
    }
}
