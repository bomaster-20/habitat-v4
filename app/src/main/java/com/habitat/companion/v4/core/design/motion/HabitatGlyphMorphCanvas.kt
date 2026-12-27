package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tan

enum class SubmitGlyphState { IDLE, LOADING, SUCCESS, FAILURE }

/**
 * Zero-allocation-in-onDraw geometric morph glyphs (Layer 2 Canvas primitives).
 * Every Path/PathMeasure is pre-allocated in remember() and reused across frames.
 */
@Composable
fun HabitatCheckStrokeGlyph(
    checked: Boolean,
    color: Color,
    uncheckedColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val curve = tokens.iconMorphCurve
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = HabitatPageTransitions.floatSpec(curve.durationMs + 40, !enabled, tokens.motionScale),
        label = "check_stroke_progress",
    )
    val checkPath = remember { Path() }
    val segmentPath = remember { Path() }
    val measure = remember { PathMeasure() }

    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.105f
        val pulse = if (enabled) sin(progress * PI.toFloat()) else 0f
        val radius = (this.size.minDimension - strokePx) * (0.48f - pulse * 0.08f)
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val skewX = if (enabled) tan(pulse * 9f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(cx, cy)
            if (kotlin.math.abs(skewX) > 0.001f) nc.skew(skewX, 0f)
            nc.translate(-cx, -cy)

            if (progress > 0.04f) {
                drawCircle(color = color.copy(alpha = (0.16f + 0.18f * pulse) * progress), radius = radius + pulse * 3f, center = Offset(cx, cy))
            }
            drawCircle(
                color = if (progress > 0.05f) color.copy(alpha = 0.42f + 0.58f * progress) else uncheckedColor,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = strokePx + pulse * 1.4f),
            )
            if (progress > 0.02f) {
                val w = this.size.width; val h = this.size.height
                checkPath.reset()
                checkPath.moveTo(w * 0.27f, h * 0.52f)
                checkPath.lineTo(w * 0.44f, h * 0.69f)
                checkPath.lineTo(w * 0.74f, h * 0.34f)
                measure.setPath(checkPath, false)
                segmentPath.reset()
                measure.getSegment(0f, measure.length * progress, segmentPath, true)
                drawPath(segmentPath, color = color, style = Stroke(width = strokePx * 1.18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            nc.restoreToCount(save)
        }
    }
}

@Composable
fun HabitatPlayPauseGlyph(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val t by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(tokens.iconMorphCurve.damping, tokens.iconMorphCurve.stiffness, !enabled, tokens.motionScale),
        label = "play_pause_morph",
    )
    val leftShape = remember { Path() }
    val rightShape = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val padX = w * 0.22f; val top = h * 0.18f; val bot = h * 0.82f; val midY = h * 0.5f
        leftShape.reset()
        leftShape.moveTo(padX, top)
        leftShape.lineTo(lerpF(w * 0.54f, w * 0.42f, t), lerpF(h * 0.34f, top, t))
        leftShape.lineTo(lerpF(w * 0.54f, w * 0.42f, t), lerpF(h * 0.66f, bot, t))
        leftShape.lineTo(padX, bot); leftShape.close()
        rightShape.reset()
        rightShape.moveTo(lerpF(w * 0.52f, w * 0.58f, t), lerpF(h * 0.33f, top, t))
        rightShape.lineTo(lerpF(w * 0.82f, w * 0.78f, t), lerpF(midY, top, t))
        rightShape.lineTo(lerpF(w * 0.82f, w * 0.78f, t), lerpF(midY, bot, t))
        rightShape.lineTo(lerpF(w * 0.52f, w * 0.58f, t), lerpF(h * 0.67f, bot, t))
        rightShape.close()
        drawPath(leftShape, color = color); drawPath(rightShape, color = color)
    }
}

@Composable
fun HabitatAddCloseGlyph(
    isClose: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val rot by animateFloatAsState(
        targetValue = if (isClose) 45f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(tokens.iconMorphCurve.damping, tokens.iconMorphCurve.stiffness, !enabled, tokens.motionScale),
        label = "add_close_morph",
    )
    Canvas(modifier = modifier.size(size)) {
        val frac = (rot / 45f).coerceIn(0f, 1f)
        val squash = if (enabled) 1f - sin(frac * PI.toFloat()) * 0.14f else 1f
        val stroke = this.size.minDimension * 0.11f
        val half = this.size.minDimension * 0.32f * squash
        val cx = this.size.width / 2f; val cy = this.size.height / 2f
        rotate(degrees = rot, pivot = Offset(cx, cy)) {
            drawLine(color, Offset(cx - half, cy), Offset(cx + half, cy), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, Offset(cx, cy - half), Offset(cx, cy + half), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun HabitatSubmitStatusGlyph(
    state: SubmitGlyphState,
    color: Color,
    errorColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val drawProgress = remember { Animatable(0f) }
    val spinDeg = if (state == SubmitGlyphState.LOADING && enabled) {
        val inf = rememberInfiniteTransition(label = "submit_glyph_spin")
        val deg by inf.animateFloat(0f, 360f, HabitatPageTransitions.infiniteSpinSpec(880, tokens.motionScale), label = "submit_glyph_angle")
        deg
    } else 0f
    LaunchedEffect(state, enabled) {
        if (state == SubmitGlyphState.SUCCESS || state == SubmitGlyphState.FAILURE) {
            if (enabled) { drawProgress.snapTo(0f); drawProgress.animateTo(1f, HabitatPageTransitions.floatSpec(280, false, tokens.motionScale)) }
            else drawProgress.snapTo(1f)
        } else drawProgress.snapTo(0f)
    }
    val glyphPath = remember { Path() }
    val segment = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.11f; val inset = strokePx
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val tint = if (state == SubmitGlyphState.FAILURE) errorColor else color
        when (state) {
            SubmitGlyphState.IDLE -> drawCircle(tint.copy(alpha = 0.65f), arcSize.minDimension / 2f, style = Stroke(strokePx))
            SubmitGlyphState.LOADING -> {
                drawCircle(tint.copy(alpha = 0.2f), arcSize.minDimension / 2f, style = Stroke(strokePx))
                drawArc(tint, spinDeg - 90f, 110f, false, Offset(inset, inset), arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
            }
            SubmitGlyphState.SUCCESS -> {
                drawCircle(tint.copy(alpha = 0.16f), arcSize.minDimension / 2f)
                drawCircle(tint, arcSize.minDimension / 2f, style = Stroke(strokePx))
                val w = this.size.width; val h = this.size.height
                glyphPath.reset(); glyphPath.moveTo(w * 0.28f, h * 0.52f); glyphPath.lineTo(w * 0.44f, h * 0.68f); glyphPath.lineTo(w * 0.74f, h * 0.35f)
                measure.setPath(glyphPath, false); segment.reset()
                measure.getSegment(0f, measure.length * drawProgress.value, segment, true)
                drawPath(segment, tint, style = Stroke(strokePx * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            SubmitGlyphState.FAILURE -> {
                drawCircle(tint.copy(alpha = 0.14f), arcSize.minDimension / 2f)
                drawCircle(tint, arcSize.minDimension / 2f, style = Stroke(strokePx))
                val p = drawProgress.value; val cx = this.size.width / 2f; val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.22f * p.coerceAtLeast(0.05f)
                drawLine(tint, Offset(cx - r, cy - r), Offset(cx + r, cy + r), strokePx, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + r, cy - r), Offset(cx - r, cy + r), strokePx, cap = StrokeCap.Round)
            }
        }
    }
}

internal fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t
