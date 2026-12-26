package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.AppMetaEntity
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.timebank.ActiveUnlockSession
import com.habitat.companion.v4.core.domain.timebank.EarlyRelockCalculator
import com.habitat.companion.v4.core.domain.timebank.TimeBankCapsAndPiggyBank
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Atomic single-ledger TimeBankRepository backed by Room transactions.
 * Re-evaluates start-of-day across midnight boundaries instead of capturing it once at startup.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TimeBankRepositoryImpl(
    private val database: HabitatDatabase,
    private val timeBankDao: TimeBankDao,
    private val appMetaDao: AppMetaDao,
    private val settingsRepository: SettingsRepository? = null,
) : TimeBankRepository {
    private val json = Json { ignoreUnknownKeys = true }

    private val todayStartFlow: Flow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            val start = TimeBankCapsAndPiggyBank.startOfDayEpochMs(now)
            emit(start)
            val nextMidnight = start + 86_400_000L
            delay((nextMidnight - now + 250L).coerceAtLeast(1_000L).coerceAtMost(3_600_000L))
        }
    }.distinctUntilChanged()

    private val weekendDaysFlow = settingsRepository?.settings
        ?.map { it.weekendDays }
        ?.distinctUntilChanged()
        ?: flowOf(AppSettings.DEFAULT_WEEKEND_DAYS)

    override val summary: Flow<TimeBankSummary> = todayStartFlow.flatMapLatest { startOfToday ->
        combine(
            timeBankDao.observeBalanceMinutes(),
            timeBankDao.observeEarnedSince(startOfToday),
            timeBankDao.observeSpentSince(startOfToday),
            timeBankDao.observeExpiredSince(startOfToday),
            appMetaDao.observeValue(KEY_ACTIVE_UNLOCK_SESSION).map(::decodeSession),
            weekendDaysFlow,
        ) { values ->
            val balance = values[0] as Int
            val earned = values[1] as Int
            val spent = values[2] as Int
            val expired = values[3] as Int
            val session = values[4] as ActiveUnlockSession?
            @Suppress("UNCHECKED_CAST")
            val weekendDays = values[5] as Set<com.habitat.companion.v4.core.domain.model.HabitatWeekday>
            val now = System.currentTimeMillis()
            val liveSession = session?.takeIf { it.endsAtEpochMs > now }
            TimeBankSummary(
                balanceMinutes = balance,
                earnedTodayMinutes = earned,
                spentTodayMinutes = spent,
                expiredTodayMinutes = expired,
                piggyBankMinutes = TimeBankCapsAndPiggyBank.computePiggyBankMinutes(balance, weekendDays, now),
                activeSession = liveSession,
            )
        }
    }

    override val recentEntries: Flow<List<TimeBankEntry>> =
        timeBankDao.observeRecent(40).map { rows -> rows.map(::toEntry) }

    override val allEntries: Flow<List<TimeBankEntry>> =
        timeBankDao.observeAll().map { rows -> rows.map(::toEntry) }

    private fun toEntry(r: TimeBankLedgerEntity): TimeBankEntry = TimeBankEntry(
        id = r.id,
        deltaMinutes = r.deltaMinutes,
        type = safeEnumValueOf(r.type, TimeBankEntryType.EARN),
        label = r.label,
        idempotencyKey = r.idempotencyKey,
        createdAtEpochMs = r.createdAtEpochMs,
    )

    override suspend fun getBalanceMinutes(): Int = timeBankDao.getBalanceMinutes()

    override suspend fun credit(
        minutes: Int,
        type: TimeBankEntryType,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long,
    ): Boolean {
        if (minutes <= 0) return false
        return database.runInHabitatTransaction {
            val rowId = timeBankDao.insertIgnore(
                TimeBankLedgerEntity(
                    deltaMinutes = minutes,
                    type = type.name,
                    label = label.trim().ifBlank { type.label },
                    idempotencyKey = idempotencyKey,
                    createdAtEpochMs = nowEpochMs,
                ),
            )
            rowId != -1L
        }
    }

    override suspend fun spendForUnlock(
        minutes: Int,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long,
    ): SpendResult {
        if (minutes <= 0) return SpendResult.Rejected("Unlock duration must be at least 1 minute.")
        if (idempotencyKey.isBlank()) return SpendResult.Rejected("Missing idempotency key.")
        return database.runInHabitatTransaction {
            if (timeBankDao.findByIdempotencyKey(idempotencyKey) != null) {
                return@runInHabitatTransaction SpendResult.Rejected("This unlock request was already processed.")
            }
            val balance = timeBankDao.getBalanceMinutes()
            val error = TimeBankCapsAndPiggyBank.validateUnlockSpend(minutes, balance)
            if (error != null) {
                return@runInHabitatTransaction if (balance < minutes) {
                    SpendResult.InsufficientBalance(balanceMinutes = balance, requiredMinutes = minutes)
                } else {
                    SpendResult.Rejected(error)
                }
            }
            val inserted = timeBankDao.insertIgnore(
                TimeBankLedgerEntity(
                    deltaMinutes = -minutes,
                    type = TimeBankEntryType.SPEND_UNLOCK.name,
                    label = label.trim().ifBlank { "Curbox unlock" },
                    idempotencyKey = idempotencyKey,
                    createdAtEpochMs = nowEpochMs,
                ),
            )
            if (inserted == -1L) {
                return@runInHabitatTransaction SpendResult.Rejected("Duplicate unlock transaction ignored.")
            }
            val session = ActiveUnlockSession(
                startedAtEpochMs = nowEpochMs,
                plannedMinutes = minutes,
                spentLedgerIdempotencyKey = idempotencyKey,
                endsAtEpochMs = nowEpochMs + minutes.toLong() * 60_000L,
            )
            appMetaDao.upsert(
                AppMetaEntity(KEY_ACTIVE_UNLOCK_SESSION, json.encodeToString(session), nowEpochMs),
            )
            SpendResult.Approved(session = session, remainingBalance = balance - minutes)
        }
    }

    override suspend fun refundEarlyRelock(nowEpochMs: Long): RefundResult = database.runInHabitatTransaction {
        val raw = appMetaDao.observeValue(KEY_ACTIVE_UNLOCK_SESSION).first()
        val session = decodeSession(raw)
            ?: return@runInHabitatTransaction RefundResult.AlreadyRefundedOrNone("No active unlock session.")
        val refundKey = EarlyRelockCalculator.refundIdempotencyKey(session)
        if (timeBankDao.findByIdempotencyKey(refundKey) != null) {
            clearSessionLocked(nowEpochMs)
            return@runInHabitatTransaction RefundResult.AlreadyRefundedOrNone("Session already refunded.")
        }
        val refundMinutes = EarlyRelockCalculator.unusedWholeMinutes(session, nowEpochMs)
        clearSessionLocked(nowEpochMs)
        if (refundMinutes > 0) {
            timeBankDao.insertIgnore(
                TimeBankLedgerEntity(
                    deltaMinutes = refundMinutes,
                    type = TimeBankEntryType.REFUND_EARLY_RELOCK.name,
                    label = "Early re-lock (${refundMinutes}m unused)",
                    idempotencyKey = refundKey,
                    createdAtEpochMs = nowEpochMs,
                ),
            )
        }
        RefundResult.Refunded(minutesRefunded = refundMinutes, newBalance = timeBankDao.getBalanceMinutes())
    }

    override suspend fun clearExpiredUnlockSession(nowEpochMs: Long) {
        database.runInHabitatTransaction {
            val session = decodeSession(appMetaDao.observeValue(KEY_ACTIVE_UNLOCK_SESSION).first())
            if (session != null && session.endsAtEpochMs <= nowEpochMs) {
                clearSessionLocked(nowEpochMs)
            }
        }
    }

    private suspend fun clearSessionLocked(nowEpochMs: Long) {
        appMetaDao.upsert(AppMetaEntity(KEY_ACTIVE_UNLOCK_SESSION, "", nowEpochMs))
    }

    private fun decodeSession(raw: String?): ActiveUnlockSession? =
        if (raw.isNullOrBlank()) null
        else runCatching { json.decodeFromString(ActiveUnlockSession.serializer(), raw) }.getOrNull()

    companion object {
        const val KEY_ACTIVE_UNLOCK_SESSION = "active_unlock_session_json"
    }
}
