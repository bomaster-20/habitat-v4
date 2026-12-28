package com.habitat.companion.v4.core.oss

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Vendored minimal shard-burst engine adapted from the Konfetti pattern
 * (ISC License, Daniel Martinus / Dion Segijn — logged in THIRD_PARTY_NOTICES.md).
 * Precomputed particle vectors, zero per-frame allocations inside Canvas onDraw.
 */
internal data class ShardVector(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val spinDeg: Float,
    val colorSlot: Int,
)

internal object ShardBurstPool {
    private const val BASE_COUNT = 22
    private const val FROG_COUNT = 34

    fun generate(isFrog: Boolean): List<ShardVector> {
        val count = if (isFrog) FROG_COUNT else BASE_COUNT
        return List(count) { i ->
            val golden = (i * 2.399963f) % (2f * PI.toFloat())
            val speed = 0.55f + ((i * 37) % 100) / 115f
            val size = if (i % 3 == 0) 6f else 4f
            val spin = if (i % 2 == 0) 210f else -180f
            ShardVector(golden, speed, size, spin, i % 3)
        }
    }
}

@Composable
internal fun HabitatShardBurstCanvas(
    trigger: Int,
    isFrog: Boolean,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(0f) }
    val shards = remember(isFrog) { ShardBurstPool.generate(isFrog) }
    val palette = remember(cs.primary, cs.tertiary, cs.secondary) {
        listOf(cs.primary, cs.tertiary, cs.secondary)
    }

    LaunchedEffect(trigger, reduced, tokens.motionScale) {
        if (trigger > 0 && !reduced && tokens.motionScale > 0f) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = HabitatPageTransitions.floatSpec(if (isFrog) 460 else 360, false, tokens.motionScale),
            )
        }
    }

    Canvas(modifier = modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.maxDimension * (if (isFrog) 0.58f else 0.44f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)

        // Shockwave ring
        val ringR = maxR * p * 0.85f
        drawCircle(
            color = palette[0].copy(alpha = alpha * 0.55f),
            radius = ringR,
            center = Offset(cx, cy),
            style = Stroke(width = (1f - p) * 5f + 1f),
        )
        // Flying shards
        shards.forEach { s ->
            val dist = maxR * s.speed * p
            val x = cx + cos(s.angleRad) * dist
            val y = cy + sin(s.angleRad) * dist + p * p * 22f
            val side = s.sizeDp * density * (1f - p * 0.35f)
            rotate(degrees = s.spinDeg * p, pivot = Offset(x, y)) {
                drawRect(
                    color = palette[s.colorSlot].copy(alpha = alpha),
                    topLeft = Offset(x - side / 2f, y - side / 2f),
                    size = Size(side, side * 0.68f),
                )
            }
        }
    }
}
