package com.habitat.companion.v4.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatCheckStrokeGlyph
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.HabitatPlayPauseGlyph
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle

/**
 * Slice 3.6 interactive card in Appearance & Motion:
 * - Page Transition picker (5 presets) + live Preview Transition mini-deck
 * - Icon Morph & Passive Status toggles
 * - Live Morph Playground row for testing all 3-layer icon morphs & Canvas glyphs
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsMotionPlaygroundCard(
    config: HabitatThemeConfig,
    onSelectPageTransition: (PageTransitionStyle) -> Unit,
    onToggleIconAnimations: (Boolean) -> Unit,
    onTogglePassiveMorph: (Boolean) -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    var previewIndex by remember { mutableIntStateOf(0) }
    var previewForward by remember { mutableStateOf(true) }

    var playing by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(true) }
    var checked by remember { mutableStateOf(false) }
    var shieldAlert by remember { mutableStateOf(false) }

    HabitatSurfaceCard {
        Text("Page Transitions", style = MaterialTheme.typography.titleMedium)
        Text(
            text = config.pageTransitionStyle.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PageTransitionStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.pageTransitionStyle == style,
                    onClick = {
                        onSelectPageTransition(style)
                        previewForward = true
                        previewIndex = (previewIndex + 1) % 3
                    },
                    modifier = Modifier.testTag("setting_transition_${style.name.lowercase()}"),
                    label = { Text(style.label) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        val deckLabels = remember { listOf("Today • Ready", "Focus • Locked", "Tasks • 3 Due") }
        AnimatedContent(
            targetState = previewIndex,
            transitionSpec = {
                HabitatPageTransitions.contentTransform(
                    style = config.pageTransitionStyle,
                    forward = previewForward,
                    reduced = reduced,
                    motionScale = tokens.motionScale,
                )
            },
            label = "transition_preview_deck",
        ) { idx ->
            Surface(
                shape = RoundedCornerShape(tokens.chipCornerRadius),
                color = when (idx) {
                    0 -> MaterialTheme.colorScheme.primaryContainer
                    1 -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Preview Card ${idx + 1}/3", style = MaterialTheme.typography.labelSmall)
                        Text(deckLabels[idx], style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    }
                    Text(config.pageTransitionStyle.label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { previewForward = false; previewIndex = (previewIndex + 2) % 3 },
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("setting_transition_preview_back"),
            ) { Text("Prev") }
            OutlinedButton(
                onClick = { previewForward = true; previewIndex = (previewIndex + 1) % 3 },
                shape = CircleShape,
                modifier = Modifier.weight(1f).testTag("setting_transition_preview_next"),
            ) { Text("Preview Transition") }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))
        Text("Icon Morph & Motion", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Icon Morph Engine", style = MaterialTheme.typography.bodyMedium)
                Text("Tactile 3-layer squircle, vector swap & physics.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.iconAnimationsEnabled,
                onCheckedChange = onToggleIconAnimations,
                modifier = Modifier.testTag("setting_icon_animations_toggle"),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Passive Status Morph", style = MaterialTheme.typography.bodyMedium)
                Text("Subtle pulse when badges update on their own.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = config.passiveStatusMorphEnabled,
                onCheckedChange = onTogglePassiveMorph,
                enabled = config.iconAnimationsEnabled,
                modifier = Modifier.testTag("setting_passive_morph_toggle"),
            )
        }

        Spacer(Modifier.height(10.dp))
        Text("Tap to preview morphs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable { playing = !playing }
                    .testTag("playground_play_pause"),
                contentAlignment = Alignment.Center,
            ) {
                HabitatPlayPauseGlyph(isPlaying = playing, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            HabitatIconButton(
                onClick = { locked = !locked },
                idleIcon = Icons.Outlined.LockOpen,
                activeIcon = Icons.Outlined.Lock,
                active = locked,
                contentDescription = "Lock morph",
                motionKind = IconMotionKind.PULSE_LOCK,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.testTag("playground_lock"),
            )
            HabitatIconButton(
                onClick = {},
                idleIcon = Icons.Outlined.ContentCopy,
                confirmIcon = Icons.Outlined.DoneAll,
                autoConfirmOnClick = true,
                contentDescription = "Copy confirm morph",
                motionKind = IconMotionKind.SPRING_POP,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.testTag("playground_copy"),
            )
            HabitatIconButton(
                onClick = {},
                idleIcon = Icons.Outlined.Sync,
                confirmIcon = Icons.Outlined.DoneAll,
                autoConfirmOnClick = true,
                contentDescription = "Sync morph",
                motionKind = IconMotionKind.SPIN_SETTLE,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.testTag("playground_sync"),
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable { checked = !checked }
                    .testTag("playground_check_stroke"),
                contentAlignment = Alignment.Center,
            ) {
                HabitatCheckStrokeGlyph(
                    checked = checked,
                    color = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HabitatIconButton(
                onClick = {},
                idleIcon = Icons.Outlined.CameraAlt,
                confirmIcon = Icons.Outlined.VerifiedUser,
                autoConfirmOnClick = true,
                contentDescription = "Camera verified morph",
                motionKind = IconMotionKind.LENS_CLICK,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.testTag("playground_camera"),
            )
            HabitatIconButton(
                onClick = { shieldAlert = !shieldAlert },
                idleIcon = Icons.Outlined.Shield,
                activeIcon = Icons.Outlined.WarningAmber,
                active = shieldAlert,
                contentDescription = "Shield alert morph",
                motionKind = IconMotionKind.WIGGLE_BELL,
                activeTint = MaterialTheme.colorScheme.error,
                activeBadgeColor = MaterialTheme.colorScheme.errorContainer,
                badgeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.testTag("playground_shield"),
            )
        }
    }
}
