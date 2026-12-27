package com.habitat.companion.v4.core.domain.friction

import kotlinx.serialization.Serializable

@Serializable
enum class FrictionDirection {
    LOOSENING,
    TIGHTENING,
    NEUTRAL,
}

@Serializable
data class FrictionRule(
    val id: String,
    val title: String,
    val category: String,
    val rationale: String,
    val countdownSeconds: Int = DEFAULT_COUNTDOWN_SECONDS,
    val alwaysConfirm: Boolean = false,
) {
    companion object {
        const val DEFAULT_COUNTDOWN_SECONDS = 30
    }
}

/**
 * Single source of truth for every guarded rule mutation in Habitat V4.
 * Earned Bum Time unlocks are intentionally NEUTRAL (never gated behind 30s friction).
 */
object FrictionRuleRegistry {
    const val ECONOMY_MODE = "economy_mode"
    const val DAILY_CAP = "daily_cap"
    const val PROOF_PAYOUT = "proof_payout"
    const val PROOF_FAIL_PAYOUT = "proof_fail_payout"
    const val PROOF_STRICTNESS = "proof_strictness"
    const val PROOF_VERIFICATION_TOGGLE = "proof_verification_toggle"
    const val TASK_AI_PROOF_TOGGLE = "task_ai_proof_toggle"
    const val SUBTASK_PAYOUT = "subtask_payout"
    const val LOCKDOWN_POLICY = "lockdown_policy"
    const val FRICTION_POLICY = "friction_policy"
    const val DESTRUCTIVE_WIPE = "destructive_wipe"
    const val CURBOX_REMOVE_CONDITION = "curbox_remove_condition"
    const val BULK_CALENDAR_DELETE = "bulk_calendar_delete"
    const val DISABLE_AUTO_FOCUS_CALENDAR_LOG = "disable_auto_focus_calendar_log"
    const val BUM_TIME_SPEND = "bum_time_spend"

    val allRules: List<FrictionRule> = listOf(
        FrictionRule(ECONOMY_MODE, "Economy mode change", "Economy", "Moving to a looser economy raises earn buffer."),
        FrictionRule(DAILY_CAP, "Daily earn cap", "Economy", "Raising a daily cap expands maximum Bum Time minting."),
        FrictionRule(PROOF_PAYOUT, "Proof payout minutes", "Proofs", "Increasing payouts inflates minutes per verified proof."),
        FrictionRule(PROOF_FAIL_PAYOUT, "FAIL payout minutes", "Proofs", "Granting minutes on FAIL weakens proof accountability."),
        FrictionRule(PROOF_STRICTNESS, "Proof strictness", "Proofs", "Lowering Gemini strictness accepts weaker proof photos."),
        FrictionRule(PROOF_VERIFICATION_TOGGLE, "AI proof verification", "Proofs", "Disabling AI verification skips automated checks."),
        FrictionRule(TASK_AI_PROOF_TOGGLE, "Task AI proof requirement", "Tasks", "Exempting a task lets it skip camera proof."),
        FrictionRule(SUBTASK_PAYOUT, "Subtask micro-payouts", "Tasks", "Paying per subtask grants minutes without photo proof."),
        FrictionRule(LOCKDOWN_POLICY, "Hard focus lockdown", "Focus", "Weakening lock settings makes exiting focus easier."),
        FrictionRule(FRICTION_POLICY, "Friction cooldown policy", "Safety", "Weakening cooldowns compromises self-commitment."),
        FrictionRule(CURBOX_REMOVE_CONDITION, "Remove Curbox gate", "Safety", "Removing unlock condition breaks Time Bank enforcement."),
        FrictionRule(BULK_CALENDAR_DELETE, "Bulk calendar delete", "Calendar", "Removing multiple linked calendar blocks cannot be undone in bulk.", alwaysConfirm = true),
        FrictionRule(DISABLE_AUTO_FOCUS_CALENDAR_LOG, "Disable focus auto-log", "Calendar", "Turning off automatic focus logging stops accountability records."),
        FrictionRule(DESTRUCTIVE_WIPE, "Destructive reset / wipe", "Safety", "Erasing local settings or records cannot be undone.", alwaysConfirm = true),
    )

    private val byId = allRules.associateBy(FrictionRule::id)

    fun ruleFor(id: String): FrictionRule? = byId[id]
    fun count(): Int = allRules.size

    fun classifyNumericIncrease(before: Int, after: Int): FrictionDirection = when {
        after > before -> FrictionDirection.LOOSENING
        after < before -> FrictionDirection.TIGHTENING
        else -> FrictionDirection.NEUTRAL
    }

    fun classifyNumericDecreaseIsLoosening(before: Int, after: Int): FrictionDirection = when {
        after < before -> FrictionDirection.LOOSENING
        after > before -> FrictionDirection.TIGHTENING
        else -> FrictionDirection.NEUTRAL
    }

    fun classifyBooleanDisableIsLoosening(before: Boolean, after: Boolean): FrictionDirection = when {
        before && !after -> FrictionDirection.LOOSENING
        !before && after -> FrictionDirection.TIGHTENING
        else -> FrictionDirection.NEUTRAL
    }

    fun classifyBooleanEnableIsLoosening(before: Boolean, after: Boolean): FrictionDirection = when {
        !before && after -> FrictionDirection.LOOSENING
        before && !after -> FrictionDirection.TIGHTENING
        else -> FrictionDirection.NEUTRAL
    }

    fun classifyEconomyMode(beforeOrdinal: Int, afterOrdinal: Int): FrictionDirection = when {
        // EXAM_BOTTLENECK(0) -> NORMAL(1) -> POST_EXAM_RELEASE(2)
        afterOrdinal > beforeOrdinal -> FrictionDirection.LOOSENING
        afterOrdinal < beforeOrdinal -> FrictionDirection.TIGHTENING
        else -> FrictionDirection.NEUTRAL
    }

    fun requiresGate(ruleId: String, direction: FrictionDirection): Boolean {
        if (ruleId == BUM_TIME_SPEND) return false
        val rule = byId[ruleId] ?: return false
        return rule.alwaysConfirm || direction == FrictionDirection.LOOSENING
    }
}
