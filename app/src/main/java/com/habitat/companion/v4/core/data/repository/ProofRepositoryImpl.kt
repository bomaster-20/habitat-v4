package com.habitat.companion.v4.core.data.repository

import android.net.Uri
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.proofs.ProofDao
import com.habitat.companion.v4.core.data.db.proofs.ProofRecordEntity
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity
import com.habitat.companion.v4.core.data.media.ProofPhotoStore
import com.habitat.companion.v4.core.domain.ai.GeminiError
import com.habitat.companion.v4.core.domain.ai.GeminiParseResult
import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.ai.VerdictDecision
import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofPayoutCalculator
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.repository.ProofRepository
import com.habitat.companion.v4.core.domain.repository.SecretVault
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.integration.ai.GeminiProofClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Coordinates durable proof photos in filesDir/proofs/, BYOK Gemini verification,
 * and atomic single-transaction Time Bank credits (unique idempotencyKey = proof_pass_{id}).
 */
class ProofRepositoryImpl(
    private val database: HabitatDatabase,
    private val proofDao: ProofDao,
    private val timeBankDao: TimeBankDao,
    private val photoStore: ProofPhotoStore,
    private val secretVault: SecretVault,
    private val settingsRepository: SettingsRepository,
    private val geminiClient: GeminiProofClient,
    private val clock: HabitatClock,
) : ProofRepository {

    override val proofs: Flow<List<ProofRecord>> =
        proofDao.observeAll().map { rows -> rows.map(ProofRecordEntity::toDomain) }

    override suspend fun submitProof(
        taskTitle: String,
        tier: ProofTier,
        sourceUriString: String,
        isPreSavedLocalPath: Boolean,
        antiCheatChallenge: String,
    ): ProofSubmissionResult = withContext(Dispatchers.IO) {
        val cleanTitle = taskTitle.trim().take(180)
        if (cleanTitle.isEmpty()) {
            return@withContext ProofSubmissionResult.Error("Describe what you finished first.")
        }

        val savedPath = if (isPreSavedLocalPath) {
            photoStore.normalizeLocalCapture(sourceUriString)
        } else {
            photoStore.persistDownscaledFromUri(Uri.parse(sourceUriString))
        } ?: return@withContext ProofSubmissionResult.Error("Could not save proof photo safely.")

        val now = clock.wallNowMs()
        val draft = ProofRecord(
            id = UUID.randomUUID().toString(),
            taskTitle = cleanTitle,
            tier = tier,
            status = ProofStatus.PENDING_RETRY,
            category = "Pending",
            tags = emptyList(),
            verdictNote = "Waiting for Gemini verification.",
            awardedMinutes = 0,
            photoPath = savedPath,
            createdAtEpochMs = now,
        )
        proofDao.upsert(ProofRecordEntity.fromDomain(draft))
        gradeExisting(draft, antiCheatChallenge = antiCheatChallenge)
    }

    override suspend fun retryProof(proofId: String): ProofSubmissionResult = withContext(Dispatchers.IO) {
        val existing = proofDao.getById(proofId)?.toDomain()
            ?: return@withContext ProofSubmissionResult.Error("Proof not found.")
        if (existing.status == ProofStatus.SAVED_PASS) {
            return@withContext ProofSubmissionResult.VerifiedPass(existing)
        }
        gradeExisting(existing)
    }

    override suspend fun retryAllPending(): Int = withContext(Dispatchers.IO) {
        val pending = proofDao.listByStatus(ProofStatus.PENDING_RETRY.name)
        var verified = 0
        for (entity in pending) {
            when (gradeExisting(entity.toDomain())) {
                is ProofSubmissionResult.VerifiedPass,
                is ProofSubmissionResult.VerifiedFail,
                -> verified += 1
                else -> Unit
            }
        }
        verified
    }

    override suspend fun deleteProof(proofId: String) = withContext(Dispatchers.IO) {
        val existing = proofDao.getById(proofId) ?: return@withContext
        proofDao.deleteById(proofId)
        photoStore.deletePhoto(existing.photoPath)
    }

    override fun hasApiKey(): Boolean = secretVault.hasApiKey()
    override fun saveApiKey(key: String) = secretVault.saveApiKey(key)
    override fun clearApiKey() = secretVault.clearApiKey()

    override suspend fun testConnection(modelId: String): GeminiPingResult {
        val apiKey = secretVault.readApiKey()
            ?: run {
                settingsRepository.setGeminiLastPing(false, GeminiError.MissingKey.userMessage)
                return GeminiPingResult.Failed(GeminiError.MissingKey)
            }
        val res = geminiClient.ping(apiKey = apiKey, modelId = modelId)
        recordPingAndQuota(res)
        return res
    }

    private suspend fun recordPingAndQuota(res: GeminiPingResult) {
        val s = settingsRepository.settings.first()
        val now = clock.wallNowMs()
        val quota = com.habitat.companion.v4.core.domain.ai.GeminiQuotaState(
            s.geminiUsedToday, s.geminiRpdBudget, s.geminiQuotaResetDatePt, s.geminiQuotaExhausted429,
        )
        when (res) {
            is GeminiPingResult.Ok -> {
                settingsRepository.setGeminiQuotaState(com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker.recordSuccess(quota, now))
                settingsRepository.setGeminiLastPing(true, "HTTP 200 · ${res.modelId} (${res.latencyMs}ms)")
            }
            is GeminiPingResult.Failed -> {
                if (res.error is GeminiError.RateLimited) {
                    settingsRepository.setGeminiQuotaState(com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker.recordRateLimited429(quota, now))
                }
                settingsRepository.setGeminiLastPing(false, res.error.userMessage)
            }
        }
    }

    private suspend fun gradeExisting(
        draft: ProofRecord,
        antiCheatChallenge: String = "",
    ): ProofSubmissionResult {
        val settings = settingsRepository.settings.first()
        val now = clock.wallNowMs()
        val bumRoast = BumTaskRoast.roastOrNull(draft.taskTitle)

        // Short-circuit obvious filler tasks with 0m without burning an API call.
        if (bumRoast != null) {
            val failed = draft.copy(
                status = ProofStatus.FAILED, category = "Filler", tags = listOf("0m", "roast"),
                verdictNote = bumRoast, awardedMinutes = 0, errorMessage = null, gradedAtEpochMs = now,
            )
            proofDao.upsert(ProofRecordEntity.fromDomain(failed))
            return ProofSubmissionResult.VerifiedFail(failed, "Filler task detected before upload.", false, false)
        }

        // Honest manual pass path ONLY when the user explicitly disabled verification (after FrictionWarningDialog).
        if (!settings.proofVerificationEnabled) {
            val payout = ProofPayoutCalculator.calculatePayout(draft.taskTitle, draft.tier, true, settings.economyMode, settings.proofPayoutConfig)
            val saved = draft.copy(
                status = ProofStatus.SAVED_PASS, category = "Unverified", tags = listOf("manual"),
                verdictNote = "Verification disabled in Settings.", awardedMinutes = payout, errorMessage = null, gradedAtEpochMs = now,
            )
            persistPassAtomically(saved, now)
            return ProofSubmissionResult.VerifiedPass(saved)
        }

        val apiKey = secretVault.readApiKey()
            ?: return savePending(draft, GeminiError.MissingKey.userMessage)
        val tierRes = com.habitat.companion.v4.core.domain.proof.GeminiMediaResolution.forOcr(settings.geminiOcrHighDetail)
        val base64 = photoStore.readCompressedBase64Jpeg(draft.photoPath, settings.geminiOcrHighDetail)
            ?: return ProofSubmissionResult.Error("Saved proof photo is missing or unreadable.")
        val quota = com.habitat.companion.v4.core.domain.ai.GeminiQuotaState(
            settings.geminiUsedToday, settings.geminiRpdBudget, settings.geminiQuotaResetDatePt, settings.geminiQuotaExhausted429,
        )

        return when (
            val result = geminiClient.verifyProof(
                apiKey = apiKey,
                modelId = settings.geminiModelId,
                taskTitle = draft.taskTitle,
                tier = draft.tier,
                strictness = settings.proofStrictness,
                jpegBase64 = base64,
                antiCheatChallenge = antiCheatChallenge,
                mediaResolution = tierRes.apiValue,
            )
        ) {
            is GeminiParseResult.Failure -> {
                if (result.error is GeminiError.RateLimited) {
                    settingsRepository.setGeminiQuotaState(com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker.recordRateLimited429(quota, now))
                }
                savePending(draft, result.error.userMessage)
            }
            is GeminiParseResult.Success -> {
                settingsRepository.setGeminiQuotaState(com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker.recordSuccess(quota, now))
                val verdict = result.verdict
                val passed = verdict.verdict == VerdictDecision.PASS &&
                    verdict.taskEvidencePresent &&
                    verdict.antiCheatChallengeMet
                val payout = ProofPayoutCalculator.calculatePayout(
                    taskTitle = draft.taskTitle,
                    tier = draft.tier,
                    passed = passed,
                    economyMode = settings.economyMode,
                    config = settings.proofPayoutConfig,
                )
                val formattedNote = buildString {
                    if (verdict.whatISaw.isNotBlank()) {
                        append("Saw: ")
                        append(verdict.whatISaw.trim())
                        if (verdict.roastOrNote.isNotBlank()) append('\n')
                    }
                    append(verdict.roastOrNote.trim())
                }.ifBlank {
                    if (passed) "Verified by Gemini." else "Rejected by anti-cheat check."
                }
                val updated = draft.copy(
                    status = if (passed) ProofStatus.SAVED_PASS else ProofStatus.FAILED,
                    category = verdict.category,
                    tags = verdict.tags,
                    verdictNote = formattedNote,
                    awardedMinutes = payout,
                    errorMessage = null,
                    gradedAtEpochMs = now,
                )
                if (passed || payout > 0) {
                    persistPassAtomically(updated, now)
                } else {
                    proofDao.upsert(ProofRecordEntity.fromDomain(updated))
                }
                if (passed) {
                    ProofSubmissionResult.VerifiedPass(
                        record = updated,
                        whatISaw = verdict.whatISaw,
                        taskEvidencePresent = verdict.taskEvidencePresent,
                        antiCheatChallengeMet = verdict.antiCheatChallengeMet,
                    )
                } else {
                    ProofSubmissionResult.VerifiedFail(
                        record = updated,
                        whatISaw = verdict.whatISaw,
                        taskEvidencePresent = verdict.taskEvidencePresent,
                        antiCheatChallengeMet = verdict.antiCheatChallengeMet,
                    )
                }
            }
        }
    }

    private suspend fun persistPassAtomically(record: ProofRecord, nowEpochMs: Long) {
        database.runInHabitatTransaction {
            proofDao.upsert(ProofRecordEntity.fromDomain(record))
            if (record.awardedMinutes > 0) {
                timeBankDao.insertIgnore(
                    TimeBankLedgerEntity(
                        deltaMinutes = record.awardedMinutes,
                        type = TimeBankEntryType.EARN.name,
                        label = "${record.category}: ${record.taskTitle.take(60)}",
                        idempotencyKey = "proof_pass_${record.id}",
                        createdAtEpochMs = nowEpochMs,
                    ),
                )
            }
        }
    }

    private suspend fun savePending(
        draft: ProofRecord,
        reason: String,
    ): ProofSubmissionResult.SavedPendingRetry {
        val pending = draft.copy(
            status = ProofStatus.PENDING_RETRY,
            errorMessage = reason,
            verdictNote = reason,
        )
        proofDao.upsert(ProofRecordEntity.fromDomain(pending))
        return ProofSubmissionResult.SavedPendingRetry(pending, reason)
    }
}
