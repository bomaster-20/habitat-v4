package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.timebank.ActiveUnlockSession
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.flow.Flow

sealed interface SpendResult {
    data class Approved(val session: ActiveUnlockSession, val remainingBalance: Int) : SpendResult
    data class InsufficientBalance(val balanceMinutes: Int, val requiredMinutes: Int) : SpendResult
    data class Rejected(val reason: String) : SpendResult
}

sealed interface RefundResult {
    data class Refunded(val minutesRefunded: Int, val newBalance: Int) : RefundResult
    data class AlreadyRefundedOrNone(val reason: String) : RefundResult
}

interface TimeBankRepository {
    val summary: Flow<TimeBankSummary>
    val recentEntries: Flow<List<TimeBankEntry>>
    val allEntries: Flow<List<TimeBankEntry>>

    suspend fun getBalanceMinutes(): Int
    suspend fun credit(
        minutes: Int,
        type: TimeBankEntryType,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long = 0L,
    ): Boolean

    suspend fun spendForUnlock(
        minutes: Int,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long = 0L,
    ): SpendResult

    suspend fun refundEarlyRelock(nowEpochMs: Long = 0L): RefundResult
    suspend fun clearExpiredUnlockSession(nowEpochMs: Long = 0L)
    suspend fun recordAuditEntry(
        type: TimeBankEntryType,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long = 0L,
    ): Boolean = false
}
