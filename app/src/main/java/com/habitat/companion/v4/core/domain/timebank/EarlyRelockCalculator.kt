package com.habitat.companion.v4.core.domain.timebank

/**
 * Pure-Kotlin early re-lock refund calculator.
 * Returns whole unused minutes clamped to [0, plannedMinutes], handling clock skew safely.
 */
object EarlyRelockCalculator {
    fun unusedWholeMinutes(
        session: ActiveUnlockSession,
        nowEpochMs: Long,
    ): Int {
        if (session.plannedMinutes <= 0) return 0
        val elapsedMs = (nowEpochMs - session.startedAtEpochMs).coerceAtLeast(0L)
        val totalMs = session.plannedMinutes.toLong() * 60_000L
        val remainingMs = (totalMs - elapsedMs).coerceIn(0L, totalMs)
        return (remainingMs / 60_000L).toInt().coerceIn(0, session.plannedMinutes)
    }

    fun refundIdempotencyKey(session: ActiveUnlockSession): String =
        "refund:${session.spentLedgerIdempotencyKey}"
}
