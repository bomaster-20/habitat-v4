package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.timebank.BumTimeCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsStudyAiRoute(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
) {
    val gate = LocalFrictionGate.current
    val s = state.settings

    HabitatSurfaceCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Economy Mode", style = MaterialTheme.typography.titleMedium)
            HabitatFrictionBadge(FrictionRuleRegistry.ECONOMY_MODE)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EconomyMode.entries.forEach { mode ->
                FilterChip(
                    selected = s.economyMode == mode,
                    onClick = {
                        if (mode == s.economyMode) return@FilterChip
                        val dir = FrictionRuleRegistry.classifyEconomyMode(s.economyMode.ordinal, mode.ordinal)
                        if (gate != null) {
                            gate.request(FrictionRuleRegistry.ECONOMY_MODE, dir, s.economyMode.label, mode.label) {
                                viewModel.setEconomyMode(mode)
                            }
                        } else viewModel.setEconomyMode(mode)
                    },
                    modifier = Modifier.testTag("setting_economy_${mode.name.lowercase()}"),
                    label = { Text(mode.label, maxLines = 1, softWrap = false) },
                )
            }
        }
        Text(s.economyMode.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    SettingsDailyCapsCard(s) { category, next ->
        val current = when (category) {
            BumTimeCategory.LABS -> s.capLabsMinutes
            BumTimeCategory.LECTURES -> s.capLecturesMinutes
            BumTimeCategory.TASKS -> s.capTasksMinutes
            BumTimeCategory.ANKI -> s.capAnkiMinutes
        }
        val dir = FrictionRuleRegistry.classifyNumericIncrease(current, next)
        if (gate != null) {
            gate.request(FrictionRuleRegistry.DAILY_CAP, dir, "${category.label} ${current}m", "${category.label} ${next}m") {
                viewModel.applyDailyCap(category, next)
            }
        } else viewModel.applyDailyCap(category, next)
    }

    SettingsGeminiCard(
        settings = s,
        hasApiKey = state.hasApiKey,
        pinging = state.pingInProgress,
        pingMessage = state.pingMessage,
        pingIsError = state.pingIsError,
        onSaveApiKey = viewModel::saveApiKey,
        onClearApiKey = viewModel::clearApiKey,
        onTestConnection = viewModel::testGeminiConnection,
        onSelectModelId = viewModel::setGeminiModelId,
        onOcrHighDetailChange = viewModel::setGeminiOcrHighDetail,
        onRpdBudgetChange = viewModel::setGeminiRpdBudget,
        onRequestQuickMinutes = { next ->
            val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofQuickMinutes, next)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Quick ${s.proofQuickMinutes}m", "Quick ${next}m") { viewModel.applyQuickMinutes(next) }
            else viewModel.applyQuickMinutes(next)
        },
        onRequestDeepMinutes = { next ->
            val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofDeepMinutes, next)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Deep ${s.proofDeepMinutes}m", "Deep ${next}m") { viewModel.applyDeepMinutes(next) }
            else viewModel.applyDeepMinutes(next)
        },
        onRequestHeavyMinutes = { next ->
            val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofHeavyMinutes, next)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_PAYOUT, dir, "Heavy ${s.proofHeavyMinutes}m", "Heavy ${next}m") { viewModel.applyHeavyMinutes(next) }
            else viewModel.applyHeavyMinutes(next)
        },
        onRequestFailMinutes = { next ->
            val dir = FrictionRuleRegistry.classifyNumericIncrease(s.proofFailMinutes, next)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_FAIL_PAYOUT, dir, "FAIL ${s.proofFailMinutes}m", "FAIL ${next}m") { viewModel.applyFailMinutes(next) }
            else viewModel.applyFailMinutes(next)
        },
        onRequestStrictness = { next: ProofStrictness ->
            val dir = FrictionRuleRegistry.classifyNumericDecreaseIsLoosening(s.proofStrictness.rank, next.rank)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_STRICTNESS, dir, s.proofStrictness.label, next.label) { viewModel.applyProofStrictness(next) }
            else viewModel.applyProofStrictness(next)
        },
        onRequestVerificationEnabled = { next ->
            val dir = FrictionRuleRegistry.classifyBooleanDisableIsLoosening(s.proofVerificationEnabled, next)
            if (gate != null) gate.request(FrictionRuleRegistry.PROOF_VERIFICATION_TOGGLE, dir, if (s.proofVerificationEnabled) "ON" else "OFF", if (next) "ON" else "OFF") { viewModel.applyProofVerificationEnabled(next) }
            else viewModel.applyProofVerificationEnabled(next)
        },
    )

    SettingsTasksCard(
        settings = s,
        onVoiceAiRefineChanged = viewModel::setVoiceAiRefine,
        onRequestSubtaskPayoutEnabled = { next ->
            val dir = FrictionRuleRegistry.classifyBooleanEnableIsLoosening(s.subtaskMicroPayoutEnabled, next)
            if (gate != null) gate.request(FrictionRuleRegistry.SUBTASK_PAYOUT, dir, if (s.subtaskMicroPayoutEnabled) "ON" else "OFF", if (next) "ON" else "OFF") { viewModel.applySubtaskPayoutEnabled(next) }
            else viewModel.applySubtaskPayoutEnabled(next)
        },
        onRequestSubtaskPayoutMinutes = { next ->
            val dir = FrictionRuleRegistry.classifyNumericIncrease(s.subtaskMicroPayoutMinutes, next)
            if (gate != null) gate.request(FrictionRuleRegistry.SUBTASK_PAYOUT, dir, "${s.subtaskMicroPayoutMinutes}m", "${next}m") { viewModel.applySubtaskPayoutMinutes(next) }
            else viewModel.applySubtaskPayoutMinutes(next)
        },
    )
}

@Composable
internal fun SettingsBackupRoute(
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onOpenJsonEditor: () -> Unit,
) {
    HabitatSurfaceCard(useContainerHigh = true) {
        Text("Non-Secret JSON Backup", style = MaterialTheme.typography.titleMedium)
        Text(
            "Export or import allow-listed schema v2 preferences. API keys and vault secrets are excluded by design.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onExportFile, shape = CircleShape, modifier = Modifier.weight(1f).testTag("settings_backup_export")) {
                Text("Save JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onImportFile, shape = CircleShape, modifier = Modifier.weight(1f).testTag("settings_backup_import")) {
                Text("Open JSON", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = onOpenJsonEditor, shape = CircleShape, modifier = Modifier.fillMaxWidth().testTag("setting_open_backup")) {
            Text("Copy / Paste JSON Editor", maxLines = 1, softWrap = false)
        }
    }
}
