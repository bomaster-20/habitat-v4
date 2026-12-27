package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.rememberHabitatHapticSnap
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle

data class NavChromeItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val motionKind: IconMotionKind = IconMotionKind.SPRING_POP,
)

@Composable
fun HabitatBottomNavigation(
    items: List<NavChromeItem>,
    selectedId: String,
    style: HabitatNavBarStyle,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    detachedSettingsItem: NavChromeItem? = null,
    gearGesture: GearGesture = GearGesture.DOUBLE_TAP_SEARCH,
    visible: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    if (style == HabitatNavBarStyle.DOCKED) {
        val allItems = if (detachedSettingsItem != null) items + detachedSettingsItem else items
        val dockedAlpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = HabitatExpressiveMotion.effectsFast(),
            label = "docked_nav_alpha",
        )
        val dockedSlide by animateFloatAsState(
            targetValue = if (visible) 0f else 1f,
            animationSpec = HabitatExpressiveMotion.spatialFast(),
            label = "docked_nav_slide",
        )
        NavigationBar(
            modifier = modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = dockedAlpha
                    translationY = dockedSlide * size.height
                },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            allItems.forEach { item ->
                val selected = item.id == selectedId
                NavigationBarItem(
                    selected = selected,
                    onClick = {
                        if (visible) {
                            hapticSnap()
                            onSelect(item.id)
                        }
                    },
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
        val pillItems = if (style == HabitatNavBarStyle.FLOATING_PILL && detachedSettingsItem != null) {
            items + detachedSettingsItem
        } else items
        val gearItem = if (style == HabitatNavBarStyle.DETACHED_FLOATING_PILL) detachedSettingsItem else null
        HabitatFloatingPillBar(
            items = pillItems,
            selectedId = selectedId,
            detachedSettingsItem = gearItem,
            gearGesture = gearGesture,
            onSelect = onSelect,
            onOpenSearch = onOpenSearch,
            visible = visible,
            modifier = modifier,
        )
    }
}

@Composable
fun HabitatSideNavigationRail(
    items: List<NavChromeItem>,
    selectedId: String,
    extendedLabels: Boolean,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticSnap = rememberHabitatHapticSnap()
    NavigationRail(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        header = {
            HabitatIconButton(
                onClick = onOpenSearch,
                idleIcon = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.cd_command_search),
                motionKind = IconMotionKind.LENS_CLICK,
                modifier = Modifier.testTag("rail_command_search"),
            )
        },
    ) {
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            val selected = item.id == selectedId
            NavigationRailItem(
                selected = selected,
                onClick = { hapticSnap(); onSelect(item.id) },
                modifier = Modifier.testTag(item.testTag),
                icon = { MorphingNavIcon(item = item, selected = selected) },
                label = if (extendedLabels) { { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) } } else null,
                alwaysShowLabel = extendedLabels,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
private fun MorphingNavIcon(item: NavChromeItem, selected: Boolean) {
    val reduced = LocalReducedMotion.current
    val scale by animateFloatAsState(
        targetValue = if (selected && !reduced) 1.1f else 1f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "nav_icon_morph",
    )
    HabitatMorphIcon(
        idleIcon = item.unselectedIcon,
        activeIcon = item.selectedIcon,
        active = selected,
        passiveKey = selected,
        motionKind = item.motionKind,
        contentDescription = item.label,
        iconSize = 22.dp,
        modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
    )
}
