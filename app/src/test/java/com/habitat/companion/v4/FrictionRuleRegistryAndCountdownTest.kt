package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.components.MonotonicCountdownTracker
import com.habitat.companion.v4.core.domain.friction.FrictionDirection
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.time.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrictionRuleRegistryAndCountdownTest {

    @Test
    fun directionalGatingProtectsLooseningAndLeavesBumTimeFree() {
        assertEquals(12, FrictionRuleRegistry.count())
        assertTrue(FrictionRuleRegistry.requiresGate(FrictionRuleRegistry.DAILY_CAP, FrictionDirection.LOOSENING))
        assertFalse(FrictionRuleRegistry.requiresGate(FrictionRuleRegistry.DAILY_CAP, FrictionDirection.TIGHTENING))
        assertFalse(FrictionRuleRegistry.requiresGate(FrictionRuleRegistry.BUM_TIME_SPEND, FrictionDirection.LOOSENING))
        assertTrue(FrictionRuleRegistry.requiresGate(FrictionRuleRegistry.DESTRUCTIVE_WIPE, FrictionDirection.NEUTRAL))
        assertEquals(FrictionDirection.LOOSENING, FrictionRuleRegistry.classifyEconomyMode(0, 2))
        assertEquals(FrictionDirection.TIGHTENING, FrictionRuleRegistry.classifyEconomyMode(2, 1))
    }

    @Test
    fun monotonicCountdownPausesOnBackgroundAndIgnoresWallClockJump() {
        val clock = FakeClock(initialWallMs = 1_000_000L, initialMonotonicMs = 5_000L)
        val tracker = MonotonicCountdownTracker(totalSeconds = 30, clock = clock)

        clock.advanceMonotonicOnly(10_000L)
        assertEquals(20, tracker.remainingSeconds())
        assertFalse(tracker.isComplete())

        tracker.pause()
        clock.jumpWallTo(600_000L)
        clock.advanceMonotonicOnly(25_000L)
        assertEquals(20, tracker.remainingSeconds())

        tracker.resume()
        clock.advanceMonotonicOnly(20_000L)
        assertEquals(0, tracker.remainingSeconds())
        assertTrue(tracker.isComplete())
    }
}
