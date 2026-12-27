package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayfulVibesAndEasterEggsTest {
    @Test
    fun lateNightAndFiveTapAndSecretRespectToggle() {
        assertNotNull(PlayfulVibesCatalog.lateNightOwlLine(2, true))
        assertNull(PlayfulVibesCatalog.lateNightOwlLine(14, true))
        assertNull(PlayfulVibesCatalog.lateNightOwlLine(2, false))

        assertNotNull(PlayfulVibesCatalog.lockedFiveTapRoast(5, true))
        assertNull(PlayfulVibesCatalog.lockedFiveTapRoast(4, true))
        assertNull(PlayfulVibesCatalog.lockedFiveTapRoast(5, false))

        assertTrue(PlayfulVibesCatalog.isSecretUnlocked(7, true))
        assertFalse(PlayfulVibesCatalog.isSecretUnlocked(6, true))
        assertFalse(PlayfulVibesCatalog.isSecretUnlocked(10, false))
    }

    @Test
    fun frictionCountdownLinesAndRanksAndQuipsWorkDeterministically() {
        assertEquals("Future you is watching.", PlayfulVibesCatalog.frictionLineAt(25, true))
        assertEquals("Still sure?", PlayfulVibesCatalog.frictionLineAt(15, true))
        assertEquals("Alright, your call.", PlayfulVibesCatalog.frictionLineAt(5, true))
        assertEquals("Unlocked.", PlayfulVibesCatalog.frictionLineAt(0, true))

        assertEquals("Warm-Up", PlayfulVibesCatalog.streakRank(1))
        assertEquals("Locked In", PlayfulVibesCatalog.streakRank(5))
        assertEquals("Momentum", PlayfulVibesCatalog.streakRank(14))
        assertEquals("Unbothered", PlayfulVibesCatalog.streakRank(30))
        assertEquals("Machine", PlayfulVibesCatalog.streakRank(60))

        assertEquals(12, PlayfulVibesCatalog.emptyBoardQuips.size)
        assertEquals("Nothing here yet.", PlayfulVibesCatalog.emptyBoardQuip(0, false))
        assertEquals("Classic sprint", PlayfulVibesCatalog.dialDurationMood(25, true))
        assertEquals("Lock the door", PlayfulVibesCatalog.dialDurationMood(90, true))
        assertNotNull(PlayfulVibesCatalog.sixtyMinuteSlackStamp(60, alreadyShown = false, enabled = true))
        assertNull(PlayfulVibesCatalog.sixtyMinuteSlackStamp(60, alreadyShown = true, enabled = true))
    }
}
