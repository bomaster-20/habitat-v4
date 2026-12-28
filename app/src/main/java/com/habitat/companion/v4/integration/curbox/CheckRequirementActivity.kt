package com.habitat.companion.v4.integration.curbox

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.app.HabitatApplication
import com.habitat.companion.v4.app.MainActivity
import com.habitat.companion.v4.core.data.repository.TimeBankRepositoryImpl
import com.habitat.companion.v4.core.design.theme.HabitatTheme
import com.habitat.companion.v4.core.domain.curbox.CheckRequirementPolicy
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.SpendPhase
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json

/**
 * Option 3 exported, permissionless unlock condition activity matching CURBOX_API.md v7 & :apitester.
 * Standard launchMode, NO taskAffinity, NO excludeFromRecents, NO blocking permission.
 * Completely decoupled from Option 2 (never calls STOP_FOCUS or requires a Focus Group).
 */
class CheckRequirementActivity : ComponentActivity() {
    private var launchedElapsedMs: Long = 0L
    private var exitLogged: Boolean = false
    private val json = Json { ignoreUnknownKeys = true }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        launchedElapsedMs = SystemClock.elapsedRealtime()
        enableEdgeToEdge()

        val app = application as? HabitatApplication ?: run { finish(); return }
        val curboxRepo = app.container.curboxRepository
        val settings = runBlocking { app.container.settingsRepository.settings.first() }
        val initialActiveEndsAtMs = runBlocking { resolvePersistedActiveEndsAtMs(app) }
        val discovered = curboxRepo.discoveredPackages()
        val nowMs = app.container.clock.wallNowMs()

        val launchInput = CheckRequirementPolicy.LaunchInput(
            action = intent?.action,
            intentFlags = intent?.flags ?: 0,
            callingPackage = callingPackage,
            ownPackage = packageName,
            referrer = referrer?.toString(),
            savedCurboxPackage = settings.selectedCurboxPackage,
            discoveredCurboxPackages = discovered,
            configuredConditionId = settings.curboxUnlockConditionId,
            conditionId = intent?.getStringExtra(EXTRA_CONDITION_ID),
            requestId = intent?.getStringExtra(EXTRA_REQUEST_ID),
            activeUnlockEndsAtMs = initialActiveEndsAtMs,
            nowEpochMs = nowMs,
            isDryRunPreview = intent?.getBooleanExtra(EXTRA_DRY_RUN_PREVIEW, false) == true,
        )
        val launchSummary = CheckRequirementPolicy.formatLaunchSummary(launchInput)
        val decision = CheckRequirementPolicy.evaluateLaunch(launchInput)

