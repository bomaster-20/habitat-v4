package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import kotlin.math.abs

/**
 * Centralized transition & timing engine.
 * ALL tween(), spring(), and Spring.* references live inside core/design/motion/
 * so motionScale, simpleMode, and OS animator_duration_scale == 0 control 100% of app motion.
 */
object HabitatPageTransitions {

    fun scaledMs(baseMs: Int, reduced: Boolean, motionScale: Float): Int =
        if (reduced) 0 else (baseMs * motionScale.coerceIn(0.4f, 1.8f)).toInt().coerceIn(70, 450)

    private fun scaledStiffness(base: Float, motionScale: Float): Float {
        val factor = motionScale.coerceIn(0.5f, 2f)
        return base / (factor * factor)
    }

    fun <T> sizeSpec(reduced: Boolean, motionScale: Float): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = 0.78f, stiffness = scaledStiffness(460f, motionScale))

    fun <T> floatSpec(baseMs: Int, reduced: Boolean, motionScale: Float): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = scaledMs(baseMs, reduced, motionScale), easing = FastOutSlowInEasing)

    fun <T> linearSpec(baseMs: Int, reduced: Boolean, motionScale: Float): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = scaledMs(baseMs, reduced, motionScale), easing = LinearEasing)

    fun <T> springSpec(dampingRatio: Float, stiffness: Float, reduced: Boolean, motionScale: Float): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(dampingRatio = dampingRatio, stiffness = scaledStiffness(stiffness, motionScale))

    fun intSizeSpringSpec(dampingRatio: Float, stiffness: Float, reduced: Boolean, motionScale: Float): FiniteAnimationSpec<IntSize> =
        springSpec(dampingRatio, stiffness, reduced, motionScale)

    fun infiniteSpinSpec(periodMs: Int = 900, motionScale: Float = 1f): InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(
            animation = tween((periodMs * motionScale.coerceIn(0.5f, 1.8f)).toInt().coerceIn(450, 1800), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        )

    fun ambientDriftSpec(periodMs: Int = 14_000): InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(animation = tween(periodMs, easing = LinearEasing), repeatMode = RepeatMode.Reverse)

    /** Pager programmatic scroll spec honoring pageTransitionStyle, motionScale, and reduced motion. */
    fun pagerScrollSpec(style: PageTransitionStyle, reduced: Boolean, motionScale: Float): FiniteAnimationSpec<Float> {
        if (reduced) return snap()
        return when (style) {
            PageTransitionStyle.SPRING_CAROUSEL -> spring(dampingRatio = 0.72f, stiffness = scaledStiffness(360f, motionScale))
            PageTransitionStyle.SHARED_AXIS_DEPTH -> tween(scaledMs(290, false, motionScale), easing = FastOutSlowInEasing)
            PageTransitionStyle.IRIS_FOCUS -> tween(scaledMs(260, false, motionScale), easing = FastOutSlowInEasing)
            PageTransitionStyle.TACTILE_LIFT -> spring(dampingRatio = 0.8f, stiffness = scaledStiffness(420f, motionScale))
            PageTransitionStyle.BLOCKY_SHUTTER -> tween(scaledMs(220, false, motionScale), easing = LinearOutSlowInEasing)
        }
    }

    fun floatingPillEnter(reduced: Boolean, motionScale: Float): EnterTransition =
        if (reduced) EnterTransition.None
        else slideInVertically(springSpec(0.76f, 520f, false, motionScale)) { it + it / 2 } +
            fadeIn(tween(scaledMs(160, false, motionScale)))

    fun floatingPillExit(reduced: Boolean, motionScale: Float): ExitTransition =
        if (reduced) ExitTransition.None
        else slideOutVertically(tween(scaledMs(150, false, motionScale), easing = FastOutLinearInEasing)) { it + it / 2 } +
            fadeOut(tween(scaledMs(120, false, motionScale)))

    fun taskExpandEnter(reduced: Boolean, motionScale: Float): EnterTransition =
        if (reduced) EnterTransition.None
        else expandVertically(springSpec(0.8f, 440f, false, motionScale)) +
            fadeIn(tween(scaledMs(160, false, motionScale), easing = LinearOutSlowInEasing))

    fun taskCollapseExit(reduced: Boolean, motionScale: Float): ExitTransition =
        if (reduced) ExitTransition.None
        else shrinkVertically(tween(scaledMs(170, false, motionScale), easing = FastOutSlowInEasing)) +
            fadeOut(tween(scaledMs(110, false, motionScale)))

    fun iconSwapTransform(reduced: Boolean, motionScale: Float, forward: Boolean = true): ContentTransform {
        if (reduced) return EnterTransition.None togetherWith ExitTransition.None
        val ms = scaledMs(170, false, motionScale)
        val dir = if (forward) 1 else -1
        return (fadeIn(tween(ms, easing = LinearOutSlowInEasing)) +
            scaleIn(springSpec(0.62f, 680f, false, motionScale), initialScale = 0.72f) +
            slideInVertically(tween(ms)) { dir * it / 4 }) togetherWith
            (fadeOut(tween(ms / 2, easing = FastOutLinearInEasing)) +
                scaleOut(tween(ms / 2), targetScale = 0.78f))
    }

    fun contentTransform(style: PageTransitionStyle, forward: Boolean, reduced: Boolean, motionScale: Float): ContentTransform {
        if (reduced) return EnterTransition.None togetherWith ExitTransition.None
        val dir = if (forward) 1 else -1
        val baseMs = when (style) {
            PageTransitionStyle.SHARED_AXIS_DEPTH -> 260
            PageTransitionStyle.SPRING_CAROUSEL -> 320
            PageTransitionStyle.IRIS_FOCUS -> 280
            PageTransitionStyle.TACTILE_LIFT -> 270
            PageTransitionStyle.BLOCKY_SHUTTER -> 230
        }
        val dur = scaledMs(baseMs, false, motionScale)
        val offsetSpec = tween<IntOffset>(dur, easing = FastOutSlowInEasing)
        val alphaIn = tween<Float>((dur * 0.8f).toInt().coerceAtLeast(80), easing = LinearOutSlowInEasing)
        val alphaOut = tween<Float>((dur * 0.55f).toInt().coerceAtLeast(60), easing = FastOutLinearInEasing)
        val sizeSpring = springSpec<IntSize>(0.8f, 440f, false, motionScale)

        val base = when (style) {
            PageTransitionStyle.SHARED_AXIS_DEPTH -> (
                slideInHorizontally(offsetSpec) { dir * (it / 5) } +
                    scaleIn(tween(dur, easing = FastOutSlowInEasing), 0.96f) + fadeIn(alphaIn)
                ) togetherWith (
                slideOutHorizontally(offsetSpec) { -dir * (it / 6) } +
                    scaleOut(tween(dur, easing = FastOutLinearInEasing), 0.95f) + fadeOut(alphaOut)
                )
            PageTransitionStyle.SPRING_CAROUSEL -> {
                val slide = springSpec<IntOffset>(0.68f, 380f, false, motionScale)
                val sc = springSpec<Float>(0.66f, 460f, false, motionScale)
                (slideInHorizontally(slide) { dir * (it / 2) } + scaleIn(sc, 0.91f) + fadeIn(alphaIn)) togetherWith
                    (slideOutHorizontally(slide) { -dir * (it / 3) } + scaleOut(tween(dur, easing = FastOutLinearInEasing), 0.90f) + fadeOut(alphaOut))
            }
            PageTransitionStyle.IRIS_FOCUS -> {
                val origin = TransformOrigin(if (forward) 0.85f else 0.15f, 0.5f)
                (scaleIn(springSpec(0.76f, 480f, false, motionScale), 0.86f, origin) + fadeIn(alphaIn)) togetherWith
                    (scaleOut(tween(dur, easing = FastOutLinearInEasing), 1.04f, origin) + fadeOut(alphaOut))
            }
            PageTransitionStyle.TACTILE_LIFT -> (
                slideInVertically(springSpec(0.74f, 460f, false, motionScale)) { dir * (it / 10) } +
                    scaleIn(tween(dur, easing = FastOutSlowInEasing), 0.97f) + fadeIn(alphaIn)
                ) togetherWith (scaleOut(tween(dur, easing = FastOutSlowInEasing), 0.92f) + fadeOut(alphaOut))
            PageTransitionStyle.BLOCKY_SHUTTER -> {
                val origin = TransformOrigin(if (forward) 1f else 0f, 0.5f)
                (slideInHorizontally(tween(dur, easing = LinearOutSlowInEasing)) { dir * (it / 3) } +
                    scaleIn(tween(dur, easing = FastOutSlowInEasing), 0.92f, origin) + fadeIn(alphaIn)) togetherWith
                    (slideOutHorizontally(tween(dur, easing = FastOutLinearInEasing)) { -dir * (it / 4) } +
                        scaleOut(tween(dur), 0.93f, origin) + fadeOut(alphaOut))
            }
        }
        return ContentTransform(base.targetContentEnter, base.initialContentExit, sizeTransform = SizeTransform(clip = false) { _, _ -> sizeSpring })
    }

    val previewFastSpring: FiniteAnimationSpec<Float>
        get() = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
}

