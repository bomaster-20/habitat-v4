package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.coroutines.flow.Flow

interface SecretVault {
    fun saveApiKey(key: String)
    fun readApiKey(): String?
    fun hasApiKey(): Boolean
    fun clearApiKey()
}

interface ProofRepository {
    val proofs: Flow<List<ProofRecord>>

    suspend fun submitProof(
        taskTitle: String,
        tier: ProofTier,
        sourceUriString: String,
        isPreSavedLocalPath: Boolean = false,
        antiCheatChallenge: String = "",
    ): ProofSubmissionResult

    suspend fun retryProof(proofId: String): ProofSubmissionResult
    suspend fun retryAllPending(): Int
    suspend fun deleteProof(proofId: String)

    fun hasApiKey(): Boolean
    fun saveApiKey(key: String)
    fun clearApiKey()
    suspend fun testConnection(modelId: String): GeminiPingResult
}
