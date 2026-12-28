package com.habitat.companion.v4.core.domain.curbox

/**
 * Pure-Kotlin decision and wire-diagnostic engine for Curbox Option 3's
 * `CHECK_UNLOCK_CONDITION` handshake (zero `android.*` imports).
 *
 * Completely decoupled from Option 2 (`STOP_FOCUS` / Focus Groups):
 * approval checks only caller identity, valid `condition_id`, non-empty `request_id`,
 * and either an active Bum Time session (0m extra) or `api.isGranted()` + balance.
 */
object CheckRequirementPolicy {
    const val ACTION_CHECK_UNLOCK = "neth.iecal.curbox.api.CHECK_UNLOCK_CONDITION"
    const val MAX_REQUEST_ID_LEN = 100
    const val MAX_ELAPSED_MS = 10L * 60L * 1_000L
    val CONDITION_ID_REGEX = Regex("^[A-Za-z0-9_.]{1,100}$")
    val SPEND_PRESETS_MINUTES: List<Int> = listOf(2, 5, 15, 30, 60)

    data class LaunchInput(
        val action: String?,
        val intentFlags: Int,
        val callingPackage: String?,
        val ownPackage: String,
        val referrer: String?,
        val savedCurboxPackage: String?,
        val discoveredCurboxPackages: Set<String>,
        val configuredConditionId: String,
        val conditionId: String?,
        val requestId: String?,
        val activeUnlockEndsAtMs: Long,
        val nowEpochMs: Long,
        val isDryRunPreview: Boolean,
    )

    sealed interface LaunchDecision {
        data class Allowed(
            val isDryRun: Boolean,
            val resolvedCaller: String,
            val conditionId: String,
            val requestId: String,
            val activeRemainingMs: Long,
            val conditionNote: String?,
        ) : LaunchDecision

        data class Rejected(
            val code: String,
            val reason: String,
        ) : LaunchDecision
    }

    data class ApprovalDecision(
        val approved: Boolean,
        val spendMinutes: Int,
        val code: String,
        val reason: String,
        val usedActiveSession: Boolean = false,
    )

    fun evaluateLaunch(input: LaunchInput): LaunchDecision {
        if (input.action != ACTION_CHECK_UNLOCK && input.isDryRunPreview) {
            val safeSelf = input.callingPackage == null || input.callingPackage == input.ownPackage
            return if (safeSelf) {
                val rem = (input.activeUnlockEndsAtMs - input.nowEpochMs).coerceAtLeast(0L)
                LaunchDecision.Allowed(
                    isDryRun = true,
                    resolvedCaller = input.ownPackage,
                    conditionId = input.configuredConditionId,
                    requestId = "",
                    activeRemainingMs = rem,
                    conditionNote = "Dry-run preview (0m spent).",
                )
            } else {
                LaunchDecision.Rejected(
                    code = "DRY_RUN_FOREIGN_CALLER",
                    reason = "Dry-run preview blocked for external caller '${input.callingPackage}'.",
                )
            }
        }

        if (input.action != ACTION_CHECK_UNLOCK) {
            return LaunchDecision.Rejected(
                code = "ACTION_MISMATCH",
                reason = "Expected action $ACTION_CHECK_UNLOCK, got '${input.action ?: "null"}'.",
            )
        }

        val caller = input.callingPackage
        if (caller.isNullOrBlank()) {
            val flagsHex = "0x${input.intentFlags.toUInt().toString(16)}"
            return LaunchDecision.Rejected(
                code = "CALLING_PACKAGE_NULL",
                reason = "Android reported callingPackage=null (flags=$flagsHex, referrer=${input.referrer ?: "none"}). " +
                    "Curbox must launch with startActivityForResult without NEW_TASK/singleTask.",
            )
        }

        val saved = input.savedCurboxPackage?.trim()?.takeIf { it.isNotEmpty() }
        val allowedCallers = when {
            saved != null && (input.discoveredCurboxPackages.isEmpty() || saved in input.discoveredCurboxPackages) ->
                setOf(saved)
            input.discoveredCurboxPackages.isNotEmpty() -> input.discoveredCurboxPackages
            saved != null -> setOf(saved)
            else -> emptySet()
        }
        if (allowedCallers.isEmpty()) {
            return LaunchDecision.Rejected(
                code = "NO_CURBOX_INSTALLED",
                reason = "No Curbox installation found to match caller '$caller'.",
            )
        }
        if (caller !in allowedCallers) {
            return LaunchDecision.Rejected(
                code = "CALLER_MISMATCH",
                reason = "Caller '$caller' does not match expected Curbox package ${allowedCallers.joinToString("/")}.",
            )
        }

        val condId = input.conditionId?.trim().orEmpty()
        if (condId.isEmpty() || !CONDITION_ID_REGEX.matches(condId)) {
            return LaunchDecision.Rejected(
                code = "CONDITION_ID_INVALID",
                reason = "Missing or invalid condition_id '${input.conditionId ?: "null"}'.",
            )
        }

        val reqId = input.requestId
        if (reqId.isNullOrEmpty() || reqId.length > MAX_REQUEST_ID_LEN) {
            return LaunchDecision.Rejected(
                code = "REQUEST_ID_INVALID",
                reason = "Missing or invalid request_id (len=${reqId?.length ?: 0}, max=$MAX_REQUEST_ID_LEN).",
            )
        }

        val note = if (condId != input.configuredConditionId) {
            "Curbox sent '$condId' (current default is '${input.configuredConditionId}')."
        } else {
            null
        }
        val remainingMs = (input.activeUnlockEndsAtMs - input.nowEpochMs).coerceAtLeast(0L)
        return LaunchDecision.Allowed(
            isDryRun = false,
            resolvedCaller = caller,
            conditionId = condId,
            requestId = reqId,
            activeRemainingMs = remainingMs,
            conditionNote = note,
        )
    }

