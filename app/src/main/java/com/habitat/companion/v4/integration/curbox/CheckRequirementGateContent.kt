package com.habitat.companion.v4.integration.curbox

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.curbox.CheckRequirementPolicy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CheckRequirementGateContent(
    balanceMinutes: Int,
    activeUnlockEndsAtMs: Long,
    nowEpochMsProvider: () -> Long,
    conditionNote: String?,
    isDryRun: Boolean,
    onUseActiveSession: suspend ((String) -> Unit) -> Unit,
    onSpendAndUnlock: suspend (Int, (String) -> Unit) -> Unit,
    onEarnFirst: () -> Unit,
    onCancel: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var selectedMins by remember { mutableIntStateOf(CheckRequirementPolicy.SPEND_PRESETS_MINUTES.first()) }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(nowEpochMsProvider()) }

    LaunchedEffect(activeUnlockEndsAtMs) {
        if (activeUnlockEndsAtMs <= 0L) return@LaunchedEffect
        while (true) {
            nowMs = nowEpochMsProvider()
            if (activeUnlockEndsAtMs <= nowMs) break
            delay(1_000L)
        }
    }

    val remainingMs = (activeUnlockEndsAtMs - nowMs).coerceAtLeast(0L)
    val hasActiveSession = remainingMs > 0L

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
            Text(
                text = if (isDryRun) "Dry-Run Preview (0m spent)" else "Curbox Option 3 Unlock",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Match your duration to Curbox's \"Time you get\" setting (e.g. 2m) so you don't burn 5m for a 2m unlock. " +
                    "Curbox enforces its own Warning Screen interval.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            conditionNote?.let { note ->
                Spacer(Modifier.height(6.dp))
                Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (hasActiveSession) {
            val totalSec = (remainingMs / 1_000L).toInt()
            val mm = (totalSec / 60).toString().padStart(2, '0')
            val ss = (totalSec % 60).toString().padStart(2, '0')
            HabitatSurfaceCard(useContainerHigh = true) {
                Text("Active Bum Time Session", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("$mm:$ss remaining", style = MaterialTheme.typography.headlineMedium.tabular(), color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        errorMsg = null
                        scope.launch {
                            onUseActiveSession { err -> errorMsg = err; busy = false }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("unlock_use_active_button"),
                ) {
                    Text(if (isDryRun) "Preview: Use Active Session (0m)" else "Use Active Session (0m extra)")
                }
            }
        }

        HabitatSurfaceCard {
            Text("Bum Time Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${balanceMinutes}m", style = MaterialTheme.typography.headlineLarge.tabular(), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CheckRequirementPolicy.SPEND_PRESETS_MINUTES.forEach { mins ->
                    FilterChip(
                        selected = selectedMins == mins,
                        onClick = { selectedMins = mins; errorMsg = null },
                        label = { Text("${mins}m", style = MaterialTheme.typography.labelLarge.tabular()) },
                        modifier = Modifier.testTag("unlock_preset_${mins}m"),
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
                    onSpendAndUnlock(selectedMins) { err -> errorMsg = err; busy = false }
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

@Composable
internal fun CheckRequirementRejectedContent(
    code: String,
    reason: String,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Unlock Request Rejected", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.error)
        HabitatSurfaceCard(useContainerHigh = true) {
            Text(code, style = MaterialTheme.typography.titleMedium.tabular(), color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(6.dp))
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(
                "Logged to Curbox Diagnostics & Wire Logs. Nothing was deducted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = onClose, modifier = Modifier.fillMaxWidth().testTag("unlock_rejected_close")) {
            Text("Close (RESULT_CANCELED)")
        }
    }
}
