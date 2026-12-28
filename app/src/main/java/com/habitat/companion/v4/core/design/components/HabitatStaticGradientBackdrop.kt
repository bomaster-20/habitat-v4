package com.habitat.companion.v4.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.theme.HabitatPalette
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode

/**
 * Pure-static 4-role multi-color gradient backdrop replacing infinite drifting box loops.
 * Smoothly cross-tints across tab/accent changes (~250ms Effects spring) with zero per-frame loop.
 */
@Composable
fun HabitatStaticGradientBackdrop(
    modifier: Modifier = Modifier,
    showSeasonalCorners: Boolean = true,
    content: @Composable () -> Unit,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val cs = MaterialTheme.colorScheme
    val baseMode = when {
        tokens.isAmoled -> HabitatBaseMode.AMOLED_DARK
        tokens.isDark -> HabitatBaseMode.DARK
        else -> HabitatBaseMode.LIGHT
    }
    val (gradA, gradB) = remember(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark) {
        HabitatPalette.gradientPair(tokens.activeSeedHex, tokens.harmonyStyle, baseMode, tokens.isDark)
    }

    val intensity = ((tokens.cornerMeshIntensity + tokens.auroraIntensity) * 0.5f).coerceIn(0f, 1f)
    val baseCap = if (tokens.isAmoled) 0.44f else if (tokens.isDark) 0.48f else 0.30f
    val strength = baseCap * intensity
    val tintSpec = HabitatPageTransitions.floatSpec<Color>(250, reduced, tokens.motionScale)

    val topGlow by animateColorAsState(gradA.copy(alpha = strength), tintSpec, label = "backdrop_top")
    val midGlow by animateColorAsState(cs.tertiary.copy(alpha = strength * 0.52f), tintSpec, label = "backdrop_mid")
    val botGlow by animateColorAsState(gradB.copy(alpha = strength * 0.90f), tintSpec, label = "backdrop_bot")
    val baseBg by animateColorAsState(cs.background, tintSpec, label = "backdrop_bg")

    val linearBackdrop = remember(topGlow, midGlow, botGlow, baseBg) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to topGlow,
                0.46f to midGlow,
                1.0f to botGlow,
            ),
            start = Offset.Zero,
            end = Offset(1200f, 2200f),
        )
    }
    val cornerTopBrush = remember(topGlow) {
        Brush.radialGradient(
            colors = listOf(topGlow.copy(alpha = topGlow.alpha * 0.9f), Color.Transparent),
            center = Offset(0f, 0f),
            radius = 900f,
        )
    }
    val cornerBotBrush = remember(botGlow) {
        Brush.radialGradient(
            colors = listOf(botGlow.copy(alpha = botGlow.alpha * 0.8f), Color.Transparent),
            center = Offset(1080f, 2100f),
            radius = 950f,
        )
    }

    Box(modifier = modifier.fillMaxSize().background(baseBg)) {
        if (tokens.cornerMeshEnabled || tokens.auroraEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(brush = linearBackdrop)
                drawRect(brush = cornerTopBrush)
                drawRect(brush = cornerBotBrush)
            }
        }
        if (showSeasonalCorners) {
            HabitatSeasonalCorners()
        }
        content()
    }
}
