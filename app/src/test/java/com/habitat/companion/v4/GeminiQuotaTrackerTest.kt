package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.ai.GeminiQuotaState
import com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime

class GeminiQuotaTrackerTest {
    @Test
    fun defaultBudgetIsTwentyAndTracksSuccessesUntilRollover() {
        val day1Noon = ZonedDateTime.of(2026, 12, 28, 12, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val initial = GeminiQuotaState()
        assertEquals(20, initial.rpdBudget)

        val after1 = GeminiQuotaTracker.recordSuccess(initial, day1Noon)
        val after2 = GeminiQuotaTracker.recordSuccess(after1, day1Noon + 60_000L)
        assertEquals(2, after2.usedToday)
        assertEquals(18, after2.remaining)
        assertEquals("2026-12-28", after2.lastResetDatePt)
        assertTrue(GeminiQuotaTracker.formatReadout(after2, day1Noon).contains("2 / 20 used · 18 left"))

        val nextDayMidnight = ZonedDateTime.of(2026, 12, 29, 0, 0, 1, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val rolled = GeminiQuotaTracker.rolloverIfNeeded(after2, nextDayMidnight)
        assertEquals(0, rolled.usedToday)
        assertEquals(20, rolled.remaining)
        assertFalse(rolled.exhaustedUntilReset)
        assertEquals("2026-12-29", rolled.lastResetDatePt)
    }

    @Test
    fun nextResetEpochMsIsDstSafeAcrossSpringForwardAndFallBack() {
        // US DST spring forward 2026-03-08 (23-hour day in America/Los_Angeles)
        val springStart = ZonedDateTime.of(2026, 3, 8, 1, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val springNext = GeminiQuotaTracker.nextResetEpochMs(springStart)
        val expectedSpringNext = ZonedDateTime.of(2026, 3, 9, 0, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        assertEquals(expectedSpringNext, springNext)
        val springDayStart = ZonedDateTime.of(2026, 3, 8, 0, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        assertEquals(23L * 3_600_000L, springNext - springDayStart)

        // US DST fall back 2026-11-01 (25-hour day in America/Los_Angeles)
        val fallStart = ZonedDateTime.of(2026, 11, 1, 1, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val fallNext = GeminiQuotaTracker.nextResetEpochMs(fallStart)
        val expectedFallNext = ZonedDateTime.of(2026, 11, 2, 0, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        assertEquals(expectedFallNext, fallNext)
        val fallDayStart = ZonedDateTime.of(2026, 11, 1, 0, 0, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        assertEquals(25L * 3_600_000L, fallNext - fallDayStart)
    }

    @Test
    fun http429ExhaustsRemainingUntilNextPtDay() {
        val t1 = ZonedDateTime.of(2026, 12, 28, 18, 30, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val state = GeminiQuotaTracker.recordRateLimited429(GeminiQuotaState(usedToday = 5, rpdBudget = 20, lastResetDatePt = "2026-12-28"), t1)
        assertTrue(state.exhaustedUntilReset)
        assertEquals(0, state.remaining)
        assertEquals(1f, state.fractionUsed, 0.0001f)
        assertTrue(GeminiQuotaTracker.formatReadout(state, t1).contains("Exhausted (HTTP 429)"))

        val nextDay = ZonedDateTime.of(2026, 12, 29, 0, 5, 0, 0, GeminiQuotaTracker.PT_ZONE).toInstant().toEpochMilli()
        val reset = GeminiQuotaTracker.rolloverIfNeeded(state, nextDay)
        assertFalse(reset.exhaustedUntilReset)
        assertEquals(20, reset.remaining)
    }

    @Test
    fun estimatesImageTokensAndCostByModelPreset() {
        assertEquals(258, GeminiQuotaTracker.estimateImageTokens(ocrHighDetail = false))
        assertEquals(516, GeminiQuotaTracker.estimateImageTokens(ocrHighDetail = true))
        val liteCost = GeminiQuotaTracker.estimateCostUsd(inputTokens = 1_000_000, outputTokens = 1_000_000, modelId = "gemini-3.5-flash-lite")
        assertEquals(2.80, liteCost, 0.0001)
        val hydrogenCost = GeminiQuotaTracker.estimateCostUsd(inputTokens = 1_000_000, outputTokens = 1_000_000, modelId = "gemini-4-hydrogen")
        assertEquals(9.00, hydrogenCost, 0.0001)
    }
}
