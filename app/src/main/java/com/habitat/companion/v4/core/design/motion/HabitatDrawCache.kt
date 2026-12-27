package com.habitat.companion.v4.core.design.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure

/**
 * Zero-allocation scratchpad reused across hot Canvas onDraw passes.
 * Callers rewind() Paths instead of allocating new instances per frame.
 */
class HabitatDrawCache(maxParticles: Int = 36) {
    val scratchPath = Path()
    val segmentPath = Path()
    val pathMeasure = PathMeasure()
    val particleX = FloatArray(maxParticles)
    val particleY = FloatArray(maxParticles)
    val particleVx = FloatArray(maxParticles)
    val particleVy = FloatArray(maxParticles)
    val particleSize = FloatArray(maxParticles)
    val particleAlpha = FloatArray(maxParticles)
    val particleSeed = FloatArray(maxParticles)
}

@Composable
fun rememberHabitatDrawCache(maxParticles: Int = 36): HabitatDrawCache =
    remember(maxParticles) { HabitatDrawCache(maxParticles) }
