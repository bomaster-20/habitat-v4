package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.expressive.HabitatMultiTapEscalator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShapeMorphMultiTapTest {
    @Test
    fun nextCountEscalatesAndCapsAtTen() {
        var count = 0
        var last = 0L
        repeat(15) { i ->
            val now = (i + 1) * 300L
            count = HabitatMultiTapEscalator.nextCount(count, last, now)
            last = now
        }
        assertEquals(10, count)
    }

    @Test
    fun nextCountResetsAfterWindowExpires() {
        assertEquals(1, HabitatMultiTapEscalator.nextCount(current = 6, lastTapMs = 1_000L, nowMs = 3_000L))
        assertEquals(7, HabitatMultiTapEscalator.nextCount(current = 6, lastTapMs = 1_000L, nowMs = 2_000L))
    }

    @Test
    fun burstsFireAtFiveAndTenAndScaleBoostIncreases() {
        assertFalse(HabitatMultiTapEscalator.shouldBurst(1))
        assertFalse(HabitatMultiTapEscalator.shouldBurst(4))
        assertTrue(HabitatMultiTapEscalator.shouldBurst(5))
        assertFalse(HabitatMultiTapEscalator.shouldBurst(8))
        assertTrue(HabitatMultiTapEscalator.shouldBurst(10))

        assertTrue(HabitatMultiTapEscalator.scaleBoost(10) > HabitatMultiTapEscalator.scaleBoost(5))
        assertTrue(HabitatMultiTapEscalator.scaleBoost(5) > HabitatMultiTapEscalator.scaleBoost(1))
        assertEquals("Feel & Test", HabitatMultiTapEscalator.labelFor(1))
        assertEquals("Feel & Test ×3", HabitatMultiTapEscalator.labelFor(3))
        assertEquals("Charged ×5", HabitatMultiTapEscalator.labelFor(5))
        assertEquals("MAX ×10!", HabitatMultiTapEscalator.labelFor(10))
    }
}
