package com.habitat.companion.v4.core.design.motion

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength

enum class HabitatHapticKind {
    DIAL_TICK,
    MILESTONE,
    CARD_TOUCH,
    TASK_COMPLETE,
    TAB_GESTURE,
    CAMERA_SNAP,
    CELEBRATION_PULSE,
    REJECT,
    CONTEXT_CLICK,
    CONFIRM,
}

@Immutable
data class HapticCapabilities(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val hasPrimitives: Boolean,
    val systemTouchFeedbackEnabled: Boolean,
)

/**
 * Real hardware haptics combining direct Vibrator/VibrationEffect.startComposition() (API 30+)
 * with createPredefined (API 29) / createOneShot (API 26-28) and View.performHapticFeedback fallback.
 * Gracefully degrades to no-op on motorless tablets.
 */
class HabitatHaptics(
    private val view: View,
    private val enabled: Boolean,
    private val strength: HapticStrength,
    private val channels: HapticChannelConfig = HapticChannelConfig(),
) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun capabilities(): HapticCapabilities {
        val hasVib = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val hasAmp = hasVib && runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)
        val hasPrim = hasVib && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && runCatching {
            vibrator?.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK,
            ) == true
        }.getOrDefault(false)
        val sysOn = runCatching {
            Settings.System.getInt(view.context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
        }.getOrDefault(true)
        return HapticCapabilities(hasVib, hasAmp, hasPrim, sysOn)
    }

    fun perform(kind: HabitatHapticKind, forceTest: Boolean = false) {
        if (!forceTest && (!enabled || strength == HapticStrength.OFF)) return
        if (!forceTest && !channelEnabled(kind)) return

        val effectiveStrength = if (strength == HapticStrength.OFF && forceTest) HapticStrength.MEDIUM else strength
        val scale = strengthScale(effectiveStrength)
        val vib = vibrator
        val hasVib = runCatching { vib?.hasVibrator() == true }.getOrDefault(false)

        if (hasVib && vib != null && tryVibrateHardware(vib, kind, effectiveStrength, scale)) {
            return
        }
        performViewFallback(kind)
    }

    private fun channelEnabled(kind: HabitatHapticKind): Boolean = when (kind) {
        HabitatHapticKind.DIAL_TICK, HabitatHapticKind.MILESTONE -> channels.dialTicks
        HabitatHapticKind.CARD_TOUCH -> channels.cardTouches
        HabitatHapticKind.TASK_COMPLETE, HabitatHapticKind.CONFIRM -> channels.taskComplete
        HabitatHapticKind.TAB_GESTURE, HabitatHapticKind.CONTEXT_CLICK -> channels.tabGestures
        HabitatHapticKind.CAMERA_SNAP -> channels.cameraSnaps
        HabitatHapticKind.CELEBRATION_PULSE -> channels.celebrations
        HabitatHapticKind.REJECT -> true
    }

    private fun tryVibrateHardware(vib: Vibrator, kind: HabitatHapticKind, st: HapticStrength, scale: Float): Boolean =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
                val comp = VibrationEffect.startComposition()
                when (kind) {
                    HabitatHapticKind.DIAL_TICK -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.48f * scale).coerceIn(0.1f, 1f))
                    HabitatHapticKind.MILESTONE -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * scale).coerceIn(0.2f, 1f))
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.5f * scale).coerceIn(0.1f, 1f), 42)
                    }
                    HabitatHapticKind.CARD_TOUCH -> comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.35f * scale).coerceIn(0.1f, 1f))
                    HabitatHapticKind.TASK_COMPLETE, HabitatHapticKind.CONFIRM -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.72f * scale).coerceIn(0.2f, 1f))
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, (0.6f * scale).coerceIn(0.15f, 1f), 55)
                        }
                    }
                    HabitatHapticKind.TAB_GESTURE, HabitatHapticKind.CONTEXT_CLICK ->
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.68f * scale).coerceIn(0.2f, 1f))
                    HabitatHapticKind.CAMERA_SNAP -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, (0.55f * scale).coerceIn(0.15f, 1f))
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * scale).coerceIn(0.2f, 1f), 28)
                    }
                    HabitatHapticKind.CELEBRATION_PULSE -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, (0.7f * scale).coerceIn(0.2f, 1f))
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.95f * scale).coerceIn(0.2f, 1f), 70)
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.6f * scale).coerceIn(0.2f, 1f), 55)
                    }
                    HabitatHapticKind.REJECT -> {
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.9f * scale).coerceIn(0.2f, 1f))
                        comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.9f * scale).coerceIn(0.2f, 1f), 90)
                    }
                }
                vib.vibrate(comp.compose())
                true
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = when (kind) {
                    HabitatHapticKind.DIAL_TICK, HabitatHapticKind.CARD_TOUCH -> VibrationEffect.EFFECT_TICK
                    HabitatHapticKind.TASK_COMPLETE, HabitatHapticKind.CONFIRM, HabitatHapticKind.CAMERA_SNAP -> VibrationEffect.EFFECT_HEAVY_CLICK
                    HabitatHapticKind.CELEBRATION_PULSE, HabitatHapticKind.REJECT, HabitatHapticKind.MILESTONE -> VibrationEffect.EFFECT_DOUBLE_CLICK
                    HabitatHapticKind.TAB_GESTURE, HabitatHapticKind.CONTEXT_CLICK -> VibrationEffect.EFFECT_CLICK
                }
                vib.vibrate(VibrationEffect.createPredefined(effectId))
                true
            } else {
                val ms = when (kind) {
                    HabitatHapticKind.DIAL_TICK, HabitatHapticKind.CARD_TOUCH -> 10L
                    HabitatHapticKind.CELEBRATION_PULSE, HabitatHapticKind.REJECT -> 42L
                    else -> 22L
                }
                val amp = ((if (st == HapticStrength.HEAVY) 220 else if (st == HapticStrength.MEDIUM) 140 else 80)).coerceIn(1, 255)
                vib.vibrate(VibrationEffect.createOneShot(ms, amp))
                true
            }
        }.getOrDefault(false)

    private fun performViewFallback(kind: HabitatHapticKind) {
        val constant = when (kind) {
            HabitatHapticKind.DIAL_TICK, HabitatHapticKind.CARD_TOUCH ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                else HapticFeedbackConstants.CLOCK_TICK
            HabitatHapticKind.MILESTONE, HabitatHapticKind.TAB_GESTURE, HabitatHapticKind.CONTEXT_CLICK, HabitatHapticKind.CAMERA_SNAP ->
                HapticFeedbackConstants.CONTEXT_CLICK
            HabitatHapticKind.TASK_COMPLETE, HabitatHapticKind.CONFIRM, HabitatHapticKind.CELEBRATION_PULSE ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK
            HabitatHapticKind.REJECT ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun tick() = perform(HabitatHapticKind.DIAL_TICK)
    fun milestone() = perform(HabitatHapticKind.MILESTONE)
    fun cardTouch() = perform(HabitatHapticKind.CARD_TOUCH)
    fun taskComplete() = perform(HabitatHapticKind.TASK_COMPLETE)
    fun tabGesture() = perform(HabitatHapticKind.TAB_GESTURE)
    fun cameraSnap() = perform(HabitatHapticKind.CAMERA_SNAP)
    fun snapDetent() = perform(HabitatHapticKind.CAMERA_SNAP)
    fun celebrationPulse() = perform(HabitatHapticKind.CELEBRATION_PULSE)
    fun click() = perform(HabitatHapticKind.CONTEXT_CLICK)
    fun confirm() = perform(HabitatHapticKind.CONFIRM)
    fun reject() = perform(HabitatHapticKind.REJECT)

    companion object {
        fun strengthScale(strength: HapticStrength): Float = when (strength) {
            HapticStrength.OFF -> 0f
            HapticStrength.LIGHT -> 0.55f
            HapticStrength.MEDIUM -> 0.82f
            HapticStrength.HEAVY -> 1.0f
        }
    }
}

@Composable
fun rememberHabitatHaptics(): HabitatHaptics {
    val view = LocalView.current
    val tokens = LocalHabitatDesignTokens.current
    val context = LocalContext.current
    return remember(view, context, tokens.hapticsEnabled, tokens.hapticStrength, tokens.hapticChannels) {
        HabitatHaptics(view, tokens.hapticsEnabled, tokens.hapticStrength, tokens.hapticChannels)
    }
}
