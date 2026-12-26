package com.habitat.companion.v4.integration.curbox

import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineEntity
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperEventEntity
import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineRecord
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroupDetail
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupCountSummary
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupKind
import com.habitat.companion.v4.core.domain.curbox.CurboxJsonParser
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperDetector
import kotlinx.coroutines.flow.first

/** Coordinates Curbox tamper-watch baseline snapshots, SHA-256 checks, and guarded notifications. */
internal class CurboxTamperCoordinator(
    private val client: CurboxBinderClient,
    private val database: HabitatDatabase,
    private val baselineDao: CurboxBaselineDao,
    private val tamperDao: CurboxTamperDao,
    private val notifier: CurboxTamperNotifier,
) {
    suspend fun snapshotBaselines(version: Int): Int {
        val (details, standalone) = fetchInputs(version)
        val records = CurboxTamperDetector.buildBaselines(details, standalone, System.currentTimeMillis())
        database.runInHabitatTransaction {
            baselineDao.clearAll()
            baselineDao.upsertAll(
                records.map {
                    CurboxBaselineEntity(it.groupKey, it.kind, it.displayName, it.sha256Hash, it.itemCount, it.updatedAtEpochMs)
                },
            )
        }
        return records.size
    }

    suspend fun evaluate(version: Int, notify: Boolean): Int {
        val rows = baselineDao.getAll()
        if (rows.isEmpty()) return 0
        val (details, standalone) = fetchInputs(version)
        val alerts = CurboxTamperDetector.detectChanges(
            baselines = rows.map {
                CurboxBaselineRecord(it.groupKey, it.kind, it.displayName, it.sha256Hash, it.itemCount, it.updatedAtEpochMs)
            },
            currentFocusDetails = details,
            currentStandalone = standalone,
            nowEpochMs = System.currentTimeMillis(),
        )
        if (alerts.isNotEmpty()) {
            val activeKeys = tamperDao.observeActive().first().map { it.groupKey }.toSet()
            val fresh = alerts.filter { it.groupKey !in activeKeys }
            if (fresh.isNotEmpty()) {
                tamperDao.insertAll(
                    fresh.map { CurboxTamperEventEntity(groupKey = it.groupKey, summary = it.summary, detectedAtEpochMs = it.detectedAtEpochMs) },
                )
                if (notify) fresh.forEach { notifier.notifyAlert(it) }
            }
        }
        return rows.size
    }

    private suspend fun fetchInputs(version: Int): Pair<List<CurboxFocusGroupDetail>, List<CurboxGroupCountSummary>> {
        val details = if (CurboxCommandGuard.supportsPomodoroAndDetails(version)) {
            CurboxJsonParser.parseFocusGroupDetailsList(client.list("FOCUS_GROUP_DETAILS")).orEmpty()
        } else {
            emptyList()
        }
        val standalone = buildList {
            CurboxJsonParser.parseStandaloneGroupsList(client.list("APP_BLOCKER_GROUPS"), CurboxGroupKind.APP_BLOCKER)?.let(::addAll)
            CurboxJsonParser.parseStandaloneGroupsList(client.list("KEYWORD_GROUPS"), CurboxGroupKind.KEYWORD)?.let(::addAll)
            CurboxJsonParser.parseStandaloneGroupsList(client.list("GRAYSCALE_GROUPS"), CurboxGroupKind.GRAYSCALE)?.let(::addAll)
        }
        return details to standalone
    }
}
