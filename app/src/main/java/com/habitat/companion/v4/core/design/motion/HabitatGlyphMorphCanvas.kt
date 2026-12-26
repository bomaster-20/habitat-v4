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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

enum class SubmitGlyphState { IDLE, LOADING, SUCCESS, FAILURE }

/**
 * Zero-allocation-in-onDraw geometric morph glyphs (Layer 2 Canvas primitives).
 * All Path and PathMeasure objects are allocated inside remember() and reused each frame.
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
    val enabled = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, tokens.motionScale)
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = HabitatPageTransitions.floatSpec(260, !enabled, tokens.motionScale),
        label = "check_stroke_progress",
    )
    val checkPath = remember { Path() }
    val segmentPath = remember { Path() }
    val measure = remember { PathMeasure() }

    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.105f
        val radius = (this.size.minDimension - strokePx) * 0.48f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            color = if (checked) color.copy(alpha = 0.14f * progress) else Color.Transparent,
            radius = radius,
            center = center,
        )
        drawCircle(
            color = if (progress > 0.05f) color.copy(alpha = 0.35f + 0.65f * progress) else uncheckedColor,
            radius = radius,
            center = center,
            style = Stroke(width = strokePx),
        )
        if (progress > 0.02f) {
            val w = this.size.width
            val h = this.size.height
            checkPath.reset()
            checkPath.moveTo(w * 0.28f, h * 0.52f)
            checkPath.lineTo(w * 0.44f, h * 0.68f)
            checkPath.lineTo(w * 0.74f, h * 0.35f)
            measure.setPath(checkPath, false)
            segmentPath.reset()
            measure.getSegment(0f, measure.length * progress, segmentPath, true)
            drawPath(
                path = segmentPath,
                color = color,
                style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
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
    val enabled = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, tokens.motionScale)
    val t by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(0.68f, 520f, !enabled, tokens.motionScale),
        label = "play_pause_morph",
    )
    val leftShape = remember { Path() }
    val rightShape = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val padX = w * 0.22f
        val top = h * 0.18f
        val bot = h * 0.82f
        val midY = h * 0.5f

        leftShape.reset()
        leftShape.moveTo(padX, top)
        leftShape.lineTo(lerp(w * 0.54f, w * 0.42f, t), lerp(h * 0.34f, top, t))
        leftShape.lineTo(lerp(w * 0.54f, w * 0.42f, t), lerp(h * 0.66f, bot, t))
        leftShape.lineTo(padX, bot)
        leftShape.close()

        rightShape.reset()
        rightShape.moveTo(lerp(w * 0.52f, w * 0.58f, t), lerp(h * 0.33f, top, t))
        rightShape.lineTo(lerp(w * 0.82f, w * 0.78f, t), lerp(midY, top, t))
        rightShape.lineTo(lerp(w * 0.82f, w * 0.78f, t), lerp(midY, bot, t))
        rightShape.lineTo(lerp(w * 0.52f, w * 0.58f, t), lerp(h * 0.67f, bot, t))
        rightShape.close()

        drawPath(leftShape, color = color)
        drawPath(rightShape, color = color)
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
    val enabled = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, tokens.motionScale)
    val rot by animateFloatAsState(
        targetValue = if (isClose) 45f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(0.62f, 560f, !enabled, tokens.motionScale),
        label = "add_close_morph",
    )
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension * 0.11f
        val half = this.size.minDimension * 0.32f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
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
    val enabled = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, tokens.motionScale)
    val drawProgress = remember { Animatable(0f) }
    val spinDeg = if (state == SubmitGlyphState.LOADING && enabled) {
        val inf = rememberInfiniteTransition(label = "submit_glyph_spin")
        val deg by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = HabitatPageTransitions.infiniteSpinSpec(880, tokens.motionScale),
            label = "submit_glyph_angle",
        )
        deg
    } else 0f

    LaunchedEffect(state, enabled) {
        if (state == SubmitGlyphState.SUCCESS || state == SubmitGlyphState.FAILURE) {
            if (enabled) {
                drawProgress.snapTo(0f)
                drawProgress.animateTo(1f, HabitatPageTransitions.floatSpec(280, false, tokens.motionScale))
            } else {
                drawProgress.snapTo(1f)
            }
        } else {
            drawProgress.snapTo(0f)
        }
    }

    val glyphPath = remember { Path() }
    val segment = remember { Path() }
    val measure = remember { PathMeasure() }

    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.11f
        val inset = strokePx
        val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
        val tint = if (state == SubmitGlyphState.FAILURE) errorColor else color
        when (state) {
            SubmitGlyphState.IDLE -> {
                drawCircle(
                    color = tint.copy(alpha = 0.65f),
                    radius = arcSize.minDimension / 2f,
                    style = Stroke(strokePx),
                )
            }
            SubmitGlyphState.LOADING -> {
                drawCircle(
                    color = tint.copy(alpha = 0.2f),
                    radius = arcSize.minDimension / 2f,
                    style = Stroke(strokePx),
                )
                drawArc(
                    color = tint,
                    startAngle = spinDeg - 90f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
            }
            SubmitGlyphState.SUCCESS -> {
                drawCircle(color = tint.copy(alpha = 0.16f), radius = arcSize.minDimension / 2f)
                drawCircle(color = tint, radius = arcSize.minDimension / 2f, style = Stroke(strokePx))
                val w = this.size.width; val h = this.size.height
                glyphPath.reset()
                glyphPath.moveTo(w * 0.28f, h * 0.52f)
                glyphPath.lineTo(w * 0.44f, h * 0.68f)
                glyphPath.lineTo(w * 0.74f, h * 0.35f)
                measure.setPath(glyphPath, false)
                segment.reset()
                measure.getSegment(0f, measure.length * drawProgress.value, segment, true)
                drawPath(segment, color = tint, style = Stroke(strokePx * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            SubmitGlyphState.FAILURE -> {
                drawCircle(color = tint.copy(alpha = 0.14f), radius = arcSize.minDimension / 2f)
                drawCircle(color = tint, radius = arcSize.minDimension / 2f, style = Stroke(strokePx))
                val p = drawProgress.value
                val cx = this.size.width / 2f; val cy = this.size.height / 2f
                val r = this.size.minDimension * 0.22f * p.coerceAtLeast(0.05f)
                drawLine(tint, Offset(cx - r, cy - r), Offset(cx + r, cy + r), strokePx, cap = StrokeCap.Round)
                drawLine(tint, Offset(cx + r, cy - r), Offset(cx - r, cy + r), strokePx, cap = StrokeCap.Round)
            }
        }
    }
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
