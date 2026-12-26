package com.habitat.companion.v4.core.domain.proof

import kotlinx.serialization.Serializable

@Serializable
enum class ProofStatus(val label: String) {
    SAVED_PASS("Saved"),
    PENDING_RETRY("Pending"),
    FAILED("Failed"),
}

@Serializable
enum class ProofTier(val label: String) {
    QUICK("Quick"),
    DEEP("Deep"),
    HEAVY("Heavy"),
}

@Serializable
enum class ProofStrictness(val label: String, val rank: Int, val summary: String) {
    STRICT("Strict", 2, "Requires clear, tangible completion evidence."),
    BALANCED("Balanced", 1, "Passes visible genuine effort; rejects filler."),
    LENIENT("Lenient", 0, "More forgiving, still blocks blank/unrelated shots."),
}

@Serializable
data class ProofPayoutConfig(
    val quickMinutes: Int = DEFAULT_QUICK_MINUTES,
    val deepMinutes: Int = DEFAULT_DEEP_MINUTES,
    val heavyMinutes: Int = DEFAULT_HEAVY_MINUTES,
    val failMinutes: Int = DEFAULT_FAIL_MINUTES,
    val autoDeleteFailedAfterDays: Int? = null,
) {
    fun baseMinutesFor(tier: ProofTier): Int = when (tier) {
        ProofTier.QUICK -> quickMinutes
        ProofTier.DEEP -> deepMinutes
        ProofTier.HEAVY -> heavyMinutes
    }

    companion object {
        const val DEFAULT_QUICK_MINUTES = 10
        const val DEFAULT_DEEP_MINUTES = 25
        const val DEFAULT_HEAVY_MINUTES = 45
        const val DEFAULT_FAIL_MINUTES = 0
    }
}

@Serializable
data class ProofRecord(
    val id: String,
    val taskTitle: String,
    val tier: ProofTier,
    val status: ProofStatus,
    val category: String,
    val tags: List<String>,
    val verdictNote: String,
    val awardedMinutes: Int,
    val photoPath: String,
    val errorMessage: String? = null,
    val createdAtEpochMs: Long,
    val gradedAtEpochMs: Long? = null,
)

sealed interface ProofSubmissionResult {
    data class VerifiedPass(
        val record: ProofRecord,
        val whatISaw: String = "",
        val taskEvidencePresent: Boolean = true,
        val antiCheatChallengeMet: Boolean = true,
    ) : ProofSubmissionResult

    data class VerifiedFail(
        val record: ProofRecord,
        val whatISaw: String = "",
        val taskEvidencePresent: Boolean = false,
        val antiCheatChallengeMet: Boolean = false,
    ) : ProofSubmissionResult

    data class SavedPendingRetry(val record: ProofRecord, val reason: String) : ProofSubmissionResult
    data class Error(val message: String) : ProofSubmissionResult
}
