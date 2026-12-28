package com.habitat.companion.v4.core.domain.curbox

/**
 * Pure-Kotlin coordinator for Curbox Dual-Mode Engine:
 * - Option 3 (PRIMARY): UNLOCK_PROVIDER (REGISTER_UNLOCK_CONDITION + CHECK_UNLOCK_CONDITION)
 * - Option 2 (BACKUP): FOCUS_BACKUP (START_FOCUS / STOP_FOCUS + Pomodoro break awareness)
 */
object CurboxDualModeEngine {
    const val WARNING_LEAD_MS = 60_000L

    data class ExitableCheckResult(
        val allowedToStop: Boolean,
        val reason: String,
    )

    data class UnlockTimerDecision(
        val shouldFire60sWarning: Boolean,
        val shouldRelockNow: Boolean,
        val remainingMs: Long,
    )

    data class UnlockKeyVerification(
        val verified: Boolean,
        val matched: CurboxUnlockKeyInfo?,
        val reason: String,
    )

    fun verifyUnlockKeyRegistration(
        conditions: List<CurboxUnlockKeyInfo>,
        ownPackage: String,
        conditionId: String,
        expectedActivityName: String,
    ): UnlockKeyVerification {
        val exact = conditions.firstOrNull { entry ->
            entry.packageName == ownPackage &&
                entry.id == conditionId &&
                activityMatches(entry.activityName, ownPackage, expectedActivityName)
        }
        return if (exact != null) {
            UnlockKeyVerification(
                verified = true,
                matched = exact,
                reason = "Verified '${exact.label}' (${exact.id}) registered for $ownPackage.",
            )
        } else {
            val sameId = conditions.firstOrNull { it.packageName == ownPackage && it.id == conditionId }
            val msg = if (sameId != null) {
                "ID '$conditionId' found, but activity '${sameId.activityName}' differs from expected."
            } else {
                "Key '$conditionId' not found in Curbox UNLOCK_CONDITIONS list."
            }
            UnlockKeyVerification(verified = false, matched = sameId, reason = msg)
        }
    }

    private fun activityMatches(reported: String, pkg: String, expected: String): Boolean {
        val normReported = if (reported.startsWith(".")) "$pkg$reported" else reported
        val normExpected = if (expected.startsWith(".")) "$pkg$expected" else expected
        return normReported == normExpected
    }

    fun checkFocusGroupExitable(group: CurboxFocusGroup?): ExitableCheckResult {
        if (group == null) {
            return ExitableCheckResult(
                allowedToStop = false,
                reason = "No Focus Group selected. Create or pick one inside Curbox first.",
            )
        }
        return if (group.exitable) {
            ExitableCheckResult(
                allowedToStop = true,
                reason = "'${group.name}' allows early exit — ready for Backup Mode.",
            )
        } else {
            ExitableCheckResult(
                allowedToStop = false,
                reason = "'${group.name}' has exitable=false. Curbox refuses STOP_FOCUS while running; Bum Time cannot unlock it.",
            )
        }
    }

    /** API v7: NEVER treat a Pomodoro BREAK as still-blocked just because active == true. */
    fun isActuallyBlocking(focusState: CurboxFocusState): Boolean =
        focusState.active && focusState.focusPhase != CurboxFocusPhase.BREAK

    fun focusPhaseLabel(focusState: CurboxFocusState): String = when {
        !focusState.active -> "Inactive"
        focusState.focusPhase == CurboxFocusPhase.BREAK -> "Pomodoro Break (unblocked)"
        focusState.focusPhase == CurboxFocusPhase.FOCUS -> "Pomodoro Focus (blocking)"
        else -> "Focus Active (blocking)"
    }

    fun evaluateUnlockTimer(
        endsAtEpochMs: Long,
        nowEpochMs: Long,
        warningSent: Boolean,
        relockSent: Boolean,
    ): UnlockTimerDecision {
        val remaining = (endsAtEpochMs - nowEpochMs).coerceAtLeast(0L)
        val shouldWarn = !warningSent && remaining in 1L..WARNING_LEAD_MS
        val shouldRelock = !relockSent && remaining == 0L
        return UnlockTimerDecision(
            shouldFire60sWarning = shouldWarn,
            shouldRelockNow = shouldRelock,
            remainingMs = remaining,
        )
    }

    fun modeSummary(mode: CurboxMode, backupGroup: CurboxFocusGroup?): String = when (mode) {
        CurboxMode.UNLOCK_PROVIDER ->
            "Uses Curbox's official Warning Screen unlock key so Change Delay stays intact."
        CurboxMode.FOCUS_BACKUP ->
            if (backupGroup == null) {
                "Backup Mode (Focus Group): keeps Change Delay on separate App Blocker rules."
            } else {
                "Backup Mode (${backupGroup.name}): ${if (backupGroup.exitable) "exitable" else "locked unbreakable"}."
            }
    }
}
// slice-a-sync
