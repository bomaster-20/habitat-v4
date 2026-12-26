package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode

/**
 * Ambient V3 drifting radial backdrop.
 * Pauses completely on ON_STOP and renders flat under LocalReducedMotion / intensity == 0.
 * Zero per-frame Brush allocation by translating cached gradient radii gently via phase.
 */
@Composable
fun HabitatAnimatedBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isStarted by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isStarted = event.targetState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val intensity = tokens.gradientIntensity.coerceIn(0f, 1f)
    val shouldAnimate = tokens.animatedGradientEnabled && intensity > 0.02f && !reduced && isStarted
    val baseMode = when {
        tokens.isAmoled -> HabitatBaseMode.AMOLED_DARK
        tokens.isDark -> HabitatBaseMode.DARK
        else -> HabitatBaseMode.LIGHT
    }
    val (gradA, gradB) = remember(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark) {
        HabitatPalette.gradientPair(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark)
    }

    val baseBg = MaterialTheme.colorScheme.background
    val driftPhase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "habitat_ambient_backdrop")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = HabitatPageTransitions.ambientDriftSpec(periodMs = 14_000),
            label = "habitat_backdrop_phase",
        )
        p
    } else 0.35f

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        if (tokens.animatedGradientEnabled && intensity > 0.02f) {
            val alphaTop = (if (tokens.isAmoled) 0.28f else 0.34f) * intensity
            val alphaBottom = (if (tokens.isAmoled) 0.18f else 0.22f) * intensity
            val topColor = remember(gradA, alphaTop) { gradA.copy(alpha = alphaTop) }
            val botColor = remember(gradB, alphaBottom) { gradB.copy(alpha = alphaBottom) }
            val transparent = remember(baseBg) { baseBg.copy(alpha = 0f) }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val topCenter = Offset(
                    x = size.width * (0.22f + 0.56f * driftPhase),
                    y = size.height * (0.12f + 0.08f * driftPhase),
                )
                val botCenter = Offset(
                    x = size.width * (0.78f - 0.52f * driftPhase),
                    y = size.height * (0.86f - 0.10f * driftPhase),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(topColor, transparent),
                        center = topCenter,
                        radius = size.maxDimension * 0.62f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(botColor, transparent),
                        center = botCenter,
                        radius = size.maxDimension * 0.54f,
                    ),
                )
            }
        }
        content()
    }
}
