package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.proof.AntiCheatChallengePool
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiCheatChallengePoolTest {

    @Test
    fun poolIsNonEmptyAndUnique() {
        assertTrue(AntiCheatChallengePool.challenges.size >= 12)
        assertTrue(AntiCheatChallengePool.challenges.all { it.isNotBlank() })
        assertTrue(AntiCheatChallengePool.challenges.toSet().size == AntiCheatChallengePool.challenges.size)
    }

    @Test
    fun pickNextAlwaysChangesChallengeWhenCurrentProvided() {
        val current = AntiCheatChallengePool.challenges.first()
        for (seed in 0..20) {
            val next = AntiCheatChallengePool.pickNext(current = current, seed = seed)
            assertNotEquals(current, next)
            assertTrue(next in AntiCheatChallengePool.challenges)
        }
    }
}
