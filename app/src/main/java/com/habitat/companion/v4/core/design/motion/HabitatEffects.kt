package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BurstParticle(
    val angleRad: Float,
    val distanceRatio: Float,
    val radiusDp: Float,
    val colorIndex: Int,
)

/**
 * Tap-interruptible celebration overlay (<= 28 particles, <= 450ms, zero onDraw allocations).
 * Collapses to a single calm frame under LocalReducedMotion.
 */
@Composable
fun CelebrationBurstOverlay(
    triggerId: Int,
    style: CelebrationStyle,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (triggerId <= 0) return
    val reduced = LocalReducedMotion.current
    val tokens = LocalHabitatDesignTokens.current
    val colors = remember(tokens.isDark) {
        if (tokens.isDark) HabitatPalette.CelebrationColorsDark else HabitatPalette.CelebrationColorsLight
    }
    val particles = remember(triggerId) {
        val count = 24
        List(count) { i ->
            val angle = ((i.toFloat() / count) * 2f * PI.toFloat()) + (if (i % 2 == 0) 0.1f else -0.1f)
            val dist = 0.45f + ((i * 37) % 10) * 0.055f
            val r = if (i % 3 == 0) 6f else 4f
            BurstParticle(angle, dist, r, i % colors.size)
        }
    }
    val progress = remember(triggerId) { Animatable(0f) }
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val earPath = remember { Path() }

    LaunchedEffect(triggerId, reduced, tokens.motionScale) {
        if (reduced) {
            progress.snapTo(0.45f)
            kotlinx.coroutines.delay(180)
            onFinished()
        } else {
            val ms = HabitatExpressiveMotion.burstDurationMs(false, tokens.motionScale)
            progress.animateTo(1f, animationSpec = tween(durationMillis = ms))
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            val fade = (1f - p).coerceIn(0f, 1f)
            val center = Offset(size.width * 0.5f, size.height * 0.42f)
            val maxRadius = size.minDimension * 0.36f
            particles.forEach { part ->
                val dist = maxRadius * part.distanceRatio * (0.25f + 0.75f * p)
                val cx = center.x + cos(part.angleRad) * dist
                val cy = center.y + sin(part.angleRad) * dist - (1f - p) * 18f
                val r = part.radiusDp.dp.toPx() * (0.5f + 0.5f * fade)
                if (style == CelebrationStyle.ABSTRACT_M3E_BURST) {
                    drawRoundRect(
                        color = colors[part.colorIndex].copy(alpha = fade),
                        topLeft = Offset(cx - r, cy - r * 0.6f),
                        size = Size(r * 2f, r * 1.2f),
                        cornerRadius = CornerRadius(r * 0.4f, r * 0.4f),
                    )
                } else {
                    drawCircle(
                        color = colors[part.colorIndex].copy(alpha = fade),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                }
            }
            if (style == CelebrationStyle.EXPRESSIVE_MASCOT) {
                val badgeR = 28.dp.toPx() * (0.75f + 0.25f * sin(p.coerceIn(0f, 1f) * PI.toFloat()))
                drawCircle(
                    color = container.copy(alpha = fade.coerceAtLeast(0.1f)),
                    radius = badgeR,
                    center = center,
                )
                earPath.reset()
                earPath.moveTo(center.x - badgeR * 0.62f, center.y - badgeR * 0.35f)
                earPath.lineTo(center.x - badgeR * 0.85f, center.y - badgeR * 0.95f)
                earPath.lineTo(center.x - badgeR * 0.22f, center.y - badgeR * 0.72f)
                earPath.close()
                earPath.moveTo(center.x + badgeR * 0.62f, center.y - badgeR * 0.35f)
                earPath.lineTo(center.x + badgeR * 0.85f, center.y - badgeR * 0.95f)
                earPath.lineTo(center.x + badgeR * 0.22f, center.y - badgeR * 0.72f)
                earPath.close()
                drawPath(earPath, color = primary.copy(alpha = fade))
                drawCircle(
                    color = onContainer.copy(alpha = fade),
                    radius = 3.dp.toPx(),
                    center = Offset(center.x - badgeR * 0.28f, center.y - badgeR * 0.08f),
                )
                drawCircle(
                    color = onContainer.copy(alpha = fade),
                    radius = 3.dp.toPx(),
                    center = Offset(center.x + badgeR * 0.28f, center.y - badgeR * 0.08f),
                )
                drawCircle(
                    color = primary.copy(alpha = fade),
                    radius = 3.5.dp.toPx(),
                    center = Offset(center.x, center.y + badgeR * 0.14f),
                )
            }
        }
    }
}

/**
 * Ambient wave progress bar that pauses automatically on ON_STOP and freezes under reduced motion.
 * Pre-allocates its Path and Stroke outside onDraw.
 */
@Composable
fun HabitatWigglyProgressIndicator(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val reduced = LocalReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var phase by remember { mutableFloatStateOf(0f) }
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
                        val dt = (now - lastNanos) / 1_000_000_000f
                        phase = (phase + dt * 2.4f) % (2f * PI.toFloat())
                    }
                    lastNanos = now
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        val midY = size.height / 2f
        val clamped = progress.coerceIn(0f, 1f)
        val fillX = size.width * clamped
        drawLine(
            color = trackColor,
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 5f,
            cap = StrokeCap.Round,
        )
        wavePath.reset()
        wavePath.moveTo(0f, midY)
        val steps = 24
        val amp = if (reduced) 0f else 3.2.dp.toPx()
        for (i in 1..steps) {
            val x = fillX * (i.toFloat() / steps)
            val y = midY + sin(phase + i * 0.65f) * amp
            wavePath.lineTo(x, y)
        }
        drawPath(path = wavePath, color = activeColor, style = stroke)
    }
}
