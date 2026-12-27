package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tan

/** Semantic icon animation families powering permanent Icon Morph + Skew Engine. */
enum class IconMotionKind {
    SPIN_SETTLE,    // Settings gear / Sync refresh
    SPRING_POP,     // General action / Check / Done / Add
    WIGGLE_BELL,    // Reminder / Notification bell / Alert
    HINGE_FLIP,     // Tasks clipboard / Book / Theme switch
    LENS_CLICK,     // Camera shutter / Lens flip (180deg perspective)
    ARROW_NUDGE,    // Back arrow / Chevron / Send / Export
    TILT_BOUNCE,    // Home / Today / Flame / Sparkle / Star
    DROP_PRESS,     // Download / Import / Save / Gallery
    PULSE_LOCK,     // Shield / Curbox lock / Key / Verified
    CHEVRON_TURN,   // Expand / Collapse chevron smooth 180deg flip w/ 90deg shear
    NAV_TAB_POP,    // Nav pill / rail: anticipation squash -> skewX -> elastic overshoot
}

/** Pure-Kotlin permanent morph enablement & skew math for deterministic JVM testing. */
object IconMotionConfig {
    const val MAX_SKEW_STRENGTH = 1.5f

    /** Icon morphing is permanently ON; only reduced motion or 0x motion scale disables it. */
    fun isEffectivelyEnabled(
        reducedMotion: Boolean,
        motionScale: Float,
        localEnabled: Boolean = true,
    ): Boolean = localEnabled && !reducedMotion && motionScale > 0.01f

    fun isPassiveEnabled(
        passiveStatusMorphEnabled: Boolean,
        reducedMotion: Boolean,
        motionScale: Float,
    ): Boolean = isEffectivelyEnabled(reducedMotion, motionScale) && passiveStatusMorphEnabled

    fun clampSkewStrength(raw: Float): Float = raw.coerceIn(0f, MAX_SKEW_STRENGTH)

    /** Returns horizontal skewX degrees scaled by user preference (0..1.5x). */
    fun computeSkewDegrees(kind: IconMotionKind, progress: Float, skewStrength: Float): Float {
        val k = clampSkewStrength(skewStrength)
        if (k <= 0.01f) return 0f
        val p = progress.coerceIn(0f, 1f)
        val wave = sin(p * PI.toFloat())
        val dbl = sin(p * PI.toFloat() * 2f) * (1f - p * 0.3f)
        val baseDeg = when (kind) {
            IconMotionKind.NAV_TAB_POP -> dbl * 13f
            IconMotionKind.LENS_CLICK -> wave * 11f
            IconMotionKind.SPIN_SETTLE -> dbl * 8f
            IconMotionKind.SPRING_POP -> dbl * 9f
            IconMotionKind.ARROW_NUDGE -> wave * 10f
            IconMotionKind.CHEVRON_TURN -> sin(p * PI.toFloat()) * 14f
            IconMotionKind.HINGE_FLIP -> wave * 12f
            IconMotionKind.WIGGLE_BELL -> dbl * 9f
            IconMotionKind.TILT_BOUNCE -> dbl * 8f
            IconMotionKind.DROP_PRESS -> -wave * 7f
            IconMotionKind.PULSE_LOCK -> dbl * 7f
        }
        return baseDeg * k
    }

    /** Anticipation squash (0.84f) -> elastic overshoot (1.12f) -> settle (1.0f). */
    fun navPopScale(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p < 0.22f -> 1f - (p / 0.22f) * 0.16f
            p < 0.62f -> 0.84f + ((p - 0.22f) / 0.40f) * 0.28f
            else -> 1.12f - ((p - 0.62f) / 0.38f) * 0.12f
        }
    }
}

