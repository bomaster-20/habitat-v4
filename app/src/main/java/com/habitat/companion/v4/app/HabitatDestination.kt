package com.habitat.companion.v4.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.habitat.companion.v4.core.design.components.NavChromeItem
import com.habitat.companion.v4.core.design.theme.HabitatAccentSlot

enum class HabitatDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val accentSlot: HabitatAccentSlot,
    val testTag: String,
) {
    TODAY(
        route = "today",
        label = "Today",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        accentSlot = HabitatAccentSlot.TODAY,
        testTag = "nav_tab_today",
    ),
    FOCUS(
        route = "focus",
        label = "Focus",
        selectedIcon = Icons.Filled.Lock,
        unselectedIcon = Icons.Outlined.Lock,
        accentSlot = HabitatAccentSlot.FOCUS,
        testTag = "nav_tab_focus",
    ),
    TASKS(
        route = "tasks",
        label = "Tasks",
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        accentSlot = HabitatAccentSlot.TASKS,
        testTag = "nav_tab_tasks",
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        accentSlot = HabitatAccentSlot.SETTINGS,
        testTag = "nav_tab_settings",
    ),
    ;

    fun toChromeItem(): NavChromeItem = NavChromeItem(
        id = route,
        label = label,
        selectedIcon = selectedIcon,
        unselectedIcon = unselectedIcon,
        testTag = testTag,
    )

    companion object {
        fun fromRoute(route: String?): HabitatDestination =
            entries.firstOrNull { it.route == route } ?: TODAY
    }
}
