package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.focus.FocusDialMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDialMathTest {

    @Test
    fun mapsFractionSweepAndFiveMinuteSnapping() {
        assertEquals(0f, FocusDialMath.minutesToFraction(5), 1e-4f)
        assertEquals(1f, FocusDialMath.minutesToFraction(180), 1e-4f)
        assertEquals(0f, FocusDialMath.minutesToSweepDegrees(5), 1e-4f)
        assertEquals(180f, FocusDialMath.minutesToSweepDegrees(180), 1e-4f)
        assertEquals(90f, FocusDialMath.minutesToSweepDegrees(92), 1f)

        assertEquals(5, FocusDialMath.fractionToSnappedMinutes(-0.5f))
        assertEquals(180, FocusDialMath.fractionToSnappedMinutes(1.5f))
        assertEquals(25, FocusDialMath.snapToFive(23))
        assertEquals(30, FocusDialMath.snapToFive(28))
    }

    @Test
    fun convertsTouchOffsetsOnLeftTopAndRight() {
        assertEquals(5, FocusDialMath.touchOffsetToMinutes(-100f, 0f))
        assertEquals(95, FocusDialMath.touchOffsetToMinutes(0f, -100f))
        assertEquals(180, FocusDialMath.touchOffsetToMinutes(100f, 0f))
        // Below centerline clamps to nearest side
        assertEquals(5, FocusDialMath.touchOffsetToMinutes(-80f, 40f))
        assertEquals(180, FocusDialMath.touchOffsetToMinutes(80f, 40f))
    }

    @Test
    fun handlesProximityScaleMajorTicksLabelsAndRounds() {
        assertEquals(1.65f, FocusDialMath.tickProximityScale(60, 60), 1e-3f)
        assertEquals(1f, FocusDialMath.tickProximityScale(90, 60), 1e-3f)
        assertTrue(FocusDialMath.tickProximityScale(65, 60) > 1.2f)

        assertTrue(FocusDialMath.isMajorTick(5))
        assertTrue(FocusDialMath.isMajorTick(60))
        assertFalse(FocusDialMath.isMajorTick(25))

        assertEquals("25m", FocusDialMath.formatDurationLabel(25))
        assertEquals("1h", FocusDialMath.formatDurationLabel(60))
        assertEquals("1h 30m", FocusDialMath.formatDurationLabel(90))

        assertEquals(2, FocusDialMath.clampPomodoroRounds(0))
        assertEquals(12, FocusDialMath.clampPomodoroRounds(99))
        assertEquals(4, FocusDialMath.clampPomodoroRounds(4))
    }
}
