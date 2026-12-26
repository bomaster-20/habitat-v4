package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VerdictCardSection(result: ProofSubmissionResult?, feedback: String?) {
    if (result == null && feedback == null) return
    when (result) {
        is ProofSubmissionResult.VerifiedPass -> StaggeredPassVerdictCard(
            record = result.record,
            whatISaw = result.whatISaw,
            taskEvidencePresent = result.taskEvidencePresent,
            antiCheatChallengeMet = result.antiCheatChallengeMet,
        )
        is ProofSubmissionResult.VerifiedFail -> HabitatSurfaceCard(useContainerHigh = true) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    "FAIL • 0m",
                    style = MaterialTheme.typography.titleMedium.tabular().copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(Modifier.height(6.dp))
            CheckStatusRow(
                evidenceMet = result.taskEvidencePresent,
                challengeMet = result.antiCheatChallengeMet,
            )
            if (result.whatISaw.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                WhatISawBlock(result.whatISaw)
            }
            Spacer(Modifier.height(6.dp))
            Text(result.record.verdictNote, style = MaterialTheme.typography.bodyMedium)
        }
        is ProofSubmissionResult.SavedPendingRetry -> HabitatSurfaceCard(useContainerHigh = true) {
            Text(
                "Saved to Pending Retry",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                result.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        is ProofSubmissionResult.Error -> HabitatSurfaceCard(useContainerHigh = true) {
            Text(result.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        null -> if (feedback != null) {
            HabitatSurfaceCard { Text(feedback, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaggeredPassVerdictCard(
    record: ProofRecord,
    whatISaw: String,
    taskEvidencePresent: Boolean,
    antiCheatChallengeMet: Boolean,
) {
    // 40ms-staggered pop: Category -> Tags -> PASS badge -> +Xm payout pill
    var step by remember(record.id) { mutableIntStateOf(0) }
    LaunchedEffect(record.id) {
        step = 1
        delay(40)
        step = 2
        delay(40)
        step = 3
        delay(40)
        step = 4
    }
    HabitatSurfaceCard(useContainerHigh = true) {
        AnimatedVisibility(
            visible = step >= 1,
            enter = fadeIn(HabitatExpressiveMotion.effectsFast()) + scaleIn(initialScale = 0.9f),
        ) {
            Text(
                record.category.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        AnimatedVisibility(visible = step >= 2, enter = fadeIn(HabitatExpressiveMotion.effectsFast())) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                record.tags.forEach { tag ->
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            "#$tag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = step >= 3,
            enter = fadeIn(HabitatExpressiveMotion.effectsFast()) + scaleIn(initialScale = 0.85f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("PASS", style = MaterialTheme.typography.headlineSmall)
            }
        }
        AnimatedVisibility(
            visible = step >= 4,
            enter = fadeIn(HabitatExpressiveMotion.effectsFast()) + scaleIn(initialScale = 0.85f),
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                Text(
                    text = "+${record.awardedMinutes}m banked",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        CheckStatusRow(evidenceMet = taskEvidencePresent, challengeMet = antiCheatChallengeMet)
        if (whatISaw.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            WhatISawBlock(whatISaw)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            record.verdictNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WhatISawBlock(whatISaw: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Outlined.Visibility,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "What Gemini saw: $whatISaw",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckStatusRow(evidenceMet: Boolean, challengeMet: Boolean) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CheckBadge(label = "Task evidence", met = evidenceMet)
        CheckBadge(label = "Live challenge", met = challengeMet)
    }
}

@Composable
private fun CheckBadge(label: String, met: Boolean) {
    Surface(
        shape = CircleShape,
        color = if (met) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (met) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
                contentDescription = null,
                tint = if (met) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (met) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
