package com.habitat.companion.v4.core.domain.timebank

import kotlinx.serialization.Serializable

@Serializable
enum class TimeBankEntryType(val label: String) {
    EARN("Earned"),
    SPEND_UNLOCK("Unlock spend"),
    REFUND_EARLY_RELOCK("Early re-lock refund"),
    MICRO_BREAK_DRIP("Micro-break drip"),
    EXPIRED("Expired"),
    AUDIT_TAMPER("Watchdog audit"),
    WIPE_STREAK_TAMPER("Streak wiped (Strict)"),
    MANUAL_ADJUSTMENT_DEV("Dev adjustment"),
}

@Serializable
enum class BumTimeCategory(val label: String) {
    LABS("Labs"),
    LECTURES("Lectures"),
    TASKS("Tasks / Misc"),
    ANKI("Anki"),
}

@Serializable
data class TimeBankEntry(
    val id: Long = 0L,
    val deltaMinutes: Int,
    val type: TimeBankEntryType,
    val label: String,
    val idempotencyKey: String,
    val createdAtEpochMs: Long,
)

@Serializable
data class ActiveUnlockSession(
    val startedAtEpochMs: Long,
    val plannedMinutes: Int,
    val spentLedgerIdempotencyKey: String,
    val endsAtEpochMs: Long,
)

@Serializable
data class TimeBankSummary(
    val balanceMinutes: Int = 0,
    val earnedTodayMinutes: Int = 0,
    val spentTodayMinutes: Int = 0,
    val expiredTodayMinutes: Int = 0,
    val piggyBankMinutes: Int = 0,
    val activeSession: ActiveUnlockSession? = null,
)
