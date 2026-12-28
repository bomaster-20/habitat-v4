package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.GeminiMediaResolution
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class GeminiQuotaState(
    val usedToday: Int = 0,
    val rpdBudget: Int = DEFAULT_RPD_BUDGET,
    val lastResetDatePt: String = "",
    val exhaustedUntilReset: Boolean = false,
) {
    val remaining: Int get() = if (exhaustedUntilReset) 0 else (rpdBudget - usedToday).coerceAtLeast(0)
    val fractionUsed: Float
        get() = when {
            exhaustedUntilReset -> 1f
            rpdBudget <= 0 -> 1f
            else -> (usedToday.toFloat() / rpdBudget.toFloat()).coerceIn(0f, 1f)
        }

    companion object {
        const val DEFAULT_RPD_BUDGET = 20
        const val MIN_RPD_BUDGET = 1
        const val MAX_RPD_BUDGET = 5_000
    }
}

/**
 * Pure-Kotlin RPD quota tracker aligned to 00:00 America/Los_Angeles (DST-safe).
 * Because Gemini generateContent does not return live remaining-RPD headers,
 * this combines an editable local budget with authoritative HTTP 429 tracking.
 */
object GeminiQuotaTracker {
    val PT_ZONE: ZoneId = ZoneId.of("America/Los_Angeles")
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun currentPtDate(nowEpochMs: Long): LocalDate =
        Instant.ofEpochMilli(nowEpochMs).atZone(PT_ZONE).toLocalDate()

    fun currentPtDateKey(nowEpochMs: Long): String = currentPtDate(nowEpochMs).format(DATE_FMT)

    /** DST-safe start of next calendar day in America/Los_Angeles (00:00 PT). */
    fun nextResetEpochMs(nowEpochMs: Long): Long =
        currentPtDate(nowEpochMs)
            .plusDays(1)
            .atStartOfDay(PT_ZONE)
            .toInstant()
            .toEpochMilli()

    fun rolloverIfNeeded(state: GeminiQuotaState, nowEpochMs: Long): GeminiQuotaState {
        val todayKey = currentPtDateKey(nowEpochMs)
        return if (state.lastResetDatePt == todayKey) {
            state.copy(rpdBudget = state.rpdBudget.coerceIn(GeminiQuotaState.MIN_RPD_BUDGET, GeminiQuotaState.MAX_RPD_BUDGET))
        } else {
            GeminiQuotaState(
                usedToday = 0,
                rpdBudget = state.rpdBudget.coerceIn(GeminiQuotaState.MIN_RPD_BUDGET, GeminiQuotaState.MAX_RPD_BUDGET),
                lastResetDatePt = todayKey,
                exhaustedUntilReset = false,
            )
        }
    }

    fun recordSuccess(state: GeminiQuotaState, nowEpochMs: Long): GeminiQuotaState {
        val active = rolloverIfNeeded(state, nowEpochMs)
        return active.copy(usedToday = active.usedToday + 1)
    }

    fun recordRateLimited429(state: GeminiQuotaState, nowEpochMs: Long): GeminiQuotaState {
        val active = rolloverIfNeeded(state, nowEpochMs)
        return active.copy(exhaustedUntilReset = true)
    }

    fun formatReadout(state: GeminiQuotaState, nowEpochMs: Long): String {
        val active = rolloverIfNeeded(state, nowEpochMs)
        return if (active.exhaustedUntilReset) {
            "Exhausted (HTTP 429) · ${active.usedToday}/${active.rpdBudget} · resets 00:00 PT"
        } else {
            "${active.usedToday} / ${active.rpdBudget} used · ${active.remaining} left · resets 00:00 PT"
        }
    }

    fun estimateImageTokens(ocrHighDetail: Boolean): Int =
        GeminiMediaResolution.forOcr(ocrHighDetail).estimatedTokens

    fun estimateCostUsd(inputTokens: Int, outputTokens: Int, modelId: String): Double {
        val preset = GeminiModelPresets.presets.firstOrNull { it.id == modelId }
            ?: GeminiModelPresets.presets.first()
        val inCost = (inputTokens.coerceAtLeast(0) / 1_000_000.0) * preset.inputUsdPerM
        val outCost = (outputTokens.coerceAtLeast(0) / 1_000_000.0) * preset.outputUsdPerM
        return inCost + outCost
    }
}
