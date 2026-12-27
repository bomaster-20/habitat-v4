package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.habitat.companion.v4.core.design.motion.rememberHabitatDrawCache
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode
import com.habitat.companion.v4.core.domain.model.SeasonalEffectResolver
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.sin

private const val CORNER_PARTICLE_COUNT = 20

/**
 * Delicate seasonal particles anchored strictly inside the 4 screen corners (center stays crystal clear).
 * Uses pre-allocated HabitatDrawCache primitive arrays — ZERO allocations inside onDraw!
 */
@Composable
fun HabitatSeasonalCorners(
    modifier: Modifier = Modifier,
    currentMonthOverride: Int? = null,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val intensity = tokens.seasonalIntensity.coerceIn(0f, 1f)
    val month = currentMonthOverride ?: remember { LocalDate.now().monthValue }
    val resolved = remember(tokens.seasonalEffectMode, month) {
        SeasonalEffectResolver.resolve(tokens.seasonalEffectMode, month)
    }
    if (resolved == SeasonalEffectMode.OFF || intensity <= 0.02f || reduced) return

    val lifecycleOwner = LocalLifecycleOwner.current
    val phaseState = remember { mutableFloatStateOf(0f) }
    val cache = rememberHabitatDrawCache(maxParticles = CORNER_PARTICLE_COUNT)

    // Precompute normalized extreme-corner coordinates once (0..0.11 or 0.89..1.0) so controls stay clear.
    remember(resolved) {
        for (i in 0 until CORNER_PARTICLE_COUNT) {
            val corner = i % 4
            val s1 = (((i * 73 + 19) % 100) / 100f)
            val s2 = (((i * 41 + 57) % 100) / 100f)
            val edgeX = if (corner == 0 || corner == 2) s1 * 0.11f else 1f - s1 * 0.11f
            val edgeY = if (corner < 2) s2 * 0.07f else 1f - s2 * 0.07f
            cache.particleX[i] = edgeX
            cache.particleY[i] = edgeY
            cache.particleSize[i] = 2.0f + (i % 3) * 1.1f
            cache.particleSeed[i] = s1 * 6.28318f
            cache.particleAlpha[i] = 0.20f + (s2 * 0.24f)
        }
        true
    }

    LaunchedEffect(lifecycleOwner, resolved) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                        phaseState.floatValue = (phaseState.floatValue + dt * 0.85f) % (2f * PI.toFloat())
                    }
                    last = now
                }
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Canvas(modifier = modifier.fillMaxSize()) {
        val phase = phaseState.floatValue
        val w = size.width
        val h = size.height
        val d = density
        for (i in 0 until CORNER_PARTICLE_COUNT) {
            val seed = cache.particleSeed[i]
            val driftX = sin(phase + seed) * 10f * d
            val driftY = sin(phase * 0.7f + seed * 1.3f) * 8f * d
            val cx = cache.particleX[i] * w + driftX
            val cy = cache.particleY[i] * h + driftY
            val r = cache.particleSize[i] * d * (0.65f + 0.35f * intensity)
            val a = (cache.particleAlpha[i] * intensity).coerceIn(0f, 0.78f)
            when (resolved) {
                SeasonalEffectMode.SNOWFLAKES -> {
                    val col = onSurface.copy(alpha = a * 0.85f)
                    drawCircle(col, radius = r * 0.55f, center = Offset(cx, cy))
                    drawLine(col, Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.1f * d)
                    drawLine(col, Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 1.1f * d)
                }
                SeasonalEffectMode.AUTUMN_LEAVES -> {
                    val col = tertiary.copy(alpha = a)
                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas; val save = nc.save()
                        nc.translate(cx, cy); nc.rotate((phase * 28f + seed * 40f)); nc.translate(-cx, -cy)
                        drawRoundRect(col, Offset(cx - r, cy - r * 0.5f), Size(r * 2f, r), CornerRadius(r * 0.45f, r * 0.45f))
                        nc.restoreToCount(save)
                    }
                }
                SeasonalEffectMode.SPRING_PETALS -> {
                    val col = primary.copy(alpha = a)
                    drawOval(col, Offset(cx - r * 0.9f, cy - r * 0.55f), Size(r * 1.8f, r * 1.1f))
                }
                SeasonalEffectMode.SUMMER_SPARKS -> {
                    val twinkle = 0.45f + 0.55f * sin(phase * 2.2f + seed)
                    val col = primary.copy(alpha = (a * twinkle).coerceIn(0f, 0.6f))
                    drawCircle(col, radius = r * 0.72f, center = Offset(cx, cy))
                    drawCircle(col.copy(alpha = col.alpha * 0.3f), radius = r * 1.55f, center = Offset(cx, cy))
                }
                else -> Unit
            }
        }
    }
}
