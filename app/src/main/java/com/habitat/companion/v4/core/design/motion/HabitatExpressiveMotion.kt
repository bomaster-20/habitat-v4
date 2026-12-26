package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/**
 * Named Material 3 Expressive springs scaled by motionScale and collapsed to snap()
 * whenever LocalReducedMotion is active (0x / simpleMode / OS animator scale == 0).
 */
object HabitatExpressiveMotion {
    private fun scaledStiffness(base: Float, scale: Float): Float {
        // Larger motionScale (>1) slows animations slightly for extra expressiveness; 0.75 speeds them up.
        val factor = when {
            scale <= 0.01f -> 1f
            else -> scale.coerceIn(0.5f, 2f)
        }
        return base / (factor * factor)
    }

    private fun scaledDuration(baseMs: Int, scale: Float): Int =
        (baseMs * scale.coerceIn(0.4f, 1.8f)).toInt().coerceIn(80, 450)

    @Composable
    fun <T> spatialFast(): FiniteAnimationSpec<T> {
        val reduced = LocalReducedMotion.current
        val scale = LocalHabitatDesignTokens.current.motionScale
        return if (reduced) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = scaledStiffness(750f, scale),
        )
    }

    @Composable
    fun <T> spatialStandard(): FiniteAnimationSpec<T> {
        val reduced = LocalReducedMotion.current
        val scale = LocalHabitatDesignTokens.current.motionScale
        return if (reduced) snap() else spring(
            dampingRatio = 0.78f,
            stiffness = scaledStiffness(420f, scale),
        )
    }

    @Composable
    fun <T> effectsFast(): FiniteAnimationSpec<T> {
        val reduced = LocalReducedMotion.current
        val scale = LocalHabitatDesignTokens.current.motionScale
        return if (reduced) snap() else tween(durationMillis = scaledDuration(190, scale))
    }

    @Composable
    fun <T> hitImpact(): FiniteAnimationSpec<T> {
        val reduced = LocalReducedMotion.current
        val scale = LocalHabitatDesignTokens.current.motionScale
        return if (reduced) snap() else spring(
            dampingRatio = 0.45f,
            stiffness = scaledStiffness(900f, scale),
        )
    }

    @Composable
    fun <T> gentleFloat(): AnimationSpec<T> {
        val reduced = LocalReducedMotion.current
        val scale = LocalHabitatDesignTokens.current.motionScale
        return if (reduced) snap() else spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = scaledStiffness(240f, scale),
        )
    }

    fun burstDurationMs(reduced: Boolean, scale: Float): Int =
        if (reduced) 1 else (380 * scale.coerceIn(0.75f, 1.15f)).toInt().coerceIn(180, 450)
}
