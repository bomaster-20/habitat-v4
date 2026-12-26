package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.chrome.SmartStripMode

data class SmartStatusStripData(
    val isFocusing: Boolean = false,
    val focusEndsAtEpochMs: Long? = null,
    val unlockEndsAtEpochMs: Long? = null,
    val focusPhaseLabel: String? = null,
    val bankMinutes: Int = 0,
    val curboxReady: Boolean = false,
    val geminiReady: Boolean = false,
    val tasksOrgReady: Boolean = false,
)

/**
 * Discreet 26dp reserved slim status strip directly beneath statusBarsPadding().
 * Collapses via GPU translationY/alpha when scrolling down, or morphs into a crisp 20dp
 * centered micro-pill when a Focus or Unlock timer is actively ticking.
 * Strictly V4 Curbox Option C dots: CB · GM · TK.
 */
@Composable
fun HabitatSmartStatusStrip(
    data: SmartStatusStripData,
    mode: SmartStripMode,
    onTapStatusPill: () -> Unit,
    onTapDots: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val visibleAlpha by animateFloatAsState(
        targetValue = if (mode == SmartStripMode.HIDDEN) 0f else 1f,
        animationSpec = HabitatExpressiveMotion.effectsFast(),
        label = "smart_strip_alpha",
    )
    val slideFraction by animateFloatAsState(
        targetValue = if (mode == SmartStripMode.HIDDEN) -1f else 0f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "smart_strip_slide",
    )

    val activeEndMs = data.focusEndsAtEpochMs ?: data.unlockEndsAtEpochMs
    val pillLabel = when {
        data.isFocusing && data.focusEndsAtEpochMs != null ->
            if (data.focusPhaseLabel?.equals("BREAK", ignoreCase = true) == true) "BREAK" else "FOCUS"
        data.unlockEndsAtEpochMs != null -> "OPEN"
        else -> "LOCK"
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(28.dp)
            .padding(horizontal = tokens.screenHorizontalPadding)
            .graphicsLayer {
                alpha = visibleAlpha
                translationY = slideFraction * size.height
            },
        contentAlignment = Alignment.Center,
    ) {
        if (visibleAlpha > 0.02f) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    HabitatPageTransitions.iconSwapTransform(reduced, tokens.motionScale, targetState == SmartStripMode.FULL)
                },
                label = "smart_strip_mode",
            ) { stripMode ->
                when (stripMode) {
                    SmartStripMode.MICRO_PILL -> {
                        Surface(
                            modifier = Modifier
                                .height(20.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTapStatusPill)
                                .testTag("smart_strip_micro_pill"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                StatusDot(active = true)
                                Text(
                                    text = pillLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (activeEndMs != null) {
                                    LiveCountdownText(
                                        endsAtEpochMs = activeEndMs,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    SmartStripMode.FULL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                modifier = Modifier
                                    .height(22.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onTapStatusPill)
                                    .testTag("smart_strip_status_pill"),
                                shape = CircleShape,
                                color = if (activeEndMs != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    StatusDot(active = activeEndMs != null)
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = if (activeEndMs != null) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (activeEndMs != null) {
                                        Text("·", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        LiveCountdownText(
                                            endsAtEpochMs = activeEndMs,
                                            compactMinutesOnly = true,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onTapDots)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .semantics { contentDescription = "Integration status CB GM TK" }
                                    .testTag("smart_strip_dots"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${data.bankMinutes}m",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold).tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                DotTag("CB", data.curboxReady)
                                DotTag("GM", data.geminiReady)
                                DotTag("TK", data.tasksOrgReady)
                            }
                        }
                    }

                    SmartStripMode.HIDDEN -> Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

@Composable
private fun StatusDot(active: Boolean) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
    )
}

@Composable
private fun DotTag(code: String, ready: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        )
        Text(
            text = code,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
            color = if (ready) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
