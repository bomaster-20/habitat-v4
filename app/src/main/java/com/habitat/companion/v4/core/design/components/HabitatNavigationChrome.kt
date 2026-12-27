package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap

data class NavChromeItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val motionKind: IconMotionKind = IconMotionKind.NAV_TAB_POP,
)

@Composable
fun HabitatBottomNavigation(
    items: List<NavChromeItem>,
    selectedId: String,
    style: HabitatNavBarStyle,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    detachedSettingsItem: NavChromeItem? = null,
    gearOnLeft: Boolean = false,
    tabGestures: TabGestureMap = TabGestureMap(),
    onGestureAction: (TabGestureAction) -> Unit = {},
    onSettingsRoot: () -> Unit = { onSelect("settings") },
    onRevealFromSlim: () -> Unit = {},
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHabitatHaptics()
    if (style == HabitatNavBarStyle.DOCKED) {
        val allItems = if (detachedSettingsItem != null) items + detachedSettingsItem else items
        val dockedAlpha = animateFloatAsState(if (visible) 1f else 0f, HabitatExpressiveMotion.effectsFast(), label = "docked_nav_alpha")
        val dockedSlide = animateFloatAsState(if (visible) 0f else 1f, HabitatExpressiveMotion.spatialFast(), label = "docked_nav_slide")
        NavigationBar(
            modifier = modifier.fillMaxWidth().graphicsLayer { alpha = dockedAlpha.value; translationY = dockedSlide.value * size.height },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            allItems.forEach { item ->
                val selected = item.id == selectedId
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (visible) { haptics.click(); onSelect(item.id) } },
                    modifier = Modifier.testTag(item.testTag),
                    icon = { MorphingNavIcon(item = item, selected = selected) },
                    label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    } else {
        val unified = style == HabitatNavBarStyle.FLOATING_PILL
        val pillItems = if (unified && detachedSettingsItem != null) items + detachedSettingsItem else items
        val gearItem = if (!unified) detachedSettingsItem else null
        HabitatFloatingPillBar(
            items = pillItems,
            selectedId = selectedId,
            detachedSettingsItem = gearItem,
            gearOnLeft = gearOnLeft,
            tabGestures = tabGestures,
            onSelect = onSelect,
            onGestureAction = onGestureAction,
            onOpenSearch = onOpenSearch,
            onSettingsRoot = onSettingsRoot,
            onRevealFromSlim = onRevealFromSlim,
            visible = visible,
            modifier = modifier,
        )
    }
}

@Composable
private fun MorphingNavIcon(item: NavChromeItem, selected: Boolean) {
    val reduced = LocalReducedMotion.current
    val scale = animateFloatAsState(if (selected && !reduced) 1.1f else 1f, HabitatExpressiveMotion.spatialFast(), label = "nav_icon_morph")
    HabitatMorphIcon(
        idleIcon = item.unselectedIcon,
        activeIcon = item.selectedIcon,
        active = selected,
        passiveKey = selected,
        motionKind = item.motionKind,
        contentDescription = item.label,
        iconSize = 22.dp,
        modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    )
}
