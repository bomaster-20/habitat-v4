package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusCluster
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusData
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.motion.HabitatChevronMorphGlyph
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.habitatBoatTilt
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig

/** Collapsed-by-default expandable V2 Studio accordion with zero-alloc chevron morph & optional reset. */
@Composable
internal fun StudioAccordionSection(
    title: String,
    subtitle: String,
    testTag: String,
    frictionRuleId: String? = null,
    onResetSection: (() -> Unit)? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val haptics = rememberHabitatHaptics()

    Surface(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = cs.surfaceContainerLow.copy(alpha = tokens.cardOpacity),
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.72f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { haptics.cardTouch(); expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (frictionRuleId != null) HabitatFrictionBadge(frictionRuleId)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (expanded && onResetSection != null) {
                        HabitatIconButton(
                            onClick = { haptics.click(); onResetSection() },
                            idleIcon = Icons.Outlined.RestartAlt,
                            contentDescription = "Reset $title",
                            motionKind = IconMotionKind.SPIN_SETTLE,
                        )
                    }
                    HabitatChevronMorphGlyph(expanded = expanded, color = cs.onSurfaceVariant, size = 22.dp)
                }
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.55f))
                    Spacer(Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

/** V2 row anatomy: bold label + concise subtitle + right-aligned switch. */
@Composable
internal fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

/** V2 row anatomy: label + live tabular readout + slider. */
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
        Slider(value = value, onValueChange = onValueChange, valueRange = range, enabled = enabled)
    }
}

/** Pinned hideable live preview card with Boat-Tilt, Tap-to-Feel, contractions & Tier 1 rim glow. */
@Composable
internal fun StudioLivePreviewCard(
    config: HabitatThemeConfig,
    visible: Boolean,
    pulseActive: Boolean,
    onToggleVisible: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var pokeTrigger by remember { mutableIntStateOf(0) }
    val borderColor = if (pulseActive) cs.primary else cs.primary.copy(alpha = 0.42f)
    val borderWidth = if (pulseActive) 2.dp else tokens.hairlineWidth

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .habitatBoatTilt(strengthOverride = config.boatTiltStrength, onEdgePress = { haptics.cardTouch(); pokeTrigger++ })
            .testTag("studio_live_preview"),
        shape = MaterialTheme.shapes.large,
        color = cs.surfaceContainerHigh.copy(alpha = tokens.cardOpacity),
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("LIVE PREVIEW · ${config.fontPairing.label.uppercase()}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(config.heroCardPreset.label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                HabitatIconButton(
                    onClick = onToggleVisible,
                    idleIcon = Icons.Outlined.VisibilityOff,
                    activeIcon = Icons.Outlined.Visibility,
                    active = !visible,
                    contentDescription = if (visible) "Hide live preview" else "Show live preview",
                    motionKind = IconMotionKind.SPRING_POP,
                    modifier = Modifier.testTag("studio_toggle_preview"),
                )
            }
            AnimatedVisibility(visible = visible) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("42m Bum Time", style = MaterialTheme.typography.headlineSmall.tabular(), color = cs.onSurface)
                            Text("Boat-Tilt: ${config.boatTiltStrength.label} · ${config.cornerStyle.label}", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                        }
                        HabitatInlineStatusCluster(
                            data = HabitatInlineStatusData(bankMinutes = 42, curboxReady = true, geminiReady = true, tasksOrgReady = false, mode = config.statusClusterMode),
                            showBankPill = false,
                        )
                    }
                    HabitatProgressBar(progress = 0.72f, height = 8.dp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        HabitatMorphIcon(idleIcon = Icons.Outlined.Lock, trigger = pokeTrigger, motionKind = IconMotionKind.PULSE_LOCK, tint = cs.primary, contentDescription = null, iconSize = 18.dp)
                        HabitatMorphIcon(idleIcon = Icons.Outlined.Mic, trigger = pokeTrigger, motionKind = IconMotionKind.TILT_BOUNCE, tint = cs.secondary, contentDescription = null, iconSize = 18.dp)
                        OutlinedButton(onClick = { haptics.cardTouch(); pokeTrigger++ }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                            Text("Tap to Feel", maxLines = 1, softWrap = false)
                        }
                        Button(onClick = { haptics.milestone(); pokeTrigger++ }, shape = CircleShape, modifier = Modifier.weight(1f)) {
                            Text("Poke Rig", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
