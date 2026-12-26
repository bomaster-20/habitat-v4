package com.habitat.companion.v4.core.design.motion

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion

/** GPU-only press compression inside graphicsLayer (never animates Dp layout bounds). */
fun Modifier.habitatTactilePress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    val spec = HabitatExpressiveMotion.spatialFast<Float>()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) pressedScale else 1f,
        animationSpec = spec,
        label = "tactile_press_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** GPU-only spring wobble triggered by incrementing [trigger]. */
fun Modifier.habitatHitImpact(trigger: Int): Modifier = composed {
    val reduced = LocalReducedMotion.current
    val spec = HabitatExpressiveMotion.hitImpact<Float>()
    val pulse by animateFloatAsState(
        targetValue = if (trigger % 2 == 0) 0f else 1f,
        animationSpec = spec,
        label = "hit_impact_pulse",
    )
    graphicsLayer {
        if (!reduced && trigger > 0) {
            val wave = kotlin.math.sin(pulse * Math.PI).toFloat()
            val s = 1f + wave * 0.08f
            scaleX = s
            scaleY = s
            rotationZ = wave * if (trigger % 2 == 0) -3.5f else 3.5f
        }
    }
}

/** Scales background screen subtly to 0.94f while a bottom sheet rises. */
fun Modifier.habitatSheetBackdropDepth(fraction: Float): Modifier = graphicsLayer {
    val clamped = fraction.coerceIn(0f, 1f)
    val scale = 1f - (0.06f * clamped)
    scaleX = scale
    scaleY = scale
    alpha = 1f - (0.12f * clamped)
}

/** Stylus / pointer hover lift (1.015f) for Honor Pad 10 and desktop windowing. */
fun Modifier.habitatStylusHoverLift(
    onHoverChanged: ((Boolean) -> Unit)? = null,
): Modifier = composed {
    var hovered by remember { mutableStateOf(false) }
    val reduced = LocalReducedMotion.current
    val spec = HabitatExpressiveMotion.spatialFast<Float>()
    val scale by animateFloatAsState(
        targetValue = if (hovered && !reduced) 1.015f else 1f,
        animationSpec = spec,
        label = "hover_lift_scale",
    )
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    when (event.type) {
                        PointerEventType.Enter -> {
                            hovered = true
                            onHoverChanged?.invoke(true)
                        }
                        PointerEventType.Exit -> {
                            hovered = false
                            onHoverChanged?.invoke(false)
                        }
                        else -> Unit
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/** Returns a toggleable haptic snap lambda respecting hapticsEnabled. */
@Composable
fun rememberHabitatHapticSnap(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    val enabled = LocalHabitatDesignTokens.current.hapticsEnabled
    return remember(haptics, enabled) {
        {
            if (enabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
}
