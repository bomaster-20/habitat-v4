package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import kotlin.math.roundToInt

/**
 * Unified linear progress component honoring the user's selected HabitatProgressStyle.
 * Used across Today hero/earn caps, Bum Time caps, Task subtasks, Integration probe sweep,
 * Voice Yap RMS bar, and the 30s Friction Countdown.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitatProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    styleOverride: HabitatProgressStyle? = null,
    height: Dp = 8.dp,
    segments: Int = 8,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val p = progress.coerceIn(0f, 1f)
    val style = styleOverride ?: tokens.progressStyle

    when (style) {
        HabitatProgressStyle.WAVY_EXPRESSIVE -> {
            LinearWavyProgressIndicator(
                progress = { p },
                modifier = modifier.fillMaxWidth().height(height.coerceAtLeast(8.dp)),
                color = color,
                trackColor = trackColor,
                amplitude = { if (reduced || p <= 0.01f || p >= 0.99f) 0f else 0.7f },
            )
        }
        HabitatProgressStyle.PILL_SOLID -> {
            Box(
                modifier = modifier.fillMaxWidth().height(height).clip(CircleShape).background(trackColor),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(p).height(height).clip(CircleShape).background(color),
                )
            }
        }
        HabitatProgressStyle.SEGMENTED_TICK -> {
            val safeSeg = segments.coerceIn(4, 16)
            val gapPx = 3.dp
            Canvas(modifier = modifier.fillMaxWidth().height(height)) {
                val gap = gapPx.toPx()
                val segW = ((size.width - gap * (safeSeg - 1)) / safeSeg).coerceAtLeast(2f)
                val lit = (p * safeSeg).roundToInt()
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                for (i in 0 until safeSeg) {
                    drawRoundRect(
                        color = if (i < lit) color else trackColor,
                        topLeft = Offset(i * (segW + gap), 0f),
                        size = Size(segW, size.height),
                        cornerRadius = radius,
                    )
                }
            }
        }
        HabitatProgressStyle.SLIM_HAIRLINE -> {
            val slim = 3.dp
            Box(
                modifier = modifier.fillMaxWidth().height(height),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(slim).clip(CircleShape).background(trackColor))
                Box(modifier = Modifier.fillMaxWidth(p).height(slim).clip(CircleShape).background(color))
            }
        }
        HabitatProgressStyle.GLOW_ENERGY -> {
            val glowColor = color.copy(alpha = 0.28f)
            Canvas(modifier = modifier.fillMaxWidth().height(height.coerceAtLeast(8.dp))) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackColor, size = size, cornerRadius = r)
                val fillW = (size.width * p).coerceAtLeast(if (p > 0f) size.height else 0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = glowColor,
                        topLeft = Offset(0f, -2f),
                        size = Size(fillW, size.height + 4f),
                        cornerRadius = r,
                    )
                    drawRoundRect(
                        color = color,
                        size = Size(fillW, size.height),
                        cornerRadius = r,
                    )
                }
            }
        }
        HabitatProgressStyle.STEPPED_DOTS -> {
            val safeSeg = segments.coerceIn(5, 12)
            val lit = (p * safeSeg).roundToInt()
            Row(
                modifier = modifier.fillMaxWidth().height(height),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until safeSeg) {
                    val active = i < lit
                    Box(
                        modifier = Modifier
                            .size(if (active) height else height * 0.7f)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(if (active) color else trackColor),
                    )
                }
            }
        }
    }
}

/** Indeterminate linear sweep obeying the user's progress style (used in Integration probe sweep). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitatIndeterminateBar(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val tokens = LocalHabitatDesignTokens.current
    if (tokens.progressStyle == HabitatProgressStyle.WAVY_EXPRESSIVE) {
        LinearWavyProgressIndicator(
            modifier = modifier.fillMaxWidth().height(8.dp),
            color = color,
            trackColor = trackColor,
        )
    } else {
        androidx.compose.material3.LinearProgressIndicator(
            modifier = modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = color,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
        )
    }
}

/** Circular progress component using M3E wavy indicator when WAVY_EXPRESSIVE is active. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HabitatCircularProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    styleOverride: HabitatProgressStyle? = null,
) {
    val tokens = LocalHabitatDesignTokens.current
    val style = styleOverride ?: tokens.progressStyle
    val p = progress.coerceIn(0f, 1f)
    if (style == HabitatProgressStyle.WAVY_EXPRESSIVE) {
        CircularWavyProgressIndicator(
            progress = { p },
            modifier = modifier,
            color = color,
            trackColor = trackColor,
        )
    } else {
        CircularProgressIndicator(
            progress = { p },
            modifier = modifier,
            color = color,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
        )
    }
}
