package com.habitat.companion.v4.core.domain.wrapped

import java.time.LocalDate
import java.time.Month

data class WrappedOccasion(
    val key: String,
    val badge: String,
    val title: String,
    val subtitle: String,
)

/**
 * Pure-Kotlin special-occasion gating for Habitat Wrapped.
 * Removes Wrapped as an everyday button; surfaces only on real occasions:
 * - Dec 26..Jan 3 (Year in Review)
 * - Last 2 days of any month (Month Recap)
 * - Streak milestones (30d / 100d)
 * - Proof milestones (50 / 100 passed proofs)
 */
object WrappedOccasionPolicy {
    fun evaluate(
        today: LocalDate,
        currentStreakDays: Int,
        totalPassedProofs: Int,
        dismissedKeys: Set<String>,
    ): WrappedOccasion? {
        val candidate = when {
            (today.month == Month.DECEMBER && today.dayOfMonth >= 26) ||
                (today.month == Month.JANUARY && today.dayOfMonth <= 3) -> {
                val year = if (today.month == Month.DECEMBER) today.year else today.year - 1
                WrappedOccasion(
                    key = "year_review_$year",
                    badge = "YEAR IN REVIEW",
                    title = "Habitat Wrapped $year",
                    subtitle = "Your focus blocks, verified proofs, and late-night wins.",
                )
            }
            today.dayOfMonth >= today.lengthOfMonth() - 1 -> {
                WrappedOccasion(
                    key = "month_recap_${today.year}_${today.monthValue}",
                    badge = "MONTH RECAP",
                    title = "${today.month.name.lowercase().replaceFirstChar { it.uppercase() }} Wrapped",
                    subtitle = "Close out the month with a quick honest snapshot.",
                )
            }
            currentStreakDays == 100 || currentStreakDays == 30 -> {
                WrappedOccasion(
                    key = "streak_${currentStreakDays}",
                    badge = "MILESTONE",
                    title = "${currentStreakDays}-Day Streak!",
                    subtitle = "Unbroken consistency earned a special recap card.",
                )
            }
            totalPassedProofs == 100 || totalPassedProofs == 50 -> {
                WrappedOccasion(
                    key = "proofs_${totalPassedProofs}",
                    badge = "MILESTONE",
                    title = "$totalPassedProofs Verified Proofs",
                    subtitle = "Real work, checked and banked. Take a look back.",
                )
            }
            else -> null
        }
        return candidate?.takeIf { it.key !in dismissedKeys }
    }
}
