package com.habitat.companion.v4.core.domain.integrations

/** Single sealed state machine driving top status pills, Settings readiness dots & Integrations cards. */
sealed interface IntegrationState {
    val label: String
    val tone: IntegrationHealthTone

    data object NotInstalled : IntegrationState {
        override val label = "Not installed"
        override val tone = IntegrationHealthTone.CORAL
    }

    data class NeedsPermission(val detail: String = "Permission required") : IntegrationState {
        override val label = "Needs Setup"
        override val tone = IntegrationHealthTone.AMBER
    }

    data class BoundIdle(val detail: String = "Bound · idle") : IntegrationState {
        override val label = "Bound Idle"
        override val tone = IntegrationHealthTone.AMBER
    }

    data class GrantedEmpty(val rawCount: Int, val dropSummary: String) : IntegrationState {
        override val label = if (rawCount == 0) "Empty (0 rows)" else "0 imported ($rawCount raw)"
        override val tone = IntegrationHealthTone.AMBER
    }

    data class PendingExternalDelay(val note: String) : IntegrationState {
        override val label = "Pending Delay"
        override val tone = IntegrationHealthTone.AMBER
    }

    data class Connected(val summary: String) : IntegrationState {
        override val label = "Connected"
        override val tone = IntegrationHealthTone.EMERALD
    }

    data class Fault(val code: String, val detail: String) : IntegrationState {
        override val label = "Error ($code)"
        override val tone = IntegrationHealthTone.CORAL
    }
}

enum class IntegrationHealthTone {
    EMERALD,
    AMBER,
    CORAL,
    NEUTRAL,
}

/** Pure resolver helpers guaranteeing impossible false "Connected" badges. */
object IntegrationStateResolver {
    fun resolveTasksOrg(
        bridgeEnabled: Boolean,
        hasReadPermission: Boolean,
        providerInstalled: Boolean,
        rawCount: Int,
        importedCount: Int,
        lastError: String? = null,
    ): IntegrationState = when {
        lastError != null -> IntegrationState.Fault("READ", lastError)
        !providerInstalled -> IntegrationState.NotInstalled
        !hasReadPermission -> IntegrationState.NeedsPermission("Grant READ_TASKS")
        !bridgeEnabled -> IntegrationState.BoundIdle("Bridge toggle is OFF")
        importedCount <= 0 -> IntegrationState.GrantedEmpty(
            rawCount = rawCount,
            dropSummary = if (rawCount == 0) "Provider returned 0 rows" else "All $rawCount raw rows filtered",
        )
        else -> IntegrationState.Connected("$importedCount tasks live")
    }

    fun resolveGemini(hasApiKey: Boolean, lastPingOk: Boolean?): IntegrationState = when {
        !hasApiKey -> IntegrationState.NeedsPermission("Add API key")
        lastPingOk == false -> IntegrationState.Fault("PING", "Last ping failed")
        else -> IntegrationState.Connected("Key saved")
    }

    fun resolveCalendar(hasRead: Boolean, hasWrite: Boolean, count: Int): IntegrationState = when {
        !hasRead -> IntegrationState.NeedsPermission("Grant READ_CALENDAR")
        !hasWrite -> IntegrationState.BoundIdle("Read-only ($count)")
        else -> IntegrationState.Connected("$count calendars")
    }

    fun resolveCurbox(
        status: com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus,
        isGranted: Boolean,
        isBound: Boolean,
        hasTamper: Boolean,
        activeUnlock: Boolean,
        unlockKeyRegistered: Boolean,
        mode: com.habitat.companion.v4.core.domain.curbox.CurboxMode,
    ): IntegrationState = when {
        hasTamper -> IntegrationState.Fault("TAMPER", "Baseline drift or unapproved usage")
        status == com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.NOT_INSTALLED ->
            IntegrationState.NotInstalled
        status == com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.PICK_INSTALLATION ->
            IntegrationState.NeedsPermission("Choose Release or Debug")
        status == com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.PERMISSION_NEEDED || !isGranted ->
            IntegrationState.NeedsPermission("Grant Curbox API")
        status == com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.BINDER_DIED ->
            IntegrationState.Fault("BINDER", "Disconnected — rebind")
        status == com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.CONNECTING || !isBound ->
            IntegrationState.BoundIdle("Binding...")
        activeUnlock ->
            IntegrationState.PendingExternalDelay("Unlocked")
        mode == com.habitat.companion.v4.core.domain.curbox.CurboxMode.UNLOCK_PROVIDER && !unlockKeyRegistered ->
            IntegrationState.BoundIdle("Register unlock key")
        else -> IntegrationState.Connected(mode.pillLabel)
    }
}
