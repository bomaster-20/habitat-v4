package com.habitat.companion.v4.integration.curbox

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.app.HabitatApplication
import com.habitat.companion.v4.app.MainActivity
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.HabitatTheme
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.SpendPhase
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Option 3 exported, permissionless unlock condition activity matching CURBOX_API.md v7 & :apitester.
 * Action: neth.iecal.curbox.api.CHECK_UNLOCK_CONDITION
 * Extras: condition_id, request_id (NO group ID / package / duration are sent by Curbox).
 * Result: RESULT_OK with Intent().putExtra("request_id", requestId), or RESULT_CANCELED.
 * Note: Curbox does NOT accept a custom duration back — Curbox uses its Warning Screen interval.
 */
class CheckRequirementActivity : ComponentActivity() {
    private var launchedElapsedMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        launchedElapsedMs = SystemClock.elapsedRealtime()
        enableEdgeToEdge()

        val app = application as? HabitatApplication ?: run { finish(); return }
        val settings = runBlocking { app.container.settingsRepository.settings.first() }
        val isDryRunPreview = intent?.action != CurboxBinderClient.ACTION_CHECK_UNLOCK &&
            intent?.getBooleanExtra(EXTRA_DRY_RUN_PREVIEW, false) == true &&
            (callingPackage == null || callingPackage == packageName)

        val conditionId = intent?.getStringExtra(EXTRA_CONDITION_ID)
        val requestId = intent?.getStringExtra(EXTRA_REQUEST_ID)
        val expectedCaller = settings.selectedCurboxPackage

        val validReal = intent?.action == CurboxBinderClient.ACTION_CHECK_UNLOCK &&
            !expectedCaller.isNullOrBlank() &&
            callingPackage == expectedCaller &&
            conditionId != null &&
            conditionId == settings.curboxUnlockConditionId &&
            CONDITION_ID_REGEX.matches(conditionId) &&
            !requestId.isNullOrEmpty() &&
            requestId.length <= 100

        if (!isDryRunPreview && !validReal) {
            finish()
            return
        }

        val safeRequestId = requestId.orEmpty()
        setContent {
            val liveSettings by app.container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = settings)
            val balance by app.container.timeBankRepository.summary.collectAsStateWithLifecycle(initialValue = TimeBankSummary())
            HabitatTheme(config = liveSettings.themeConfig) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    UnlockGateContent(
                        balanceMinutes = balance.balanceMinutes,
                        targetLabel = if (isDryRunPreview) "Dry-Run Preview (0m spent)" else "Curbox Locked Group",
                        isDryRun = isDryRunPreview,
                        onApprove = { mins, reportError ->
                            if (isDryRunPreview) {
                                setResult(Activity.RESULT_CANCELED)
                                finish()
                                return@UnlockGateContent
                            }
                            if (SystemClock.elapsedRealtime() - launchedElapsedMs > MAX_ELAPSED_MS) {
                                reportError("Attempt expired (>10m). Retry from Curbox.")
                                return@UnlockGateContent
                            }
                            val tx = TwoPhaseSpendCoordinator.begin("curbox:$safeRequestId", mins)
                            when (
                                val res = app.container.timeBankRepository.spendForUnlock(
                                    minutes = mins,
                                    label = "Curbox unlock (${liveSettings.curboxUnlockConditionId})",
                                    idempotencyKey = tx.txId,
                                )
                            ) {
                                is SpendResult.Approved -> {
                                    val committed = TwoPhaseSpendCoordinator.resolveFromCurboxResult(tx, "OK")
                                    if (committed.phase == SpendPhase.COMMITTED) {
                                        app.container.curboxRepository.startLocalUnlockTimer(
                                            minutes = mins,
                                            label = "Curbox Unlock Key",
                                            mode = CurboxMode.UNLOCK_PROVIDER,
                                            backupFocusGroupId = null,
                                        )
                                        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_REQUEST_ID, safeRequestId))
                                        finish()
                                    } else {
                                        reportError(committed.note)
                                    }
                                }
                                is SpendResult.InsufficientBalance ->
                                    reportError("Need ${res.requiredMinutes}m, have ${res.balanceMinutes}m.")
                                is SpendResult.Rejected -> reportError(res.reason)
                            }
                        },
                        onEarnFirst = {
                            if (!isDryRunPreview) startActivity(Intent(this, MainActivity::class.java))
                            setResult(Activity.RESULT_CANCELED)
                            finish()
                        },
                        onCancel = {
                            setResult(Activity.RESULT_CANCELED)
                            finish()
                        },
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_CONDITION_ID = "condition_id"
        const val EXTRA_REQUEST_ID = "request_id"
        const val EXTRA_DRY_RUN_PREVIEW = "habitat_dry_run_preview"
        private const val MAX_ELAPSED_MS = 10L * 60L * 1_000L
        private val CONDITION_ID_REGEX = Regex("[A-Za-z0-9_.]{1,100}")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnlockGateContent(
    balanceMinutes: Int,
    targetLabel: String,
    isDryRun: Boolean,
    onApprove: suspend (Int, (String) -> Unit) -> Unit,
    onEarnFirst: () -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedMins by remember { mutableIntStateOf(5) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = if (isDryRun) "Unlock Gate Preview" else "Unlock Gate",
            style = MaterialTheme.typography.headlineMedium,
        )
        HabitatSurfaceCard(useContainerHigh = true) {
            Text(targetLabel, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Runs a continuous timer even with screen off, with a 60s warning before expiry. " +
                    "Curbox enforces the unlock interval set in its Warning Screen (the API does not accept a custom duration back).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HabitatSurfaceCard {
            Text("Bum Time Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${balanceMinutes}m", style = MaterialTheme.typography.headlineLarge.tabular(), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 30, 60).forEach { mins ->
                    FilterChip(
                        selected = selectedMins == mins,
                        onClick = { selectedMins = mins; errorMsg = null },
                        label = { Text("${mins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                    )
                }
            }
            if (balanceMinutes < selectedMins && !isDryRun) {
                Spacer(Modifier.height(6.dp))
                Text("Not enough Bum Time. 0m will be deducted.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            errorMsg?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        Button(
            enabled = !busy && (isDryRun || balanceMinutes >= selectedMins),
            onClick = {
                busy = true
                errorMsg = null
                scope.launch {
                    onApprove(selectedMins) { err -> errorMsg = err; busy = false }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("unlock_spend_button"),
        ) {
            Text(if (isDryRun) "Close Preview (0m spent)" else "Spend & Unlock (${selectedMins}m)")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEarnFirst, modifier = Modifier.weight(1f)) { Text("Earn First") }
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f).testTag("unlock_cancel_button")) { Text("Cancel") }
        }
    }
}
