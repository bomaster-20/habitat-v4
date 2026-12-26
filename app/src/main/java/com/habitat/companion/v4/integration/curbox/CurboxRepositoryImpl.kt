package com.habitat.companion.v4.integration.curbox

import android.content.Context
import android.os.Bundle
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineRecord
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionState
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxJsonParser
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Real Curbox Option C repository wrapping CurboxBinderClient, CurboxCommandGuard,
 * version-gated API v7 calls, and CurboxTamperCoordinator.
 */
class CurboxRepositoryImpl(
    context: Context,
    database: HabitatDatabase,
    baselineDao: CurboxBaselineDao,
    private val tamperDao: CurboxTamperDao,
    private val settingsRepository: SettingsRepository,
    notifier: CurboxTamperNotifier,
) : CurboxRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _snapshot = MutableStateFlow(CurboxSnapshot())
    override val snapshot: StateFlow<CurboxSnapshot> = _snapshot.asStateFlow()

    private val client = CurboxBinderClient(context) { event ->
        when (event) {
            is BinderEvent.Connected -> scope.launch { refreshAll() }
            BinderEvent.Disconnected -> markConnection(CurboxConnectionStatus.BINDER_DIED, "Service disconnected — tap Reconnect.")
            BinderEvent.Died -> markConnection(CurboxConnectionStatus.BINDER_DIED, "Binder died — tap Reconnect.")
            is BinderEvent.NullBinding -> markConnection(CurboxConnectionStatus.NOT_INSTALLED, "Null binding for ${event.packageName}.")
            is BinderEvent.Changed -> scope.launch { refreshAll() }
        }
    }

    private val tamperCoordinator = CurboxTamperCoordinator(client, database, baselineDao, tamperDao, notifier)

    override val baselines: Flow<List<CurboxBaselineRecord>> = baselineDao.observeAll().map { rows ->
        rows.map { r ->
            CurboxBaselineRecord(r.groupKey, r.kind, r.displayName, r.sha256Hash, r.itemCount, r.updatedAtEpochMs)
        }
    }

    override val activeTamperAlerts: Flow<List<CurboxTamperAlert>> = tamperDao.observeActive().map { rows ->
        rows.mapIndexed { idx, r ->
            CurboxTamperAlert(r.id, r.groupKey, r.summary, BluntQuotePool.tamperCalloutFor(idx), r.detectedAtEpochMs, r.dismissed)
        }
    }

    override fun discoverAndConnect(preferredPackage: String?) {
        val found = client.discoverInstallations()
        if (found.isEmpty()) {
            _snapshot.update { it.copy(connection = CurboxConnectionState(CurboxConnectionStatus.NOT_INSTALLED)) }
            return
        }
        val matched = preferredPackage?.let { pref -> found.firstOrNull { it.packageName == pref } }
        val chosen = matched ?: if (found.size == 1) found.first() else null
        if (chosen == null) {
            _snapshot.update {
                it.copy(
                    connection = CurboxConnectionState(
                        status = CurboxConnectionStatus.PICK_INSTALLATION,
                        installations = found,
                        statusNote = "Multiple Curbox installs detected. Choose one package.",
                    ),
                )
            }
            return
        }
        _snapshot.update {
            it.copy(
                connection = CurboxConnectionState(
                    status = CurboxConnectionStatus.CONNECTING,
                    selectedPackage = chosen.packageName,
                    installations = found,
                ),
            )
        }
        if (!client.connect(chosen.packageName)) {
            markConnection(CurboxConnectionStatus.BINDER_DIED, "bindService() rejected.")
        }
    }

    override fun selectInstallation(packageName: String) {
        scope.launch {
            settingsRepository.setSelectedCurboxPackage(packageName)
            discoverAndConnect(packageName)
        }
    }

    override suspend fun refreshAll() {
        val pkg = client.currentBoundPackage() ?: return
        val version = client.apiVersion() ?: return
        val granted = client.isGranted() ?: false
        if (!granted) {
            _snapshot.update {
                it.copy(
                    connection = it.connection.copy(
                        status = CurboxConnectionStatus.PERMISSION_NEEDED,
                        selectedPackage = pkg,
                        apiVersion = version,
                        isGranted = false,
                    ),
                )
            }
            return
        }
        client.ensureListenerRegistered(version)
        val settings = settingsRepository.settings.first()
        val focus = CurboxJsonParser.parseFocusActiveQuery(client.query("FOCUS_ACTIVE")) ?: return
        val screenTime = CurboxJsonParser.parseScreenTimeTodayQuery(client.query("SCREENTIME_TODAY"))
        val reels = CurboxJsonParser.parseReelsTodayQuery(client.query("REELS_TODAY"))
        val groups = CurboxJsonParser.parseFocusGroupsList(client.list("FOCUS_GROUPS")).orEmpty()
        val history = if (CurboxCommandGuard.supportsUsageHistory(version)) {
            CurboxJsonParser.parseUsageHistoryList(client.list("USAGE_HISTORY")).orEmpty()
        } else {
            emptyList()
        }
        val condRaw = if (CurboxCommandGuard.supportsUnlockConditions(version)) client.list("UNLOCK_CONDITIONS") else null
        val registered = condRaw?.contains("\"${settings.curboxUnlockConditionId}\"") == true
        val baselineCount = tamperCoordinator.evaluate(version, settings.tamperNotificationsEnabled)

        _snapshot.update {
            it.copy(
                connection = it.connection.copy(
                    status = CurboxConnectionStatus.CONNECTED,
                    selectedPackage = pkg,
                    apiVersion = version,
                    isGranted = true,
                    statusNote = null,
                ),
                focusState = focus,
                focusGroups = groups,
                screenTimeTodayMinutes = screenTime,
                reelsToday = reels,
                usageHistory = history,
                unlockConditionRegistered = registered,
                baselineCount = baselineCount,
            )
        }
    }

    override suspend fun registerUnlockCondition(conditionId: String, label: String): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        if (!CurboxCommandGuard.supportsUnlockConditions(version)) return "REQUIRES_API_V3"
        val args = Bundle().apply {
            putString("id", conditionId)
            putString("label", label)
            putString("activity", CheckRequirementActivity::class.java.name)
        }
        val res = client.execute(CurboxCommandGuard.CMD_REGISTER_UNLOCK_CONDITION, args) ?: "FAILED"
        setMessage("Register unlock condition: $res")
        refreshAll()
        return res
    }

    override suspend fun removeUnlockCondition(conditionId: String): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        if (!CurboxCommandGuard.supportsUnlockConditions(version)) return "REQUIRES_API_V3"
        val res = client.execute(
            CurboxCommandGuard.CMD_REMOVE_UNLOCK_CONDITION,
            Bundle().apply { putString("id", conditionId) },
        ) ?: "FAILED"
        setMessage("Remove unlock condition: $res")
        refreshAll()
        return res
    }

    override suspend fun startFocus(groupId: String, minutes: Int, pomodoroRounds: Int, pomodoroBreakMinutes: Int): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        val safeMinutes = minutes.coerceAtLeast(1)
        val args = Bundle().apply {
            putString("target", groupId)
            putInt("minutes", safeMinutes)
            if (CurboxCommandGuard.supportsExactFocusEnd(version)) {
                putLong("ends_at", System.currentTimeMillis() + safeMinutes.toLong() * 60_000L)
            }
            if (CurboxCommandGuard.supportsPomodoroAndDetails(version) && pomodoroRounds in 2..12) {
                putInt("pomodoro_rounds", pomodoroRounds)
                putInt("pomodoro_focus_minutes", safeMinutes)
                putInt("pomodoro_break_minutes", pomodoroBreakMinutes.coerceIn(1, 30))
                putString("pomodoro_phase", "FOCUS")
            }
        }
        val res = client.execute(CurboxCommandGuard.CMD_START_FOCUS, args) ?: "FAILED"
        setMessage("Start focus: $res")
        refreshAll()
        return res
    }

    override suspend fun stopFocusIfExitable(): String {
        val current = _snapshot.value
        val activeGroup = current.focusGroups.firstOrNull { it.id == current.focusState.groupId }
        return try {
            val res = client.execute(CurboxCommandGuard.CMD_STOP_FOCUS, Bundle(), exitable = activeGroup?.exitable == true) ?: "FAILED"
            setMessage("Stop focus: $res")
            refreshAll()
            res
        } catch (ex: SecurityException) {
            setMessage(ex.message ?: "Session is unbreakable.")
            "DENIED_UNBREAKABLE"
        }
    }

    override suspend fun setCompanionHosting(enabled: Boolean): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        if (!CurboxCommandGuard.supportsListenersAndCompanion(version)) return "REQUIRES_API_V6"
        return client.execute(CurboxCommandGuard.CMD_HOST_COMPANION, Bundle().apply { putBoolean("enable", enabled) }) ?: "FAILED"
    }

    override suspend fun setDnd(enabled: Boolean): String =
        client.execute(CurboxCommandGuard.CMD_SET_DND, Bundle().apply { putBoolean("enable", enabled) }) ?: "FAILED"

    override suspend fun snapshotBaselines(): Int {
        val version = client.apiVersion() ?: return 0
        val count = tamperCoordinator.snapshotBaselines(version)
        setMessage("Snapshotted $count Curbox baselines.")
        refreshAll()
        return count
    }

    override suspend fun dismissTamperAlert(id: Long) = tamperDao.dismiss(id)
    override fun disconnect() = client.disconnect()

    private fun markConnection(status: CurboxConnectionStatus, note: String) {
        _snapshot.update { it.copy(connection = it.connection.copy(status = status, statusNote = note)) }
    }

    private fun setMessage(msg: String) = _snapshot.update { it.copy(lastMessage = msg) }
}
