package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength

/** Haptics Master, 6 Channel Toggles, Hardware Diagnostic Card & 6-Button Live Test Pad. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioHapticsPanel(
    config: HabitatThemeConfig,
    onHapticStrength: (HapticStrength) -> Unit,
    onHapticChannels: (HapticChannelConfig) -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    val caps = remember(haptics) { haptics.capabilities() }
    val ch = config.hapticChannels

    Text("Haptics Engine", style = MaterialTheme.typography.labelMedium, color = cs.primary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HapticStrength.entries.forEach { strength ->
            FilterChip(
                selected = config.hapticStrength == strength,
                onClick = { onHapticStrength(strength) },
                label = { Text(strength.label, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("studio_haptic_${strength.name.lowercase()}"),
            )
        }
    }

    // Hardware diagnostic readout card
    Surface(
        shape = MaterialTheme.shapes.small,
        color = cs.surfaceContainerHigh,
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("studio_haptics_diagnostic"),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Hardware Diagnostic", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            Text(
                "Motor: ${if (caps.hasVibrator) "Yes" else "No"} · Amplitude: ${if (caps.hasAmplitudeControl) "Yes" else "No"} · Primitives (API 30+): ${if (caps.hasPrimitives) "Yes" else "No"} · OS Haptics: ${if (caps.systemTouchFeedbackEnabled) "ON" else "OFF"}",
                style = MaterialTheme.typography.labelSmall,
                color = if (caps.systemTouchFeedbackEnabled) cs.onSurfaceVariant else cs.error,
            )
            if (!caps.systemTouchFeedbackEnabled) {
                Text("Enable System Touch Feedback in Android Settings for full pulses.", style = MaterialTheme.typography.labelSmall, color = cs.error)
            }
        }
    }

    // 6 Channel Toggles
    StudioSwitchRow("Dial Ticks", "Crisp detent ticks while rotating Focus Dial", ch.dialTicks, { onHapticChannels(ch.copy(dialTicks = it)) })
    StudioSwitchRow("Card Touches", "Soft click on Studio rows & preview card", ch.cardTouches, { onHapticChannels(ch.copy(cardTouches = it)) })
    StudioSwitchRow("Task Complete", "Double-pulse on task & subtask completion", ch.taskComplete, { onHapticChannels(ch.copy(taskComplete = it)) })
    StudioSwitchRow("Tab Gestures", "Heavy snap on double-tap & long-press nav actions", ch.tabGestures, { onHapticChannels(ch.copy(tabGestures = it)) })
    StudioSwitchRow("Camera Snaps", "Mechanical detent on 1:1 / Compact / Full snap", ch.cameraSnaps, { onHapticChannels(ch.copy(cameraSnaps = it)) })
    StudioSwitchRow("Celebrations", "Multi-beat kinetic rhythm on Focus/Proof bursts", ch.celebrations, { onHapticChannels(ch.copy(celebrations = it)) })

    // 6-Button Live Test Pad (calls real motor ignoring channel filter so user can always feel it)
    Text("6-Button Live Test Pad", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TestPadBtn("Dial", Modifier.weight(1f), "haptic_pad_dial") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.DIAL_TICK, forceTest = true) }
        TestPadBtn("Card", Modifier.weight(1f), "haptic_pad_card") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.CARD_TOUCH, forceTest = true) }
        TestPadBtn("Task", Modifier.weight(1f), "haptic_pad_task") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.TASK_COMPLETE, forceTest = true) }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TestPadBtn("Tab", Modifier.weight(1f), "haptic_pad_tab") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.TAB_GESTURE, forceTest = true) }
        TestPadBtn("Snap", Modifier.weight(1f), "haptic_pad_snap") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.CAMERA_SNAP, forceTest = true) }
        TestPadBtn("Burst", Modifier.weight(1f), "haptic_pad_burst") { haptics.perform(com.habitat.companion.v4.core.design.motion.HabitatHapticKind.CELEBRATION_PULSE, forceTest = true) }
    }
}

@Composable
private fun TestPadBtn(label: String, modifier: Modifier, tag: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = CircleShape, modifier = modifier.testTag(tag)) {
        Text(label, maxLines = 1, softWrap = false)
    }
}
