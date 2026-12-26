package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory
import com.habitat.companion.v4.core.domain.timebank.TimeBankCapsAndPiggyBank
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimeBankCapsAndPiggyBankTest {

    private val cairoTz: TimeZone = TimeZone.getTimeZone("Africa/Cairo")

    private fun epochAt(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int = 0): Long =
        Calendar.getInstance(cairoTz).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun clampsCreditToDailyCap() {
        assertEquals(15, TimeBankCapsAndPiggyBank.clampCreditToDailyCap(requestedMinutes = 30, earnedTodayMinutes = 45, capMinutes = 60))
        assertEquals(0, TimeBankCapsAndPiggyBank.clampCreditToDailyCap(requestedMinutes = 20, earnedTodayMinutes = 60, capMinutes = 60))
        assertEquals(0, TimeBankCapsAndPiggyBank.clampCreditToDailyCap(requestedMinutes = -5, earnedTodayMinutes = 10, capMinutes = 60))
        assertEquals(20, TimeBankCapsAndPiggyBank.clampCreditToDailyCap(requestedMinutes = 20, earnedTodayMinutes = 10, capMinutes = 60))
    }

    @Test
    fun computesPiggyBankForEgyptFriSatWeekend() {
        val thursday = epochAt(2026, Calendar.MAY, 7, 14) // Thu
        val friday = epochAt(2026, Calendar.MAY, 8, 14)   // Fri
        val saturday = epochAt(2026, Calendar.MAY, 9, 14) // Sat
        val sunday = epochAt(2026, Calendar.MAY, 10, 14)  // Sun

        assertFalse(TimeBankCapsAndPiggyBank.isWeekendDay(thursday, AppSettings.DEFAULT_WEEKEND_DAYS, cairoTz))
        assertTrue(TimeBankCapsAndPiggyBank.isWeekendDay(friday, AppSettings.DEFAULT_WEEKEND_DAYS, cairoTz))
        assertTrue(TimeBankCapsAndPiggyBank.isWeekendDay(saturday, AppSettings.DEFAULT_WEEKEND_DAYS, cairoTz))
        assertFalse(TimeBankCapsAndPiggyBank.isWeekendDay(sunday, AppSettings.DEFAULT_WEEKEND_DAYS, cairoTz))

        assertEquals(20, TimeBankCapsAndPiggyBank.computePiggyBankMinutes(100, AppSettings.DEFAULT_WEEKEND_DAYS, thursday, cairoTz))
        assertEquals(100, TimeBankCapsAndPiggyBank.computePiggyBankMinutes(100, AppSettings.DEFAULT_WEEKEND_DAYS, friday, cairoTz))
        assertEquals(100, TimeBankCapsAndPiggyBank.computePiggyBankMinutes(100, AppSettings.DEFAULT_WEEKEND_DAYS, saturday, cairoTz))
        assertEquals(0, TimeBankCapsAndPiggyBank.computePiggyBankMinutes(-10, AppSettings.DEFAULT_WEEKEND_DAYS, friday, cairoTz))
    }

    @Test
    fun computesStartOfDayClassifyCategoryAndValidateUnlockSpend() {
        val midDay = epochAt(2026, Calendar.MAY, 7, 18, 42)
        val midnight = epochAt(2026, Calendar.MAY, 7, 0, 0)
        assertEquals(midnight, TimeBankCapsAndPiggyBank.startOfDayEpochMs(midDay, cairoTz))

        assertEquals(BumTimeCategory.LABS, TimeBankCapsAndPiggyBank.classifyCategory("Network lab submission"))
        assertEquals(BumTimeCategory.LECTURES, TimeBankCapsAndPiggyBank.classifyCategory("Watch lecture 4"))
        assertEquals(BumTimeCategory.ANKI, TimeBankCapsAndPiggyBank.classifyCategory("Daily deck review"))
        assertEquals(BumTimeCategory.TASKS, TimeBankCapsAndPiggyBank.classifyCategory("Buy groceries"))

        assertNotNull(TimeBankCapsAndPiggyBank.validateUnlockSpend(0, 50))
        assertNotNull(TimeBankCapsAndPiggyBank.validateUnlockSpend(121, 200))
        assertNotNull(TimeBankCapsAndPiggyBank.validateUnlockSpend(40, 25))
        assertNull(TimeBankCapsAndPiggyBank.validateUnlockSpend(25, 25))
    }
}
