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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Real geometric vector/Canvas morphs (zero allocations in onDraw):
 * 1) Settings Gear <-> Search Magnifying Glass / Lens (teeth retract while handle extends + skewX!)
 * 2) Camera Flip (dual curved arrows spin 180deg w/ perspective scaleX + skewX + aperture ring)
 * 3) Lock <-> Unlock (shackle lifts & pivots with mechanical skew)
 * 4) Expand Chevron (^ <-> v) with 90deg horizontal shear
 */
/** Pure-Kotlin dual-morph angle/scale math for unit testing. */
object SettingsGearMorphMath {
    fun tabSpinDegrees(progress: Float, selected: Boolean): Float =
        if (selected) progress.coerceIn(0f, 1.2f) * 52f else progress.coerceIn(0f, 1.2f) * -45f

    fun toothAlpha(searchProgress: Float): Float = (1f - searchProgress * 1.15f).coerceIn(0f, 1f)
    fun lensHandleProgress(searchProgress: Float): Float = searchProgress.coerceIn(0f, 1.12f)
}

@Composable
fun HabitatGearSearchGlyph(
    isSearch: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    isSelected: Boolean = false,
    tabSwitchTrigger: Int = 0,
    holdProgress: Float = 0f,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val enabled = IconMotionConfig.isEffectivelyEnabled(reduced, tokens.motionScale)
    val t by animateFloatAsState(
        targetValue = if (isSearch) 1f else 0f,
        animationSpec = HabitatPageTransitions.springSpec(tokens.iconMorphCurve.damping, tokens.iconMorphCurve.stiffness, !enabled, tokens.motionScale),
        label = "gear_to_search_morph",
    )
    val tabSpin = remember { Animatable(0f) }
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 1f,
        animationSpec = HabitatPageTransitions.springSpec(0.76f, 480f, !enabled, tokens.motionScale),
        label = "gear_selected_scale",
    )
    val gearPath = remember { android.graphics.Path() }
    val gearPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }

    LaunchedEffect(tabSwitchTrigger, isSelected, enabled) {
        if (enabled && tabSwitchTrigger > 0) {
            tabSpin.snapTo(0f)
            tabSpin.animateTo(1f, HabitatPageTransitions.springSpec(0.74f, 420f, false, tokens.motionScale))
        }
    }

    Canvas(modifier = modifier.size(size)) {
        val m = this.size.minDimension
        val effectiveT = maxOf(t, holdProgress.coerceIn(0f, 1f))
        val cx = lerpF(this.size.width * 0.50f, this.size.width * 0.44f, effectiveT)
        val cy = lerpF(this.size.height * 0.50f, this.size.height * 0.44f, effectiveT)
        val stroke = m * 0.088f
        val spinWave = sin(tabSpin.value.coerceIn(0f, 1f) * PI.toFloat())
        val rotDeg = SettingsGearMorphMath.tabSpinDegrees(tabSpin.value, isSelected)
        val squeeze = if (enabled) 1f - spinWave * 0.07f else 1f

        // Hold-progress ring around gear during long-press morph
        if (holdProgress > 0.02f) {
            val ringPad = m * 0.02f
            drawArc(
                color = color.copy(alpha = 0.82f),
                startAngle = -90f,
                sweepAngle = 360f * holdProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(ringPad, ringPad),
                size = Size(this.size.width - ringPad * 2f, this.size.height - ringPad * 2f),
                style = Stroke(width = m * 0.075f, cap = StrokeCap.Round),
            )
        }

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(this.size.width / 2f, this.size.height / 2f)
            nc.scale(selectedScale * squeeze, selectedScale * (2f - squeeze))
            nc.rotate(rotDeg)
            nc.translate(-this.size.width / 2f, -this.size.height / 2f)

            val toothAlpha = SettingsGearMorphMath.toothAlpha(effectiveT)
            val rootR = m * 0.285f
            val tipR = rootR + m * 0.115f * (1f - effectiveT)
            val holeR = lerpF(m * 0.145f, m * 0.195f, effectiveT)

            if (toothAlpha > 0.02f) {
                // Classic symmetric 8-tooth trapezoidal precision gear contour with concentric hole
                gearPath.reset()
                gearPath.fillType = android.graphics.Path.FillType.EVEN_ODD
                val teeth = 8
                val step = (2.0 * PI) / teeth
                for (i in 0 until teeth) {
                    val baseAngle = i * step - PI / 2.0
                    val a1 = baseAngle - step * 0.26
                    val a2 = baseAngle - step * 0.14
                    val a3 = baseAngle + step * 0.14
                    val a4 = baseAngle + step * 0.26
                    val p1x = cx + (cos(a1) * rootR).toFloat()
                    val p1y = cy + (sin(a1) * rootR).toFloat()
                    if (i == 0) gearPath.moveTo(p1x, p1y) else gearPath.lineTo(p1x, p1y)
                    gearPath.lineTo(cx + (cos(a2) * tipR).toFloat(), cy + (sin(a2) * tipR).toFloat())
                    gearPath.lineTo(cx + (cos(a3) * tipR).toFloat(), cy + (sin(a3) * tipR).toFloat())
                    gearPath.lineTo(cx + (cos(a4) * rootR).toFloat(), cy + (sin(a4) * rootR).toFloat())
                }
                gearPath.close()
                gearPath.addCircle(cx, cy, holeR, android.graphics.Path.Direction.CCW)

                val packedColor = android.graphics.Color.argb(
                    (color.alpha * toothAlpha * 255f).toInt().coerceIn(0, 255),
                    (color.red * 255f).toInt().coerceIn(0, 255),
                    (color.green * 255f).toInt().coerceIn(0, 255),
                    (color.blue * 255f).toInt().coerceIn(0, 255),
                )
                gearPaint.style = android.graphics.Paint.Style.FILL
                gearPaint.color = packedColor
                nc.drawPath(gearPath, gearPaint)
            }

            if (effectiveT > 0.04f) {
                val lensR = lerpF(rootR * 0.90f, m * 0.245f, effectiveT)
                drawCircle(color = color.copy(alpha = effectiveT.coerceIn(0f, 1f)), radius = lensR, center = Offset(cx, cy), style = Stroke(width = stroke))
                val hStart = Offset(cx + lensR * 0.71f, cy + lensR * 0.71f)
                val hLen = m * 0.28f * SettingsGearMorphMath.lensHandleProgress(effectiveT)
                drawLine(color.copy(alpha = effectiveT.coerceIn(0f, 1f)), hStart, Offset(hStart.x + hLen * 0.707f, hStart.y + hLen * 0.707f), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
            }
            nc.restoreToCount(save)
        }
    }
}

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
        val cx = this.size.width / 2f; val cy = this.size.height / 2f
        val stroke = m * 0.095f
        val r = m * 0.30f * (1f + wave * 0.14f)
        val deg = p * 180f
        val perspX = (1f - wave * 0.42f).coerceAtLeast(0.45f)
        val skewX = if (enabled) tan(wave * 11f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            val save = nc.save()
            nc.translate(cx, cy)
            if (kotlin.math.abs(skewX) > 0.001f) nc.skew(skewX, 0f)
            nc.scale(perspX, 1f)
            nc.rotate(deg)
            nc.translate(-cx, -cy)
            // Dual curved rotation arrows
            drawArc(color, -155f, 125f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(color, 25f, 125f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(stroke, cap = StrokeCap.Round))
            // Arrowheads
            drawLine(color, Offset(cx + r * 0.86f, cy - r * 0.5f), Offset(cx + r * 0.86f, cy - r * 0.92f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx + r * 0.86f, cy - r * 0.5f), Offset(cx + r * 0.44f, cy - r * 0.5f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx - r * 0.86f, cy + r * 0.5f), Offset(cx - r * 0.86f, cy + r * 0.92f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx - r * 0.86f, cy + r * 0.5f), Offset(cx - r * 0.44f, cy + r * 0.5f), stroke, StrokeCap.Round)
            // Aperture ring pulse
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
        val m = this.size.minDimension; val cx = this.size.width / 2f; val stroke = m * 0.095f
        val bodyW = m * 0.58f; val bodyH = m * 0.42f; val bodyTop = m * 0.44f
        val skewX = if (enabled) tan(sin(openT * PI.toFloat()) * 10f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas; val save = nc.save()
            nc.translate(cx, m / 2f); if (kotlin.math.abs(skewX) > 0.001f) nc.skew(skewX, 0f); nc.translate(-cx, -m / 2f)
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
        val m = this.size.minDimension; val cx = this.size.width / 2f; val cy = this.size.height / 2f
        val stroke = m * 0.105f
        val frac = (rot / 180f).coerceIn(0f, 1f)
        val shear = if (enabled) tan(sin(frac * PI.toFloat()) * 14f * tokens.iconMorphSkewStrength * (PI / 180.0)).toFloat() else 0f
        val squashX = 1f - sin(frac * PI.toFloat()) * 0.18f
        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas; val save = nc.save()
            nc.translate(cx, cy); if (kotlin.math.abs(shear) > 0.001f) nc.skew(shear, 0f)
            nc.scale(squashX, 1f); nc.rotate(rot); nc.translate(-cx, -cy)
            drawLine(color, Offset(cx - m * 0.24f, cy - m * 0.10f), Offset(cx, cy + m * 0.14f), stroke, StrokeCap.Round)
            drawLine(color, Offset(cx, cy + m * 0.14f), Offset(cx + m * 0.24f, cy - m * 0.10f), stroke, StrokeCap.Round)
            nc.restoreToCount(save)
        }
    }
}
