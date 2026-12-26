package com.habitat.companion.v4.core.domain.focus

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Pure Kotlin math for the 180-degree semicircle Focus Dial (5m..180m). */
object FocusDialMath {
    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 180
    const val STEP_MINUTES = 5
    const val TICK_COUNT = (MAX_MINUTES - MIN_MINUTES) / STEP_MINUTES + 1
    val QUICK_CHIPS: List<Int> = listOf(15, 25, 45, 60, 90, 120)

    /** Maps a minute duration (5..180) to normalized progress (0f..1f). */
    fun minutesToFraction(minutes: Int): Float {
        val clamped = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
        return (clamped - MIN_MINUTES).toFloat() / (MAX_MINUTES - MIN_MINUTES).toFloat()
    }

    /** Maps a normalized arc fraction (0f..1f) to snapped 5m increments. */
    fun fractionToSnappedMinutes(fraction: Float): Int {
        val clamped = fraction.coerceIn(0f, 1f)
        val raw = MIN_MINUTES + clamped * (MAX_MINUTES - MIN_MINUTES)
        return snapToFive(raw.roundToInt())
    }

    fun snapToFive(minutes: Int): Int {
        val clamped = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
        val snapped = (clamped.toFloat() / STEP_MINUTES).roundToInt() * STEP_MINUTES
        return snapped.coerceIn(MIN_MINUTES, MAX_MINUTES)
    }

    /** Angle on upper semicircle: 180 deg (left, 5m) -> 90 deg (top) -> 0 deg (right, 180m). */
    fun minutesToSweepDegrees(minutes: Int): Float = minutesToFraction(minutes) * 180f

    /**
     * Converts touch point relative to dial center into snapped minutes.
     * Left horizontal = 5m, top = ~92.5m, right horizontal = 180m.
     */
    fun touchOffsetToMinutes(dx: Float, dy: Float): Int {
        // Clamp below the centerline to nearest horizontal side using positive zero (avoids atan2(-0.0f, -x) == -PI).
        val posY = if (dy >= 0f) 0f else -dy
        val rad = atan2(posY, dx) // PI at left, 0 at right
        val deg = (rad * 180.0 / PI).toFloat().coerceIn(0f, 180f)
        val fraction = (180f - deg) / 180f
        return fractionToSnappedMinutes(fraction)
    }

    /** Proximity scale factor (1f..1.65f) for radial tick railing near the active thumb. */
    fun tickProximityScale(tickMinutes: Int, selectedMinutes: Int, radiusMinutes: Float = 20f): Float {
        val dist = abs(tickMinutes - selectedMinutes).toFloat()
        if (dist >= radiusMinutes) return 1f
        val norm = 1f - (dist / radiusMinutes)
        return 1f + norm * norm * 0.65f
    }

    fun isMajorTick(minutes: Int): Boolean = minutes == MIN_MINUTES || minutes % 30 == 0

    fun formatDurationLabel(minutes: Int): String = when {
        minutes < 60 -> "${minutes}m"
        minutes % 60 == 0 -> "${minutes / 60}h"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }

    fun clampPomodoroRounds(rounds: Int): Int = rounds.coerceIn(2, 12)
}
