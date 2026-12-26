package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.greeting.MidnightOilGreeting
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MidnightOilGreetingTest {
    @Test
    fun boundaryHoursMatchMidnightOilWindow() {
        assertFalse(MidnightOilGreeting.forHourMinute(1, 59).isMidnightOil)
        assertTrue(MidnightOilGreeting.forHourMinute(2, 0).isMidnightOil)
        assertTrue(MidnightOilGreeting.forHourMinute(4, 59).isMidnightOil)
        assertFalse(MidnightOilGreeting.forHourMinute(5, 0).isMidnightOil)
        assertFalse(MidnightOilGreeting.forHourMinute(14, 0).isMidnightOil)
    }
}
