package com.habitat.companion.v4.core.design.yap

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.design.expressive.HabitatMorphShapeKind
import com.habitat.companion.v4.core.design.expressive.ShapeMorphCache
import com.habitat.companion.v4.core.design.motion.HabitatExpressiveMotion
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.sin

/**
 * Shared Voice Yap liquid orb backed by precomputed [ShapeMorphCache] (zero onDraw polygon allocs).
 * Morphs cleanly from COOKIE_7 when idle into SUNBURST_8 scaled with live RMS level when listening.
 */
@Composable
fun HabitatVoiceYapOrb(
    listening: Boolean,
    rmsNormalized: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReducedMotion.current
    val cache = remember { ShapeMorphCache() }
    val morphProgress by animateFloatAsState(
        targetValue = if (listening) (0.35f + rmsNormalized * 0.65f).coerceIn(0f, 1f) else 0f,
        animationSpec = HabitatExpressiveMotion.spatialFast(),
        label = "yap_orb_morph",
    )
    val orbColor = if (listening) cs.primary else cs.primaryContainer
    val ringColor = cs.primary.copy(alpha = if (listening) 0.28f else 0.14f)

    Box(
        modifier = modifier
            .size(92.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("yap_mic_orb"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(92.dp)) {
            if (!reduced && listening) {
                drawCircle(color = ringColor, radius = size.minDimension * (0.46f + rmsNormalized * 0.04f))
            }
            val path = cache.toFittedPath(
                from = HabitatMorphShapeKind.COOKIE_7,
                to = HabitatMorphShapeKind.SUNBURST_8,
                progress = if (reduced) 0f else morphProgress,
                width = size.width,
                height = size.height,
            )
            drawPath(path = path, color = orbColor)
        }
        Icon(
            imageVector = if (listening) Icons.Filled.Stop else Icons.Outlined.Mic,
            contentDescription = if (listening) "Stop listening" else "Start listening",
            tint = if (listening) cs.onPrimary else cs.onPrimaryContainer,
            modifier = Modifier.size(30.dp),
        )
    }
}

/** Zero-allocation live RMS waveform bar strip for Voice Yap feedback. */
@Composable
fun HabitatVoiceWaveformStrip(
    listening: Boolean,
    rmsNormalized: Float,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val amp = if (listening) rmsNormalized.coerceIn(0.12f, 1f) else 0.06f
    Canvas(modifier = modifier.fillMaxWidth().height(28.dp)) {
        val barCount = 24
        val stepX = size.width / barCount
        val centerY = size.height * 0.5f
        val barStroke = (stepX * 0.36f).coerceAtLeast(3f)
        for (i in 0 until barCount) {
            val phase = i * 0.55f + amp * 5.2f
            val wave = (0.35f + 0.65f * kotlin.math.abs(sin(phase))) * amp
            val halfH = (size.height * 0.44f * wave).coerceAtLeast(2.5f)
            val x = stepX * i + stepX * 0.5f
            drawLine(
                color = if (listening) cs.primary else cs.outlineVariant,
                start = Offset(x, centerY - halfH),
                end = Offset(x, centerY + halfH),
                strokeWidth = barStroke,
                cap = StrokeCap.Round,
            )
        }
    }
}
