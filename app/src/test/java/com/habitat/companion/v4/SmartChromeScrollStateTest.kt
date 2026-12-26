package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.chrome.SmartChromeScrollState
import com.habitat.companion.v4.core.domain.chrome.SmartStripMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartChromeScrollStateTest {

    @Test
    fun hidesPastScrollThresholdAndRevealsOnUpwardFlick() {
        val initial = SmartChromeScrollState()
        assertEquals(SmartStripMode.FULL, initial.effectiveStripMode)
        assertTrue(initial.bottomChromeVisible)

        val partial = initial.onScrollDelta(-40f, hideThresholdPx = 72f)
        assertTrue(partial.barsVisible)

        val hidden = partial.onScrollDelta(-40f, hideThresholdPx = 72f)
        assertFalse(hidden.barsVisible)
        assertEquals(SmartStripMode.HIDDEN, hidden.effectiveStripMode)
        assertFalse(hidden.bottomChromeVisible)

        val revealed = hidden.onScrollDelta(40f, showThresholdPx = 36f)
        assertTrue(revealed.barsVisible)
        assertEquals(SmartStripMode.FULL, revealed.effectiveStripMode)
        assertTrue(revealed.bottomChromeVisible)
    }

    @Test
    fun showsMicroPillForUrgentTimerAndRespectsPeekForceHiddenAndTopReached() {
        assertEquals(2_500L, SmartChromeScrollState.PEEK_DURATION_MS)
        val hiddenUrgent = SmartChromeScrollState()
            .withUrgentTimer(true)
            .onScrollDelta(-100f)
        assertEquals(SmartStripMode.MICRO_PILL, hiddenUrgent.effectiveStripMode)
        assertFalse(hiddenUrgent.bottomChromeVisible)

        val peeking = hiddenUrgent.withPeek(true)
        assertEquals(SmartStripMode.FULL, peeking.effectiveStripMode)
        assertTrue(peeking.bottomChromeVisible)

        val forced = peeking.withForceHidden(true)
        assertEquals(SmartStripMode.HIDDEN, forced.effectiveStripMode)
        assertFalse(forced.bottomChromeVisible)

        val backAtTop = hiddenUrgent.onTopReached()
        assertTrue(backAtTop.barsVisible)
        assertEquals(SmartStripMode.FULL, backAtTop.effectiveStripMode)
    }

    @Test
    fun staysVisibleWhenAutoHideDisabled() {
        val disabled = SmartChromeScrollState(autoHideEnabled = false).onScrollDelta(-500f)
        assertEquals(SmartStripMode.FULL, disabled.effectiveStripMode)
        assertTrue(disabled.bottomChromeVisible)
    }
}
