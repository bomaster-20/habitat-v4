package com.habitat.companion.v4.feature.ledger

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.habitat.companion.v4.core.design.components.FrictionGateSheet
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatProgressBar
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LiveCountdownText
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidSlider
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.motion.habitatBoatTilt
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import kotlin.math.roundToInt

/** Overhauled Bum Time Bank Wallet / Exchange sheet with Slider, Before->After, Fri–Sat Piggy Bank, and wavy caps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BumTimeBankSheet(
    viewModel: LedgerViewModel,
    onDismiss: () -> Unit,
    onOpenHistory: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val gate = LocalFrictionGate.current
    var pendingUnlockMinutes by remember { mutableIntStateOf(15) }
    var frictionUnlockOpen by remember { mutableStateOf(false) }

    val available = state.summary.balanceMinutes
    val remainingAfter = (available - pendingUnlockMinutes).coerceAtLeast(0)
    val totalEarnedToday = state.categoryCaps.sumOf { it.earnedTodayMinutes }
    val totalCapToday = state.categoryCaps.sumOf { it.capMinutes }.coerceAtLeast(1)
    val piggyProgress = (state.summary.piggyBankMinutes / 180f).coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainerLow,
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
                    Text("Bum Time Wallet", style = MaterialTheme.typography.titleLarge, color = cs.onSurface)
                    Text("Earn from deep work · spend cleanly · zero free printing", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HabitatLiquidButton(onClick = onOpenHistory, outlined = true, modifier = Modifier.testTag("bank_history_btn")) {
                        Text("History", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    HabitatIconButton(onClick = onDismiss, idleIcon = Icons.Outlined.Close, contentDescription = "Close", motionKind = IconMotionKind.SPRING_POP)
                }
            }

            // Hero Wallet Card (Boat-Tilt + wavy daily progress gauge + Today delta)
            HabitatSurfaceCard(
                useContainerHigh = true,
                modifier = Modifier.fillMaxWidth().habitatBoatTilt(strengthOverride = tokens.boatTiltStrength),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HabitatMorphIcon(Icons.Outlined.Lock, contentDescription = null, tint = cs.primary, iconSize = 16.dp)
                            Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.primary)
                        }
                        Text("Today +${totalEarnedToday}m", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.primary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text("${available}m", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold).tabular(), color = cs.onSurface)
                        Text("${(totalEarnedToday * 100 / totalCapToday)}% daily cap", style = MaterialTheme.typography.labelSmall.tabular(), color = cs.onSurfaceVariant)
                    }
                    HabitatProgressBar(progress = totalEarnedToday.toFloat() / totalCapToday.toFloat(), styleOverride = HabitatProgressStyle.WAVY_EXPRESSIVE, height = 8.dp)
                }
            }

            // Active unlock OR Quick Exchange Slider + crisp 5/15/30/60 pills + Before->After
            state.summary.activeSession?.let { active ->
                Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = cs.primaryContainer) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ACTIVE UNLOCK SESSION", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = cs.onPrimaryContainer)
                        LiveCountdownText(endsAtEpochMs = active.endsAtEpochMs, prefix = "Time left: ", style = MaterialTheme.typography.headlineMedium, color = cs.onPrimaryContainer)
                        HabitatLiquidButton(onClick = viewModel::earlyRelock, modifier = Modifier.fillMaxWidth().testTag("bank_early_relock_btn")) {
                            Text("Early Re-Lock & Refund Unused", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            } ?: run {
                HabitatSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Exchange for Unlock", style = MaterialTheme.typography.titleMedium)
                            Text("${available}m → ${remainingAfter}m", style = MaterialTheme.typography.labelMedium.tabular().copy(fontWeight = FontWeight.Bold), color = if (available >= pendingUnlockMinutes) cs.primary else cs.error)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 30, 60).forEach { mins ->
                                val selected = pendingUnlockMinutes == mins
                                Surface(
                                    modifier = Modifier.weight(1f).clip(CircleShape).clickable { pendingUnlockMinutes = mins }.testTag("bank_chip_$mins"),
                                    shape = CircleShape,
                                    color = if (selected) cs.primaryContainer else cs.surfaceContainerHigh,
                                    border = BorderStroke(tokens.hairlineWidth, if (selected) cs.primary else cs.outlineVariant),
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                                        Text("${mins}m", style = MaterialTheme.typography.labelLarge.tabular().copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium), color = if (selected) cs.onPrimaryContainer else cs.onSurface, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                        HabitatLiquidSlider(
                            value = pendingUnlockMinutes.toFloat(),
                            onValueChange = { pendingUnlockMinutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 120) },
                            valueRange = 5f..120f,
                            steps = 22,
                            modifier = Modifier.fillMaxWidth().testTag("bank_unlock_slider"),
                        )
                        HabitatLiquidButton(
                            onClick = { frictionUnlockOpen = true },
                            enabled = available >= pendingUnlockMinutes,
                            modifier = Modifier.fillMaxWidth().testTag("bank_unlock_confirm_btn"),
                        ) {
                            Text(
                                if (available >= pendingUnlockMinutes) "Unlock Now · ${pendingUnlockMinutes}m"
                                else "Need ${pendingUnlockMinutes - available}m More",
                                maxLines = 1, softWrap = false,
                            )
                        }
                    }
                }
            }

            // Liquid-fill Fri–Sat Egypt Weekend Piggy Bank
            HabitatSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HabitatMorphIcon(Icons.Outlined.Savings, contentDescription = null, tint = cs.tertiary, iconSize = 18.dp)
                            Text("Weekend Piggy Bank", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }
                        Text("${state.summary.piggyBankMinutes}m", style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold), color = cs.tertiary)
                    }
                    HabitatProgressBar(progress = piggyProgress, color = cs.tertiary, styleOverride = HabitatProgressStyle.WAVY_EXPRESSIVE, height = 8.dp)
                    Text("Protected Fri–Sat Egypt weekend rollover buffer.", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                }
            }

            if (!state.feedbackMessage.isNullOrBlank()) {
                Text(state.feedbackMessage!!, style = MaterialTheme.typography.bodySmall, color = cs.primary)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Daily Category Caps", style = MaterialTheme.typography.titleMedium)
                HabitatFrictionBadge(FrictionRuleRegistry.DAILY_CAP)
            }
            state.categoryCaps.forEach { cap ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${cap.category.label}: ${cap.earnedTodayMinutes}/${cap.capMinutes}m", style = MaterialTheme.typography.bodySmall.tabular())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            HabitatLiquidButton(
                                onClick = { viewModel.updateCategoryCap(cap.category, cap.capMinutes - 15) },
                                outlined = true,
                                modifier = Modifier.testTag("bank_cap_minus_${cap.category.name.lowercase()}"),
                            ) { Text("−15", style = MaterialTheme.typography.labelSmall.tabular(), maxLines = 1, softWrap = false) }
                            HabitatLiquidButton(
                                onClick = {
                                    val nextCap = cap.capMinutes + 15
                                    val dir = FrictionRuleRegistry.classifyNumericIncrease(cap.capMinutes, nextCap)
                                    if (gate != null) {
                                        gate.request(FrictionRuleRegistry.DAILY_CAP, dir, "${cap.category.label} ${cap.capMinutes}m", "${cap.category.label} ${nextCap}m") {
                                            viewModel.updateCategoryCap(cap.category, nextCap)
                                        }
                                    } else viewModel.updateCategoryCap(cap.category, nextCap)
                                },
                                tonal = true,
                                contentColor = cs.error,
                                modifier = Modifier.testTag("bank_cap_plus_${cap.category.name.lowercase()}"),
                            ) { Text("+15", style = MaterialTheme.typography.labelSmall.tabular().copy(fontWeight = FontWeight.Bold), maxLines = 1, softWrap = false) }
                        }
                    }
                    HabitatProgressBar(progress = cap.progress, styleOverride = HabitatProgressStyle.WAVY_EXPRESSIVE, height = 8.dp)
                }
            }

            Text(
                "Earn Rates: Quick +${state.settings.proofQuickMinutes}m · Deep +${state.settings.proofDeepMinutes}m · Heavy +${state.settings.proofHeavyMinutes}m",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = cs.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (frictionUnlockOpen) {
        FrictionGateSheet(
            title = "Confirm ${pendingUnlockMinutes}m Unlock",
            confirmLabel = "Spend ${pendingUnlockMinutes}m & Unlock",
            seed = pendingUnlockMinutes + available,
            onConfirm = { frictionUnlockOpen = false; viewModel.unlockMinutes(pendingUnlockMinutes) },
            onDismiss = { frictionUnlockOpen = false },
        )
    }
}
