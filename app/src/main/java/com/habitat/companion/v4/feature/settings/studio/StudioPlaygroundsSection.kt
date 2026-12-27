package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig

private data class MorphSample(
    val label: String,
    val idle: ImageVector,
    val active: ImageVector,
    val kind: IconMotionKind,
)

/** Sections 7, 8, 9: 8-Icon Morph Playground (incl. animated Mic), 6 Progress Bar Styles, 8 Celebrations. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioPlaygroundsSection(
    config: HabitatThemeConfig,
    onProgressStyle: (HabitatProgressStyle) -> Unit,
    onCelebrationStyle: (CelebrationStyle) -> Unit,
    onPreviewCelebration: () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    val samples = remember {
        listOf(
            MorphSample("Check", Icons.Outlined.RadioButtonUnchecked, Icons.Filled.CheckCircle, IconMotionKind.SPRING_POP),
            MorphSample("Mic", Icons.Outlined.MicOff, Icons.Filled.Mic, IconMotionKind.SPRING_POP),
            MorphSample("Lock", Icons.Outlined.LockOpen, Icons.Filled.Lock, IconMotionKind.PULSE_LOCK),
            MorphSample("Gear", Icons.Outlined.Settings, Icons.Filled.Settings, IconMotionKind.SPIN_SETTLE),
            MorphSample("Star", Icons.Outlined.StarBorder, Icons.Filled.Star, IconMotionKind.TILT_BOUNCE),
            MorphSample("Heart", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite, IconMotionKind.SPRING_POP),
            MorphSample("Alert", Icons.Outlined.NotificationsNone, Icons.Filled.Notifications, IconMotionKind.HINGE_FLIP),
            MorphSample("Save", Icons.Outlined.BookmarkBorder, Icons.Filled.Bookmark, IconMotionKind.DROP_PRESS),
        )
    }

    StudioAccordionSection(
        title = "7 · 8-Icon Morph Playground",
        subtitle = "Tap any icon (incl. Mic) to test live motion",
        testTag = "studio_sec_icons",
    ) {
        samples.chunked(4).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { sample ->
                    var active by remember { mutableStateOf(false) }
                    var trigger by remember { mutableIntStateOf(0) }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                active = !active
                                trigger++
                                haptics.click()
                            }
                            .testTag("studio_morph_${sample.label.lowercase()}"),
                        shape = MaterialTheme.shapes.small,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(tokens.hairlineWidth, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            HabitatMorphIcon(
                                idleIcon = sample.idle,
                                activeIcon = sample.active,
                                active = active,
                                trigger = trigger,
                                passiveKey = active,
                                motionKind = sample.kind,
                                tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = sample.label,
                                iconSize = 22.dp,
                            )
                            Text(sample.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    StudioAccordionSection(
        title = "8 · Progress Bar Styles (6)",
        subtitle = "Active: ${config.progressStyle.label} (applies to all 7 bars)",
        testTag = "studio_sec_progress",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatProgressStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.progressStyle == style,
                    onClick = { onProgressStyle(style) },
                    label = { Text(style.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("studio_progress_${style.name.lowercase()}"),
                )
            }
        }
        HabitatProgressBar(progress = 0.72f, styleOverride = config.progressStyle, height = 10.dp)
    }

    StudioAccordionSection(
        title = "9 · Celebrations (8)",
        subtitle = "Active: ${config.celebrationStyle.label}",
        testTag = "studio_sec_celebrations",
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CelebrationStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.celebrationStyle == style,
                    onClick = { onCelebrationStyle(style) },
                    label = { Text(style.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Button(onClick = onPreviewCelebration, shape = CircleShape, modifier = Modifier.fillMaxWidth().testTag("studio_preview_celebration")) {
            Text("Preview Burst", maxLines = 1, softWrap = false)
        }
    }
}
