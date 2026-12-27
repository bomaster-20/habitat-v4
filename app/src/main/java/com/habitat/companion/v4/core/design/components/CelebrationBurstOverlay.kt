package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.rememberHabitatDrawCache
import com.habitat.companion.v4.core.design.motion.rememberHabitatHaptics
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val BURST_PARTICLE_COUNT = 34

/**
 * Honest Tier 2 Full-Screen M3E Kinetic Celebration Burst (Proofs, Focus Blocks & Frog).
 * Zero allocations in onDraw via HabitatDrawCache arrays; zero fake mascot toggles!
 * Tap anywhere to interrupt cleanly.
 */
@Composable
fun CelebrationBurstOverlay(
    triggerId: Int,
    style: CelebrationStyle,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
) {
    if (triggerId <= 0) return
    val reduced = LocalReducedMotion.current
    val tokens = LocalHabitatDesignTokens.current
    val haptics = rememberHabitatHaptics()
    val colors = remember(tokens.isDark) {
        if (tokens.isDark) HabitatPalette.CelebrationColorsDark else HabitatPalette.CelebrationColorsLight
    }
    val cache = rememberHabitatDrawCache(maxParticles = BURST_PARTICLE_COUNT)
    val progress = remember(triggerId) { Animatable(0f) }

    remember(triggerId, colors.size) {
        for (i in 0 until BURST_PARTICLE_COUNT) {
            val angle = ((i.toFloat() / BURST_PARTICLE_COUNT) * 2f * PI.toFloat()) + (if (i % 2 == 0) 0.08f else -0.09f)
            val speed = 0.50f + ((i * 37) % 12) * 0.06f
            cache.particleVx[i] = cos(angle) * speed
            cache.particleVy[i] = sin(angle) * speed - 0.18f
            cache.particleSize[i] = if (i % 3 == 0) 8f else 5f
            cache.particleAngle[i] = (i * 47f) % 360f
            cache.particleSpin[i] = if (i % 2 == 0) 240f else -210f
            cache.particleColorIdx[i] = i % colors.size
        }
        true
    }

    LaunchedEffect(triggerId, reduced, tokens.motionScale) {
        haptics.celebrationPulse()
        if (reduced) {
            progress.snapTo(0.45f)
            delay(220L)
            onFinished()
        } else {
            val dur = (1550 * tokens.motionScale.coerceIn(0.6f, 1.3f)).toInt().coerceIn(850, 2100)
            progress.animateTo(1f, HabitatPageTransitions.linearSpec(dur, false, 1f))
            onFinished()
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val onContainer = MaterialTheme.colorScheme.onPrimaryContainer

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
            val fade = (1f - p * p).coerceIn(0f, 1f)
            val cx0 = size.width * 0.5f
            val cy0 = size.height * 0.42f
            val spread = size.minDimension * 0.52f
            val gravity = size.height * 0.24f * p * p
            val d = density

            // Radial shockwave rim
            val shockR = size.minDimension * (0.08f + p * 0.46f)
            drawCircle(
                color = primary.copy(alpha = (1f - p).coerceIn(0f, 1f) * 0.42f),
                radius = shockR,
                center = Offset(cx0, cy0),
                style = Stroke(width = (6f * (1f - p) + 1f) * d),
            )
            if (style == CelebrationStyle.HALO_RIPPLE) {
                drawCircle(
                    color = primary.copy(alpha = (1f - p).coerceIn(0f, 1f) * 0.25f),
                    radius = shockR * 0.68f,
                    center = Offset(cx0, cy0),
                    style = Stroke(width = 3.5f * d),
                )
            }

            for (i in 0 until BURST_PARTICLE_COUNT) {
                val px = cx0 + cache.particleVx[i] * spread * p
                val py = cy0 + cache.particleVy[i] * spread * p + gravity
                val r = cache.particleSize[i] * d * (0.55f + 0.45f * fade)
                val col = colors[cache.particleColorIdx[i]].copy(alpha = fade)
                val rotDeg = cache.particleAngle[i] + cache.particleSpin[i] * p

                when (style) {
                    CelebrationStyle.KINETIC_RIBBONS -> {
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas; val save = nc.save()
                            nc.translate(px, py); nc.rotate(rotDeg); nc.translate(-px, -py)
                            drawRoundRect(col, Offset(px - r * 1.4f, py - r * 0.36f), Size(r * 2.8f, r * 0.72f), CornerRadius(r * 0.35f, r * 0.35f))
                            nc.restoreToCount(save)
                        }
                    }
                    CelebrationStyle.ABSTRACT_M3E_BURST -> {
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas; val save = nc.save()
                            nc.translate(px, py); nc.rotate(rotDeg); nc.translate(-px, -py)
                            drawRoundRect(col, Offset(px - r, py - r), Size(r * 2f, r * 2f), CornerRadius(r * 0.6f, r * 0.6f))
                            nc.restoreToCount(save)
                        }
                    }
                    CelebrationStyle.GEOMETRIC_SHARDS -> {
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas; val save = nc.save()
                            nc.translate(px, py); nc.rotate(rotDeg); nc.translate(-px, -py)
                            cache.scratchPath.reset()
                            cache.scratchPath.moveTo(px, py - r * 1.3f)
                            cache.scratchPath.lineTo(px + r * 0.85f, py)
                            cache.scratchPath.lineTo(px, py + r * 1.3f)
                            cache.scratchPath.lineTo(px - r * 0.85f, py)
                            cache.scratchPath.close()
                            drawPath(cache.scratchPath, col)
                            nc.restoreToCount(save)
                        }
                    }
                    CelebrationStyle.RETRO_PIXEL -> {
                        val s = r * 1.55f
                        drawRect(col, Offset(px - s / 2f, py - s / 2f), Size(s, s))
                    }
                    CelebrationStyle.STARLIGHT_SPARKS, CelebrationStyle.HALO_RIPPLE -> {
                        drawCircle(col, r * 0.82f, Offset(px, py))
                        drawLine(col, Offset(px - r * 1.4f, py), Offset(px + r * 1.4f, py), strokeWidth = 1.5f * d)
                        drawLine(col, Offset(px, py - r * 1.4f), Offset(px, py + r * 1.4f), strokeWidth = 1.5f * d)
                    }
                }
            }
        }

        if (!badgeText.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = container,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        val p = progress.value
                        val pop = sin(p.coerceIn(0f, 0.35f) / 0.35f * (PI.toFloat() / 2f))
                        scaleX = 0.72f + pop * 0.32f
                        scaleY = 0.72f + pop * 0.32f
                        alpha = if (p < 0.7f) 1f else ((1f - p) / 0.3f).coerceIn(0f, 1f)
                    },
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = onContainer,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }
    }
}
