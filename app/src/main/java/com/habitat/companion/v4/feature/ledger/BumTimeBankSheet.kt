package com.habitat.companion.v4.feature.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.FrictionGateSheet
import com.habitat.companion.v4.core.design.components.FrictionWarningDialog
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BumTimeBankSheet(
    viewModel: LedgerViewModel,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    var pendingUnlockMinutes by remember { mutableIntStateOf(10) }
    var frictionUnlockOpen by remember { mutableStateOf(false) }
    var capToLoosen by remember { mutableStateOf<Pair<BumTimeCategory, Int>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bum Time Bank", style = MaterialTheme.typography.titleLarge)
                    Text("Fri–Sat Egypt weekend piggy bank + daily caps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenHistory, modifier = Modifier.testTag("bank_history_btn")) {
                        Text("History", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    HabitatIconButton(onClick = onDismiss, idleIcon = Icons.Outlined.Close, contentDescription = "Close", motionKind = IconMotionKind.SPRING_POP)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BankStat("Today Available", "${state.summary.balanceMinutes}m", Modifier.weight(1f))
                BankStat("Weekend Piggy", "${state.summary.piggyBankMinutes}m", Modifier.weight(1f))
            }

            state.summary.activeSession?.let { active ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ACTIVE UNLOCK SESSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        LiveCountdownText(endsAtEpochMs = active.endsAtEpochMs, prefix = "Time left: ", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Button(onClick = viewModel::earlyRelock, modifier = Modifier.fillMaxWidth().testTag("bank_early_relock_btn")) {
                            Text("Early Re-Lock & Refund Unused")
                        }
                    }
                }
            } ?: run {
                Text("Quick Unlock", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 30).forEach { mins ->
                        val selected = pendingUnlockMinutes == mins
                        Surface(
                            modifier = Modifier.weight(1f).clip(CircleShape).clickable { pendingUnlockMinutes = mins }.testTag("bank_chip_$mins"),
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(tokens.hairlineWidth, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text("${mins}m", style = MaterialTheme.typography.labelLarge.tabular(), modifier = Modifier.padding(vertical = 10.dp), color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { pendingUnlockMinutes = (pendingUnlockMinutes - 5).coerceAtLeast(5) }) { Text("-5m") }
                    Text("${pendingUnlockMinutes}m selected", style = MaterialTheme.typography.titleMedium.tabular())
                    OutlinedButton(onClick = { pendingUnlockMinutes = (pendingUnlockMinutes + 5).coerceAtMost(120) }) { Text("+5m") }
                }
                Button(
                    onClick = { frictionUnlockOpen = true },
                    enabled = state.summary.balanceMinutes >= pendingUnlockMinutes,
                    modifier = Modifier.fillMaxWidth().testTag("bank_unlock_confirm_btn"),
                ) {
                    Text(
                        if (state.summary.balanceMinutes >= pendingUnlockMinutes) "Unlock ${pendingUnlockMinutes}m"
                        else "Need ${pendingUnlockMinutes - state.summary.balanceMinutes}m more",
                    )
                }
            }

            if (!state.feedbackMessage.isNullOrBlank()) {
                Text(state.feedbackMessage!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }

            Text("Daily Category Caps (0:00 reset)", style = MaterialTheme.typography.titleMedium)
            state.categoryCaps.forEach { cap ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${cap.category.label}: ${cap.earnedTodayMinutes}/${cap.capMinutes}m", style = MaterialTheme.typography.bodySmall.tabular())
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("−15", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clip(CircleShape).clickable { viewModel.updateCategoryCap(cap.category, cap.capMinutes - 15) }.padding(horizontal = 8.dp, vertical = 4.dp))
                            Text("+15", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.clip(CircleShape).clickable { capToLoosen = cap.category to (cap.capMinutes + 15) }.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    HabitatProgressBar(progress = cap.progress, height = 7.dp)
                }
            }

            Text(
                "Earn Rates: Quick +${state.settings.proofQuickMinutes}m · Deep +${state.settings.proofDeepMinutes}m · Heavy +${state.settings.proofHeavyMinutes}m",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (frictionUnlockOpen) {
        FrictionGateSheet(
            title = "Confirm ${pendingUnlockMinutes}m Unlock",
            confirmLabel = "Spend ${pendingUnlockMinutes}m & Unlock",
            seed = pendingUnlockMinutes + state.summary.balanceMinutes,
            onConfirm = {
                frictionUnlockOpen = false
                viewModel.unlockMinutes(pendingUnlockMinutes)
            },
            onDismiss = { frictionUnlockOpen = false },
        )
    }

    capToLoosen?.let { (cat, nextCap) ->
        FrictionWarningDialog(
            changeSummary = "Raising ${cat.label} daily cap to ${nextCap}m increases how much screen time you can print per day.",
            seed = cat.ordinal + nextCap,
            onConfirm = {
                viewModel.updateCategoryCap(cat, nextCap)
                capToLoosen = null
            },
            onDismiss = { capToLoosen = null },
        )
    }
}

@Composable
private fun BankStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold).tabular(), color = MaterialTheme.colorScheme.primary)
        }
    }
}
