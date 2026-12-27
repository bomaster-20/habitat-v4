package com.habitat.companion.v4.core.domain.calendar

import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
enum class HeatmapMode(val label: String) {
    MONTH("Month"),
    YEAR("Year"),
}

@Serializable
enum class HeatmapMetric(val label: String) {
    ALL("All"),
    FOCUS("Focus"),
    TASKS("Tasks"),
    PROOFS("Proofs"),
    CALENDAR("Calendar"),
}

@Serializable
data class ActivityDaySummary(
    val date: String,
    val focusMinutes: Int = 0,
    val tasksCompleted: Int = 0,
    val proofsPassed: Int = 0,
    val calendarBlocks: Int = 0,
) {
    fun scoreFor(metric: HeatmapMetric): Int = when (metric) {
        HeatmapMetric.ALL -> focusMinutes / 15 + tasksCompleted * 2 + proofsPassed * 3 + calendarBlocks
        HeatmapMetric.FOCUS -> focusMinutes
        HeatmapMetric.TASKS -> tasksCompleted
        HeatmapMetric.PROOFS -> proofsPassed
        HeatmapMetric.CALENDAR -> calendarBlocks
    }

    fun intensityLevel(metric: HeatmapMetric): Int {
        val s = scoreFor(metric)
        if (s <= 0) return 0
        return when (metric) {
            HeatmapMetric.ALL -> when { s >= 10 -> 4; s >= 6 -> 3; s >= 3 -> 2; else -> 1 }
            HeatmapMetric.FOCUS -> when { s >= 90 -> 4; s >= 60 -> 3; s >= 25 -> 2; else -> 1 }
            HeatmapMetric.TASKS -> when { s >= 6 -> 4; s >= 4 -> 3; s >= 2 -> 2; else -> 1 }
            HeatmapMetric.PROOFS -> when { s >= 4 -> 4; s >= 3 -> 3; s >= 2 -> 2; else -> 1 }
            HeatmapMetric.CALENDAR -> when { s >= 5 -> 4; s >= 3 -> 3; s >= 2 -> 2; else -> 1 }
        }
    }
}

@Serializable
data class HeatmapSnapshot(
    val cells: List<ActivityDaySummary>,
    val currentStreakDays: Int,
    val bestStreakDays: Int,
    val totalFocusMinutes: Int,
    val totalTasks: Int,
    val totalProofs: Int,
    val totalCalendarBlocks: Int,
)

/** Pure-Kotlin GitHub-style Activity Heatmap aggregator for single-Canvas rendering. */
object ActivityHeatmapAggregator {
    const val YEAR_CELL_COUNT = 364 // 52 * 7 weeks

    fun build(
        today: LocalDate,
        mode: HeatmapMode,
        byDate: Map<LocalDate, ActivityDaySummary>,
        metric: HeatmapMetric = HeatmapMetric.ALL,
    ): HeatmapSnapshot {
        val count = when (mode) {
            HeatmapMode.MONTH -> today.lengthOfMonth()
            HeatmapMode.YEAR -> YEAR_CELL_COUNT
        }
        val startDate = when (mode) {
            HeatmapMode.MONTH -> today.withDayOfMonth(1)
            HeatmapMode.YEAR -> today.minusDays((count - 1).toLong())
        }
        val cells = (0 until count).map { offset ->
            val d = startDate.plusDays(offset.toLong())
            byDate[d] ?: ActivityDaySummary(date = d.toString())
        }

        // Streak walks backwards from today (allowing today == 0 if yesterday was active).
        var currentStreak = 0
        var cursor = today
        if ((byDate[cursor]?.scoreFor(metric) ?: 0) <= 0) {
            cursor = cursor.minusDays(1)
        }
        while ((byDate[cursor]?.scoreFor(metric) ?: 0) > 0 && currentStreak < 400) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        var bestStreak = 0
        var run = 0
        for (c in cells) {
            if (c.scoreFor(metric) > 0) {
                run++
                if (run > bestStreak) bestStreak = run
            } else {
                run = 0
            }
        }

        return HeatmapSnapshot(
            cells = cells,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak.coerceAtLeast(currentStreak),
            totalFocusMinutes = cells.sumOf { it.focusMinutes },
            totalTasks = cells.sumOf { it.tasksCompleted },
            totalProofs = cells.sumOf { it.proofsPassed },
            totalCalendarBlocks = cells.sumOf { it.calendarBlocks },
        )
    }
}
