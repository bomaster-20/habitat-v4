package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.AppMetaEntity
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.timebank.ActiveUnlockSession
import com.habitat.companion.v4.core.domain.timebank.EarlyRelockCalculator
import com.habitat.companion.v4.core.domain.timebank.TimeBankCapsAndPiggyBank
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicyEngine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Atomic single-ledger TimeBankRepository backed by Room transactions and injected HabitatClock.
 * Re-evaluates start-of-day across midnight boundaries using clock.todayBucketFlow().
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TimeBankRepositoryImpl(
    private val database: HabitatDatabase,
    private val timeBankDao: TimeBankDao,
    private val appMetaDao: AppMetaDao,
    private val settingsRepository: SettingsRepository? = null,
    private val clock: HabitatClock,
    private val tamperDao: CurboxTamperDao? = null,
) : TimeBankRepository {
    private val json = Json { ignoreUnknownKeys = true }

    private val todayStartFlow: Flow<Long> = clock.todayBucketFlow(clock.zoneId())
        .map { date -> date.atStartOfDay(clock.zoneId()).toInstant().toEpochMilli() }

    private val weekendDaysFlow = settingsRepository?.settings
        ?.map { it.weekendDays }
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
            val weekendDays = values[5] as Set<HabitatWeekday>
            val now = clock.wallNowMs()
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

    private fun resolveNow(provided: Long): Long = if (provided > 0L) provided else clock.wallNowMs()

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
        val ts = resolveNow(nowEpochMs)
        if (type == TimeBankEntryType.EARN) {
            val enf = currentTamperEnforcement(ts)
            if (enf.pauseEarning) return false
        }
        return database.runInHabitatTransaction {
            val rowId = timeBankDao.insertIgnore(
                TimeBankLedgerEntity(
                    deltaMinutes = minutes,
                    type = type.name,
                    label = label.trim().ifBlank { type.label },
                    idempotencyKey = idempotencyKey,
                    createdAtEpochMs = ts,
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
        val ts = resolveNow(nowEpochMs)
        val enf = currentTamperEnforcement(ts)
        if (enf.freezeSpending) {
            return SpendResult.Rejected(enf.summary)
        }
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
                    createdAtEpochMs = ts,
                ),
            )
            if (inserted == -1L) {
                return@runInHabitatTransaction SpendResult.Rejected("Duplicate unlock transaction ignored.")
            }
            val session = ActiveUnlockSession(
                startedAtEpochMs = ts,
                plannedMinutes = minutes,
                spentLedgerIdempotencyKey = idempotencyKey,
                endsAtEpochMs = ts + minutes.toLong() * 60_000L,
            )
            appMetaDao.upsert(
                AppMetaEntity(KEY_ACTIVE_UNLOCK_SESSION, json.encodeToString(session), ts),
            )
            SpendResult.Approved(session = session, remainingBalance = balance - minutes)
        }
    }

    override suspend fun refundEarlyRelock(nowEpochMs: Long): RefundResult {
        val ts = resolveNow(nowEpochMs)
        return database.runInHabitatTransaction {
            val raw = appMetaDao.observeValue(KEY_ACTIVE_UNLOCK_SESSION).first()
            val session = decodeSession(raw)
                ?: return@runInHabitatTransaction RefundResult.AlreadyRefundedOrNone("No active unlock session.")
            val refundKey = EarlyRelockCalculator.refundIdempotencyKey(session)
            if (timeBankDao.findByIdempotencyKey(refundKey) != null) {
                clearSessionLocked(ts)
                return@runInHabitatTransaction RefundResult.AlreadyRefundedOrNone("Session already refunded.")
            }
            val refundMinutes = EarlyRelockCalculator.unusedWholeMinutes(session, ts)
            clearSessionLocked(ts)
            if (refundMinutes > 0) {
                timeBankDao.insertIgnore(
                    TimeBankLedgerEntity(
                        deltaMinutes = refundMinutes,
                        type = TimeBankEntryType.REFUND_EARLY_RELOCK.name,
                        label = "Early re-lock (${refundMinutes}m unused)",
                        idempotencyKey = refundKey,
                        createdAtEpochMs = ts,
                    ),
                )
            }
            RefundResult.Refunded(minutesRefunded = refundMinutes, newBalance = timeBankDao.getBalanceMinutes())
        }
    }

    override suspend fun clearExpiredUnlockSession(nowEpochMs: Long) {
        val ts = resolveNow(nowEpochMs)
        database.runInHabitatTransaction {
            val session = decodeSession(appMetaDao.observeValue(KEY_ACTIVE_UNLOCK_SESSION).first())
            if (session != null && session.endsAtEpochMs <= ts) {
                clearSessionLocked(ts)
            }
        }
    }

    override suspend fun recordAuditEntry(
        type: TimeBankEntryType,
        label: String,
        idempotencyKey: String,
        nowEpochMs: Long,
    ): Boolean {
        val ts = resolveNow(nowEpochMs)
        return database.runInHabitatTransaction {
            val rowId = timeBankDao.insertIgnore(
                TimeBankLedgerEntity(
                    deltaMinutes = 0,
                    type = type.name,
                    label = label.trim().ifBlank { type.label },
                    idempotencyKey = idempotencyKey,
                    createdAtEpochMs = ts,
                ),
            )
            rowId != -1L
        }
    }

    private suspend fun currentTamperEnforcement(nowMs: Long): RealTeethPolicyEngine.TamperEnforcement {
        val hasTamper = tamperDao?.observeActive()?.firstOrNull()?.isNotEmpty() == true
        if (!hasTamper) return RealTeethPolicyEngine.evaluateTamperEnforcement(
            com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy.STANDARD,
            hasActiveTamper = false,
        )
        val s = settingsRepository?.settings?.firstOrNull()
        val effective = if (s != null) {
            RealTeethPolicyEngine.resolveEffectivePolicy(
                s.realTeethPolicy,
                s.pendingRealTeethPolicy,
                s.pendingRealTeethEffectiveAtMs,
                nowMs,
            ).activePolicy
        } else {
            com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy.STRICT
        }
        return RealTeethPolicyEngine.evaluateTamperEnforcement(effective, hasActiveTamper = true)
    }

    private suspend fun clearSessionLocked(nowEpochMs: Long) {
        appMetaDao.upsert(AppMetaEntity(KEY_ACTIVE_UNLOCK_SESSION, "", nowEpochMs))
    }

    private fun decodeSession(raw: String?): ActiveUnlockSession? =
        if (raw.isNullOrBlank()) null
        else runCatching { json.decodeFromString(ActiveUnlockSession.serializer(), raw) }.getOrNull()

    companion object {
        const val KEY_ACTIVE_UNLOCK_SESSION = "active_unlock_session_json"
        const val KEY_UNLOCK_TIMER_JSON = "curbox_unlock_timer_json"
        const val KEY_STREAK_WIPED_DATE = "curbox_streak_wiped_date"
        const val KEY_BASELINE_SNAPSHOT_JSON = "curbox_baseline_snapshot_json"
        const val KEY_WATCHED_PACKAGES_JSON = "curbox_watched_packages_json"
        const val KEY_PENDING_SPEND_JSON = "curbox_pending_spend_json"
    }
}