/**
 * Physical GPU-layer Icon Morph + velocity-coupled skewX modifier.
 * Permanently ON; obeys IconMorphCurve, iconMorphSkewStrength, motionScale, and LocalReducedMotion.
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
    val curve = tokens.iconMorphCurve
    val skewStrength = tokens.iconMorphSkewStrength
    val active = IconMotionConfig.isEffectivelyEnabled(reduced, scale, enabled)
    val passiveActive = IconMotionConfig.isPassiveEnabled(tokens.passiveStatusMorphEnabled, reduced, scale)

    val progress = remember { Animatable(0f) }
    val chevronRot = remember { Animatable(if (expanded) 180f else 0f) }

    LaunchedEffect(trigger, active, curve) {
        if (trigger > 0 && active && kind != IconMotionKind.CHEVRON_TURN) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = if (curve == IconMorphCurve.ELASTIC_EXPRESSIVE && (kind == IconMotionKind.NAV_TAB_POP || kind == IconMotionKind.SPRING_POP)) {
                    HabitatPageTransitions.floatSpec(curve.durationMs + 40, false, scale)
                } else {
                    HabitatPageTransitions.floatSpec(curve.durationMs, false, scale)
                },
            )
            progress.snapTo(0f)
        } else if (!active) {
            progress.snapTo(0f)
        }
    }

    LaunchedEffect(passiveKey, passiveActive, curve) {
        if (passiveKey != null && passiveActive && kind != IconMotionKind.CHEVRON_TURN) {
            progress.snapTo(0f)
            progress.animateTo(1f, HabitatPageTransitions.floatSpec(curve.durationMs + 20, false, scale))
            progress.snapTo(0f)
        }
    }

    LaunchedEffect(expanded, active, kind, curve) {
        if (kind == IconMotionKind.CHEVRON_TURN) {
            val target = if (expanded) 180f else 0f
            if (active) {
                chevronRot.animateTo(target, HabitatPageTransitions.springSpec(curve.damping, curve.stiffness, false, scale))
            } else {
                chevronRot.snapTo(target)
            }
        }
    }

    this
        .drawWithContent {
            val p = progress.value
            val skewDeg = if (active && kind != IconMotionKind.CHEVRON_TURN) {
                IconMotionConfig.computeSkewDegrees(kind, p, skewStrength)
            } else if (active && kind == IconMotionKind.CHEVRON_TURN) {
                val frac = (chevronRot.value / 180f).coerceIn(0f, 1f)
                IconMotionConfig.computeSkewDegrees(kind, frac, skewStrength)
            } else 0f

            if (kotlin.math.abs(skewDeg) < 0.05f) {
                drawContent()
            } else {
                val skewX = tan(skewDeg * (PI / 180.0)).toFloat()
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawIntoCanvas { canvas ->
                    val nc = canvas.nativeCanvas
                    val save = nc.save()
                    nc.translate(cx, cy)
                    nc.skew(skewX, 0f)
                    nc.translate(-cx, -cy)
                    drawContent()
                    nc.restoreToCount(save)
                }
            }
        }
        .graphicsLayer {
            val p = progress.value
            val wave = sin(p * PI.toFloat())
            val dblWave = sin(p * PI.toFloat() * 2f) * (1f - p * 0.35f)
            when (kind) {
                IconMotionKind.SPIN_SETTLE -> { rotationZ = p * 90f; val s = 1f + wave * 0.14f; scaleX = s; scaleY = s }
                IconMotionKind.SPRING_POP -> { val s = IconMotionConfig.navPopScale(p); scaleX = s; scaleY = s }
                IconMotionKind.NAV_TAB_POP -> { val s = IconMotionConfig.navPopScale(p); scaleX = s; scaleY = s; translationY = -wave * 2.5f * density }
                IconMotionKind.WIGGLE_BELL -> { transformOrigin = TransformOrigin(0.5f, 0.12f); rotationZ = dblWave * 16f; val s = 1f + wave * 0.08f; scaleX = s; scaleY = s }
                IconMotionKind.HINGE_FLIP -> { cameraDistance = 12f * density; rotationY = wave * 32f; val s = 1f + wave * 0.12f; scaleX = s; scaleY = s }
                IconMotionKind.LENS_CLICK -> { cameraDistance = 12f * density; scaleX = 1f - wave * 0.32f; scaleY = 1f + wave * 0.08f; rotationZ = p * 180f }
                IconMotionKind.ARROW_NUDGE -> { translationX = wave * 5.5f * density * (if (forwardArrow) 1f else -1f); val s = 1f + wave * 0.08f; scaleX = s; scaleY = s }
                IconMotionKind.TILT_BOUNCE -> { rotationZ = dblWave * 10f; translationY = -wave * 3.5f * density; val s = 1f + wave * 0.16f; scaleX = s; scaleY = s }
                IconMotionKind.DROP_PRESS -> { translationY = wave * 4f * density; scaleX = 1f + wave * 0.1f; scaleY = 1f - wave * 0.1f }
                IconMotionKind.PULSE_LOCK -> { val s = 1f + wave * 0.2f; scaleX = s; scaleY = s; rotationZ = dblWave * 6f }
                IconMotionKind.CHEVRON_TURN -> {
                    rotationZ = chevronRot.value
                    val frac = (chevronRot.value / 180f).coerceIn(0f, 1f)
                    scaleX = 1f - sin(frac * PI.toFloat()) * 0.16f
                }
            }
        }
}
