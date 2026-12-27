package com.habitat.companion.v4.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.habitat.companion.v4.core.design.components.NavChromeItem
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.HabitatAccentSlot

/**
 * Primary navigation destinations.
 * Slice 4.5: Proofs tab destroyed (camera floats over live screen, full Proof Log moved to Settings -> Data & Proof Log).
 * Ledger tab hidden by default (reachable via BumTimeBankSheet -> History).
 */
enum class HabitatDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val accentSlot: HabitatAccentSlot,
    val testTag: String,
    val motionKind: IconMotionKind,
) {
    HOME(
        route = "home",
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        accentSlot = HabitatAccentSlot.HOME,
        testTag = "nav_tab_home",
        motionKind = IconMotionKind.TILT_BOUNCE,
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
    CALENDAR(
        route = "calendar",
        label = "Calendar",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        accentSlot = HabitatAccentSlot.CALENDAR,
        testTag = "nav_tab_calendar",
        motionKind = IconMotionKind.SPRING_POP,
    ),
    LEDGER(
        route = "ledger",
        label = "Ledger",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        accentSlot = HabitatAccentSlot.LEDGER,
        testTag = "nav_tab_ledger",
        motionKind = IconMotionKind.SPRING_POP,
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
        val pillTabs: List<HabitatDestination> = listOf(HOME, TASKS, CALENDAR)
        val allTabs: List<HabitatDestination> = listOf(HOME, TASKS, CALENDAR, LEDGER)

        fun visibleTabs(showLedgerTab: Boolean): List<HabitatDestination> =
            if (showLedgerTab) allTabs else pillTabs

        fun fromRoute(route: String?): HabitatDestination =
            entries.firstOrNull { it.route == route } ?: HOME
    }
}
