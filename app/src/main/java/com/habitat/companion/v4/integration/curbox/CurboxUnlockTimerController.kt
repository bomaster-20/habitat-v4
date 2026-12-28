package com.habitat.companion.v4.integration.curbox

import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.AppMetaEntity
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.time.HabitatClock
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PersistedUnlockTimer(
    val label: String = "",
    val mode: CurboxMode = CurboxMode.UNLOCK_PROVIDER,
    val backupFocusGroupId: String? = null,
    val startedAtEpochMs: Long = 0L,
    val endsAtEpochMs: Long = 0L,
    val warningSent: Boolean = false,
    val relockSent: Boolean = false,
)

/**
 * Continuous unlock timer persisted in Room's app_meta table (survives screen-off & process death).
 * Fires a 60s warning notification and executes re-lock verification at 0:00.
 */
internal class CurboxUnlockTimerController(
    private val appMetaDao: AppMetaDao,
    private val notifier: CurboxTamperNotifier,
    private val clock: HabitatClock,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun current(): PersistedUnlockTimer? {
        val raw = appMetaDao.observeValue(TimeBankRepositoryImpl.KEY_UNLOCK_TIMER_JSON).first()
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(PersistedUnlockTimer.serializer(), raw) }.getOrNull()
    }

    suspend fun start(
        label: String,
        minutes: Int,
        mode: CurboxMode,
        backupFocusGroupId: String?,
    ): PersistedUnlockTimer {
        val now = clock.wallNowMs()
        val timer = PersistedUnlockTimer(
            label = label.ifBlank { "Curbox unlock" },
            mode = mode,
            backupFocusGroupId = backupFocusGroupId,
            startedAtEpochMs = now,
            endsAtEpochMs = now + minutes.coerceAtLeast(1).toLong() * 60_000L,
            warningSent = false,
            relockSent = false,
        )
        save(timer)
        return timer
    }

    suspend fun clear() {
        appMetaDao.upsert(AppMetaEntity(TimeBankRepositoryImpl.KEY_UNLOCK_TIMER_JSON, "", clock.wallNowMs()))
    }

    suspend fun isActive(): Boolean {
        val t = current() ?: return false
        return t.endsAtEpochMs > clock.wallNowMs() && !t.relockSent
    }

    suspend fun activeEndsAtMs(): Long {
        val t = current() ?: return 0L
        return if (!t.relockSent && t.endsAtEpochMs > clock.wallNowMs()) t.endsAtEpochMs else 0L
    }

    suspend fun evaluateTick(onRelockDue: suspend (PersistedUnlockTimer) -> Unit): Boolean {
        val t = current() ?: return false
        if (t.endsAtEpochMs <= 0L) return false
        val now = clock.wallNowMs()
        val decision = CurboxDualModeEngine.evaluateUnlockTimer(
            endsAtEpochMs = t.endsAtEpochMs,
            nowEpochMs = now,
            warningSent = t.warningSent,
            relockSent = t.relockSent,
        )
        var changed = false
        var next = t
        if (decision.shouldFire60sWarning) {
            notifier.notifyUnlockWarning60s(t.label)
            next = next.copy(warningSent = true)
            changed = true
        }
        if (decision.shouldRelockNow) {
            onRelockDue(next)
            next = next.copy(relockSent = true)
            changed = true
        }
        if (changed) save(next)
        return decision.shouldRelockNow
    }

    private suspend fun save(timer: PersistedUnlockTimer) {
        appMetaDao.upsert(
            AppMetaEntity(
                TimeBankRepositoryImpl.KEY_UNLOCK_TIMER_JSON,
                json.encodeToString(timer),
                clock.wallNowMs(),
            ),
        )
    }
}
// slice-a-sync
