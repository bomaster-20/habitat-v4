package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineRecord
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionState
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroup
import com.habitat.companion.v4.core.domain.curbox.CurboxFocusState
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.curbox.CurboxUsageDay
import kotlinx.coroutines.flow.Flow

data class CurboxSnapshot(
    val connection: CurboxConnectionState = CurboxConnectionState(),
    val focusState: CurboxFocusState = CurboxFocusState(),
    val focusGroups: List<CurboxFocusGroup> = emptyList(),
    val screenTimeTodayMinutes: Int? = null,
    val reelsToday: Int? = null,
    val usageHistory: List<CurboxUsageDay> = emptyList(),
    val unlockConditionRegistered: Boolean = false,
    val baselineCount: Int = 0,
    val lastMessage: String? = null,
)

interface CurboxRepository {
    val snapshot: Flow<CurboxSnapshot>
    val baselines: Flow<List<CurboxBaselineRecord>>
    val activeTamperAlerts: Flow<List<CurboxTamperAlert>>

    fun discoverAndConnect(preferredPackage: String? = null)
    fun selectInstallation(packageName: String)
    suspend fun refreshAll()
    suspend fun registerUnlockCondition(conditionId: String, label: String): String
    suspend fun removeUnlockCondition(conditionId: String): String
    suspend fun startFocus(
        groupId: String,
        minutes: Int,
        pomodoroRounds: Int = 0,
        pomodoroBreakMinutes: Int = 5,
    ): String
    suspend fun stopFocusIfExitable(): String
    suspend fun setCompanionHosting(enabled: Boolean): String
    suspend fun setDnd(enabled: Boolean): String
    suspend fun snapshotBaselines(): Int
    suspend fun dismissTamperAlert(id: Long)
    fun disconnect()
}
