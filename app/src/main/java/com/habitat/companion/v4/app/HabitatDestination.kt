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
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.HabitatAccentSlot

enum class HabitatDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val accentSlot: HabitatAccentSlot,
    val testTag: String,
    val motionKind: IconMotionKind,
) {
    TODAY(
        route = "today",
        label = "Today",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        accentSlot = HabitatAccentSlot.TODAY,
        testTag = "nav_tab_today",
        motionKind = IconMotionKind.TILT_BOUNCE,
    ),
    FOCUS(
        route = "focus",
        label = "Focus",
        selectedIcon = Icons.Filled.Lock,
        unselectedIcon = Icons.Outlined.Lock,
        accentSlot = HabitatAccentSlot.FOCUS,
        testTag = "nav_tab_focus",
        motionKind = IconMotionKind.PULSE_LOCK,
    ),
    TASKS(
        route = "tasks",
        label = "Tasks",
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        accentSlot = HabitatAccentSlot.TASKS,
        testTag = "nav_tab_tasks",
        motionKind = IconMotionKind.HINGE_FLIP,
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        accentSlot = HabitatAccentSlot.SETTINGS,
        testTag = "nav_tab_settings",
        motionKind = IconMotionKind.SPIN_SETTLE,
    ),
    ;

    fun toChromeItem(): NavChromeItem = NavChromeItem(
        id = route,
        label = label,
        selectedIcon = selectedIcon,
        unselectedIcon = unselectedIcon,
        testTag = testTag,
        motionKind = motionKind,
    )

    companion object {
        fun fromRoute(route: String?): HabitatDestination =
            entries.firstOrNull { it.route == route } ?: TODAY
    }
}
