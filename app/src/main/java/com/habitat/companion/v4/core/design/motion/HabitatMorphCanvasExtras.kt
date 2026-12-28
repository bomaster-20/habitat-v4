package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tan

/**
 * Geometric Canvas morphs (zero allocations in onDraw):
 * - Camera Flip (dual curved arrows spin 180deg w/ perspective scaleX + skewX)
 * - Lock <-> Unlock (shackle lifts & pivots with mechanical skew)
 * - Expand Chevron (^ <-> v) with horizontal shear
 */
@Composable
fun HabitatCameraFlipGlyph(
    flipTrigger: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val spin = remember { Animatable(0f) }

    LaunchedEffect(flipTrigger, enabled) {
        if (flipTrigger > 0 && enabled) {
            spin.snapTo(0f)
            spin.animateTo(1f, HabitatPageTransitions.floatSpec(tokens.iconMorphCurve.durationMs + 80, false, tokens.motionScale))
            spin.snapTo(0f)
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val p = spin.value
        val wave = sin(p * PI.toFloat())
        val m = this.size.minDimension
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val stroke = m * 0.095f
        val r = m * 0.30f * (1f + wave * 0.14f)
        val deg = p * 180f
        val perspX = (1f - wave * 0.42f).coerceAtLeast(0.45f)
        val skewX = if (enabled) tan(wave * 11f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(cx, cy)
            if (abs(skewX) > 0.001f) nc.skew(skewX, 0f)
            nc.scale(perspX, 1f)
            nc.rotate(deg)
            nc.translate(-cx, -cy)
            drawArc(color, -155f, 125f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, 25f, 125f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(stroke, cap = StrokeCap.Round))
            drawLine(color, Offset(cx + r * 0.86f, cy - r * 0.5f), Offset(cx + r * 0.86f, cy - r * 0.92f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + r * 0.86f, cy - r * 0.5f), Offset(cx + r * 0.44f, cy - r * 0.5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx - r * 0.86f, cy + r * 0.5f), Offset(cx - r * 0.86f, cy + r * 0.92f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx - r * 0.86f, cy + r * 0.5f), Offset(cx - r * 0.44f, cy + r * 0.5f), stroke, StrokeCap.Round)
            drawCircle(color.copy(alpha = 0.25f + wave * 0.55f), m * (0.09f + wave * 0.05f), Offset(cx, cy))
            nc.restoreToCount(save)
        }
    }
}

@Composable
fun HabitatLockMorphGlyph(
    locked: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val openT by animateFloatAsState(
        targetValue = if (locked) 0f else 1f,
        animationSpec = HabitatPageTransitions.springSpec(tokens.iconMorphCurve.damping, tokens.iconMorphCurve.stiffness, !enabled, tokens.motionScale),
        label = "lock_shackle_morph",
    )
    Canvas(modifier = modifier.size(size)) {
        val m = this.size.minDimension
        val cx = this.size.width / 2f
        val stroke = m * 0.095f
        val bodyW = m * 0.58f
        val bodyH = m * 0.42f
        val bodyTop = m * 0.44f
        val skewX = if (enabled) tan(sin(openT * PI.toFloat()) * 10f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(cx, m / 2f)
            if (abs(skewX) > 0.001f) nc.skew(skewX, 0f)
            nc.translate(-cx, -m / 2f)
            val shackleLift = openT * m * 0.14f
            val shackleR = m * 0.18f
            drawArc(color, 180f, 180f, false, Offset(cx - shackleR, bodyTop - shackleR * 1.45f - shackleLift), Size(shackleR * 2f, shackleR * 2f), style = Stroke(stroke, cap = StrokeCap.Round))
            drawLine(color, Offset(cx - shackleR, bodyTop - shackleR * 0.45f - shackleLift), Offset(cx - shackleR, bodyTop + stroke * 0.2f), stroke, StrokeCap.Round)
            if (openT < 0.7f) {
                drawLine(color, Offset(cx + shackleR, bodyTop - shackleR * 0.45f - shackleLift), Offset(cx + shackleR, bodyTop + stroke * 0.2f), stroke, StrokeCap.Round)
            }
            drawRoundRect(color.copy(alpha = if (locked) 0.22f else 0.08f), Offset(cx - bodyW / 2f, bodyTop), Size(bodyW, bodyH), CornerRadius(m * 0.12f, m * 0.12f))
            drawRoundRect(color, Offset(cx - bodyW / 2f, bodyTop), Size(bodyW, bodyH), CornerRadius(m * 0.12f, m * 0.12f), style = Stroke(stroke))
            drawCircle(color, m * 0.06f, Offset(cx, bodyTop + bodyH * 0.5f))
            nc.restoreToCount(save)
        }
    }
}

@Composable
fun HabitatChevronMorphGlyph(
    expanded: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val rot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(tokens.iconMorphCurve.damping, tokens.iconMorphCurve.stiffness, !enabled, tokens.motionScale),
        label = "chevron_morph_rot",
    )
    Canvas(modifier = modifier.size(size)) {
        val m = this.size.minDimension
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val stroke = m * 0.105f
        val frac = (rot / 180f).coerceIn(0f, 1f)
        val shear = if (enabled) tan(sin(frac * PI.toFloat()) * 14f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f
        val squashX = 1f - sin(frac * PI.toFloat()) * 0.18f
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(cx, cy)
            if (abs(shear) > 0.001f) nc.skew(shear, 0f)
            nc.scale(squashX, 1f)
            nc.rotate(rot)
            nc.translate(-cx, -cy)
            drawLine(color, Offset(cx - m * 0.24f, cy - m * 0.10f), Offset(cx, cy + m * 0.14f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx, cy + m * 0.14f), Offset(cx + m * 0.24f, cy - m * 0.10f), stroke, StrokeCap.Round)
            nc.restoreToCount(save)
        }
    }
}
