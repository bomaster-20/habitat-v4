package com.habitat.companion.v4.core.domain.curbox

import kotlinx.serialization.Serializable

@Serializable
data class CurboxInstallation(
    val packageName: String,
    val label: String,
)

enum class CurboxConnectionStatus {
    NOT_INSTALLED,
    PICK_INSTALLATION,
    CONNECTING,
    PERMISSION_NEEDED,
    CONNECTED,
    BINDER_DIED,
}

@Serializable
data class CurboxConnectionState(
    val status: CurboxConnectionStatus = CurboxConnectionStatus.NOT_INSTALLED,
    val selectedPackage: String? = null,
    val apiVersion: Int = 0,
    val isGranted: Boolean = false,
    val installations: List<CurboxInstallation> = emptyList(),
    val statusNote: String? = null,
)

enum class CurboxFocusPhase {
    NONE,
    FOCUS,
    BREAK,
    ;

    val isBlocking: Boolean
        get() = this != BREAK
}

@Serializable
data class CurboxFocusState(
    val active: Boolean = false,
    val groupName: String = "",
    val groupId: String = "",
    val remainingMinutes: Int = 0,
    val endsAtEpochMs: Long = 0L,
    val focusPhase: CurboxFocusPhase = CurboxFocusPhase.NONE,
    val pomodoroFocusMinutes: Int = 0,
    val pomodoroBreakMinutes: Int = 0,
    val pomodoroRounds: Int = 0,
    val pomodoroCompleted: Int = 0,
) {
    /** True only when a session is live AND not currently on a Pomodoro BREAK phase. */
    val isActivelyBlocking: Boolean
        get() = active && focusPhase.isBlocking
}

@Serializable
data class CurboxFocusGroup(
    val id: String,
    val name: String,
    val appsCount: Int = 0,
    val websitesCount: Int = 0,
    val blockMode: String = "BLOCK_SELECTED",
    val exitable: Boolean = true,
    val autoTurnOnDnd: Boolean = false,
)

/** v7+ FOCUS_GROUP_DETAILS carrying sorted packages and websites for exact SHA-256 tamper hashing. */
@Serializable
data class CurboxFocusGroupDetail(
    val id: String,
    val name: String,
    val appsCount: Int = 0,
    val blockMode: String = "BLOCK_SELECTED",
    val exitable: Boolean = true,
    val autoTurnOnDnd: Boolean = false,
    val packages: List<String> = emptyList(),
    val websites: List<String> = emptyList(),
)

enum class CurboxGroupKind(val label: String) {
    FOCUS_DETAIL("Focus Group"),
    APP_BLOCKER("App Blocker"),
    KEYWORD("Keyword"),
    GRAYSCALE("Grayscale"),
}

/** Honest count-only summary for standalone groups whose inner app/keyword lists are not exposed. */
@Serializable
data class CurboxGroupCountSummary(
    val id: String,
    val kind: CurboxGroupKind,
    val name: String,
    val isActive: Boolean,
    val itemCount: Int,
)

@Serializable
data class CurboxUsageApp(
    val packageName: String,
    val label: String,
    val ms: Long,
    val launches: Int,
)

@Serializable
data class CurboxUsageWebsite(
    val domain: String,
    val ms: Long,
)

@Serializable
data class CurboxUsageDay(
    val date: String,
    val screenTimeMs: Long,
    val apps: List<CurboxUsageApp> = emptyList(),
    val websites: List<CurboxUsageWebsite> = emptyList(),
)

@Serializable
data class CurboxBaselineRecord(
    val groupKey: String,
    val kind: String,
    val displayName: String,
    val sha256Hash: String,
    val itemCount: Int,
    val updatedAtEpochMs: Long,
)

@Serializable
data class CurboxTamperAlert(
    val id: Long = 0L,
    val groupKey: String,
    val summary: String,
    val callout: String,
    val detectedAtEpochMs: Long,
    val dismissed: Boolean = false,
)
