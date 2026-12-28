package com.habitat.companion.v4.integration.curbox

import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.AppMetaEntity
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineEntity
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperEventEntity
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineSnapshot
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroupDetail
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupCountSummary
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupKind
import com.habitat.companion.v4.core.domain.curbox.CurboxIntegrityMonitor
import com.habitat.companion.v4.core.domain.curbox.CurboxIntegrityReport
import com.habitat.companion.v4.core.domain.curbox.CurboxJsonParser
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperDetector
import com.habitat.companion.v4.core.domain.curbox.CurboxUsageDay
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicy
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicyEngine
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant

/** Coordinates exact sorted Curbox baselines, SHA-256 tamper watch, USAGE_HISTORY diffs, and Real Teeth enforcement. */
internal class CurboxTamperCoordinator(
    private val client: CurboxBinderClient,
    private val database: HabitatDatabase,
    private val baselineDao: CurboxBaselineDao,
    private val tamperDao: CurboxTamperDao,
    private val appMetaDao: AppMetaDao,
    private val timeBankRepository: TimeBankRepository,
    private val notifier: CurboxTamperNotifier,
    private val clock: HabitatClock,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getWatchedPackages(): Set<String> {
        val raw = appMetaDao.observeValue(TimeBankRepositoryImpl.KEY_WATCHED_PACKAGES_JSON).first()
        if (raw.isNullOrBlank()) return emptySet()
        return runCatching { json.decodeFromString(SetSerializer(String.serializer()), raw) }.getOrDefault(emptySet())
    }

    suspend fun setWatchedPackages(packages: Set<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        appMetaDao.upsert(
            AppMetaEntity(
                TimeBankRepositoryImpl.KEY_WATCHED_PACKAGES_JSON,
                json.encodeToString(SetSerializer(String.serializer()), clean),
                clock.wallNowMs(),
            ),
        )
    }

    suspend fun isStreakWipedToday(): Boolean {
        val raw = appMetaDao.observeValue(TimeBankRepositoryImpl.KEY_STREAK_WIPED_DATE).first()
        return raw == todayIso()
    }

    suspend fun snapshotBaselines(version: Int, usageHistory: List<CurboxUsageDay>): Int {
        val (details, appBlockers, standalone) = fetchInputs(version)
        val now = clock.wallNowMs()
        val watched = getWatchedPackages()
        val snapshot = CurboxIntegrityMonitor.captureSnapshot(details, appBlockers, watched, usageHistory, now)
        val records = CurboxTamperDetector.buildBaselines(details, standalone, now)
        database.runInHabitatTransaction {
            baselineDao.clearAll()
            baselineDao.upsertAll(
                records.map {
                    CurboxBaselineEntity(it.groupKey, it.kind, it.displayName, it.sha256Hash, it.itemCount, it.updatedAtEpochMs)
                },
            )
            appMetaDao.upsert(
                AppMetaEntity(
                    TimeBankRepositoryImpl.KEY_BASELINE_SNAPSHOT_JSON,
                    json.encodeToString(CurboxBaselineSnapshot.serializer(), snapshot),
                    now,
                ),
            )
        }
        return records.size.coerceAtLeast(if (snapshot.watchedPackages.isNotEmpty()) 1 else 0)
    }

    suspend fun evaluate(
        version: Int,
        usageHistory: List<CurboxUsageDay>,
        activeUnlockRunning: Boolean,
        toleranceMinutes: Int,
        policy: RealTeethPolicy,
        notify: Boolean,
    ): EvaluationOutcome {
        val (details, appBlockers, _) = fetchInputs(version)
        val baseline = loadSnapshot()
        val now = clock.wallNowMs()
        val report = CurboxIntegrityMonitor.evaluate(
            baseline = baseline,
            liveFocusDetails = details,
            liveAppBlockerGroups = appBlockers,
            liveUsageHistory = usageHistory,
            activeUnlockRunning = activeUnlockRunning,
            toleranceMinutes = toleranceMinutes,
            apiVersion = version,
            nowEpochMs = now,
        )
        val activeKeys = tamperDao.observeActive().first().map { it.groupKey }.toSet()
        if (report.findings.isNotEmpty()) {
            val fresh = report.findings.filter { it.groupId !in activeKeys }
            if (fresh.isNotEmpty()) {
                tamperDao.insertAll(
                    fresh.map { CurboxTamperEventEntity(groupKey = it.groupId, summary = it.summary, detectedAtEpochMs = now) },
                )
                fresh.forEachIndexed { idx, f ->
                    timeBankRepository.recordAuditEntry(
                        type = TimeBankEntryType.AUDIT_TAMPER,
                        label = f.summary.take(96),
                        idempotencyKey = "tamper:${f.groupId}:$now",
                        nowEpochMs = now,
                    )
                    if (notify) {
                        notifier.notifyAlert(
                            CurboxTamperAlert(
                                groupKey = f.groupId,
                                summary = f.summary,
                                callout = BluntQuotePool.tamperCalloutFor(idx),
                                detectedAtEpochMs = now,
                            ),
                        )
                    }
                }
            }
        }
        val enforcement = RealTeethPolicyEngine.evaluateTamperEnforcement(policy, report.hasTamper || activeKeys.isNotEmpty())
        if (enforcement.wipeStreakToday && !isStreakWipedToday()) {
            appMetaDao.upsert(AppMetaEntity(TimeBankRepositoryImpl.KEY_STREAK_WIPED_DATE, todayIso(), now))
            timeBankRepository.recordAuditEntry(
                type = TimeBankEntryType.WIPE_STREAK_TAMPER,
                label = "Strict policy wiped today's streak on tamper",
                idempotencyKey = "wipe_streak:${todayIso()}",
                nowEpochMs = now,
            )
        }
        return EvaluationOutcome(
            baselineCount = baselineDao.getAll().size,
            appBlockerGroups = appBlockers,
            report = report,
            enforcementActive = enforcement.pauseEarning,
            streakWipedToday = isStreakWipedToday(),
        )
    }

    suspend fun restoreFocusGroup(version: Int, groupId: String): String {
        val baseline = loadSnapshot()?.focusGroups?.firstOrNull { it.id == groupId } ?: return "NO_BASELINE"
        val live = if (CurboxCommandGuard.supportsPomodoroAndDetails(version)) {
            CurboxJsonParser.parseFocusGroupDetailsList(client.list("FOCUS_GROUP_DETAILS"))?.firstOrNull { it.id == groupId }
        } else {
            null
        }
        val payload = CurboxIntegrityMonitor.buildRestorePayload(baseline, live)
        return try {
            client.executeBaselineRestore(version, baseline, payload) ?: "FAILED"
        } catch (ex: SecurityException) {
            "DENIED:${ex.message.orEmpty()}"
        }
    }

    private suspend fun loadSnapshot(): CurboxBaselineSnapshot? {
        val raw = appMetaDao.observeValue(TimeBankRepositoryImpl.KEY_BASELINE_SNAPSHOT_JSON).first()
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString(CurboxBaselineSnapshot.serializer(), raw) }.getOrNull()
    }

    private suspend fun fetchInputs(
        version: Int,
    ): Triple<List<CurboxFocusGroupDetail>, List<CurboxGroupCountSummary>, List<CurboxGroupCountSummary>> {
        val details = if (CurboxCommandGuard.supportsPomodoroAndDetails(version)) {
            CurboxJsonParser.parseFocusGroupDetailsList(client.list("FOCUS_GROUP_DETAILS")).orEmpty()
        } else {
            emptyList()
        }
        val appBlockers = CurboxJsonParser.parseStandaloneGroupsList(
            client.list("APP_BLOCKER_GROUPS"),
            CurboxGroupKind.APP_BLOCKER,
        ).orEmpty()
        val standalone = buildList {
            addAll(appBlockers)
            CurboxJsonParser.parseStandaloneGroupsList(client.list("KEYWORD_GROUPS"), CurboxGroupKind.KEYWORD)?.let(::addAll)
            CurboxJsonParser.parseStandaloneGroupsList(client.list("GRAYSCALE_GROUPS"), CurboxGroupKind.GRAYSCALE)?.let(::addAll)
        }
        return Triple(details, appBlockers, standalone)
    }

    private fun todayIso(): String =
        Instant.ofEpochMilli(clock.wallNowMs()).atZone(clock.zoneId()).toLocalDate().toString()

    data class EvaluationOutcome(
        val baselineCount: Int,
        val appBlockerGroups: List<CurboxGroupCountSummary>,
        val report: CurboxIntegrityReport,
        val enforcementActive: Boolean,
        val streakWipedToday: Boolean,
    )
}
