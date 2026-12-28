package com.habitat.companion.v4.core.domain.curbox

/**
 * Hard allow-list / deny-list guard for Curbox API commands.
 * Any forbidden weakening/mutating command throws SecurityException immediately.
 */
object CurboxCommandGuard {
    const val CMD_START_FOCUS = "START_FOCUS"
    const val CMD_STOP_FOCUS = "STOP_FOCUS"
    const val CMD_REGISTER_UNLOCK_CONDITION = "REGISTER_UNLOCK_CONDITION"
    const val CMD_REMOVE_UNLOCK_CONDITION = "REMOVE_UNLOCK_CONDITION"
    const val CMD_HOST_COMPANION = "HOST_COMPANION"
    const val CMD_SET_DND = "SET_DND"

    val FORBIDDEN_COMMANDS: Set<String> = setOf(
        "SAVE_FOCUS_GROUP",
        "DELETE_FOCUS_GROUP",
        "SET_APP_BLOCKER_GROUP",
        "SET_KEYWORD_GROUP",
        "SET_KEYWORD_BLOCKER",
        "SET_REEL_BLOCKER",
        "SET_REEL_COUNTER",
        "SET_UI_HIDER",
        "SET_GRAYSCALE_GROUP",
    )

    val ALLOWED_COMMANDS: Set<String> = setOf(
        CMD_START_FOCUS,
        CMD_STOP_FOCUS,
        CMD_REGISTER_UNLOCK_CONDITION,
        CMD_REMOVE_UNLOCK_CONDITION,
        CMD_HOST_COMPANION,
        CMD_SET_DND,
    )

    /**
     * Validates a Curbox execute() command before it ever touches Binder IPC.
     * STOP_FOCUS requires explicit proof that the running focus group is exitable.
     */
    fun requirePermitted(command: String, exitable: Boolean? = null) {
        if (command in FORBIDDEN_COMMANDS) {
            throw SecurityException("Curbox command '$command' is forbidden by Habitat V4 policy.")
        }
        if (command !in ALLOWED_COMMANDS) {
            throw SecurityException("Curbox command '$command' is not in the Habitat V4 allow-list.")
        }
        if (command == CMD_STOP_FOCUS && exitable != true) {
            throw SecurityException("STOP_FOCUS is blocked unless the active session is exitable == true.")
        }
    }

    /**
     * Strictly scoped v7+ restore validator: SAVE_FOCUS_GROUP is ONLY allowed when restoring a
     * non-weakening superset of a snapshotted Focus Group baseline.
     */
    fun requireBaselineRestore(
        apiVersion: Int,
        baseline: CurboxFocusGroupDetail,
        restorePayload: CurboxFocusGroupDetail,
    ) {
        if (!supportsPomodoroAndDetails(apiVersion)) {
            throw SecurityException("Baseline restore requires Curbox API v7+.")
        }
        if (baseline.id.isBlank() || restorePayload.id != baseline.id) {
            throw SecurityException("Restore group ID mismatch.")
        }
        val basePkgs = baseline.packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val nextPkgs = restorePayload.packages.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val baseWebs = baseline.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val nextWebs = restorePayload.websites.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        if (!nextPkgs.containsAll(basePkgs) || !nextWebs.containsAll(baseWebs)) {
            throw SecurityException("Weakening restore payload rejected: missing baseline apps/websites.")
        }
        if (restorePayload.blockMode != baseline.blockMode) {
            throw SecurityException("Weakening restore payload rejected: blockMode mismatch.")
        }
        if (!baseline.exitable && restorePayload.exitable) {
            throw SecurityException("Weakening restore payload rejected: cannot flip exitable to true.")
        }
    }

    const val CMD_SAVE_FOCUS_GROUP_INTERNAL = "SAVE_FOCUS_GROUP"

    fun supportsUnlockConditions(apiVersion: Int): Boolean = apiVersion >= 3
    fun supportsExactFocusEnd(apiVersion: Int): Boolean = apiVersion >= 4
    fun supportsUsageHistory(apiVersion: Int): Boolean = apiVersion >= 5
    fun supportsListenersAndCompanion(apiVersion: Int): Boolean = apiVersion >= 6
    fun supportsPomodoroAndDetails(apiVersion: Int): Boolean = apiVersion >= 7
}
