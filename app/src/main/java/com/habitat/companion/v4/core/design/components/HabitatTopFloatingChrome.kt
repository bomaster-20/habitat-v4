package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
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
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.design.theme.tabular
import com.habitat.companion.v4.core.domain.model.StatusClusterMode
import com.habitat.companion.v4.core.domain.vibes.PlayfulVibesCatalog
import kotlinx.coroutines.launch

/**
 * Transparent smartly-persistent floating top icon clusters (NO opaque horizontal header strip!).
 * - Left: tiny floating [LOCKED / OPEN Xm / FOCUS Xm] pill (5-tap rattle & 0m shake Easter eggs)
 * - Right: tiny floating [Xm Heatmap Chip] + [CB·GM·TK·CL] readiness badges (zero SZ!)
 * - Gracefully tucks/fades up on scroll-DOWN; glides straight back on scroll-UP/top/tap/urgent timer.
 * - Enforces >= 48dp hit targets around compact visual chips.
 */
@Composable
fun HabitatTopFloatingChrome(
    visible: Boolean,
    onRevealStatusZone: () -> Unit,
    modifier: Modifier = Modifier,
    data: HabitatInlineStatusData = LocalHabitatInlineStatus.current,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    val chromeAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = HabitatPageTransitions.floatSpec(220, reduced, tokens.motionScale),
        label = "floating_top_alpha",
    )
    val chromeSlide by animateFloatAsState(
        targetValue = if (visible) 0f else -1f,
        animationSpec = HabitatPageTransitions.springSpec(0.84f, 480f, reduced, tokens.motionScale),
        label = "floating_top_slide",
    )

    val shakeX = remember { Animatable(0f) }
    var lockedTapCount by remember { mutableIntStateOf(0) }
    var lastLockedTapMs by remember { mutableLongStateOf(0L) }
    val breathe = remember { Animatable(1f) }

    LaunchedEffect(data.isFocusing, reduced, data.playfulVibesEnabled) {
        if (data.isFocusing && !reduced && data.playfulVibesEnabled) {
            while (true) {
                breathe.animateTo(1.06f, HabitatPageTransitions.floatSpec(900, false, tokens.motionScale))
                breathe.animateTo(0.98f, HabitatPageTransitions.floatSpec(900, false, tokens.motionScale))
            }
        } else {
            breathe.snapTo(1f)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clickable(enabled = !visible, indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { onRevealStatusZone() }
            .graphicsLayer {
                alpha = chromeAlpha
                translationY = chromeSlide * (size.height + 16f)
            }
            .testTag("floating_top_chrome"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: tiny floating LOCKED / OPEN / FOCUS pill inside >= 48dp hit target
        val pillBg = if (data.isFocusing) cs.primaryContainer.copy(alpha = 0.92f) else cs.surfaceContainerHigh.copy(alpha = 0.88f)
        val pillFg = if (data.isFocusing) cs.onPrimaryContainer else cs.primary
        Box(
            modifier = Modifier
                .height(48.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    onClick = {
                        if (!data.isFocusing && data.unlockEndsAtEpochMs == null && data.bankMinutes <= 0) {
                            val now = System.nanoTime() / 1_000_000L
                            if (now - lastLockedTapMs > 1_800L) lockedTapCount = 0
                            lastLockedTapMs = now
                            lockedTapCount++
                            haptics.click()
                            if (!reduced && data.playfulVibesEnabled) {
                                scope.launch {
                                    shakeX.snapTo(0f)
                                    listOf(-8f, 8f, -5f, 4f, 0f).forEach { target ->
                                        shakeX.animateTo(target, HabitatPageTransitions.floatSpec(48, false, tokens.motionScale))
                                    }
                                }
                            }
                            val fiveTap = PlayfulVibesCatalog.lockedFiveTapRoast(lockedTapCount, data.playfulVibesEnabled)
                            if (fiveTap != null) {
                                lockedTapCount = 0
                                data.onRoastMessage(fiveTap)
                            } else {
                                data.onRoastMessage(PlayfulVibesCatalog.lockedZeroBalanceRoast(data.playfulVibesEnabled))
                            }
                        } else {
                            haptics.click()
                            data.onTapStatus()
                        }
                    },
                )
                .semantics { contentDescription = if (data.isFocusing) "Focus active" else if (data.unlockEndsAtEpochMs != null) "Unlocked session active" else "Locked, ${data.bankMinutes} minutes banked" }
                .testTag("floating_status_pill"),
            contentAlignment = Alignment.CenterStart,
        ) {
            Surface(
                modifier = Modifier
                    .height(26.dp)
                    .graphicsLayer {
                        translationX = shakeX.value
                        scaleX = breathe.value
                        scaleY = breathe.value
                    },
                shape = CircleShape,
                color = pillBg,
                border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.65f)),
                shadowElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    when {
                        data.isFocusing && data.focusEndsAtEpochMs != null -> {
                            Text("FOCUS ", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = pillFg, maxLines = 1, softWrap = false)
                            LiveCountdownText(data.focusEndsAtEpochMs, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(), color = pillFg)
                        }
                        data.unlockEndsAtEpochMs != null -> {
                            Text("OPEN ", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = pillFg, maxLines = 1, softWrap = false)
                            LiveCountdownText(data.unlockEndsAtEpochMs, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(), color = pillFg)
                        }
                        else -> Text("LOCKED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(), color = pillFg, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Right: tiny floating [Xm] heatmap chip + [CB·GM·TK·CL] badges inside >= 48dp hit targets
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { haptics.click(); data.onTapHeatmap() }
                    .semantics { contentDescription = "Activity heatmap, ${data.todayActiveMinutes} minutes today" }
                    .testTag("floating_heatmap_chip"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.height(26.dp),
                    shape = CircleShape,
                    color = cs.secondaryContainer.copy(alpha = 0.90f),
                    border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.6f)),
                    shadowElevation = 2.dp,
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${data.todayActiveMinutes}m", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold).tabular(), color = cs.onSecondaryContainer, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (data.mode != StatusClusterMode.HIDDEN) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { haptics.click(); data.onTapDots() }
                        .semantics { contentDescription = "Integration readiness status" }
                        .testTag("floating_status_contractions"),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Surface(
                        modifier = Modifier.height(26.dp),
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                        border = BorderStroke(tokens.hairlineWidth, cs.outlineVariant.copy(alpha = 0.6f)),
                        shadowElevation = 2.dp,
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            MiniBadge(if (data.curboxReady) "CB" else "CB!", data.curboxReady)
                            Text("·", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = cs.onSurfaceVariant.copy(alpha = 0.45f))
                            MiniBadge(if (data.geminiReady) "GM" else "GM!", data.geminiReady)
                            Text("·", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = cs.onSurfaceVariant.copy(alpha = 0.45f))
                            MiniBadge(if (data.tasksOrgReady) "TK" else "TK!", data.tasksOrgReady)
                            Text("·", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = cs.onSurfaceVariant.copy(alpha = 0.45f))
                            MiniBadge(if (data.calendarReady) "CL" else "CL!", data.calendarReady)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBadge(label: String, ready: Boolean) {
    val cs = MaterialTheme.colorScheme
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold).tabular(),
        color = if (ready) cs.primary else cs.error,
        maxLines = 1,
        softWrap = false,
    )
}
