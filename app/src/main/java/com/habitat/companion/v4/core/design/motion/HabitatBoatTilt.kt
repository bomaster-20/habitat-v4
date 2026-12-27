package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import kotlinx.coroutines.launch

/** Pure-Kotlin tilt math for deterministic JVM unit testing. */
object BoatTiltMath {
    fun computeTiltDeg(normalizedX: Float, normalizedY: Float, strength: BoatTiltStrength): Pair<Float, Float> {
        if (strength == BoatTiltStrength.OFF) return 0f to 0f
        val maxDeg = strength.maxDeg.coerceIn(0f, 6f)
        val nx = normalizedX.coerceIn(-1f, 1f)
        val ny = normalizedY.coerceIn(-1f, 1f)
        // Pressed corner sinks IN while opposite corner rises subtly like a boat hull.
        val rotX = -ny * maxDeg
        val rotY = nx * maxDeg
        return rotX to rotY
    }

    fun normalizeOffset(px: Float, dimensionPx: Float): Float =
        ((px / dimensionPx.coerceAtLeast(1f)) * 2f - 1f).coerceIn(-1f, 1f)
}

/**
 * Subtle GPU-only 3D boat-tilt modifier observing PointerEventPass.Initial so nested clickable
 * buttons NEVER block the hull tilt! Zero event consumption, zero recomposition.
 */
fun Modifier.habitatBoatTilt(
    strengthOverride: BoatTiltStrength? = null,
    enabled: Boolean = true,
    onEdgePress: (() -> Unit)? = null,
): Modifier = composed {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val haptics = rememberHabitatHaptics()
    val scope = rememberCoroutineScope()
    val strength = strengthOverride ?: tokens.boatTiltStrength
    val active = enabled && !reduced && strength != BoatTiltStrength.OFF

    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(1f) }

    this
        .pointerInput(active, strength) {
            if (!active) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val nx0 = BoatTiltMath.normalizeOffset(down.position.x, size.width.toFloat())
                val ny0 = BoatTiltMath.normalizeOffset(down.position.y, size.height.toFloat())
                val (tx0, ty0) = BoatTiltMath.computeTiltDeg(nx0, ny0, strength)
                haptics.cardTouch()
                onEdgePress?.invoke()
                scope.launch {
                    val spec = HabitatPageTransitions.springSpec<Float>(0.76f, 520f, false, tokens.motionScale)
                    launch { rotX.animateTo(tx0, spec) }
                    launch { rotY.animateTo(ty0, spec) }
                    launch { scaleAnim.animateTo(strength.sinkScale, spec) }
                }
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val activePtr = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!activePtr.pressed) break
                    val nx = BoatTiltMath.normalizeOffset(activePtr.position.x, size.width.toFloat())
                    val ny = BoatTiltMath.normalizeOffset(activePtr.position.y, size.height.toFloat())
                    val (tx, ty) = BoatTiltMath.computeTiltDeg(nx, ny, strength)
                    scope.launch {
                        rotX.snapTo(tx)
                        rotY.snapTo(ty)
                    }
                }
                scope.launch {
                    val rebound = HabitatPageTransitions.springSpec<Float>(0.62f, 420f, false, tokens.motionScale)
                    launch { rotX.animateTo(0f, rebound) }
                    launch { rotY.animateTo(0f, rebound) }
                    launch { scaleAnim.animateTo(1f, rebound) }
                }
            }
        }
        .graphicsLayer {
            cameraDistance = 12f * density
            rotationX = rotX.value
            rotationY = rotY.value
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
        }
}
