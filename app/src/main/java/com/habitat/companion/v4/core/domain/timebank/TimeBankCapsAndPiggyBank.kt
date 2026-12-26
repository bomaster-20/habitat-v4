package com.habitat.companion.v4.core.domain.timebank

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import java.util.Calendar
import java.util.TimeZone

data class CategoryCapStatus(
    val category: BumTimeCategory,
    val earnedTodayMinutes: Int,
    val capMinutes: Int,
) {
    val remainingMinutes: Int get() = (capMinutes - earnedTodayMinutes).coerceAtLeast(0)
    val isCapped: Boolean get() = earnedTodayMinutes >= capMinutes
    val progress: Float get() = if (capMinutes <= 0) 1f else (earnedTodayMinutes.toFloat() / capMinutes).coerceIn(0f, 1f)
}

/** Pure Kotlin helper for daily category caps (0:00 reset) and Fri-Sat weekend piggy bank. */
object TimeBankCapsAndPiggyBank {
    const val PIGGY_BANK_RATIO_PERCENT = 20
    const val MAX_SINGLE_UNLOCK_MINUTES = 120

    fun capFor(category: BumTimeCategory, settings: AppSettings): Int = when (category) {
        BumTimeCategory.LABS -> settings.capLabsMinutes
        BumTimeCategory.LECTURES -> settings.capLecturesMinutes
        BumTimeCategory.TASKS -> settings.capTasksMinutes
        BumTimeCategory.ANKI -> settings.capAnkiMinutes
    }.coerceIn(10, 240)

    /** Returns how many minutes may be credited after applying the category daily cap. */
    fun clampCreditToDailyCap(requestedMinutes: Int, earnedTodayMinutes: Int, capMinutes: Int): Int {
        if (requestedMinutes <= 0) return 0
        val remaining = (capMinutes.coerceAtLeast(0) - earnedTodayMinutes.coerceAtLeast(0)).coerceAtLeast(0)
        return requestedMinutes.coerceAtMost(remaining)
    }

    /** Computes the weekend piggy bank stash (20% of positive balance saved for Fri-Sat Egypt weekend). */
    fun computePiggyBankMinutes(
        balanceMinutes: Int,
        weekendDays: Set<HabitatWeekday> = AppSettings.DEFAULT_WEEKEND_DAYS,
        nowEpochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Int {
        if (balanceMinutes <= 0) return 0
        val isWeekend = isWeekendDay(nowEpochMs, weekendDays, timeZone)
        return if (isWeekend) balanceMinutes else (balanceMinutes * PIGGY_BANK_RATIO_PERCENT) / 100
    }

    fun isWeekendDay(
        nowEpochMs: Long,
        weekendDays: Set<HabitatWeekday> = AppSettings.DEFAULT_WEEKEND_DAYS,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowEpochMs }
        val today = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> HabitatWeekday.MONDAY
            Calendar.TUESDAY -> HabitatWeekday.TUESDAY
            Calendar.WEDNESDAY -> HabitatWeekday.WEDNESDAY
            Calendar.THURSDAY -> HabitatWeekday.THURSDAY
            Calendar.FRIDAY -> HabitatWeekday.FRIDAY
            Calendar.SATURDAY -> HabitatWeekday.SATURDAY
            else -> HabitatWeekday.SUNDAY
        }
        return today in weekendDays
    }

    fun startOfDayEpochMs(nowEpochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): Long =
        Calendar.getInstance(timeZone).apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun classifyCategory(label: String, categoryHint: String? = null): BumTimeCategory {
        val token = "${categoryHint.orEmpty()} $label".lowercase()
        return when {
            "lab" in token -> BumTimeCategory.LABS
            "lecture" in token || "lec" in token || "class" in token -> BumTimeCategory.LECTURES
            "anki" in token || "deck" in token || "card" in token -> BumTimeCategory.ANKI
            else -> BumTimeCategory.TASKS
        }
    }

    fun validateUnlockSpend(requestedMinutes: Int, balanceMinutes: Int): String? = when {
        requestedMinutes <= 0 -> "Choose at least 1 minute."
        requestedMinutes > MAX_SINGLE_UNLOCK_MINUTES -> "Single unlock capped at ${MAX_SINGLE_UNLOCK_MINUTES}m."
        requestedMinutes > balanceMinutes -> "Need ${requestedMinutes - balanceMinutes}m more in your bank."
        else -> null
    }
}
