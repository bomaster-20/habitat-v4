package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.proof.ProofPayoutConfig
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofTier
import org.junit.Assert.assertEquals
import org.junit.Test

class ProofPayoutCalculatorTest {

    private val defaultConfig = ProofPayoutConfig(
        quickMinutes = 10,
        deepMinutes = 25,
        heavyMinutes = 45,
        failMinutes = 0,
    )

    @Test
    fun scalesByEconomyMode() {
        assertEquals(8, ProofPayoutCalculator.calculatePayout("Study notes", ProofTier.QUICK, true, EconomyMode.EXAM_BOTTLENECK, defaultConfig))
        assertEquals(25, ProofPayoutCalculator.calculatePayout("Study notes", ProofTier.DEEP, true, EconomyMode.NORMAL, defaultConfig))
        assertEquals(56, ProofPayoutCalculator.calculatePayout("Study notes", ProofTier.HEAVY, true, EconomyMode.POST_EXAM_RELEASE, defaultConfig))
    }

    @Test
    fun bumTaskAlwaysReturnsZeroEvenIfPassedOrFailPayoutConfigured() {
        val generous = defaultConfig.copy(failMinutes = 5)
        assertEquals(0, ProofPayoutCalculator.calculatePayout("doomscroll reels", ProofTier.HEAVY, true, EconomyMode.POST_EXAM_RELEASE, generous))
        assertEquals(0, ProofPayoutCalculator.calculatePayout("scroll tiktok", ProofTier.DEEP, false, EconomyMode.NORMAL, generous))
    }

    @Test
    fun failUsesConfiguredFailMinutes() {
        assertEquals(0, ProofPayoutCalculator.calculatePayout("Clean desk", ProofTier.QUICK, false, EconomyMode.NORMAL, defaultConfig))
        val custom = defaultConfig.copy(failMinutes = 3)
        assertEquals(3, ProofPayoutCalculator.calculatePayout("Clean desk", ProofTier.QUICK, false, EconomyMode.NORMAL, custom))
    }
}
