package com.habitat.companion.v4.core.domain.vibes

/**
 * Pure Kotlin catalog for all 30 playful vibes & cosmetic Easter eggs.
 * Strictly gated by playfulVibesEnabled (default ON) and zero-cheat.
 */
object PlayfulVibesCatalog {
    fun lateNightOwlLine(hourOfDay: Int, enabled: Boolean): String? =
        if (!enabled || hourOfDay !in 1..4) null
        else "Still up? Knock out one small thing, then sleep."

    fun idleBumTimePulseLine(idleSeconds: Int, enabled: Boolean): String? =
        if (!enabled || idleSeconds < 45) null else "Clock's burning, chief."

    fun streakRank(streakDays: Int): String = when {
        streakDays >= 60 -> "Machine"
        streakDays >= 30 -> "Unbothered"
        streakDays >= 14 -> "Momentum"
        streakDays >= 5 -> "Locked In"
        else -> "Warm-Up"
    }

    fun weekendPiggyLine(isWeekend: Boolean, enabled: Boolean): String? =
        if (enabled && isWeekend) "Weekend stash is live." else null

    val emptyBoardQuips: List<String> = listOf(
        "Suspiciously quiet. Enjoy it while it lasts.",
        "Zero fires burning. Rare achievement.",
        "Empty board — either you crushed it or forgot to add it.",
        "Nothing due. Don't waste the tailwind.",
        "Clean runway. Land one real task.",
        "All clear. Resist inventing fake chores.",
        "Silence on the docket. Read two pages?",
        "No overdue bosses lurking here.",
        "Blank canvas. Keep it honest.",
        "Quiet hours. Small steps still count.",
        "Fresh slate. One Frog beats ten crumbs.",
        "Zero clutter detected.",
    )

    fun emptyBoardQuip(seed: Int, enabled: Boolean): String =
        if (!enabled) "Nothing here yet."
        else emptyBoardQuips[((seed % emptyBoardQuips.size) + emptyBoardQuips.size) % emptyBoardQuips.size]

    fun dialDurationMood(minutes: Int, enabled: Boolean): String = when {
        !enabled -> "$minutes min focus"
        minutes <= 10 -> "Bare minimum (respectable)"
        minutes <= 25 -> "Classic sprint"
        minutes <= 45 -> "Deep dive"
        minutes <= 60 -> "Serious block"
        else -> "Lock the door"
    }

    fun lockedZeroBalanceRoast(enabled: Boolean): String =
        if (enabled) "Earn some first." else "0m available."

    fun lockedFiveTapRoast(tapCount: Int, enabled: Boolean): String? =
        if (enabled && tapCount >= 5) "Nice try. Still locked." else null

    fun rareProofSubtitle(seed: Int, enabled: Boolean): String? =
        if (enabled && ((seed % 10) + 10) % 10 == 0) "Yesterday's desk photo doesn't count." else null

    fun midnightRolloverLine(enabled: Boolean): String =
        if (enabled) "New day. Clean slate." else "Date updated."

    fun frictionLineAt(remainingSeconds: Int, enabled: Boolean): String = when {
        !enabled -> "Hold steady — ${remainingSeconds}s left."
        remainingSeconds > 20 -> "Future you is watching."
        remainingSeconds > 10 -> "Still sure?"
        remainingSeconds > 0 -> "Alright, your call."
        else -> "Unlocked."
    }

    fun undoCopy(isTask: Boolean, enabled: Boolean): String = when {
        !enabled -> "Undone."
        isTask -> "Back on the board."
        else -> "Un-done. Pretend nothing happened."
    }

    fun sixtyMinuteSlackStamp(minutesSpent: Int, alreadyShown: Boolean, enabled: Boolean): String? =
        if (enabled && !alreadyShown && minutesSpent >= 60) "Legitimately earned slack. Enjoy." else null

    fun isSecretUnlocked(tapCount: Int, enabled: Boolean): Boolean = enabled && tapCount >= 7
}
