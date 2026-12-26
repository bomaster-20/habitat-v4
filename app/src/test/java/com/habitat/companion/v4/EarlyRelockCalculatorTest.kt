package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.timebank.ActiveUnlockSession
import com.habitat.companion.v4.core.domain.timebank.EarlyRelockCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class EarlyRelockCalculatorTest {
    @Test
    fun calculatesWholeUnusedMinutesWithClockSkewAndZeroClamp() {
        val start = 1_000_000L
        val session = ActiveUnlockSession(
            startedAtEpochMs = start,
            plannedMinutes = 10,
            spentLedgerIdempotencyKey = "curbox:req-42",
            endsAtEpochMs = start + 10 * 60_000L,
        )

        assertEquals(9, EarlyRelockCalculator.unusedWholeMinutes(session, start + 60_000L))
        assertEquals(8, EarlyRelockCalculator.unusedWholeMinutes(session, start + 61_000L))
        assertEquals(10, EarlyRelockCalculator.unusedWholeMinutes(session, start - 30_000L))
        assertEquals(0, EarlyRelockCalculator.unusedWholeMinutes(session, start + 12 * 60_000L))
        assertEquals("refund:curbox:req-42", EarlyRelockCalculator.refundIdempotencyKey(session))
    }
}
