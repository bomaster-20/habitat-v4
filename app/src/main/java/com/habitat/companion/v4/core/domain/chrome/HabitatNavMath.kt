package com.habitat.companion.v4.core.domain.chrome

import kotlin.math.sign

/**
 * Pure Kotlin chrome, directional nav-pill morph, slim-bar dock, and precision gear math.
 * Tested by NavDirectionAndSlimBarTest.
 */
object HabitatNavMath {
    /** Signed travel direction: +1f moving left->right, -1f moving right->left, 0f stationary. */
    fun travelDirection(previousIndex: Int, targetIndex: Int, dragDelta: Float = 0f): Float {
        val step = targetIndex - previousIndex
        if (step != 0) return step.sign.toFloat()
        return if (dragDelta != 0f) dragDelta.sign else 0f
    }

    /** Signed lean skew angle in degrees during mid-flight indicator stretch. */
    fun indicatorSkewDegrees(direction: Float, flightProgress: Float, strength: Float = 1f): Float {
        val wave = kotlin.math.sin(flightProgress.coerceIn(0f, 1f) * kotlin.math.PI.toFloat())
        return direction * wave * 8.5f * strength.coerceIn(0f, 1.5f)
    }

    /** Indicator horizontal stretch factor peaking mid-flight (liquid capsule stretch). */
    fun indicatorStretchX(flightProgress: Float): Float {
        val wave = kotlin.math.sin(flightProgress.coerceIn(0f, 1f) * kotlin.math.PI.toFloat())
        return 1f + wave * 0.22f
    }

    /**
     * Resolves whether inactive tabs render labels: FALSE (icon-only inactive, label expands on active).
     */
    fun shouldShowTabLabel(isSelected: Boolean): Boolean = isSelected

    /** Resolves gear click action: tapping gear from any Settings sub-route returns cleanly to Settings hub root. */
    fun resolveGearTapRoute(currentRoute: String, onSettingsSubPage: Boolean): GearTapOutcome =
        if (currentRoute == "settings" && onSettingsSubPage) GearTapOutcome.POP_TO_SETTINGS_ROOT
        else GearTapOutcome.OPEN_SETTINGS
}

enum class GearTapOutcome {
    OPEN_SETTINGS,
    POP_TO_SETTINGS_ROOT,
}
