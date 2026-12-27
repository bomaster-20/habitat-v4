package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.feature.proof.LastFiveFilter
import com.habitat.companion.v4.feature.proof.ProofDrawerSnapMath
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
    fun clampHeightRespectsPeek32AndExpanded85Percent() {
        assertEquals(256f, ProofDrawerSnapMath.clampHeightDp(80f, 800f), 0.01f)
        assertEquals(680f, ProofDrawerSnapMath.clampHeightDp(900f, 800f), 0.01f)
        assertEquals(360f, ProofDrawerSnapMath.clampHeightDp(360f, 800f), 0.01f)
    }

    @Test
    fun swipeDownDismissesOnHighVelocityNearPeekOnly() {
        assertTrue(ProofDrawerSnapMath.shouldDismiss(velocityDownPx = 1300f, heightDp = 260f, peekDp = 256f))
        assertFalse(ProofDrawerSnapMath.shouldDismiss(velocityDownPx = 1300f, heightDp = 500f, peekDp = 256f))
        assertFalse(ProofDrawerSnapMath.shouldDismiss(velocityDownPx = 300f, heightDp = 256f, peekDp = 256f))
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
