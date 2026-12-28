package com.habitat.companion.v4.core.domain.tasks

/**
 * Pure-Kotlin repeating task schedule + Weekly Bum Time Gain calculator (Part A #15 / Part C #4).
 * Zero Room schema bump — serialized cleanly inside task tags/metadata or DataStore.
 */
enum class RepeatFrequency(val id: String, val label: String, val timesPerWeek: Int) {
    NONE("none", "None", 0),
    DAILY("daily", "Daily", 7),
    WEEKDAYS("weekdays", "Weekdays", 5),
    THREE_PER_WEEK("3x_wk", "3×/wk", 3),
    WEEKLY("weekly", "Weekly", 1);

    companion object {
        fun fromId(id: String?): RepeatFrequency =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE

        fun detectFromText(text: String): RepeatFrequency {
            val l = text.lowercase()
            return when {
                l.contains("every day") || l.contains("daily") || l.contains("كل يوم") || l.contains("يوميا") -> DAILY
                l.contains("weekday") || l.contains("sun-thu") || l.contains("mon-fri") -> WEEKDAYS
                l.contains("3x") || l.contains("three times") || l.contains("mon/wed/fri") || l.contains("3 مرات") -> THREE_PER_WEEK
                l.contains("every week") || l.contains("weekly") || l.contains("كل أسبوع") -> WEEKLY
                else -> NONE
            }
        }
    }
}

enum class WeeklyGainBalance(val label: String) {
    LIGHT("Light & easy"),
    BALANCED("Balanced"),
    OVER_GRIND("Over-grind"),
}

data class WeeklyGainSummary(
    val frequency: RepeatFrequency,
    val payoutPerRunMinutes: Int,
    val weeklyMinutes: Int,
    val progressFraction: Float,
    val balance: WeeklyGainBalance,
)

object RecurrenceEngine {
    const val WEEKLY_CAP_REFERENCE_MINUTES = 180

    fun computeWeeklyGain(
        frequency: RepeatFrequency,
        payoutMinutes: Int,
        weeklyCapRefMinutes: Int = WEEKLY_CAP_REFERENCE_MINUTES,
    ): WeeklyGainSummary {
        val safePayout = payoutMinutes.coerceAtLeast(0)
        val total = frequency.timesPerWeek * safePayout
        val ref = weeklyCapRefMinutes.coerceAtLeast(30)
        val balance = when {
            total >= ref -> WeeklyGainBalance.OVER_GRIND
            total >= 60 -> WeeklyGainBalance.BALANCED
            else -> WeeklyGainBalance.LIGHT
        }
        return WeeklyGainSummary(
            frequency = frequency,
            payoutPerRunMinutes = safePayout,
            weeklyMinutes = total,
            progressFraction = (total.toFloat() / ref.toFloat()).coerceIn(0f, 1f),
            balance = balance,
        )
    }

    fun formatTag(freq: RepeatFrequency): String = "repeat:${freq.id}"

    fun extractFromTags(tags: List<String>): RepeatFrequency {
        val tag = tags.firstOrNull { it.startsWith("repeat:", ignoreCase = true) } ?: return RepeatFrequency.NONE
        return RepeatFrequency.fromId(tag.substringAfter(':'))
    }
}
