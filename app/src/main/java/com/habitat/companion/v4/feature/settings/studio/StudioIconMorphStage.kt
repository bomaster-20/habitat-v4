package com.habitat.companion.v4.feature.settings.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatCameraFlipGlyph
import com.habitat.companion.v4.core.design.motion.HabitatChevronMorphGlyph
import com.habitat.companion.v4.core.design.motion.HabitatGearSearchGlyph
import com.habitat.companion.v4.core.design.motion.HabitatLockMorphGlyph
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens

/** Live 10-Icon Morph Stage showcasing real Canvas vector morphs + skewX curves. */
@Composable
internal fun StudioIconMorphStage() {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()

    var gearSearch by remember { mutableStateOf(false) }
    var camFlipped by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Live 10-Icon Morph Stage (Tap any tile)", style = MaterialTheme.typography.labelMedium, color = cs.primary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MorphTile("Gear→Lens", gearSearch, Modifier.weight(1f), "morph_tile_gear", {
                gearSearch = !gearSearch; haptics.tabGesture()
            }) { HabitatGearSearchGlyph(isSearch = gearSearch, color = if (gearSearch) cs.onPrimaryContainer else cs.onSurfaceVariant, size = 22.dp) }
            MorphTile("Cam Flip", camFlipped > 0 && camFlipped % 2 == 1, Modifier.weight(1f), "morph_tile_cam", {
                camFlipped++; haptics.cameraSnap()
            }) { HabitatCameraFlipGlyph(flipTrigger = camFlipped, color = if (camFlipped % 2 == 1) cs.onPrimaryContainer else cs.onSurfaceVariant, size = 22.dp) }
            MorphTile("Lock", locked, Modifier.weight(1f), "morph_tile_lock", {
                locked = !locked; haptics.click()
            }) { HabitatLockMorphGlyph(locked = locked, color = if (locked) cs.onPrimaryContainer else cs.onSurfaceVariant, size = 22.dp) }
            MorphTile("Chevron", expanded, Modifier.weight(1f), "morph_tile_chevron", {
                expanded = !expanded; haptics.click()
            }) { HabitatChevronMorphGlyph(expanded = expanded, color = if (expanded) cs.onPrimaryContainer else cs.onSurfaceVariant, size = 22.dp) }
            VectorMorphTile("Mic", Icons.Outlined.MicOff, Icons.Filled.Mic, IconMotionKind.TILT_BOUNCE, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VectorMorphTile("Check", Icons.Outlined.RadioButtonUnchecked, Icons.Filled.CheckCircle, IconMotionKind.SPRING_POP, Modifier.weight(1f))
            VectorMorphTile("Nav Pop", Icons.Outlined.StarBorder, Icons.Filled.Star, IconMotionKind.NAV_TAB_POP, Modifier.weight(1f))
            VectorMorphTile("Heart", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite, IconMotionKind.SPRING_POP, Modifier.weight(1f))
            VectorMorphTile("Bell", Icons.Outlined.NotificationsNone, Icons.Filled.Notifications, IconMotionKind.WIGGLE_BELL, Modifier.weight(1f))
            VectorMorphTile("Save", Icons.Outlined.BookmarkBorder, Icons.Filled.Bookmark, IconMotionKind.DROP_PRESS, Modifier.weight(1f))
        }
    }
}

@Composable
private fun VectorMorphTile(
    label: String,
    idle: androidx.compose.ui.graphics.vector.ImageVector,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    kind: IconMotionKind,
    modifier: Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var active by remember { mutableStateOf(false) }
    var trigger by remember { mutableIntStateOf(0) }
    MorphTile(label, active, modifier, "morph_tile_${label.lowercase().replace(" ", "_")}", {
        active = !active; trigger++; haptics.click()
    }) {
        HabitatMorphIcon(
            idleIcon = idle,
            activeIcon = activeIcon,
            active = active,
            trigger = trigger,
            passiveKey = active,
            motionKind = kind,
            tint = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
            contentDescription = label,
            iconSize = 22.dp,
        )
    }
}

@Composable
private fun MorphTile(
    label: String,
    active: Boolean,
    modifier: Modifier,
    testTag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.small,
        color = if (active) cs.primaryContainer else cs.surfaceContainer,
        border = BorderStroke(tokens.hairlineWidth, if (active) cs.primary else cs.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
    }
}
