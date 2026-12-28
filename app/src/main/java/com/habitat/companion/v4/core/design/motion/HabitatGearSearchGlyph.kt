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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withTranslation
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Pure-Kotlin dual-morph angle/scale math for unit testing. */
object SettingsGearMorphMath {
    const val PURE_MORPH_DURATION_MS = 800

    fun tabSpinDegrees(progress: Float, selected: Boolean): Float =
        if (selected) progress.coerceIn(0f, 1.2f) * 52f else progress.coerceIn(0f, 1.2f) * -45f

    fun toothAlpha(searchProgress: Float): Float = (1f - searchProgress * 1.15f).coerceIn(0f, 1f)
    fun lensHandleProgress(searchProgress: Float): Float = searchProgress.coerceIn(0f, 1.12f)
    fun effectiveProgress(animatedT: Float, holdProgress: Float): Float =
        maxOf(animatedT.coerceIn(0f, 1f), holdProgress.coerceIn(0f, 1f))
}

/**
 * Pure 8-tooth trapezoidal precision gear <-> magnifying glass morph (Part B #10):
 * - ZERO competing outer progress circle!
 * - Teeth smoothly retract while the lens ring & handle extend over ~800ms synced 1:1 with holdProgress.
 * - Zero allocations inside onDraw (Path + Paint remembered).
 */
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
        animationSpec = HabitatPageTransitions.floatSpec(
            SettingsGearMorphMath.PURE_MORPH_DURATION_MS,
            !enabled,
            tokens.motionScale,
        ),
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
        val effectiveT = SettingsGearMorphMath.effectiveProgress(t, holdProgress)
        val cx = lerpF(this.size.width * 0.50f, this.size.width * 0.44f, effectiveT)
        val cy = lerpF(this.size.height * 0.50f, this.size.height * 0.44f, effectiveT)
        val stroke = m * 0.088f
        val spinWave = sin(tabSpin.value.coerceIn(0f, 1f) * PI.toFloat())
        val rotDeg = SettingsGearMorphMath.tabSpinDegrees(tabSpin.value, isSelected) + effectiveT * 45f
        val squeeze = if (enabled) 1f - spinWave * 0.07f else 1f

        drawIntoCanvas { canvas ->
            val nc = canvas.nativeCanvas
            nc.withTranslation(this.size.width / 2f, this.size.height / 2f) {
                scale(selectedScale * squeeze, selectedScale * (2f - squeeze))
                rotate(rotDeg)
                translate(-this@Canvas.size.width / 2f, -this@Canvas.size.height / 2f)

            val toothAlpha = SettingsGearMorphMath.toothAlpha(effectiveT)
            val rootR = m * 0.285f
            val tipR = rootR + m * 0.125f * (1f - effectiveT)
            val holeR = lerpF(m * 0.145f, m * 0.195f, effectiveT)

            if (toothAlpha > 0.02f) {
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
                drawCircle(
                    color = color.copy(alpha = effectiveT.coerceIn(0f, 1f)),
                    radius = lensR,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
                val hStart = Offset(cx + lensR * 0.71f, cy + lensR * 0.71f)
                val hLen = m * 0.28f * SettingsGearMorphMath.lensHandleProgress(effectiveT)
                drawLine(
                    color = color.copy(alpha = effectiveT.coerceIn(0f, 1f)),
                    start = hStart,
                    end = Offset(hStart.x + hLen * 0.707f, hStart.y + hLen * 0.707f),
                    strokeWidth = stroke * 1.25f,
                    cap = StrokeCap.Round,
                )
            }
            }
        }
    }
}
