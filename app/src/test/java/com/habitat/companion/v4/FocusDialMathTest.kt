package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.focus.FocusDialMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDialMathTest {

    @Test
    fun mapsFractionSweepAndDefault90Cap() {
        assertEquals(90, FocusDialMath.MAX_MINUTES)
        assertEquals(0f, FocusDialMath.minutesToFraction(5), 1e-4f)
        assertEquals(1f, FocusDialMath.minutesToFraction(90), 1e-4f)
        assertEquals(0f, FocusDialMath.minutesToSweepDegrees(5), 1e-4f)
        assertEquals(180f, FocusDialMath.minutesToSweepDegrees(90), 1e-4f)
        assertEquals(90f, FocusDialMath.minutesToSweepDegrees(47), 2f)

        assertEquals(5, FocusDialMath.fractionToSnappedMinutes(-0.5f))
        assertEquals(90, FocusDialMath.fractionToSnappedMinutes(1.5f))
        assertEquals(25, FocusDialMath.snapToFive(23))
        assertEquals(30, FocusDialMath.snapToFive(28))
    }

    @Test
    fun supportsConfigurableCapAndTickSteps() {
        assertEquals(1f, FocusDialMath.minutesToFraction(120, maxMinutes = 120), 1e-4f)
        assertEquals(23, FocusDialMath.snapToStep(23, maxMinutes = 90, stepMinutes = 1))
        assertEquals(30, FocusDialMath.snapToStep(24, maxMinutes = 90, stepMinutes = 15))
        assertEquals(listOf(15, 25, 45, 60), FocusDialMath.quickChipsForCap(60))
        assertEquals(listOf(15, 25, 45, 60, 90), FocusDialMath.quickChipsForCap(90))
        assertEquals(5, FocusDialMath.estimateEarnMinutes(25))
    }

    @Test
    fun convertsTouchOffsetsOnLeftTopAndRight() {
        assertEquals(5, FocusDialMath.touchOffsetToMinutes(-100f, 0f))
        assertEquals(50, FocusDialMath.touchOffsetToMinutes(0f, -100f))
        assertEquals(90, FocusDialMath.touchOffsetToMinutes(100f, 0f))
        assertEquals(5, FocusDialMath.touchOffsetToMinutes(-80f, 40f))
        assertEquals(90, FocusDialMath.touchOffsetToMinutes(80f, 40f))
    }

    @Test
    fun handlesProximityScaleMilestonesLabelsAndRounds() {
        assertEquals(1.65f, FocusDialMath.tickProximityScale(60, 60), 1e-3f)
        assertEquals(1f, FocusDialMath.tickProximityScale(90, 60), 1e-3f)
        assertTrue(FocusDialMath.tickProximityScale(65, 60) > 1.2f)

        assertTrue(FocusDialMath.isMilestoneTick(5))
        assertTrue(FocusDialMath.isMilestoneTick(15))
        assertTrue(FocusDialMath.isMilestoneTick(60))
        assertFalse(FocusDialMath.isMilestoneTick(25))

        assertEquals("25m", FocusDialMath.formatDurationLabel(25))
        assertEquals("1h", FocusDialMath.formatDurationLabel(60))
        assertEquals("1h 30m", FocusDialMath.formatDurationLabel(90))

        assertEquals(2, FocusDialMath.clampPomodoroRounds(0))
        assertEquals(12, FocusDialMath.clampPomodoroRounds(99))
    }
}
