package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidButton
import com.habitat.companion.v4.core.design.expressive.HabitatLiquidToggle
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.ai.GeminiQuotaState
import com.habitat.companion.v4.core.domain.ai.GeminiQuotaTracker
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.GeminiMediaResolution
import java.util.Locale

/**
 * Honest Gemini daily RPD meter + OCR image resolution toggle.
 * generateContent does not expose live remaining-RPD headers, so we combine
 * an editable local budget with authoritative HTTP 429 exhaustion tracking.
 */
@Composable
fun SettingsGeminiQuotaSection(
    settings: AppSettings,
    onOcrHighDetailChange: (Boolean) -> Unit,
    onRpdBudgetChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val nowMs = remember(settings.geminiUsedToday, settings.geminiQuotaExhausted429, settings.geminiQuotaResetDatePt, settings.geminiRpdBudget) {
        System.currentTimeMillis()
    }
    val quotaState = remember(settings.geminiUsedToday, settings.geminiRpdBudget, settings.geminiQuotaResetDatePt, settings.geminiQuotaExhausted429, nowMs) {
        GeminiQuotaTracker.rolloverIfNeeded(
            GeminiQuotaState(
                usedToday = settings.geminiUsedToday,
                rpdBudget = settings.geminiRpdBudget,
                lastResetDatePt = settings.geminiQuotaResetDatePt,
                exhaustedUntilReset = settings.geminiQuotaExhausted429,
            ),
            nowMs,
        )
    }
    val readout = remember(quotaState, nowMs) { GeminiQuotaTracker.formatReadout(quotaState, nowMs) }
    val resolution = GeminiMediaResolution.forOcr(settings.geminiOcrHighDetail)
    val estCost = remember(settings.geminiOcrHighDetail, settings.geminiModelId) {
        GeminiQuotaTracker.estimateCostUsd(
            inputTokens = resolution.estimatedTokens + 180,
            outputTokens = 160,
            modelId = settings.geminiModelId,
        )
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider(color = cs.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("High-detail OCR mode (768 px)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = if (settings.geminiOcrHighDetail) {
                        "MEDIA_RESOLUTION_MEDIUM · ${resolution.maxEdgePx}px JPEG (~${resolution.estimatedTokens} tok)"
                    } else {
                        "MEDIA_RESOLUTION_LOW · ${resolution.maxEdgePx}px JPEG (~${resolution.estimatedTokens} tok, default)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
            HabitatLiquidToggle(
                checked = settings.geminiOcrHighDetail,
                onCheckedChange = onOcrHighDetailChange,
                modifier = Modifier.testTag("setting_gemini_ocr_toggle"),
            )
        }

        Text(
            text = "Est. proof cost: $${String.format(Locale.US, "%.5f", estCost)} · EXIF stripped before upload",
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = cs.onSurfaceVariant,
        )

        Spacer(Modifier.height(2.dp))
        Text("Daily RPD Budget", style = MaterialTheme.typography.titleSmall)
        Text(
            text = readout,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = if (quotaState.exhaustedUntilReset) cs.error else cs.onSurfaceVariant,
            modifier = Modifier.testTag("setting_gemini_quota_readout"),
        )
        LinearProgressIndicator(
            progress = { quotaState.fractionUsed },
            modifier = Modifier.fillMaxWidth(),
            color = if (quotaState.exhaustedUntilReset) cs.error else cs.primary,
            trackColor = cs.surfaceContainerHighest,
        )
        if (quotaState.exhaustedUntilReset) {
            Text(
                text = "HTTP 429 received today. Retries pause automatically until 00:00 America/Los_Angeles.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.error,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Budget cap", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitatLiquidButton(
                    onClick = { onRpdBudgetChange((settings.geminiRpdBudget - 5).coerceIn(GeminiQuotaState.MIN_RPD_BUDGET, GeminiQuotaState.MAX_RPD_BUDGET)) },
                    enabled = settings.geminiRpdBudget > GeminiQuotaState.MIN_RPD_BUDGET,
                    outlined = true,
                    modifier = Modifier.testTag("setting_gemini_rpd_minus"),
                ) { Text("−5", style = MaterialTheme.typography.labelLarge.tabular()) }
                Text("${settings.geminiRpdBudget}", style = MaterialTheme.typography.titleSmall.tabular())
                HabitatLiquidButton(
                    onClick = { onRpdBudgetChange((settings.geminiRpdBudget + 5).coerceIn(GeminiQuotaState.MIN_RPD_BUDGET, GeminiQuotaState.MAX_RPD_BUDGET)) },
                    enabled = settings.geminiRpdBudget < GeminiQuotaState.MAX_RPD_BUDGET,
                    tonal = true,
                    modifier = Modifier.testTag("setting_gemini_rpd_plus"),
                ) { Text("+5", style = MaterialTheme.typography.labelLarge.tabular()) }
            }
        }
        Text(
            text = "Local budget + HTTP 429 tracking (Gemini REST doesn't return live remaining-RPD headers).",
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant,
        )
    }
}
