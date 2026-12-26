package com.habitat.companion.v4.core.domain.proof

import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.model.EconomyMode
import kotlin.math.roundToInt

/**
 * Pure-Kotlin proof payout calculator scaled by EconomyMode.
 * Always awards 0m for filler tasks flagged by BumTaskRoast.
 */
object ProofPayoutCalculator {

    fun economyMultiplier(mode: EconomyMode): Double = when (mode) {
        EconomyMode.EXAM_BOTTLENECK -> 0.75
        EconomyMode.NORMAL -> 1.0
        EconomyMode.POST_EXAM_RELEASE -> 1.25
    }

    fun calculatePayout(
        taskTitle: String,
        tier: ProofTier,
        passed: Boolean,
        economyMode: EconomyMode,
        config: ProofPayoutConfig,
    ): Int {
        if (BumTaskRoast.roastOrNull(taskTitle) != null) return 0
        if (!passed) return config.failMinutes.coerceAtLeast(0)
        val base = config.baseMinutesFor(tier).coerceAtLeast(0)
        return (base * economyMultiplier(economyMode)).roundToInt().coerceAtLeast(0)
    }
}
