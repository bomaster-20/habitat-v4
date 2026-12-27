package com.habitat.companion.v4.feature.focus

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.focus.FocusDialMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 180-degree semicircle Focus Dial (default 5..90m, configurable cap 60/90/120 & tick step 1/5/15).
 * Draws subtle 1m ticks + 5m/15m milestones, fires HabitatHaptics.tick(), pauses on ON_STOP,
 * and collapses flat under LocalReducedMotion.
 */
@Composable
fun HabitatWigglyDialCanvas(
    selectedMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    maxMinutes: Int = FocusDialMath.MAX_MINUTES,
    tickStepMinutes: Int = FocusDialMath.STEP_MINUTES,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember { mutableStateOf(true) }
    var lastHapticMinutes by remember { mutableIntStateOf(selectedMinutes) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isStarted = event.targetState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val wavePhaseProvider: () -> Float = if (!reduced && isStarted) {
        val inf = rememberInfiniteTransition(label = "dial_wave")
        val p = inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = HabitatPageTransitions.infiniteSpinSpec(periodMs = 2400, motionScale = tokens.motionScale),
            label = "dial_wave_phase",
        )
        remember(p) { { p.value } }
    } else {
        remember { { 0f } }
    }

    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val tickActiveColor = MaterialTheme.colorScheme.primary
    val tickIdleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val thumbBg = MaterialTheme.colorScheme.surface
    val wigglyPath = remember { Path() }

    fun emitOffset(pos: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height * 0.86f
        val next = FocusDialMath.touchOffsetToMinutes(pos.x - cx, pos.y - cy, maxMinutes = maxMinutes, stepMinutes = tickStepMinutes)
        if (next != lastHapticMinutes) {
            lastHapticMinutes = next
            if (FocusDialMath.isMilestoneTick(next)) haptics.milestone() else haptics.tick()
            onMinutesChange(next)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = "Focus dial set to $selectedMinutes minutes" }
            .pointerInput(maxMinutes, tickStepMinutes, tokens.hapticsEnabled) {
                detectTapGestures { offset -> emitOffset(offset, size.width.toFloat(), size.height.toFloat()) }
            }
            .pointerInput(maxMinutes, tickStepMinutes, tokens.hapticsEnabled) {
                detectDragGestures { change, _ ->
                    change.consume()
                    emitOffset(change.position, size.width.toFloat(), size.height.toFloat())
                }
            },
    ) {
        val radius = (size.width * 0.42f).coerceAtMost(size.height * 0.72f)
        val cx = size.width / 2f
        val cy = size.height * 0.86f
        val tickInnerBase = radius + 12.dp.toPx()
        val wavePhase = wavePhaseProvider()

        wigglyPath.reset()
        val trackSteps = 48
        for (i in 0..trackSteps) {
            val angleDeg = 180f - (i.toFloat() / trackSteps) * 180f
            val rad = angleDeg * (PI / 180.0)
            val x = cx + cos(rad).toFloat() * radius
            val y = cy - sin(rad).toFloat() * radius
            if (i == 0) wigglyPath.moveTo(x, y) else wigglyPath.lineTo(x, y)
        }
        drawPath(wigglyPath, color = trackColor, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))

        val fraction = FocusDialMath.minutesToFraction(selectedMinutes, maxMinutes)
        val sweepSteps = (fraction * 60f).toInt().coerceAtLeast(2)
        val amp = if (reduced) 0f else 3.0.dp.toPx()
        wigglyPath.reset()
        for (i in 0..sweepSteps) {
            val t = i.toFloat() / sweepSteps
            val angleDeg = 180f - t * (fraction * 180f)
            val rad = angleDeg * (PI / 180.0)
            val wave = if (amp > 0f) sin(t * 22f - wavePhase) * amp else 0f
            val r = radius + wave
            val x = cx + cos(rad).toFloat() * r
            val y = cy - sin(rad).toFloat() * r
            if (i == 0) wigglyPath.moveTo(x, y) else wigglyPath.lineTo(x, y)
        }
        drawPath(wigglyPath, color = activeColor, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))

        // 1m subtle ticks + 5m/15m milestones
        var m = FocusDialMath.MIN_MINUTES
        while (m <= maxMinutes) {
            val tickFrac = FocusDialMath.minutesToFraction(m, maxMinutes)
            val angleDeg = 180f - tickFrac * 180f
            val rad = angleDeg * (PI / 180.0)
            val milestone = FocusDialMath.isMilestoneTick(m)
            val medium = FocusDialMath.isMediumTick(m)
            val scale = FocusDialMath.tickProximityScale(m, selectedMinutes)
            val baseLen = when {
                milestone -> 14.dp.toPx()
                medium -> 8.dp.toPx()
                else -> 3.5.dp.toPx()
            }
            val len = baseLen * scale
            val p1 = Offset(cx + cos(rad).toFloat() * tickInnerBase, cy - sin(rad).toFloat() * tickInnerBase)
            val p2 = Offset(cx + cos(rad).toFloat() * (tickInnerBase + len), cy - sin(rad).toFloat() * (tickInnerBase + len))
            drawLine(
                color = if (m <= selectedMinutes) tickActiveColor else tickIdleColor.copy(alpha = if (milestone || medium) 0.55f else 0.25f),
                start = p1,
                end = p2,
                strokeWidth = when {
                    milestone -> 2.4.dp.toPx()
                    medium -> 1.5.dp.toPx()
                    else -> 0.9.dp.toPx()
                },
                cap = StrokeCap.Round,
            )
            m += 1
        }

        val thumbDeg = 180f - fraction * 180f
        val thumbRad = thumbDeg * (PI / 180.0)
        val tx = cx + cos(thumbRad).toFloat() * radius
        val ty = cy - sin(thumbRad).toFloat() * radius
        drawCircle(color = activeColor, radius = 14.dp.toPx(), center = Offset(tx, ty))
        drawCircle(color = thumbBg, radius = 6.dp.toPx(), center = Offset(tx, ty))
    }
}
