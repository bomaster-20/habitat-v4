package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.wrapped.WrappedPeriod
import com.habitat.companion.v4.core.domain.wrapped.WrappedRecapBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WrappedRecapBuilderTest {
    private val zone = ZoneId.of("UTC")
    private val fridaySat = setOf(HabitatWeekday.FRIDAY, HabitatWeekday.SATURDAY)

    @Test
    fun handlesEmptyDataSafely() {
        val recap = WrappedRecapBuilder.build(
            period = WrappedPeriod.WEEKLY,
            proofs = emptyList(),
            entries = emptyList(),
            weekendDays = fridaySat,
            nowEpochMs = epoch(2026, 5, 12),
            zoneId = zone,
        )
        assertEquals(0, recap.savedPassCount)
        assertEquals(0, recap.passRatePercent)
        assertEquals(0, recap.collagePhotoPaths.size)
        assertEquals("None yet", recap.topCategory)
    }

    @Test
    fun aggregatesWeeklyMonthlyYearlyAndCapsCollageAtNine() {
        val now = epoch(2026, 5, 12) // Tuesday
        val proofs = (1..12).map { i ->
            ProofRecord(
                id = "p$i",
                taskTitle = "Task $i",
                tier = ProofTier.QUICK,
                status = if (i <= 10) ProofStatus.SAVED_PASS else ProofStatus.FAILED,
                category = if (i % 2 == 0) "Study" else "Coding",
                tags = listOf("exam", if (i % 2 == 0) "bio" else "kt"),
                verdictNote = "ok",
                awardedMinutes = if (i <= 10) 10 else 0,
                photoPath = "/proofs/p$i.jpg",
                createdAtEpochMs = epoch(2026, 5, 11),
            )
        }
        val entries = listOf(
            TimeBankEntry(1, 100, TimeBankEntryType.EARN, "Earned", "k1", epoch(2026, 5, 11)),
            TimeBankEntry(2, -30, TimeBankEntryType.SPEND_UNLOCK, "Unlock", "k2", epoch(2026, 5, 12)),
        )

        val weekly = WrappedRecapBuilder.build(WrappedPeriod.WEEKLY, proofs, entries, fridaySat, nowEpochMs = now, zoneId = zone)
        assertEquals(10, weekly.savedPassCount)
        assertEquals(2, weekly.failedCount)
        assertEquals(83, weekly.passRatePercent)
        assertEquals(100, weekly.earnedMinutes)
        assertEquals(30, weekly.spentMinutes)
        assertEquals(70, weekly.netBalanceMinutes)
        assertEquals(WrappedRecapBuilder.MAX_COLLAGE_PHOTOS, weekly.collagePhotoPaths.size)
        assertTrue(weekly.shareText.contains("83%"))

        val monthly = WrappedRecapBuilder.build(WrappedPeriod.MONTHLY, proofs, entries, fridaySat, nowEpochMs = now, zoneId = zone)
        val yearly = WrappedRecapBuilder.build(WrappedPeriod.YEARLY, proofs, entries, fridaySat, nowEpochMs = now, zoneId = zone)
        assertEquals(10, monthly.savedPassCount)
        assertEquals(10, yearly.savedPassCount)
    }

    private fun epoch(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day).atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
}
