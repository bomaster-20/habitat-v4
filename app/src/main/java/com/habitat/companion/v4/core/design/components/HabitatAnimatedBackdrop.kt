package com.habitat.companion.v4.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lag-free OLED-safe ambient backdrop blending BOTH Corner Mesh Glow AND Drifting Aurora.
 * - Reads driftPhase ONLY inside Canvas onDraw (zero recomposition of content()!)
 * - Precomputes unit-radius Brushes via withTransform (zero allocations per frame!)
 * - Automatically pauses on ON_STOP and resumes on ON_START.
 */
@Composable
fun HabitatAnimatedBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val driftState = remember { mutableFloatStateOf(0.35f) }

    val meshOn = tokens.cornerMeshEnabled && tokens.cornerMeshIntensity > 0.02f
    val auroraOn = tokens.auroraEnabled && tokens.auroraIntensity > 0.02f
    val anyActive = meshOn || auroraOn
    val shouldAnimate = anyActive && !reduced

    LaunchedEffect(lifecycleOwner, shouldAnimate, tokens.auroraSpeed) {
        if (!shouldAnimate) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                        val speed = 0.24f * tokens.auroraSpeed.coerceIn(0.25f, 2.0f)
                        driftState.floatValue = (driftState.floatValue + dt * speed) % (2f * PI.toFloat())
                    }
                    last = now
                }
            }
        }
    }

    val baseMode = when {
        tokens.isAmoled -> HabitatBaseMode.AMOLED_DARK
        tokens.isDark -> HabitatBaseMode.DARK
        else -> HabitatBaseMode.LIGHT
    }
    val (gradA, gradB) = remember(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark) {
        HabitatPalette.gradientPair(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark)
    }
    val baseBg = MaterialTheme.colorScheme.background

    // Precompute unit radial & linear brushes once per color/intensity change (zero per-frame allocs).
    val meshAlphaTop = (if (tokens.isAmoled) 0.58f else 0.64f) * tokens.cornerMeshIntensity.coerceIn(0f, 1f)
    val meshAlphaBot = (if (tokens.isAmoled) 0.46f else 0.52f) * tokens.cornerMeshIntensity.coerceIn(0f, 1f)
    val auroraAlpha = (if (tokens.isAmoled) 0.42f else 0.48f) * tokens.auroraIntensity.coerceIn(0f, 1f)

    val unitMeshTop = remember(gradA, meshAlphaTop) {
        Brush.radialGradient(
            colors = listOf(gradA.copy(alpha = meshAlphaTop), Color.Transparent),
            center = Offset.Zero,
            radius = 1f,
        )
    }
    val unitMeshBot = remember(gradB, meshAlphaBot) {
        Brush.radialGradient(
            colors = listOf(gradB.copy(alpha = meshAlphaBot), Color.Transparent),
            center = Offset.Zero,
            radius = 1f,
        )
    }
    val auroraBrush = remember(gradA, gradB, auroraAlpha) {
        Brush.linearGradient(
            colors = listOf(
                gradA.copy(alpha = auroraAlpha),
                Color.Transparent,
                gradB.copy(alpha = auroraAlpha * 0.9f),
            ),
            start = Offset(0f, 0f),
            end = Offset(1000f, 1000f),
        )
    }

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        if (anyActive) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = driftState.floatValue
                val w = size.width
                val h = size.height
                val r = size.maxDimension * 0.72f
                if (meshOn) {
                    val tx = w * (0.14f + 0.14f * sin(p))
                    val ty = h * (0.08f + 0.08f * cos(p * 0.9f))
                    withTransform({
                        translate(left = tx, top = ty)
                        scale(scaleX = r, scaleY = r, pivot = Offset.Zero)
                    }) {
                        drawCircle(brush = unitMeshTop, radius = 1f, center = Offset.Zero)
                    }
                    val bx = w * (0.86f - 0.14f * cos(p * 0.8f))
                    val by = h * (0.88f - 0.10f * sin(p))
                    withTransform({
                        translate(left = bx, top = by)
                        scale(scaleX = r * 0.92f, scaleY = r * 0.92f, pivot = Offset.Zero)
                    }) {
                        drawCircle(brush = unitMeshBot, radius = 1f, center = Offset.Zero)
                    }
                }
                if (auroraOn) {
                    val sx = w / 1000f
                    val sy = h / 1000f
                    val driftX = sin(p * 0.7f) * w * 0.18f
                    val driftY = cos(p * 0.6f) * h * 0.14f
                    withTransform({
                        translate(left = driftX, top = driftY)
                        scale(scaleX = sx * 1.25f, scaleY = sy * 1.25f, pivot = Offset(500f, 500f))
                    }) {
                        drawRect(brush = auroraBrush, size = androidx.compose.ui.geometry.Size(1000f, 1000f))
                    }
                }
            }
        }
        HabitatSeasonalCorners()
        content()
    }
}