/** GPU-only overload reading pageOffset inside graphicsLayer so swipe frames never recompose pages. */
fun Modifier.habitatPagerPageTransition(
    style: PageTransitionStyle,
    pageOffsetProvider: () -> Float,
    reduced: Boolean,
): Modifier = graphicsLayer {
    applyPagerTransform(style, pageOffsetProvider(), reduced)
}

fun Modifier.habitatPagerPageTransition(
    style: PageTransitionStyle,
    pageOffset: Float,
    reduced: Boolean,
): Modifier = graphicsLayer {
    applyPagerTransform(style, pageOffset, reduced)
}

private fun GraphicsLayerScope.applyPagerTransform(
    style: PageTransitionStyle,
    pageOffset: Float,
    reduced: Boolean,
) {
    if (reduced) {
        alpha = 1f; scaleX = 1f; scaleY = 1f; translationX = 0f; translationY = 0f; rotationY = 0f
        return
    }
    val clamped = pageOffset.coerceIn(-1f, 1f)
    val mag = abs(clamped)
    when (style) {
        PageTransitionStyle.SHARED_AXIS_DEPTH -> {
            val scale = 1f - mag * 0.055f
            scaleX = scale; scaleY = scale; alpha = 1f - mag * 0.28f; translationX = -clamped * size.width * 0.06f
        }
        PageTransitionStyle.SPRING_CAROUSEL -> {
            scaleX = 1f - mag * 0.11f; scaleY = 1f - mag * 0.08f
            alpha = 1f - mag * 0.35f; translationY = mag * size.height * 0.025f
        }
        PageTransitionStyle.IRIS_FOCUS -> {
            val scale = 1f - mag * 0.14f
            transformOrigin = TransformOrigin(if (clamped >= 0f) 0.15f else 0.85f, 0.5f)
            scaleX = scale; scaleY = scale; alpha = 1f - mag * 0.45f
        }
        PageTransitionStyle.TACTILE_LIFT -> {
            val scale = if (clamped < 0f) 1f - mag * 0.08f else 1f - mag * 0.03f
            scaleX = scale; scaleY = scale
            translationY = if (clamped > 0f) clamped * size.height * 0.045f else 0f
            alpha = 1f - mag * 0.3f
        }
        PageTransitionStyle.BLOCKY_SHUTTER -> {
            cameraDistance = 16f * density; rotationY = -clamped * 14f
            val scale = 1f - mag * 0.09f
            scaleX = scale; scaleY = scale; alpha = 1f - mag * 0.38f
        }
    }
}
