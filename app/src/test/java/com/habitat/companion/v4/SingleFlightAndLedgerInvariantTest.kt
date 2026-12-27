package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.Minutes
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class SingleFlightAndLedgerInvariantTest {

    @Test
    fun runExclusiveBlocksConcurrentDuplicateCallsForSameKey() = runBlocking {
        val guard = SingleFlightAction()
        val counter = AtomicInteger(0)

        val results = (1..5).map {
            async {
                guard.runExclusive("proof_submit") {
                    counter.incrementAndGet()
                    delay(80L)
                    "ok"
                }
            }
        }.awaitAll()

        assertEquals(1, counter.get())
        assertEquals(1, results.count { it == "ok" })
        assertTrue(guard.activeKeys.value.isEmpty())
    }

    @Test
    fun inlineMinutesValueClassPreservesArithmetic() {
        val earned = Minutes(25)
        val spent = Minutes(10)
        assertEquals(15, (earned.value - spent.value))
    }
}
