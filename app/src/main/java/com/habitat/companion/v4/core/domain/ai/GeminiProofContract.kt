package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.serialization.Serializable

@Serializable
enum class VerdictDecision {
    PASS,
    FAIL,
}

@Serializable
data class ProofVerdict(
    val verdict: VerdictDecision,
    val confidence: Int,
    val category: String,
    val tags: List<String>,
    val roastOrNote: String,
    val suggestedTier: ProofTier = ProofTier.QUICK,
    val whatISaw: String = "",
    val taskEvidencePresent: Boolean = true,
    val antiCheatChallengeMet: Boolean = true,
)

sealed interface GeminiParseResult {
    data class Success(val verdict: ProofVerdict) : GeminiParseResult
    data class Failure(val error: GeminiError) : GeminiParseResult
}

sealed interface GeminiPingResult {
    data class Ok(val modelId: String, val latencyMs: Long) : GeminiPingResult
    data class Failed(val error: GeminiError) : GeminiPingResult
}
