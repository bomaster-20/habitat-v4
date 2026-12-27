package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.friction.FrictionDirection
import com.habitat.companion.v4.core.domain.friction.FrictionRuleRegistry
import com.habitat.companion.v4.core.domain.time.HabitatClock

data class FrictionGateRequest(
    val ruleId: String,
    val title: String,
    val beforeValue: String,
    val afterValue: String,
    val rationale: String,
    val countdownSeconds: Int = 30,
    val onConfirm: () -> Unit,
)

/**
 * Pure monotonic countdown engine so tests can verify anti-cheat pausing on backgrounding
 * and clock jumps without needing Compose or Android.
 */
class MonotonicCountdownTracker(
    totalSeconds: Int,
    private val clock: HabitatClock,
) {
    private val totalMs: Long = (totalSeconds.coerceAtLeast(1)).toLong() * 1_000L
    private var accumulatedMs: Long = 0L
    private var activeSegmentStartMs: Long? = clock.monotonicMs()

    fun pause() {
        val start = activeSegmentStartMs ?: return
        accumulatedMs += (clock.monotonicMs() - start).coerceAtLeast(0L)
        activeSegmentStartMs = null
    }

    fun resume() {
        if (activeSegmentStartMs == null) {
            activeSegmentStartMs = clock.monotonicMs()
        }
    }

    fun elapsedMs(): Long {
        val live = activeSegmentStartMs?.let { (clock.monotonicMs() - it).coerceAtLeast(0L) } ?: 0L
        return (accumulatedMs + live).coerceIn(0L, totalMs)
    }

    fun remainingSeconds(): Int {
        val remMs = (totalMs - elapsedMs()).coerceAtLeast(0L)
        return ((remMs + 999L) / 1_000L).toInt()
    }

    fun progressFraction(): Float = (elapsedMs().toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    fun isComplete(): Boolean = elapsedMs() >= totalMs
}

/** App-wide single-instance controller driving the root FrictionCountdownSheet. */
class FrictionGateController(val clock: HabitatClock) {
    var activeRequest: FrictionGateRequest? by mutableStateOf(null)
        private set

    fun request(
        ruleId: String,
        direction: FrictionDirection,
        beforeValue: String,
        afterValue: String,
        titleOverride: String? = null,
        onConfirm: () -> Unit,
    ) {
        if (!FrictionRuleRegistry.requiresGate(ruleId, direction)) {
            onConfirm()
            return
        }
        val rule = FrictionRuleRegistry.ruleFor(ruleId)
        activeRequest = FrictionGateRequest(
            ruleId = ruleId,
            title = titleOverride ?: rule?.title ?: "Confirm rule change",
            beforeValue = beforeValue,
            afterValue = afterValue,
            rationale = rule?.rationale ?: "Pausing 30s protects your self-commitment.",
            countdownSeconds = rule?.countdownSeconds ?: 30,
            onConfirm = onConfirm,
        )
    }

    fun requestAlways(
        ruleId: String,
        title: String,
        beforeValue: String,
        afterValue: String,
        rationale: String,
        onConfirm: () -> Unit,
    ) {
        activeRequest = FrictionGateRequest(
            ruleId = ruleId,
            title = title,
            beforeValue = beforeValue,
            afterValue = afterValue,
            rationale = rationale,
            countdownSeconds = 30,
            onConfirm = onConfirm,
        )
    }

    fun dismiss() {
        activeRequest = null
    }

    fun confirmAndClose() {
        val req = activeRequest ?: return
        activeRequest = null
        req.onConfirm()
    }
}

val LocalFrictionGate = staticCompositionLocalOf<FrictionGateController?> { null }

/** Compact inline badge visibly marking any control guarded by a 30s friction rule. */
@Composable
fun HabitatFrictionBadge(
    ruleId: String,
    modifier: Modifier = Modifier,
) {
    val rule = remember(ruleId) { FrictionRuleRegistry.ruleFor(ruleId) } ?: return
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.LockClock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "${rule.countdownSeconds}s",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
