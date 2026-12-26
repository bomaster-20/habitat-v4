package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BluntQuotePoolTest {
    @Test
    fun poolsContainExpectedSizesAndLeadQuotes() {
        assertEquals(15, BluntQuotePool.realityCheckQuotes.size)
        assertEquals(5, BluntQuotePool.confessions.size)
        assertEquals(5, BluntQuotePool.tamperCallouts.size)
        assertEquals("Am I choosing to be a bum?", BluntQuotePool.confessions.first())
        assertEquals(
            "What the fuck are you doing? Why are you being a bum?",
            BluntQuotePool.tamperCallouts.first(),
        )
        assertTrue(BluntQuotePool.realityCheckFor(31).isNotBlank())
    }

    @Test
    fun bumTaskRoastFlagsObviousFillerOnly() {
        assertNotNull(BumTaskRoast.roastOrNull("Scroll TikTok for 20m"))
        assertNotNull(BumTaskRoast.roastOrNull("doomscroll reels"))
        assertNull(BumTaskRoast.roastOrNull("Review Pathology lecture notes"))
    }
}
