package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.min

/**
 * Expressive 240° open-bottom arc gauge.
 * Zero allocations inside onDraw: Stroke objects are precomputed with remember.
 */
@Composable
fun HabitatArcGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    strokeWidth: Dp = 12.dp,
    useErrorTint: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduced = LocalReducedMotion.current
    val target = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = target,
        animationSpec = HabitatExpressiveMotion.spatialStandard(),
        label = "arc_gauge_progress",
    )
    val drawnProgress = if (reduced) target else animatedProgress

    val density = LocalDensity.current
    val strokePx = with(density) { strokeWidth.toPx() }
    val trackStroke = remember(strokePx) {
        Stroke(width = strokePx, cap = StrokeCap.Round)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = if (useErrorTint) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.primary
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val diameter = min(this.size.width, this.size.height) - strokePx
            val topLeft = Offset(
                x = (this.size.width - diameter) / 2f,
                y = (this.size.height - diameter) / 2f,
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = START_ANGLE,
                sweepAngle = SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = trackStroke,
            )

            val sweep = SWEEP_ANGLE * drawnProgress
            if (sweep > 0.5f) {
                drawArc(
                    color = activeColor,
                    startAngle = START_ANGLE,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = trackStroke,
                )
            }
        }
        content()
    }
}

private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f