        when (decision) {
            is CheckRequirementPolicy.LaunchDecision.Rejected -> {
                curboxRepo.recordExternalWireLog("CHECK_UNLOCK_IN", launchSummary, "RESULT_CANCELED:${decision.code}")
                exitLogged = true
                setContent {
                    val liveSettings by app.container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = settings)
                    HabitatTheme(config = liveSettings.themeConfig) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            CheckRequirementRejectedContent(
                                code = decision.code,
                                reason = decision.reason,
                                onClose = { setResult(Activity.RESULT_CANCELED); finish() },
                            )
                        }
                    }
                }
            }
            is CheckRequirementPolicy.LaunchDecision.Allowed -> {
                curboxRepo.recordExternalWireLog(
                    "CHECK_UNLOCK_IN",
                    launchSummary,
                    if (decision.isDryRun) "ALLOWED:DRY_RUN" else "ALLOWED:caller=${decision.resolvedCaller}",
                )
                setContent {
                    val liveSettings by app.container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = settings)
                    val balance by app.container.timeBankRepository.summary.collectAsStateWithLifecycle(initialValue = TimeBankSummary())
                    val curboxSnap by curboxRepo.snapshot.collectAsStateWithLifecycle(initialValue = CurboxSnapshot(activeUnlockEndsAtMs = initialActiveEndsAtMs))
                    val effectiveActiveEndsAt = maxOf(initialActiveEndsAtMs, curboxSnap.activeUnlockEndsAtMs)
                    HabitatTheme(config = liveSettings.themeConfig) {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            CheckRequirementGateContent(
                                balanceMinutes = balance.balanceMinutes,
                                activeUnlockEndsAtMs = effectiveActiveEndsAt,
                                nowEpochMsProvider = { app.container.clock.wallNowMs() },
                                conditionNote = decision.conditionNote,
                                isDryRun = decision.isDryRun,
                                onUseActiveSession = { reportError ->
                                    if (decision.isDryRun) {
                                        finishWithResult(app, launchSummary, Activity.RESULT_CANCELED, null, "DRY_RUN_ACTIVE_CLOSE")
                                        return@CheckRequirementGateContent
                                    }
                                    val elapsed = SystemClock.elapsedRealtime() - launchedElapsedMs
                                    val remaining = effectiveActiveEndsAt - app.container.clock.wallNowMs()
                                    val check = CheckRequirementPolicy.evaluateActiveSessionApproval(remaining, elapsed)
                                    if (!check.approved) {
                                        reportError(check.reason)
                                        return@CheckRequirementGateContent
                                    }
                                    finishWithResult(app, launchSummary, Activity.RESULT_OK, decision.requestId, check.code)
                                },
                                onSpendAndUnlock = { mins, reportError ->
                                    if (decision.isDryRun) {
                                        finishWithResult(app, launchSummary, Activity.RESULT_CANCELED, null, "DRY_RUN_SPEND_CLOSE")
                                        return@CheckRequirementGateContent
                                    }
                                    val granted = awaitCurboxGranted(app)
                                    val elapsed = SystemClock.elapsedRealtime() - launchedElapsedMs
                                    val gate = CheckRequirementPolicy.evaluateSpendApproval(
                                        requestedMinutes = mins,
                                        balanceMinutes = balance.balanceMinutes,
                                        curboxGranted = granted,
                                        elapsedSinceLaunchMs = elapsed,
                                    )
                                    if (!gate.approved) {
                                        curboxRepo.recordExternalWireLog("CHECK_UNLOCK_OUT", launchSummary, "STAY:${gate.code}")
                                        reportError(gate.reason)
                                        return@CheckRequirementGateContent
                                    }
                                    val tx = TwoPhaseSpendCoordinator.begin("curbox:${decision.requestId}", mins)
                                    when (
                                        val res = app.container.timeBankRepository.spendForUnlock(
                                            minutes = mins,
                                            label = "Curbox unlock (${decision.conditionId})",
                                            idempotencyKey = tx.txId,
                                        )
                                    ) {
                                        is SpendResult.Approved -> {
                                            val committed = TwoPhaseSpendCoordinator.resolveFromCurboxResult(tx, "OK")
                                            if (committed.phase == SpendPhase.COMMITTED) {
                                                curboxRepo.startLocalUnlockTimer(mins, "Curbox Unlock Key", CurboxMode.UNLOCK_PROVIDER, null)
                                                finishWithResult(app, launchSummary, Activity.RESULT_OK, decision.requestId, gate.code)
                                            } else {
                                                curboxRepo.recordExternalWireLog("CHECK_UNLOCK_OUT", launchSummary, "STAY:COMMIT_FAIL:${committed.note}")
                                                reportError(committed.note)
                                            }
                                        }
                                        is SpendResult.InsufficientBalance -> {
                                            val msg = "Need ${res.requiredMinutes}m, have ${res.balanceMinutes}m."
                                            curboxRepo.recordExternalWireLog("CHECK_UNLOCK_OUT", launchSummary, "STAY:INSUFFICIENT")
                                            reportError(msg)
                                        }
                                        is SpendResult.Rejected -> {
                                            curboxRepo.recordExternalWireLog("CHECK_UNLOCK_OUT", launchSummary, "STAY:REJECTED:${res.reason}")
                                            reportError(res.reason)
                                        }
                                    }
                                },
                                onEarnFirst = {
                                    if (!decision.isDryRun) startActivity(Intent(this, MainActivity::class.java))
                                    finishWithResult(app, launchSummary, Activity.RESULT_CANCELED, null, "USER_EARN_FIRST")
                                },
                                onCancel = {
                                    finishWithResult(app, launchSummary, Activity.RESULT_CANCELED, null, "USER_CANCEL")
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing && !exitLogged) {
            val app = application as? HabitatApplication
            app?.container?.curboxRepository?.recordExternalWireLog(
                "CHECK_UNLOCK_OUT",
                "act=${intent?.action ?: "null"},caller=${callingPackage ?: "null"}",
                "RESULT_CANCELED:DISMISSED_OR_BACK",
            )
            exitLogged = true
        }
        super.onDestroy()
    }

    private suspend fun awaitCurboxGranted(app: HabitatApplication): Boolean {
        val repo = app.container.curboxRepository
        if (repo.isCurboxGranted()) return true
        repo.rebindOnResume()
        repeat(8) {
            delay(100L)
            if (repo.isCurboxGranted()) return true
        }
        return false
    }

    private suspend fun resolvePersistedActiveEndsAtMs(app: HabitatApplication): Long {
        val snapEnds = app.container.curboxRepository.snapshot.first().activeUnlockEndsAtMs
        if (snapEnds > app.container.clock.wallNowMs()) return snapEnds
        val raw = app.container.database.appMetaDao().observeValue(TimeBankRepositoryImpl.KEY_UNLOCK_TIMER_JSON).first()
        if (raw.isNullOrBlank()) return 0L
        val timer = runCatching { json.decodeFromString(PersistedUnlockTimer.serializer(), raw) }.getOrNull() ?: return 0L
        return if (!timer.relockSent && timer.endsAtEpochMs > app.container.clock.wallNowMs()) timer.endsAtEpochMs else 0L
    }

    private fun finishWithResult(
        app: HabitatApplication,
        launchSummary: String,
        resultCode: Int,
        requestId: String?,
        reasonCode: String,
    ) {
        val tag = if (resultCode == Activity.RESULT_OK) "RESULT_OK:$reasonCode" else "RESULT_CANCELED:$reasonCode"
        app.container.curboxRepository.recordExternalWireLog("CHECK_UNLOCK_OUT", launchSummary, tag)
        exitLogged = true
        if (resultCode == Activity.RESULT_OK && !requestId.isNullOrEmpty()) {
            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_REQUEST_ID, requestId))
        } else {
            setResult(Activity.RESULT_CANCELED)
        }
        finish()
    }

    companion object {
        const val EXTRA_CONDITION_ID = "condition_id"
        const val EXTRA_REQUEST_ID = "request_id"
        const val EXTRA_DRY_RUN_PREVIEW = "habitat_dry_run_preview"
    }
}
