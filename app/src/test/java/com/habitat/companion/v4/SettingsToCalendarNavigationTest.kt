package com.habitat.companion.v4

import com.habitat.companion.v4.app.HabitatDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsToCalendarNavigationTest {
    @Test
    fun calendarDestinationResolvesDeterministicallyWithAndWithoutLedgerTab() {
        val defaultTabs = HabitatDestination.visibleTabs(showLedgerTab = false)
        assertEquals(listOf(HabitatDestination.HOME, HabitatDestination.TASKS, HabitatDestination.CALENDAR), defaultTabs)
        assertEquals(2, defaultTabs.indexOf(HabitatDestination.CALENDAR))

        val expandedTabs = HabitatDestination.visibleTabs(showLedgerTab = true)
        assertEquals(
            listOf(HabitatDestination.HOME, HabitatDestination.TASKS, HabitatDestination.CALENDAR, HabitatDestination.LEDGER),
            expandedTabs,
        )
        assertEquals(2, expandedTabs.indexOf(HabitatDestination.CALENDAR))
        assertEquals(HabitatDestination.CALENDAR, HabitatDestination.fromRoute("calendar"))
    }

    @Test
    fun settingsNavigationFromCalendarPreservesTargetIndex() {
        val pendingTab: HabitatDestination? = HabitatDestination.CALENDAR
        val tabs = HabitatDestination.visibleTabs(showLedgerTab = false)
        val idx = pendingTab?.let { tabs.indexOf(it) } ?: -1
        assertTrue(idx >= 0)
        assertEquals(HabitatDestination.CALENDAR, tabs[idx])
    }
}
