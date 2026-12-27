package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatGearSearchGlyph
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import kotlinx.coroutines.delay

/**
 * V2 rounded left-edge NavigationRail for tablet/landscape (>= 600dp or SIDE_RAIL).
 * Supports all-tab double-tap & long-press gestures + real gear-to-lens morph on Settings.
 */
@Composable
fun HabitatSideNavigationRail(
    items: List<NavChromeItem>,
    selectedId: String,
    extendedLabels: Boolean,
    tabGestures: TabGestureMap = TabGestureMap(),
    onSelect: (String) -> Unit,
    onGestureAction: (TabGestureAction) -> Unit = {},
    onOpenSearch: () -> Unit,
    onSettingsRoot: () -> Unit = { onSelect("settings") },
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val railWidth = if (extendedLabels) 88.dp else 72.dp
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 10.dp, top = 12.dp, bottom = 12.dp)
            .width(railWidth)
            .testTag("nav_side_rail"),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainerHigh.copy(alpha = if (tokens.isAmoled) 0.96f else 0.92f),
        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = if (tokens.isAmoled) 0.6f else 0.7f)),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HabitatIconButton(
                onClick = onOpenSearch,
                idleIcon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_command_search),
                motionKind = IconMotionKind.LENS_CLICK,
                modifier = Modifier.testTag("rail_command_search"),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.filterNot { it.id == "settings" }.forEach { item ->
                    RailGestureSlot(
                        item = item,
                        selected = item.id == selectedId,
                        showLabel = extendedLabels,
                        doubleTap = tabGestures.doubleTapFor(item.id),
                        longPress = tabGestures.longPressFor(item.id),
                        onSelect = { onSelect(item.id) },
                        onGestureAction = { action ->
                            when (action) {
                                TabGestureAction.GLOBAL_SEARCH -> onOpenSearch()
                                TabGestureAction.SETTINGS_ROOT -> onSettingsRoot()
                                else -> onGestureAction(action)
                            }
                        },
                    )
                }
            }
            val settingsItem = items.firstOrNull { it.id == "settings" }
            if (settingsItem != null) {
                RailSettingsGearSlot(
                    item = settingsItem,
                    selected = selectedId == settingsItem.id,
                    showLabel = extendedLabels,
                    onSelect = { onSelect(settingsItem.id) },
                    onDoubleTapRoot = onSettingsRoot,
                    onLongPressSearch = onOpenSearch,
                )
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun RailGestureSlot(
    item: NavChromeItem,
    selected: Boolean,
    showLabel: Boolean,
    doubleTap: TabGestureAction,
    longPress: TabGestureAction,
    onSelect: () -> Unit,
    onGestureAction: (TabGestureAction) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var trigger by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) cs.primaryContainer else cs.surface.copy(alpha = 0f))
            .pointerInput(item.id, doubleTap, longPress, onSelect, onGestureAction) {
                detectTapGestures(
                    onTap = { haptics.click(); trigger++; onSelect() },
                    onDoubleTap = if (doubleTap != TabGestureAction.NONE) {
                        { haptics.tabGesture(); trigger++; onGestureAction(doubleTap) }
                    } else null,
                    onLongPress = if (longPress != TabGestureAction.NONE) {
                        { haptics.tabGesture(); trigger++; onGestureAction(longPress) }
                    } else null,
                )
            }
            .padding(vertical = 10.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        HabitatMorphIcon(
            idleIcon = item.unselectedIcon,
            activeIcon = item.selectedIcon,
            active = selected,
            trigger = trigger,
            passiveKey = selected,
            motionKind = IconMotionKind.NAV_TAB_POP,
            tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            contentDescription = item.label,
            iconSize = 22.dp,
        )
        if (showLabel) {
            Text(
                item.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RailSettingsGearSlot(
    item: NavChromeItem,
    selected: Boolean,
    showLabel: Boolean,
    onSelect: () -> Unit,
    onDoubleTapRoot: () -> Unit,
    onLongPressSearch: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberHabitatHaptics()
    var morphSearch by remember { mutableStateOf(false) }
    var tabSwitchTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(morphSearch) { if (morphSearch) { delay(520L); morphSearch = false } }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (morphSearch || selected) cs.primaryContainer else cs.surface.copy(alpha = 0f))
            .pointerInput(item.id, onSelect, onDoubleTapRoot, onLongPressSearch) {
                detectTapGestures(
                    onTap = { haptics.click(); tabSwitchTrigger++; onSelect() },
                    onDoubleTap = { haptics.tabGesture(); tabSwitchTrigger++; onDoubleTapRoot() },
                    onLongPress = { haptics.tabGesture(); morphSearch = true; onLongPressSearch() },
                )
            }
            .padding(vertical = 10.dp)
            .testTag(item.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        HabitatGearSearchGlyph(
            isSearch = morphSearch,
            color = if (morphSearch || selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
            size = 24.dp,
            isSelected = selected,
            tabSwitchTrigger = tabSwitchTrigger,
        )
        if (showLabel) {
            Text(
                item.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (morphSearch || selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
