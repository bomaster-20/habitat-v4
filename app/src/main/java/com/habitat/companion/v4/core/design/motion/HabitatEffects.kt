package com.habitat.companion.v4.core.design.motion

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import kotlin.math.PI
import kotlin.math.sin

/**
 * Compatibility bridge forwarding CelebrationBurstOverlay to the new honest Tier 2
 * zero-allocation kinetic burst in core/design/components/CelebrationBurstOverlay.kt.
 */
@Composable
fun CelebrationBurstOverlay(
    triggerId: Int,
    style: CelebrationStyle,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) = com.habitat.companion.v4.core.design.components.CelebrationBurstOverlay(
    triggerId = triggerId,
    style = style,
    onFinished = onFinished,
    modifier = modifier,
    badgeText = badgeText,
)

/**
 * Ambient wave progress bar reading phase ONLY inside Canvas onDraw (zero recomposition!).
 */
@Composable
fun HabitatWigglyProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val phaseState = remember { mutableFloatStateOf(0f) }
    val wavePath = remember { Path() }
    val stroke = remember { Stroke(width = 6f, cap = StrokeCap.Round) }
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    LaunchedEffect(lifecycleOwner, reduced) {
        if (reduced) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { now ->
                    if (lastNanos != 0L) {
                        val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                        phaseState.floatValue = (phaseState.floatValue + dt * 2.4f) % (2f * PI.toFloat())
                    }
                    lastNanos = now
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxWidth().height(14.dp)) {
        val midY = size.height / 2f
        val clamped = progress.coerceIn(0f, 1f)
        val fillX = size.width * clamped
        val phase = phaseState.floatValue
        drawLine(trackColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 5f, cap = StrokeCap.Round)
        wavePath.reset()
        wavePath.moveTo(0f, midY)
        val steps = 24
        val amp = if (reduced) 0f else 3.2.dp.toPx()
        for (i in 1..steps) {
            val x = fillX * (i.toFloat() / steps)
            val y = midY + sin(phase + i * 0.65f) * amp
            wavePath.lineTo(x, y)
        }
        drawPath(wavePath, activeColor, style = stroke)
    }
}
