package com.habitat.companion.v4.core.domain.focus

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Pure Kotlin math for the 180-degree semicircle Focus Dial.
 * Defaults to 5..90m with 5m snap steps; supports configurable caps (60/90/120) and ticks (1/5/15).
 */
object FocusDialMath {
    const val MIN_MINUTES = 5
    const val MAX_MINUTES = 90
    const val STEP_MINUTES = 5
    const val TICK_COUNT = (MAX_MINUTES - MIN_MINUTES) / STEP_MINUTES + 1
    val QUICK_CHIPS: List<Int> = listOf(15, 25, 45, 60, 90, 120)

    fun quickChipsForCap(maxMinutes: Int): List<Int> =
        QUICK_CHIPS.filter { it <= maxMinutes.coerceAtLeast(MIN_MINUTES) }

    /** Maps a minute duration to normalized progress (0f..1f). */
    fun minutesToFraction(minutes: Int, maxMinutes: Int = MAX_MINUTES): Float {
        val cap = maxMinutes.coerceAtLeast(MIN_MINUTES + 5)
        val clamped = minutes.coerceIn(MIN_MINUTES, cap)
        return (clamped - MIN_MINUTES).toFloat() / (cap - MIN_MINUTES).toFloat()
    }

    /** Maps a normalized arc fraction (0f..1f) to snapped increments. */
    fun fractionToSnappedMinutes(
        fraction: Float,
        maxMinutes: Int = MAX_MINUTES,
        stepMinutes: Int = STEP_MINUTES,
    ): Int {
        val cap = maxMinutes.coerceAtLeast(MIN_MINUTES + 5)
        val clamped = fraction.coerceIn(0f, 1f)
        val raw = MIN_MINUTES + clamped * (cap - MIN_MINUTES)
        return snapToStep(raw.roundToInt(), maxMinutes = cap, stepMinutes = stepMinutes)
    }

    fun snapToFive(minutes: Int, maxMinutes: Int = MAX_MINUTES): Int =
        snapToStep(minutes, maxMinutes = maxMinutes, stepMinutes = 5)

    fun snapToStep(minutes: Int, maxMinutes: Int = MAX_MINUTES, stepMinutes: Int = STEP_MINUTES): Int {
        val cap = maxMinutes.coerceAtLeast(MIN_MINUTES + 5)
        val step = stepMinutes.coerceAtLeast(1)
        val clamped = minutes.coerceIn(MIN_MINUTES, cap)
        val snapped = (clamped.toFloat() / step).roundToInt() * step
        return snapped.coerceIn(MIN_MINUTES, cap)
    }

    /** Angle on upper semicircle: 180 deg (left, 5m) -> 90 deg (top) -> 0 deg (right, cap). */
    fun minutesToSweepDegrees(minutes: Int, maxMinutes: Int = MAX_MINUTES): Float =
        minutesToFraction(minutes, maxMinutes) * 180f

    /**
     * Converts touch point relative to dial center into snapped minutes.
     * Left horizontal = 5m, right horizontal = maxMinutes.
     */
    fun touchOffsetToMinutes(
        dx: Float,
        dy: Float,
        maxMinutes: Int = MAX_MINUTES,
        stepMinutes: Int = STEP_MINUTES,
    ): Int {
        val posY = if (dy >= 0f) 0f else -dy
        val rad = atan2(posY, dx)
        val deg = (rad * 180.0 / PI).toFloat().coerceIn(0f, 180f)
        val fraction = (180f - deg) / 180f
        return fractionToSnappedMinutes(fraction, maxMinutes = maxMinutes, stepMinutes = stepMinutes)
    }

    /** Proximity scale factor (1f..1.65f) for radial tick railing near the active thumb. */
    fun tickProximityScale(tickMinutes: Int, selectedMinutes: Int, radiusMinutes: Float = 18f): Float {
        val dist = abs(tickMinutes - selectedMinutes).toFloat()
        if (dist >= radiusMinutes) return 1f
        val norm = 1f - (dist / radiusMinutes)
        return 1f + norm * norm * 0.65f
    }

    fun isMilestoneTick(minutes: Int): Boolean = minutes == MIN_MINUTES || minutes % 15 == 0
    fun isMajorTick(minutes: Int): Boolean = minutes == MIN_MINUTES || minutes % 15 == 0
    fun isMediumTick(minutes: Int): Boolean = minutes % 5 == 0 && !isMilestoneTick(minutes)

    fun formatDurationLabel(minutes: Int): String = when {
        minutes < 60 -> "${minutes}m"
        minutes % 60 == 0 -> "${minutes / 60}h"
        else -> "${minutes / 60}h ${minutes % 60}m"
    }

    fun estimateEarnMinutes(durationMinutes: Int): Int =
        (durationMinutes / 5).coerceAtLeast(1)

    fun clampPomodoroRounds(rounds: Int): Int = rounds.coerceIn(2, 12)
}
