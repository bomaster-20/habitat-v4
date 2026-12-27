package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

/** Snapshot of integration readiness & active timer state rendered inline in screen headers (0dp extra height). */
@Immutable
data class HabitatInlineStatusData(
    val isFocusing: Boolean = false,
    val focusEndsAtEpochMs: Long? = null,
    val unlockEndsAtEpochMs: Long? = null,
    val bankMinutes: Int = 0,
    val curboxReady: Boolean = false,
    val geminiReady: Boolean = false,
    val tasksOrgReady: Boolean = false,
    val onTapStatus: () -> Unit = {},
    val onTapDots: () -> Unit = {},
)

val LocalHabitatInlineStatus = staticCompositionLocalOf { HabitatInlineStatusData() }

/**
 * Discreet <= 22dp inline status cluster mounted inside Home, Tasks, and Proofs headers.
 * Replaces the old top banner strip so scrolling feeds gain full vertical space (0dp extra bar).
 */
@Composable
fun HabitatInlineStatusCluster(
    modifier: Modifier = Modifier,
    data: HabitatInlineStatusData = LocalHabitatInlineStatus.current,
    showBankPill: Boolean = true,
) {
    val tokens = LocalHabitatDesignTokens.current
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.height(22.dp).testTag("inline_status_cluster"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showBankPill) {
            val pillLabel = when {
                data.isFocusing && data.focusEndsAtEpochMs != null -> "LOCK"
                data.unlockEndsAtEpochMs != null -> "OPEN"
                else -> "${data.bankMinutes}m"
            }
            val pillBg = if (data.isFocusing) cs.primaryContainer else cs.surfaceContainerHigh
            val pillFg = if (data.isFocusing) cs.onPrimaryContainer else cs.primary
            Surface(
                modifier = Modifier
                    .height(22.dp)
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
                        LiveCountdownText(
                            endsAtEpochMs = data.focusEndsAtEpochMs,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                        )
                    } else if (data.unlockEndsAtEpochMs != null) {
                        LiveCountdownText(
                            endsAtEpochMs = data.unlockEndsAtEpochMs,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                        )
                    } else {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(),
                            color = pillFg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .height(22.dp)
                .clip(CircleShape)
                .clickable(onClick = data.onTapDots)
                .padding(horizontal = 4.dp)
                .semantics {
                    contentDescription = "Curbox ${if (data.curboxReady) "ready" else "off"}, Gemini ${if (data.geminiReady) "ready" else "off"}, Tasks ${if (data.tasksOrgReady) "ready" else "off"}"
                }
                .testTag("inline_status_dots"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            StatusDot(ready = data.curboxReady, label = "CB")
            StatusDot(ready = data.geminiReady, label = "GM")
            StatusDot(ready = data.tasksOrgReady, label = "TK")
        }
    }
}

@Composable
private fun StatusDot(ready: Boolean, label: String) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(if (ready) cs.primary else cs.error.copy(alpha = 0.72f))
            .semantics { contentDescription = "$label ${if (ready) "connected" else "needs setup"}" },
    )
}
