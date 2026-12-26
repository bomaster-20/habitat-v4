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
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.repository.SpendResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Lane 1 exported, permissionless unlock condition activity launched by Curbox for result.
 * Defaults to RESULT_CANCELED. Validates action, callingPackage, condition_id, request_id,
 * and 10m elapsed window before returning RESULT_OK after an atomic Room debit.
 */
class CheckRequirementActivity : ComponentActivity() {
    private var launchedElapsedMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        launchedElapsedMs = SystemClock.elapsedRealtime()
        enableEdgeToEdge()

        val app = application as? HabitatApplication
        if (app == null) {
            finish()
            return
        }
        val settings = runBlocking { app.container.settingsRepository.settings.first() }
        val conditionId = intent?.getStringExtra(EXTRA_CONDITION_ID)
        val requestId = intent?.getStringExtra(EXTRA_REQUEST_ID)
        val expectedCaller = settings.selectedCurboxPackage

        val valid = intent?.action == CurboxBinderClient.ACTION_CHECK_UNLOCK &&
            !expectedCaller.isNullOrBlank() &&
            callingPackage == expectedCaller &&
            conditionId != null &&
            conditionId == settings.curboxUnlockConditionId &&
            CONDITION_ID_REGEX.matches(conditionId) &&
            requestId != null &&
            requestId.isNotEmpty() &&
            requestId.length <= 100

        val safeRequestId = requestId?.takeIf { valid } ?: run {
            finish()
            return
        }

        val quoteSeed = safeRequestId.hashCode()
        setContent {
            val liveSettings by app.container.settingsRepository.settings.collectAsStateWithLifecycle(
                initialValue = settings,
            )
            val balance by app.container.timeBankRepository.summary.collectAsStateWithLifecycle(
                initialValue = com.habitat.companion.v4.core.domain.timebank.TimeBankSummary(),
            )
            HabitatTheme(config = liveSettings.themeConfig) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    UnlockCheckContent(
                        balanceMinutes = balance.balanceMinutes,
                        confession = remember(quoteSeed) { BluntQuotePool.confessionFor(quoteSeed) },
                        realityCheck = remember(quoteSeed) { BluntQuotePool.realityCheckFor(quoteSeed) },
                        onApproveMinutes = { mins, reportError ->
                            if (SystemClock.elapsedRealtime() - launchedElapsedMs > MAX_ELAPSED_MS) {
                                reportError("Attempt expired (>10m). Retry from Curbox.")
                                return@UnlockCheckContent
                            }
                            when (
                                val res = app.container.timeBankRepository.spendForUnlock(
                                    minutes = mins,
                                    label = "Curbox unlock ($conditionId)",
                                    idempotencyKey = "curbox:$requestId",
                                )
                            ) {
                                is SpendResult.Approved -> {
                                    setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_REQUEST_ID, requestId))
                                    finish()
                                }
                                is SpendResult.InsufficientBalance -> {
                                    reportError("Need ${res.requiredMinutes}m, have ${res.balanceMinutes}m.")
                                }
                                is SpendResult.Rejected -> reportError(res.reason)
                            }
                        },
                        onEarnFirst = {
                            startActivity(Intent(this, MainActivity::class.java))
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
        private const val MAX_ELAPSED_MS = 10L * 60L * 1_000L
        private val CONDITION_ID_REGEX = Regex("[A-Za-z0-9_.]{1,100}")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnlockCheckContent(
    balanceMinutes: Int,
    confession: String,
    realityCheck: String,
    onApproveMinutes: suspend (Int, (String) -> Unit) -> Unit,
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
        Text("Time Bank Unlock Check", style = MaterialTheme.typography.headlineMedium)
        HabitatSurfaceCard(useContainerHigh = true) {
            Text(confession, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(realityCheck, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HabitatSurfaceCard {
            Text("Available balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "${balanceMinutes}m",
                style = MaterialTheme.typography.headlineLarge.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15).forEach { mins ->
                    FilterChip(
                        selected = selectedMins == mins,
                        onClick = { selectedMins = mins; errorMsg = null },
                        label = { Text("Spend ${mins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                    )
                }
            }
            errorMsg?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        Button(
            enabled = !busy && balanceMinutes >= selectedMins,
            onClick = {
                busy = true
                errorMsg = null
                scope.launch {
                    onApproveMinutes(selectedMins) { err ->
                        errorMsg = err
                        busy = false
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unlock_spend_button"),
        ) {
            Text("Spend ${selectedMins}m & Unlock")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onEarnFirst, modifier = Modifier.weight(1f)) {
                Text("Earn first")
            }
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Stay locked")
            }
        }
    }
}
