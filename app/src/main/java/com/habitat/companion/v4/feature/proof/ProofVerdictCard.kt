package com.habitat.companion.v4.feature.proof

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.components.HabitatSurfaceCard
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofSubmissionResult
import kotlinx.coroutines.delay

@Composable
internal fun VerdictCardSection(result: ProofSubmissionResult?, feedback: String?) {
    if (result == null && feedback == null) return
    when (result) {
        is ProofSubmissionResult.VerifiedPass -> StaggeredPassVerdictCard(result.record)
        is ProofSubmissionResult.VerifiedFail -> HabitatSurfaceCard(useContainerHigh = true) {
            Text(
                "FAIL • 0m",
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.error,
            )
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
private fun StaggeredPassVerdictCard(record: ProofRecord) {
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
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                record.tags.forEach { tag -> AssistChip(onClick = {}, label = { Text("#$tag") }) }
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
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                Text(
                    text = "+${record.awardedMinutes}m banked",
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        Text(
            record.verdictNote,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
