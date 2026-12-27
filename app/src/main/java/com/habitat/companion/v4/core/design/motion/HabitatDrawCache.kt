package com.habitat.companion.v4.core.design.motion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure

/**
 * Zero-allocation scratchpad reused across hot Canvas onDraw passes.
 * Pre-allocates primitive arrays and reusable Paths so 0 objects are allocated per frame.
 */
class HabitatDrawCache(maxParticles: Int = 40) {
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
    val particleAngle = FloatArray(maxParticles)
    val particleSpin = FloatArray(maxParticles)
    val particleColorIdx = IntArray(maxParticles)
}

@Composable
fun rememberHabitatDrawCache(maxParticles: Int = 40): HabitatDrawCache =
    remember(maxParticles) { HabitatDrawCache(maxParticles) }
