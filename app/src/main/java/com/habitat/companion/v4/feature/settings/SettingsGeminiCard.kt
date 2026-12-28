package com.habitat.companion.v4.feature.settings

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatFrictionBadge
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButtonGroup
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidToggle
import com.habitat.companion.v4.core.design.motion.HabitatIconButton
import com.habitat.companion.v4.core.design.motion.HabitatLeadingIconBadge
import com.habitat.companion.v4.core.design.motion.HabitatMorphIcon
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.ProofStrictness

@Composable
fun SettingsGeminiCard(
    settings: AppSettings,
    hasApiKey: Boolean,
    pinging: Boolean,
    pingMessage: String?,
    pingIsError: Boolean,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onTestConnection: () -> Unit,
    onSelectModelId: (String) -> Unit,
    onOcrHighDetailChange: (Boolean) -> Unit = {},
    onRpdBudgetChange: (Int) -> Unit = {},
    onRequestQuickMinutes: (Int) -> Unit,
    onRequestDeepMinutes: (Int) -> Unit,
    onRequestHeavyMinutes: (Int) -> Unit,
    onRequestFailMinutes: (Int) -> Unit,
    onRequestStrictness: (ProofStrictness) -> Unit,
    onRequestVerificationEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var apiKeyDraft by remember { mutableStateOf("") }
    var keyVisible by remember { mutableStateOf(false) }
    var customModelDraft by remember(settings.geminiModelId) { mutableStateOf(settings.geminiModelId) }
    val displayPingMsg = pingMessage ?: settings.geminiLastPingSummary
    val displayPingErr = if (pingMessage != null) pingIsError else (settings.geminiLastPingOk == false)

    HabitatSurfaceCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HabitatLeadingIconBadge(
                icon = if (hasApiKey) Icons.Outlined.VerifiedUser else Icons.Outlined.Key,
                tint = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                active = hasApiKey,
                passiveKey = hasApiKey to displayPingErr,
                motionKind = IconMotionKind.PULSE_LOCK,
                badgeSize = 36.dp,
                iconSize = 18.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Gemini & AI", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (hasApiKey) "Stored in AndroidKeyStore vault (noBackupFilesDir)." else "No key saved. Tasks & Focus work 100% offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasApiKey) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = { apiKeyDraft = it },
            label = { Text(if (hasApiKey) "Replace Gemini API key" else "Paste Gemini API key") },
            visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                HabitatIconButton(
                    onClick = { keyVisible = !keyVisible },
                    idleIcon = Icons.Outlined.Visibility,
                    activeIcon = Icons.Outlined.VisibilityOff,
                    active = keyVisible,
                    contentDescription = if (keyVisible) "Hide API key" else "Show API key",
                    motionKind = IconMotionKind.LENS_CLICK,
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("setting_gemini_key_input"),
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatLiquidButton(
                onClick = {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val pasted = clip?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                    if (pasted.isNotEmpty()) apiKeyDraft = pasted
                },
                tonal = true,
                modifier = Modifier.testTag("setting_gemini_paste_key"),
            ) { Text("Paste", maxLines = 1, softWrap = false) }
            HabitatLiquidButton(
                onClick = {
                    if (apiKeyDraft.isNotBlank()) {
                        onSaveApiKey(apiKeyDraft)
                        apiKeyDraft = ""
                    }
                },
                enabled = apiKeyDraft.isNotBlank(),
                modifier = Modifier.weight(1f).testTag("setting_gemini_save_key"),
            ) { Text("Save Key", maxLines = 1, softWrap = false) }
            if (hasApiKey) {
                HabitatLiquidButton(
                    onClick = onClearApiKey,
                    outlined = true,
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("setting_gemini_clear_key"),
                ) { Text("Clear", maxLines = 1, softWrap = false) }
            }
        }
        Spacer(Modifier.height(6.dp))
        HabitatLiquidButton(
            onClick = onTestConnection,
            enabled = hasApiKey && !pinging,
            busy = pinging,
            tonal = true,
            modifier = Modifier.fillMaxWidth().testTag("setting_gemini_test_ping"),
        ) {
            HabitatMorphIcon(
                idleIcon = Icons.Outlined.Key,
                activeIcon = Icons.Outlined.VerifiedUser,
                active = displayPingMsg != null && !displayPingErr,
                passiveKey = displayPingMsg,
                motionKind = IconMotionKind.PULSE_LOCK,
                contentDescription = null,
                iconSize = 16.dp,
            )
            Text("Test Ping", maxLines = 1, softWrap = false)
        }
        displayPingMsg?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (displayPingErr) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("setting_gemini_ping_status"),
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        Text("Model Preset", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val modelPresets = remember { GeminiModelPresets.presets }
        val activePreset = modelPresets.firstOrNull { it.id == settings.geminiModelId }
        Column(modifier = Modifier.fillMaxWidth().testTag("setting_gemini_model_group"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            modelPresets.chunked(2).forEach { rowPresets ->
                val rowIdx = rowPresets.indexOfFirst { it.id == settings.geminiModelId }.coerceAtLeast(-1)
                HabitatLiquidButtonGroup(
                    options = rowPresets.map { it.label },
                    selectedIndex = rowIdx,
                    onSelect = { idx -> onSelectModelId(rowPresets[idx].id) },
                )
            }
        }
        Text(
            text = activePreset?.let { p -> buildString { append(p.note); if (!p.promoNote.isNullOrBlank()) append(" · ${p.promoNote}") } }
                ?: "Custom model: ${settings.geminiModelId}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = customModelDraft,
                onValueChange = { customModelDraft = it },
                label = { Text("Custom model ID") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("setting_gemini_custom_model"),
            )
            HabitatLiquidButton(
                onClick = { onSelectModelId(customModelDraft) },
                tonal = true,
                modifier = Modifier.testTag("setting_gemini_apply_model"),
            ) { Text("Use", maxLines = 1, softWrap = false) }
        }

        Spacer(Modifier.height(8.dp))
        SettingsGeminiQuotaSection(
            settings = settings,
            onOcrHighDetailChange = onOcrHighDetailChange,
            onRpdBudgetChange = onRpdBudgetChange,
        )

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Proof Payouts & Friction", style = MaterialTheme.typography.titleSmall)
            HabitatFrictionBadge(FrictionRuleRegistry.PROOF_PAYOUT)
        }
        PayoutStepperRow("Quick", settings.proofQuickMinutes, 5, 5..60, onRequestQuickMinutes, "quick")
        PayoutStepperRow("Deep", settings.proofDeepMinutes, 5, 5..120, onRequestDeepMinutes, "deep")
        PayoutStepperRow("Heavy", settings.proofHeavyMinutes, 5, 10..180, onRequestHeavyMinutes, "heavy")
        PayoutStepperRow("On FAIL", settings.proofFailMinutes, 1, 0..15, onRequestFailMinutes, "fail")
        Spacer(Modifier.height(6.dp))
        val strictnessEntries = ProofStrictness.entries
        HabitatLiquidButtonGroup(
            options = strictnessEntries.map { it.label },
            selectedIndex = strictnessEntries.indexOf(settings.proofStrictness),
            onSelect = { idx -> onRequestStrictness(strictnessEntries[idx]) },
            modifier = Modifier.testTag("setting_proof_strictness_group"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Require Gemini Proof Verification", style = MaterialTheme.typography.bodyMedium)
                Text("OFF saves proofs without grading.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HabitatLiquidToggle(
                checked = settings.proofVerificationEnabled,
                onCheckedChange = onRequestVerificationEnabled,
                modifier = Modifier.testTag("setting_proof_verification_toggle"),
            )
        }
    }
}

@Composable
private fun PayoutStepperRow(
    label: String,
    value: Int,
    step: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
    tagKey: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HabitatLiquidButton(
                onClick = { onChange((value - step).coerceIn(range)) },
                enabled = value > range.first,
                outlined = true,
                modifier = Modifier.testTag("setting_payout_${tagKey}_minus"),
            ) { Text("−$step", style = MaterialTheme.typography.labelLarge.tabular()) }
            Text("${value}m", style = MaterialTheme.typography.titleSmall.tabular())
            HabitatLiquidButton(
                onClick = { onChange((value + step).coerceIn(range)) },
                enabled = value < range.last,
                tonal = true,
                modifier = Modifier.testTag("setting_payout_${tagKey}_plus"),
            ) { Text("+$step", style = MaterialTheme.typography.labelLarge.tabular()) }
        }
    }
}
