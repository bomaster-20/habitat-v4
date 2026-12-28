package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineRecord
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionState
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroup
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusState
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupCountSummary
import com.habitat.companion.v4.core.domain.curbox.CurboxIntegrityReport
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.curbox.CurboxUnlockKeyInfo
import com.habitat.companion.v4.core.domain.curbox.CurboxUsageDay
import com.habitat.companion.v4.core.domain.curbox.CurboxWireLogEntry
import kotlinx.coroutines.flow.Flow

data class CurboxSnapshot(
    val connection: CurboxConnectionState = CurboxConnectionState(),
    val focusState: CurboxFocusState = CurboxFocusState(),
    val focusGroups: List<CurboxFocusGroup> = emptyList(),
    val appBlockerGroups: List<CurboxGroupCountSummary> = emptyList(),
    val unlockConditions: List<CurboxUnlockKeyInfo> = emptyList(),
    val screenTimeTodayMinutes: Int? = null,
    val reelsToday: Int? = null,
    val usageHistory: List<CurboxUsageDay> = emptyList(),
    val unlockConditionRegistered: Boolean = false,
    val baselineCount: Int = 0,
    val integrityReport: CurboxIntegrityReport = CurboxIntegrityReport(),
    val watchedPackages: Set<String> = emptySet(),
    val wireLogs: List<CurboxWireLogEntry> = emptyList(),
    val activeUnlockEndsAtMs: Long = 0L,
    val activeUnlockLabel: String = "",
    val tamperEnforcementActive: Boolean = false,
    val streakWipedToday: Boolean = false,
    val lastSpendTxNote: String? = null,
    val companionHostingActive: Boolean = false,
    val lastMessage: String? = null,
)

interface CurboxRepository {
    val snapshot: Flow<CurboxSnapshot>
    val baselines: Flow<List<CurboxBaselineRecord>>
    val activeTamperAlerts: Flow<List<CurboxTamperAlert>>

    fun discoverAndConnect(preferredPackage: String? = null)
    fun selectInstallation(packageName: String)
    suspend fun rebindOnResume()
    suspend fun refreshAll()
    suspend fun registerUnlockCondition(conditionId: String, label: String): String
    suspend fun verifyUnlockKeyRegistration(conditionId: String): CurboxDualModeEngine.UnlockKeyVerification
    suspend fun removeUnlockCondition(conditionId: String): String
    suspend fun startFocus(
        groupId: String,
        minutes: Int,
        pomodoroRounds: Int = 0,
        pomodoroBreakMinutes: Int = 5,
    ): String
    suspend fun stopFocusIfExitable(): String
    suspend fun spendAndUnlockBackupMode(minutes: Int, label: String): SpendResult
    suspend fun startLocalUnlockTimer(minutes: Int, label: String, mode: CurboxMode, backupFocusGroupId: String?)
    suspend fun cancelUnlockAndRelock(): RefundResult
    suspend fun setCompanionHosting(enabled: Boolean): String
    suspend fun setDnd(enabled: Boolean): String
    suspend fun snapshotBaselines(): Int
    suspend fun setWatchedPackages(packages: Set<String>)
    suspend fun restoreFocusGroup(groupId: String): String
    suspend fun runDiagnosticsProbe(kindOrState: String): String
    suspend fun dismissTamperAlert(id: Long)
    suspend fun isCurboxGranted(): Boolean
    fun discoveredPackages(): Set<String>
    fun recordExternalWireLog(command: String, argsSummary: String, response: String)
    fun disconnect()
}
