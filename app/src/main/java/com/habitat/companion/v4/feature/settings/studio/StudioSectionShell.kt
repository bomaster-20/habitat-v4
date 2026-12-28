package com.habitat.companion.v4.feature.settings.studio

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusCluster
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusData
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidSlider
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidToggle
import com.habitat.companion.v4.core.design.expressive.HabitatMultiTapEscalator
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.habitatBoatTilt
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig

/** Flat Studio card section (ZERO nested accordions/dropdowns inside the 7 deck tabs). */
@Composable
internal fun StudioAccordionSection(
    title: String,
    subtitle: String,
    testTag: String,
    frictionRuleId: String? = null,
    onResetSection: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") initiallyExpanded: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()

    Surface(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerLow,
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.72f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (frictionRuleId != null) HabitatFrictionBadge(frictionRuleId)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onResetSection != null) {
                    HabitatIconButton(
                        onClick = { haptics.click(); onResetSection() },
                        idleIcon = Icons.Outlined.RestartAlt,
                        contentDescription = "Reset $title",
                        motionKind = IconMotionKind.SPIN_SETTLE,
                    )
                }
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
            Spacer(Modifier.height(1.dp))
            content()
        }
    }
}

@Composable
internal fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HabitatLiquidToggle(checked = checked, onCheckedChange = onCheckedChange, modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier)
    }
}

@Composable
internal fun StudioSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(valueLabel, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
        }
        if (enabled) HabitatLiquidSlider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

/** Pinned Live Preview with Undo/Reset, faint 1..7 H-Matrix tap dots, and single escalating Feel & Test (×1..×10). */
@Composable
internal fun StudioLivePreviewCard(
    config: HabitatThemeConfig,
    visible: Boolean,
    pulseActive: Boolean,
    canUndo: Boolean = false,
    onUndo: () -> Unit = {},
    onReset: () -> Unit = {},
    onBurstTrigger: () -> Unit = {},
    onToggleVisible: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var pokeTrigger by remember { mutableIntStateOf(0) }
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var secretTaps by remember { mutableIntStateOf(0) }
    val scaleBoost = HabitatMultiTapEscalator.scaleBoost(tapCount.coerceAtLeast(1))

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = if (pulseActive) 1.015f else 1f; scaleY = if (pulseActive) 1.015f else 1f }
            .habitatBoatTilt(strengthOverride = config.boatTiltStrength, onEdgePress = { haptics.cardTouch(); pokeTrigger++ })
            .testTag("studio_live_preview"),
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerHigh,
        border = BorderStroke(if (pulseActive) 2.dp else tokens.hairlineWidth, if (pulseActive) cs.primary else cs.primary.copy(alpha = 0.42f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable {
                    haptics.tick(); secretTaps = if (secretTaps >= 7) 1 else secretTaps + 1
                    if (secretTaps == 7) { haptics.milestone(); onBurstTrigger() }
                },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "H-MATRIX · ${config.fontPairing.label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        repeat(7) { idx ->
                            Box(Modifier.size(4.dp).clip(CircleShape).background(if (idx < secretTaps) cs.primary else cs.outlineVariant.copy(alpha = 0.25f)))
                        }
                    }
                }
                Text(config.heroCardPreset.label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitatLiquidButton(onClick = onUndo, enabled = canUndo, outlined = true, modifier = Modifier.weight(1f).testTag("studio_preview_undo")) { Text("Undo", maxLines = 1, softWrap = false) }
                HabitatLiquidButton(onClick = onReset, outlined = true, modifier = Modifier.weight(1f).testTag("studio_preview_reset")) { Text("Reset", maxLines = 1, softWrap = false) }
                HabitatIconButton(
                    onClick = onToggleVisible, idleIcon = Icons.Outlined.VisibilityOff, activeIcon = Icons.Outlined.Visibility,
                    active = !visible, contentDescription = if (visible) "Hide live preview" else "Show live preview",
                    motionKind = IconMotionKind.SPRING_POP, modifier = Modifier.testTag("studio_toggle_preview"),
                )
            }
            AnimatedVisibility(visible = visible) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("42m Bum Time", style = MaterialTheme.typography.headlineSmall.tabular(), color = cs.onSurface)
                            Text("Boat-Tilt: ${config.boatTiltStrength.label} · ${config.cornerStyle.label}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                        }
                        HabitatInlineStatusCluster(data = HabitatInlineStatusData(bankMinutes = 42, curboxReady = true, geminiReady = true, tasksOrgReady = false, mode = config.statusClusterMode), showBankPill = false)
                    }
                    HabitatProgressBar(progress = 0.72f, height = 8.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        HabitatMorphIcon(idleIcon = Icons.Outlined.Lock, trigger = pokeTrigger, motionKind = IconMotionKind.PULSE_LOCK, tint = cs.primary, contentDescription = null, iconSize = 18.dp)
                        HabitatMorphIcon(idleIcon = Icons.Outlined.Mic, trigger = pokeTrigger, motionKind = IconMotionKind.TILT_BOUNCE, tint = cs.secondary, contentDescription = null, iconSize = 18.dp)
                        HabitatLiquidButton(
                            onClick = {
                                val now = SystemClock.elapsedRealtime()
                                val next = HabitatMultiTapEscalator.nextCount(tapCount, lastTapMs, now)
                                lastTapMs = now; tapCount = next; pokeTrigger++
                                if (HabitatMultiTapEscalator.shouldBurst(next)) { haptics.milestone(); onBurstTrigger() } else haptics.cardTouch()
                            },
                            modifier = Modifier.weight(1f).graphicsLayer { scaleX = scaleBoost; scaleY = scaleBoost }.testTag("studio_feel_and_test_btn"),
                        ) {
                            Text(HabitatMultiTapEscalator.labelFor(tapCount.coerceAtLeast(1)), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
