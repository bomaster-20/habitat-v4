package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import kotlin.math.PI
import kotlin.math.sin

/** Pure-Kotlin semantic icon animation families (Slice 3.6 Layer 3). */
enum class IconMotionKind {
    SPIN_SETTLE,    // Settings gear / Sync refresh
    SPRING_POP,     // General action / Check / Done / Add
    WIGGLE_BELL,    // Reminder / Notification bell / Alert
    HINGE_FLIP,     // Tasks clipboard / Book / Theme switch
    LENS_CLICK,     // Camera shutter / Lens flip
    ARROW_NUDGE,    // Back arrow / Chevron / Send / Export
    TILT_BOUNCE,    // Home / Today / Flame / Sparkle / Star
    DROP_PRESS,     // Download / Import / Save / Gallery
    PULSE_LOCK,     // Shield / Curbox lock / Key / Verified
    CHEVRON_TURN,   // Expand / Collapse chevron smooth 180deg flip
}

/** Pure-Kotlin enablement logic for deterministic JVM unit testing. */
object IconMotionConfig {
    fun isEffectivelyEnabled(
        globalIconAnimationsEnabled: Boolean,
        reducedMotion: Boolean,
        motionScale: Float,
        localEnabled: Boolean = true,
    ): Boolean = globalIconAnimationsEnabled && localEnabled && !reducedMotion && motionScale > 0.01f

    fun isPassiveEnabled(
        globalIconAnimationsEnabled: Boolean,
        passiveStatusMorphEnabled: Boolean,
        reducedMotion: Boolean,
        motionScale: Float,
    ): Boolean = isEffectivelyEnabled(globalIconAnimationsEnabled, reducedMotion, motionScale) && passiveStatusMorphEnabled
}

/**
 * GPU-only icon physics modifier reacting to tap/state [trigger] and optional [passiveKey] changes.
 * Strictly obeys motionScale, iconAnimationsEnabled, passiveStatusMorphEnabled, and LocalReducedMotion.
 */
fun Modifier.habitatIconMotion(
    kind: IconMotionKind,
    trigger: Int = 0,
    passiveKey: Any? = null,
    expanded: Boolean = false,
    enabled: Boolean = true,
    forwardArrow: Boolean = true,
): Modifier = composed {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val scale = tokens.motionScale
    val active = IconMotionConfig.isEffectivelyEnabled(tokens.iconAnimationsEnabled, reduced, scale, enabled)
    val passiveActive = IconMotionConfig.isPassiveEnabled(tokens.iconAnimationsEnabled, tokens.passiveStatusMorphEnabled, reduced, scale)

    val progress = remember { Animatable(0f) }
    val chevronRot = remember { Animatable(if (expanded) 180f else 0f) }

    LaunchedEffect(trigger, active) {
        if (trigger > 0 && active && kind != IconMotionKind.CHEVRON_TURN) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = when (kind) {
                    IconMotionKind.SPIN_SETTLE -> HabitatPageTransitions.floatSpec(380, false, scale)
                    IconMotionKind.WIGGLE_BELL -> HabitatPageTransitions.floatSpec(360, false, scale)
                    IconMotionKind.LENS_CLICK -> HabitatPageTransitions.floatSpec(240, false, scale)
                    IconMotionKind.ARROW_NUDGE -> HabitatPageTransitions.floatSpec(220, false, scale)
                    IconMotionKind.PULSE_LOCK -> HabitatPageTransitions.floatSpec(320, false, scale)
                    IconMotionKind.DROP_PRESS -> HabitatPageTransitions.floatSpec(260, false, scale)
                    else -> HabitatPageTransitions.springSpec(0.48f, 520f, false, scale)
                },
            )
            progress.snapTo(0f)
        } else if (!active) {
            progress.snapTo(0f)
        }
    }

    LaunchedEffect(passiveKey, passiveActive) {
        if (passiveKey != null && passiveActive && kind != IconMotionKind.CHEVRON_TURN) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = HabitatPageTransitions.floatSpec(300, false, scale),
            )
            progress.snapTo(0f)
        }
    }

    LaunchedEffect(expanded, active, kind) {
        if (kind == IconMotionKind.CHEVRON_TURN) {
            val target = if (expanded) 180f else 0f
            if (active) {
                chevronRot.animateTo(
                    targetValue = target,
                    animationSpec = HabitatPageTransitions.springSpec(0.72f, 540f, false, scale),
                )
            } else {
                chevronRot.snapTo(target)
            }
        }
    }

    graphicsLayer {
        val p = progress.value
        val wave = sin(p * PI.toFloat())
        val dblWave = sin(p * PI.toFloat() * 2f) * (1f - p * 0.35f)
        when (kind) {
            IconMotionKind.SPIN_SETTLE -> {
                rotationZ = p * 90f
                val s = 1f + wave * 0.14f
                scaleX = s; scaleY = s
            }
            IconMotionKind.SPRING_POP -> {
                val s = 1f + wave * 0.24f
                scaleX = s; scaleY = s
            }
            IconMotionKind.WIGGLE_BELL -> {
                transformOrigin = TransformOrigin(0.5f, 0.12f)
                rotationZ = dblWave * 16f
                val s = 1f + wave * 0.08f
                scaleX = s; scaleY = s
            }
            IconMotionKind.HINGE_FLIP -> {
                cameraDistance = 12f * density
                rotationY = wave * 28f
                val s = 1f + wave * 0.12f
                scaleX = s; scaleY = s
            }
            IconMotionKind.LENS_CLICK -> {
                val s = 1f - wave * 0.22f
                scaleX = s; scaleY = s
                rotationZ = p * 180f
            }
            IconMotionKind.ARROW_NUDGE -> {
                val dir = if (forwardArrow) 1f else -1f
                translationX = wave * 5.5f * density * dir
                val s = 1f + wave * 0.08f
                scaleX = s; scaleY = s
            }
            IconMotionKind.TILT_BOUNCE -> {
                rotationZ = dblWave * 10f
                translationY = -wave * 3.5f * density
                val s = 1f + wave * 0.16f
                scaleX = s; scaleY = s
            }
            IconMotionKind.DROP_PRESS -> {
                translationY = wave * 4f * density
                scaleX = 1f + wave * 0.1f
                scaleY = 1f - wave * 0.1f
            }
            IconMotionKind.PULSE_LOCK -> {
                val s = 1f + wave * 0.2f
                scaleX = s; scaleY = s
                rotationZ = dblWave * 6f
            }
            IconMotionKind.CHEVRON_TURN -> {
                rotationZ = chevronRot.value
            }
        }
    }
}
