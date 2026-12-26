package com.habitat.companion.v4.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Interactive HSV seed color wheel using HabitatPalette.HueWheelColors (zero raw Color calls). */
@Composable
internal fun HsvColorWheel(
    seedHex: String,
    enabled: Boolean,
    onPickHex: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueBrush = remember { Brush.sweepGradient(HabitatPalette.HueWheelColors) }
    val hsv = remember(seedHex) {
        HabitatSeedPaletteGenerator.parseHex(seedHex)?.let(HabitatSeedPaletteGenerator::rgbToHsv)
            ?: floatArrayOf(140f, 0.4f, 0.8f)
    }
    val indicatorColor = MaterialTheme.colorScheme.onSurface
    val ringColor = MaterialTheme.colorScheme.outlineVariant

    fun handlePoint(pos: Offset, sizePx: Float) {
        if (!enabled || sizePx <= 0f) return
        val r = sizePx / 2f
        val dx = pos.x - r
        val dy = pos.y - r
        val dist = (hypot(dx, dy) / r).coerceIn(0.15f, 0.95f)
        val angleDeg = ((atan2(dy, dx) * 180.0 / PI).toFloat() + 360f) % 360f
        onPickHex(HabitatSeedPaletteGenerator.formatHex(HabitatSeedPaletteGenerator.hsvToRgb(angleDeg, dist, 0.86f)))
    }

    Canvas(
        modifier = modifier
            .clip(CircleShape)
            .border(1.dp, ringColor, CircleShape)
            .pointerInput(enabled) {
                detectTapGestures { pos -> handlePoint(pos, size.width.toFloat()) }
            }
            .pointerInput(enabled) {
                detectDragGestures { change, _ ->
                    change.consume()
                    handlePoint(change.position, size.width.toFloat())
                }
            },
    ) {
        val r = size.minDimension / 2f
        drawCircle(brush = hueBrush, radius = r, center = center)
        val rad = hsv[0] * (PI.toFloat() / 180f)
        val d = hsv[1].coerceIn(0.15f, 0.92f) * r
        val dotCenter = Offset(center.x + cos(rad) * d, center.y + sin(rad) * d)
        drawCircle(color = HabitatPalette.swatchForHex(seedHex), radius = 8.dp.toPx(), center = dotCenter)
        drawCircle(color = indicatorColor, radius = 8.dp.toPx(), center = dotCenter, style = Stroke(width = 2.dp.toPx()))
    }
}