    fun evaluateActiveSessionApproval(
        activeRemainingMs: Long,
        elapsedSinceLaunchMs: Long,
        maxElapsedMs: Long = MAX_ELAPSED_MS,
    ): ApprovalDecision {
        if (elapsedSinceLaunchMs > maxElapsedMs) {
            return ApprovalDecision(false, 0, "ATTEMPT_EXPIRED", "Attempt expired (>10m). Retry from Curbox.")
        }
        if (activeRemainingMs <= 0L) {
            return ApprovalDecision(false, 0, "SESSION_EXPIRED", "Active Bum Time session has ended.")
        }
        return ApprovalDecision(
            approved = true,
            spendMinutes = 0,
            code = "OK_ACTIVE_SESSION",
            reason = "Approved using active Bum Time session (0m extra).",
            usedActiveSession = true,
        )
    }

    fun evaluateSpendApproval(
        requestedMinutes: Int,
        balanceMinutes: Int,
        curboxGranted: Boolean,
        elapsedSinceLaunchMs: Long,
        maxElapsedMs: Long = MAX_ELAPSED_MS,
    ): ApprovalDecision {
        if (elapsedSinceLaunchMs > maxElapsedMs) {
            return ApprovalDecision(false, 0, "ATTEMPT_EXPIRED", "Attempt expired (>10m). Retry from Curbox.")
        }
        if (requestedMinutes <= 0) {
            return ApprovalDecision(false, 0, "INVALID_DURATION", "Pick a positive unlock duration.")
        }
        if (!curboxGranted) {
            return ApprovalDecision(false, 0, "CURBOX_NOT_GRANTED", "Curbox API permission is not granted yet.")
        }
        if (balanceMinutes < requestedMinutes) {
            return ApprovalDecision(
                approved = false,
                spendMinutes = 0,
                code = "INSUFFICIENT_BALANCE",
                reason = "Need ${requestedMinutes}m, have ${balanceMinutes}m.",
            )
        }
        return ApprovalDecision(
            approved = true,
            spendMinutes = requestedMinutes,
            code = "OK_SPEND_${requestedMinutes}M",
            reason = "Approved (${requestedMinutes}m spent; Option 3 local commit, no STOP_FOCUS).",
        )
    }

    fun formatLaunchSummary(input: LaunchInput): String {
        val flagsHex = "0x${input.intentFlags.toUInt().toString(16)}"
        val exp = input.savedCurboxPackage?.ifBlank { null }
            ?: input.discoveredCurboxPackages.joinToString("/").ifBlank { "none" }
        val remSec = ((input.activeUnlockEndsAtMs - input.nowEpochMs).coerceAtLeast(0L)) / 1_000L
        return "act=${input.action ?: "null"},flags=$flagsHex,caller=${input.callingPackage ?: "null"}," +
            "ref=${input.referrer ?: "none"},exp=$exp,cond=${input.conditionId ?: "null"}," +
            "reqLen=${input.requestId?.length ?: 0},rem=${remSec}s"
    }
}
