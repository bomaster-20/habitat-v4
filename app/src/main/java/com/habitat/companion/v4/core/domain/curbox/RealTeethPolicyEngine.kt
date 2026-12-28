package com.habitat.companion.v4.core.domain.curbox

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure-Kotlin Real Teeth anti-cheat policy engine.
 * - Switching TO STRICT applies IMMEDIATELY (clears any queued weakening).
 * - Switching FROM STRICT TO STANDARD queues until the next configured rollover hour (default 04:00).
 */
object RealTeethPolicyEngine {
    const val DEFAULT_ROLLOVER_HOUR = 4

    data class PolicyTransition(
        val activePolicy: RealTeethPolicy,
        val pendingPolicy: RealTeethPolicy?,
        val pendingEffectiveAtMs: Long,
        val appliedImmediately: Boolean,
        val note: String,
    )

    data class TamperEnforcement(
        val pauseEarning: Boolean,
        val freezeSpending: Boolean,
        val wipeStreakToday: Boolean,
        val summary: String,
    )

    fun nextRolloverEpochMs(
        nowEpochMs: Long,
        rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        val safeHour = rolloverHour.coerceIn(0, 23)
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowEpochMs), zoneId)
        val todayRollover = zdt.toLocalDate().atTime(safeHour, 0).atZone(zoneId)
        val next = if (zdt.isBefore(todayRollover)) todayRollover else todayRollover.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    fun requestPolicyChange(
        currentPolicy: RealTeethPolicy,
        currentPending: RealTeethPolicy?,
        currentPendingEffectiveAtMs: Long,
        requested: RealTeethPolicy,
        nowEpochMs: Long,
        rolloverHour: Int = DEFAULT_ROLLOVER_HOUR,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): PolicyTransition {
        val resolved = resolveEffectivePolicy(currentPolicy, currentPending, currentPendingEffectiveAtMs, nowEpochMs)
        val effective = resolved.activePolicy
        return when {
            requested == effective -> PolicyTransition(
                activePolicy = effective,
                pendingPolicy = null,
                pendingEffectiveAtMs = 0L,
                appliedImmediately = true,
                note = "Already on ${effective.label}. Any queued weakening cancelled.",
            )
            requested == RealTeethPolicy.STRICT -> PolicyTransition(
                activePolicy = RealTeethPolicy.STRICT,
                pendingPolicy = null,
                pendingEffectiveAtMs = 0L,
                appliedImmediately = true,
                note = "Strict mode enabled immediately.",
            )
            else -> {
                val effectiveAt = nextRolloverEpochMs(nowEpochMs, rolloverHour, zoneId)
                val formatted = formatRolloverCountdown(effectiveAt, nowEpochMs)
                PolicyTransition(
                    activePolicy = RealTeethPolicy.STRICT,
                    pendingPolicy = RealTeethPolicy.STANDARD,
                    pendingEffectiveAtMs = effectiveAt,
                    appliedImmediately = false,
                    note = "Weakening queued — stays Strict for $formatted (until ${rolloverHour.toString().padStart(2, '0')}:00).",
                )
            }
        }
    }

    fun resolveEffectivePolicy(
        currentPolicy: RealTeethPolicy,
        pendingPolicy: RealTeethPolicy?,
        pendingEffectiveAtMs: Long,
        nowEpochMs: Long,
    ): PolicyTransition {
        if (pendingPolicy != null && pendingEffectiveAtMs > 0L && nowEpochMs >= pendingEffectiveAtMs) {
            return PolicyTransition(
                activePolicy = pendingPolicy,
                pendingPolicy = null,
                pendingEffectiveAtMs = 0L,
                appliedImmediately = true,
                note = "Queued policy change to ${pendingPolicy.label} took effect at rollover.",
            )
        }
        return PolicyTransition(
            activePolicy = currentPolicy,
            pendingPolicy = pendingPolicy,
            pendingEffectiveAtMs = pendingEffectiveAtMs,
            appliedImmediately = false,
            note = "",
        )
    }

    fun evaluateTamperEnforcement(
        policy: RealTeethPolicy,
        hasActiveTamper: Boolean,
    ): TamperEnforcement {
        if (!hasActiveTamper) {
            return TamperEnforcement(
                pauseEarning = false,
                freezeSpending = false,
                wipeStreakToday = false,
                summary = "All guardrails intact.",
            )
        }
        return when (policy) {
            RealTeethPolicy.STANDARD -> TamperEnforcement(
                pauseEarning = true,
                freezeSpending = false,
                wipeStreakToday = false,
                summary = "Tamper detected: earning paused until restored (Standard policy).",
            )
            RealTeethPolicy.STRICT -> TamperEnforcement(
                pauseEarning = true,
                freezeSpending = true,
                wipeStreakToday = true,
                summary = "Tamper detected: earning paused, spending frozen, today's streak wiped (Strict).",
            )
        }
    }

    fun formatRolloverCountdown(effectiveAtMs: Long, nowEpochMs: Long): String {
        val remMin = ((effectiveAtMs - nowEpochMs).coerceAtLeast(0L) + 59_999L) / 60_000L
        val h = remMin / 60L
        val m = remMin % 60L
        return if (h > 0L) "${h}h ${m}m" else "${m}m"
    }
}
// slice-a-sync
