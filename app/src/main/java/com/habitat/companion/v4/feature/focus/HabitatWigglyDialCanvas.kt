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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.focus.FocusDialMath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 180-degree semicircle Focus Dial (5m..180m) with radial tick railing,
 * proximity expansion, 5m haptic detents, and an animated M3E wiggly active arc.
 * Pauses animation on ON_STOP and collapses flat under LocalReducedMotion.
 */
@Composable
fun HabitatWigglyDialCanvas(
    selectedMinutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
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

    val wavePhase = if (!reduced && isStarted) {
        val inf = rememberInfiniteTransition(label = "dial_wave")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = HabitatPageTransitions.infiniteSpinSpec(periodMs = 2400, motionScale = tokens.motionScale),
            label = "dial_wave_phase",
        )
        p
    } else 0f

    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val tickActiveColor = MaterialTheme.colorScheme.primary
    val tickIdleColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    val thumbBg = MaterialTheme.colorScheme.surface
    val wigglyPath = remember { Path() }

    fun emitOffset(pos: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height * 0.86f
        val next = FocusDialMath.touchOffsetToMinutes(pos.x - cx, pos.y - cy)
        if (next != lastHapticMinutes) {
            lastHapticMinutes = next
            if (tokens.hapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onMinutesChange(next)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = "Focus dial set to $selectedMinutes minutes" }
            .pointerInput(tokens.hapticsEnabled) {
                detectTapGestures { offset -> emitOffset(offset, size.width.toFloat(), size.height.toFloat()) }
            }
            .pointerInput(tokens.hapticsEnabled) {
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

        // Base track arc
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

        // Active wiggly arc
        val fraction = FocusDialMath.minutesToFraction(selectedMinutes)
        val sweepSteps = (fraction * 60f).toInt().coerceAtLeast(2)
        val amp = if (reduced) 0f else 3.2.dp.toPx()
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

        // Radial tick railing with proximity expansion
        var m = FocusDialMath.MIN_MINUTES
        while (m <= FocusDialMath.MAX_MINUTES) {
            val tickFrac = FocusDialMath.minutesToFraction(m)
            val angleDeg = 180f - tickFrac * 180f
            val rad = angleDeg * (PI / 180.0)
            val major = FocusDialMath.isMajorTick(m)
            val scale = FocusDialMath.tickProximityScale(m, selectedMinutes)
            val len = (if (major) 14.dp.toPx() else 7.dp.toPx()) * scale
            val p1 = Offset(cx + cos(rad).toFloat() * tickInnerBase, cy - sin(rad).toFloat() * tickInnerBase)
            val p2 = Offset(cx + cos(rad).toFloat() * (tickInnerBase + len), cy - sin(rad).toFloat() * (tickInnerBase + len))
            drawLine(
                color = if (m <= selectedMinutes) tickActiveColor else tickIdleColor,
                start = p1,
                end = p2,
                strokeWidth = if (major) 2.4.dp.toPx() else 1.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            m += FocusDialMath.STEP_MINUTES
        }

        // Thumb indicator
        val thumbDeg = 180f - fraction * 180f
        val thumbRad = thumbDeg * (PI / 180.0)
        val tx = cx + cos(thumbRad).toFloat() * radius
        val ty = cy - sin(thumbRad).toFloat() * radius
        drawCircle(color = activeColor, radius = 14.dp.toPx(), center = Offset(tx, ty))
        drawCircle(color = thumbBg, radius = 6.dp.toPx(), center = Offset(tx, ty))
    }
}
