package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.chrome.BottomNavMode
import com.habitat.companion.v4.core.domain.chrome.GearTapOutcome
import com.habitat.companion.v4.core.domain.chrome.HabitatNavMath
import com.habitat.companion.v4.core.domain.chrome.SmartChromeScrollState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavDirectionAndSlimBarTest {
    @Test
    fun travelDirectionIsSignedLeftRightAndRightLeft() {
        assertEquals(1f, HabitatNavMath.travelDirection(0, 2), 0.001f)
        assertEquals(-1f, HabitatNavMath.travelDirection(2, 0), 0.001f)
        assertEquals(1f, HabitatNavMath.travelDirection(1, 1, dragDelta = 24f), 0.001f)
        assertEquals(-1f, HabitatNavMath.travelDirection(1, 1, dragDelta = -12f), 0.001f)
        assertEquals(0f, HabitatNavMath.travelDirection(1, 1, dragDelta = 0f), 0.001f)
    }

    @Test
    fun indicatorSkewMatchesTravelSignAndStretchPeaksMidFlight() {
        assertTrue(HabitatNavMath.indicatorSkewDegrees(1f, 0.5f) > 0f)
        assertTrue(HabitatNavMath.indicatorSkewDegrees(-1f, 0.5f) < 0f)
        assertEquals(0f, HabitatNavMath.indicatorSkewDegrees(1f, 0f), 0.001f)
        assertTrue(HabitatNavMath.indicatorStretchX(0.5f) > HabitatNavMath.indicatorStretchX(0f))
    }

    @Test
    fun labelsOnlyShowWhenSelectedAndGearPopsSettingsSubpage() {
        assertTrue(HabitatNavMath.shouldShowTabLabel(true))
        assertFalse(HabitatNavMath.shouldShowTabLabel(false))
        assertEquals(GearTapOutcome.POP_TO_SETTINGS_ROOT, HabitatNavMath.resolveGearTapRoute("settings", true))
        assertEquals(GearTapOutcome.OPEN_SETTINGS, HabitatNavMath.resolveGearTapRoute("home", false))
    }

    @Test
    fun scrollDownSwitchesToSlimBarAndTapRevealsFullPill() {
        var state = SmartChromeScrollState(autoHideEnabled = true, barsVisible = true)
        assertEquals(BottomNavMode.FULL_PILL, state.bottomNavMode)
        state = state.onScrollDelta(-120f)
        assertEquals(BottomNavMode.SLIM_BAR, state.bottomNavMode)
        state = state.onSlimBarRevealed()
        assertEquals(BottomNavMode.FULL_PILL, state.bottomNavMode)
        state = state.withForceHidden(true)
        assertEquals(BottomNavMode.HIDDEN, state.bottomNavMode)
    }
}
