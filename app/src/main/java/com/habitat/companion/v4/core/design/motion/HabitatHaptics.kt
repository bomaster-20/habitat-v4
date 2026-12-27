package com.habitat.companion.v4.core.design.motion

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.domain.model.HapticStrength

enum class HabitatHapticKind {
    DIAL_TICK,
    CONTEXT_CLICK,
    CONFIRM,
    REJECT,
}

/**
 * System-respecting tactile helper honoring Settings.System.HAPTIC_FEEDBACK_ENABLED
 * and user HapticStrength preference. Uses API 34+ SEGMENT_FREQUENT_TICK when available.
 */
class HabitatHaptics(
    private val view: View,
    private val enabled: Boolean,
    private val strength: HapticStrength,
) {
    fun perform(kind: HabitatHapticKind) {
        if (!enabled || strength == HapticStrength.OFF) return
        val systemOn = runCatching {
            Settings.System.getInt(view.context.contentResolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
        }.getOrDefault(true)
        if (!systemOn) return

        val constant = when (kind) {
            HabitatHapticKind.DIAL_TICK -> when {
                strength == HapticStrength.CRISP && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && strength == HapticStrength.MEDIUM ->
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                else -> HapticFeedbackConstants.CLOCK_TICK
            }
            HabitatHapticKind.CONTEXT_CLICK -> HapticFeedbackConstants.CONTEXT_CLICK
            HabitatHapticKind.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else HapticFeedbackConstants.CONTEXT_CLICK
            HabitatHapticKind.REJECT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }

    fun tick() = perform(HabitatHapticKind.DIAL_TICK)
    fun click() = perform(HabitatHapticKind.CONTEXT_CLICK)
    fun confirm() = perform(HabitatHapticKind.CONFIRM)
    fun reject() = perform(HabitatHapticKind.REJECT)
}

@Composable
fun rememberHabitatHaptics(): HabitatHaptics {
    val view = LocalView.current
    val tokens = LocalHabitatDesignTokens.current
    val context = LocalContext.current
    return remember(view, context, tokens.hapticsEnabled, tokens.hapticStrength) {
        HabitatHaptics(view, tokens.hapticsEnabled, tokens.hapticStrength)
    }
}
