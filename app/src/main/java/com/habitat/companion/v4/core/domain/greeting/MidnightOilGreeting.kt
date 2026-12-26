package com.habitat.companion.v4.core.domain.greeting

/**
 * Pure Kotlin greeting selector.
 * Between 02:00 and 04:59 inclusive, returns a dry, friendly midnight-oil note without lecturing.
 */
data class GreetingCopy(
    val headline: String,
    val subtext: String,
    val isMidnightOil: Boolean,
)

object MidnightOilGreeting {
    fun forHourMinute(hourOfDay: Int, minuteOfHour: Int = 0): GreetingCopy {
        val h = hourOfDay.coerceIn(0, 23)
        val m = minuteOfHour.coerceIn(0, 59)
        val totalMinutes = h * 60 + m
        return when {
            totalMinutes in (2 * 60) until (5 * 60) -> GreetingCopy(
                headline = "Still burning midnight oil.",
                subtext = "Quiet hours. Save the big heroics for daylight, or wrap one small thing cleanly.",
                isMidnightOil = true,
            )
            h in 5..11 -> GreetingCopy(
                headline = "Good morning.",
                subtext = "Calm slate. Slice 0 spine is live and ready for Slice 1.",
                isMidnightOil = false,
            )
            h in 12..17 -> GreetingCopy(
                headline = "Afternoon check-in.",
                subtext = "Steady pace. No fake stats, just the real foundation running locally.",
                isMidnightOil = false,
            )
            else -> GreetingCopy(
                headline = "Good evening.",
                subtext = "Low noise. Review your theme, motion scale, and module defaults below.",
                isMidnightOil = false,
            )
        }
    }
}
