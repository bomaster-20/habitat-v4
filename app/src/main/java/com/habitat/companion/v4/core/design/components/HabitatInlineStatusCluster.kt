package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.StatusClusterMode

/** Snapshot of integration readiness & active timer state rendered inline in screen headers (0dp extra height). */
@Immutable
data class HabitatInlineStatusData(
    val isFocusing: Boolean = false,
    val focusEndsAtEpochMs: Long? = null,
    val unlockEndsAtEpochMs: Long? = null,
    val bankMinutes: Int = 0,
    val todayActiveMinutes: Int = 0,
    val curboxReady: Boolean = false,
    val geminiReady: Boolean = false,
    val tasksOrgReady: Boolean = false,
    val calendarReady: Boolean = false,
    val mode: StatusClusterMode = StatusClusterMode.CONTRACTIONS,
    val playfulVibesEnabled: Boolean = true,
    val onTapStatus: () -> Unit = {},
    val onTapHeatmap: () -> Unit = {},
    val onTapDots: () -> Unit = {},
    val onRoastMessage: (String) -> Unit = {},
)

val LocalHabitatInlineStatus = staticCompositionLocalOf { HabitatInlineStatusData() }

/**
 * Compact <= 24dp inline status cluster in V2 order:
 *   [LOCKED / OPEN Xm / FOCUS Xm] -> [Xm Heatmap Chip] -> [CB/CB! · GM/GM! · TK/TK! · CL/CL!]
 * Tapping contractions opens Settings -> Integrations; tapping Xm opens Activity Heatmap.
 */
@Composable
fun HabitatInlineStatusCluster(
    modifier: Modifier = Modifier,
    data: HabitatInlineStatusData = LocalHabitatInlineStatus.current,
    showBankPill: Boolean = true,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    val effectiveMode = data.mode

    Row(
        modifier = modifier.height(24.dp).testTag("inline_status_cluster"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showBankPill) {
            val pillLabel = when {
                data.isFocusing && data.focusEndsAtEpochMs != null -> "FOCUS"
                data.unlockEndsAtEpochMs != null -> "OPEN"
                else -> "LOCKED"
            }
            val pillBg = if (data.isFocusing) cs.primaryContainer else cs.surfaceContainerHigh
            val pillFg = if (data.isFocusing) cs.onPrimaryContainer else cs.primary
            Surface(
                modifier = Modifier
                    .height(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = data.onTapStatus)
                    .testTag("inline_status_pill"),
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (data.isFocusing && data.focusEndsAtEpochMs != null) {
                        Text(
                            text = "FOCUS ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = pillFg,
                            maxLines = 1,
                        )
                        LiveCountdownText(
                            endsAtEpochMs = data.focusEndsAtEpochMs,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                        )
                    } else if (data.unlockEndsAtEpochMs != null) {
                        Text(
                            text = "OPEN ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = pillFg,
                            maxLines = 1,
                        )
                        LiveCountdownText(
                            endsAtEpochMs = data.unlockEndsAtEpochMs,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                        )
                    } else {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Right-of-pill tappable Activity Heatmap chip (displays today's earned/active minutes)
        Surface(
            modifier = Modifier
                .height(24.dp)
                .clip(CircleShape)
                .clickable(onClick = data.onTapHeatmap)
                .semantics { contentDescription = "Activity heatmap, ${data.todayActiveMinutes} minutes today" }
                .testTag("inline_heatmap_chip"),
            shape = CircleShape,
            color = cs.secondaryContainer.copy(alpha = 0.85f),
            border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${data.todayActiveMinutes}m",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold).tabular(),
                    color = cs.onSecondaryContainer,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (effectiveMode != StatusClusterMode.HIDDEN) {
            val cbToken = if (effectiveMode == StatusClusterMode.LABELED) {
                if (data.curboxReady) "CB ok" else "CB!"
            } else if (data.curboxReady) "CB" else "CB!"
            val gmToken = if (effectiveMode == StatusClusterMode.LABELED) {
                if (data.geminiReady) "GM ok" else "GM!"
            } else if (data.geminiReady) "GM" else "GM!"
            val tkToken = if (effectiveMode == StatusClusterMode.LABELED) {
                if (data.tasksOrgReady) "TK ok" else "TK!"
            } else if (data.tasksOrgReady) "TK" else "TK!"
            val clToken = if (effectiveMode == StatusClusterMode.LABELED) {
                if (data.calendarReady) "CL ok" else "CL!"
            } else if (data.calendarReady) "CL" else "CL!"
            Surface(
                modifier = Modifier
                    .height(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = data.onTapDots)
                    .semantics {
                        contentDescription = "Integrations: Curbox ${if (data.curboxReady) "ready" else "attention"}, Gemini ${if (data.geminiReady) "ready" else "attention"}, Tasks ${if (data.tasksOrgReady) "ready" else "attention"}, Calendar ${if (data.calendarReady) "ready" else "attention"}"
                    }
                    .testTag("inline_status_contractions"),
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.90f),
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                ) {
                    ContractionText(cbToken, data.curboxReady)
                    StatusSep()
                    ContractionText(gmToken, data.geminiReady)
                    StatusSep()
                    ContractionText(tkToken, data.tasksOrgReady)
                    StatusSep()
                    ContractionText(clToken, data.calendarReady)
                }
            }
        }
    }
}

@Composable
private fun StatusSep() {
    Text(
        "·",
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun ContractionText(text: String, ready: Boolean) {
    val cs = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
        ).tabular(),
        color = if (ready) cs.primary else cs.error,
        maxLines = 1,
        softWrap = false,
    )
}
