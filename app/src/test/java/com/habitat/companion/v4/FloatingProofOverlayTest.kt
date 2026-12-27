package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.feature.proof.FloatingProofWindowMath
import com.habitat.companion.v4.feature.proof.LastFiveFilter
import com.habitat.companion.v4.feature.proof.ProofLastFiveFilterMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingProofOverlayTest {
    private val clock = FakeClock(1_775_800_000_000L)

    private fun sampleProof(id: String, status: ProofStatus, ageMin: Long): ProofRecord = ProofRecord(
        id = id, taskTitle = "Proof $id", category = "Tasks", tier = ProofTier.QUICK,
        status = status, tags = emptyList(), verdictNote = "desk", awardedMinutes = 10,
        photoPath = "/tmp/$id.jpg", createdAtEpochMs = clock.wallNowMs() - ageMin * 60_000L,
    )

    @Test
    fun clampHeightRespectsMin160AndMax78Percent() {
        assertEquals(160f, FloatingProofWindowMath.clampHeightDp(80f, 800f), 0.01f)
        assertEquals(624f, FloatingProofWindowMath.clampHeightDp(900f, 800f), 0.01f)
        assertEquals(360f, FloatingProofWindowMath.clampHeightDp(360f, 800f), 0.01f)
    }

    @Test
    fun swipeDownDismissesOnHighVelocityOrDistanceOnly() {
        assertTrue(FloatingProofWindowMath.shouldDismissOnSwipeDown(1300f, 20f))
        assertTrue(FloatingProofWindowMath.shouldDismissOnSwipeDown(100f, 160f))
        assertFalse(FloatingProofWindowMath.shouldDismissOnSwipeDown(300f, 40f))
    }

    @Test
    fun lastFiveFilterCapsAtFiveAndFiltersByStatus() {
        val proofs = (1..8).map { i ->
            val st = when {
                i % 3 == 0 -> ProofStatus.FAILED
                i % 2 == 0 -> ProofStatus.PENDING_RETRY
                else -> ProofStatus.SAVED_PASS
            }
            sampleProof("p$i", st, i.toLong())
        }
        val allFive = ProofLastFiveFilterMath.filterLastFive(proofs, LastFiveFilter.ALL)
        assertEquals(5, allFive.size)
        assertEquals("p1", allFive.first().id)
        assertTrue(ProofLastFiveFilterMath.filterLastFive(proofs, LastFiveFilter.APPROVED).all { it.status == ProofStatus.SAVED_PASS })
        assertTrue(ProofLastFiveFilterMath.filterLastFive(proofs, LastFiveFilter.PENDING).all { it.status == ProofStatus.PENDING_RETRY })
        assertTrue(ProofLastFiveFilterMath.filterLastFive(proofs, LastFiveFilter.FAILED).all { it.status == ProofStatus.FAILED })
    }
}
