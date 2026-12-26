package com.habitat.companion.v4.core.domain.wrapped

import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.proof.ProofRecord
import com.habitat.companion.v4.core.domain.proof.ProofStatus
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntry
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * Deterministic pure-Kotlin builder for Weekly / Monthly / Yearly Habitat Wrapped recaps.
 * Respects configured weekend days (default Fri–Sat) when computing streak continuity.
 */
object WrappedRecapBuilder {
    const val MAX_COLLAGE_PHOTOS = 9

    private val shortMonthDay = DateTimeFormatter.ofPattern("MMM d")
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy")

    fun build(
        period: WrappedPeriod,
        proofs: List<ProofRecord>,
        entries: List<TimeBankEntry>,
        weekendDays: Set<HabitatWeekday>,
        celebrationStyle: CelebrationStyle = CelebrationStyle.EXPRESSIVE_MASCOT,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): WrappedRecap {
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val (startDate, periodLabel) = windowFor(period, today, weekendDays)
        val startEpochMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endEpochMs = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val periodProofs = proofs.filter { it.createdAtEpochMs in startEpochMs until endEpochMs }
        val savedProofs = periodProofs.filter { it.status == ProofStatus.SAVED_PASS }
        val failedProofs = periodProofs.filter { it.status == ProofStatus.FAILED }
        val gradedTotal = savedProofs.size + failedProofs.size
        val passRate = if (gradedTotal == 0) 0 else ((savedProofs.size * 100.0) / gradedTotal).roundToInt()

        val periodEntries = entries.filter { it.createdAtEpochMs in startEpochMs until endEpochMs }
        val earned = periodEntries.filter { it.deltaMinutes > 0 }.sumOf { it.deltaMinutes }
        val spent = periodEntries.filter { it.deltaMinutes < 0 }.sumOf { -it.deltaMinutes }
        val netBalance = entries.sumOf { it.deltaMinutes }

        val topCategories = savedProofs
            .map { it.category.trim().ifBlank { "General" } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(5)
            .map { RankedCount(it.key, it.value) }

        val topTags = savedProofs
            .flatMap { it.tags }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(6)
            .map { RankedCount(it.key, it.value) }

        val activeDates = savedProofs.map {
            Instant.ofEpochMilli(it.createdAtEpochMs).atZone(zoneId).toLocalDate()
        }.toSet()
        val weekendJavaDays = weekendDays.map { it.toJavaDayOfWeek() }.toSet()
        val bestStreak = computeBestStreak(activeDates, startDate, today, weekendJavaDays)

        val collagePaths = savedProofs
            .sortedByDescending { it.createdAtEpochMs }
            .map { it.photoPath }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_COLLAGE_PHOTOS)

        val topCatLabel = topCategories.firstOrNull()?.label ?: "None yet"
        val (headline, summary) = buildPersonalityCopy(
            savedCount = savedProofs.size,
            passRate = passRate,
            earned = earned,
            spent = spent,
            topCategory = topCatLabel,
            style = celebrationStyle,
        )

        val shareText = buildString {
            appendLine("Habitat Wrapped — $periodLabel")
            appendLine("$headline")
            appendLine("Saved proofs: ${savedProofs.size} ($passRate% pass rate)")
            appendLine("Time Bank: +${earned}m earned / -${spent}m spent (net ${netBalance}m)")
            appendLine("Top category: $topCatLabel")
            if (bestStreak > 0) appendLine("Best streak: ${bestStreak}d (Fri–Sat weekend-safe)")
        }.trim()

        return WrappedRecap(
            period = period,
            periodLabel = periodLabel,
            savedPassCount = savedProofs.size,
            failedCount = failedProofs.size,
            passRatePercent = passRate,
            earnedMinutes = earned,
            spentMinutes = spent,
            netBalanceMinutes = netBalance,
            topCategory = topCatLabel,
            topCategories = topCategories,
            topTags = topTags,
            bestStreakDays = bestStreak,
            collagePhotoPaths = collagePaths,
            headline = headline,
            summaryLine = summary,
            shareText = shareText,
        )
    }

    private fun windowFor(
        period: WrappedPeriod,
        today: LocalDate,
        weekendDays: Set<HabitatWeekday>,
    ): Pair<LocalDate, String> = when (period) {
        WrappedPeriod.WEEKLY -> {
            // Start of week is Sunday when Fri-Sat are weekend days; Monday otherwise.
            val startOfWeek = if (HabitatWeekday.FRIDAY in weekendDays && HabitatWeekday.SATURDAY in weekendDays) {
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
            } else {
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            }
            startOfWeek to "${startOfWeek.format(shortMonthDay)} – ${today.format(shortMonthDay)}"
        }
        WrappedPeriod.MONTHLY -> {
            val start = today.withDayOfMonth(1)
            start to today.format(monthYear)
        }
        WrappedPeriod.YEARLY -> {
            val start = today.withDayOfYear(1)
            start to today.year.toString()
        }
    }

    private fun computeBestStreak(
        activeDates: Set<LocalDate>,
        start: LocalDate,
        end: LocalDate,
        weekendDays: Set<DayOfWeek>,
    ): Int {
        if (activeDates.isEmpty()) return 0
        var best = 0
        var current = 0
        var day = start
        while (!day.isAfter(end)) {
            if (day in activeDates) {
                current += 1
                if (current > best) best = current
            } else if (day.dayOfWeek !in weekendDays) {
                current = 0
            }
            day = day.plusDays(1)
        }
        return best
    }

    private fun buildPersonalityCopy(
        savedCount: Int,
        passRate: Int,
        earned: Int,
        spent: Int,
        topCategory: String,
        style: CelebrationStyle,
    ): Pair<String, String> = when {
        savedCount == 0 ->
            "Clean slate. Zero receipts yet." to
                "Snap one real proof to start filling the collage vault."
        passRate >= 85 && earned >= spent ->
            if (style == CelebrationStyle.EXPRESSIVE_MASCOT) {
                "Certified Non-Bum Era." to "You led with $topCategory and actually kept the receipts."
            } else {
                "Signal over noise." to "$topCategory carried the window with a $passRate% pass rate."
            }
        spent > earned ->
            "Borrowing from Future You." to
                "You spent ${spent}m while banking ${earned}m. Time to stack a few clean $topCategory proofs."
        passRate < 50 ->
            "Rough tape, honest mirror." to
                "A $passRate% pass rate stings, which means the gatekeeper is doing its job."
        else ->
            "Steady receipts." to
                "$savedCount verified proofs with $topCategory up front. Keep stacking boring wins."
    }

    private fun HabitatWeekday.toJavaDayOfWeek(): DayOfWeek = when (this) {
        HabitatWeekday.MONDAY -> DayOfWeek.MONDAY
        HabitatWeekday.TUESDAY -> DayOfWeek.TUESDAY
        HabitatWeekday.WEDNESDAY -> DayOfWeek.WEDNESDAY
        HabitatWeekday.THURSDAY -> DayOfWeek.THURSDAY
        HabitatWeekday.FRIDAY -> DayOfWeek.FRIDAY
        HabitatWeekday.SATURDAY -> DayOfWeek.SATURDAY
        HabitatWeekday.SUNDAY -> DayOfWeek.SUNDAY
    }
}
