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

    fun supportsUnlockConditions(apiVersion: Int): Boolean = apiVersion >= 3
    fun supportsExactFocusEnd(apiVersion: Int): Boolean = apiVersion >= 4
    fun supportsUsageHistory(apiVersion: Int): Boolean = apiVersion >= 5
    fun supportsListenersAndCompanion(apiVersion: Int): Boolean = apiVersion >= 6
    fun supportsPomodoroAndDetails(apiVersion: Int): Boolean = apiVersion >= 7
}
