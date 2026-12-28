package com.habitat.companion.v4

import com.habitat.companion.v4.feature.settings.SettingsRoute
import com.habitat.companion.v4.feature.settings.SettingsSearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSearchRouteWiringTest {
    @Test
    fun keySearchQueriesResolveToExactRoutesDecksAndAnchors() {
        val barHit = SettingsSearchIndex.filter("bar").first()
        assertEquals(SettingsRoute.STUDIO, barHit.route)
        assertEquals("CHROME", barHit.targetDeck)
        assertEquals("studio_chrome", barHit.focusAnchorId)

        val geminiHit = SettingsSearchIndex.filter("gemini").first()
        assertEquals(SettingsRoute.INTEGRATIONS, geminiHit.route)
        assertEquals("gemini_card", geminiHit.focusAnchorId)

        val quotaHit = SettingsSearchIndex.filter("quota").first()
        assertEquals(SettingsRoute.INTEGRATIONS, quotaHit.route)
        assertEquals("gemini_quota", quotaHit.focusAnchorId)

        val curboxHit = SettingsSearchIndex.filter("curbox").first()
        assertEquals(SettingsRoute.INTEGRATIONS, curboxHit.route)
        assertEquals("curbox_card", curboxHit.focusAnchorId)

        val calendarHit = SettingsSearchIndex.filter("calendar").first()
        assertEquals(SettingsRoute.INTEGRATIONS, calendarHit.route)
        assertEquals("calendar_card", calendarHit.focusAnchorId)

        val repeatHit = SettingsSearchIndex.filter("repeat").first()
        assertEquals(SettingsRoute.FEATURES, repeatHit.route)
        assertEquals("tasks_defaults", repeatHit.focusAnchorId)

        val yapHit = SettingsSearchIndex.filter("yap").first()
        assertEquals(SettingsRoute.FEATURES, yapHit.route)
        assertEquals("tasks_defaults", yapHit.focusAnchorId)
    }

    @Test
    fun tasksOrgLiveBridgeAndOptionCJargonAreGoneFromSearchIndex() {
        assertTrue(SettingsSearchIndex.filter("tasks.org").isEmpty())
        assertTrue(SettingsSearchIndex.filter("option c").isEmpty())
    }
}
