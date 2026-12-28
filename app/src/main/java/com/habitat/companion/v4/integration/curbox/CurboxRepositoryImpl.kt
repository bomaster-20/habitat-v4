package com.habitat.companion.v4.integration.curbox

import android.content.Context
import android.os.Bundle
import com.habitat.companion.v4.core.data.db.AppMetaDao
import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.curbox.CurboxBaselineDao
import com.habitat.companion.v4.core.data.db.curbox.CurboxTamperDao
import com.habitat.companion.v4.core.domain.curbox.CurboxBaselineRecord
import com.habitat.companion.v4.core.domain.curbox.CurboxCommandGuard
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionState
import com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.curbox.CurboxJsonParser
import com.habitat.companion.v4.core.domain.curbox.CurboxMode
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperAlert
import com.habitat.companion.v4.core.domain.curbox.RealTeethPolicyEngine
import com.habitat.companion.v4.core.domain.curbox.SpendPhase
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import com.habitat.companion.v4.core.domain.friction.BluntQuotePool
import com.habitat.companion.v4.core.domain.repository.CurboxRepository
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.repository.RefundResult
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.SpendResult
import com.habitat.companion.v4.core.domain.repository.TimeBankRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Real Curbox Dual-Mode repository: Option 3 (Unlock Key) + Option 2 (Backup Focus) + Watchdog + SingleFlight spine. */
class CurboxRepositoryImpl(
    context: Context,
    database: HabitatDatabase,
    baselineDao: CurboxBaselineDao,
    private val tamperDao: CurboxTamperDao,
    appMetaDao: AppMetaDao,
    private val timeBankRepository: TimeBankRepository,
    private val settingsRepository: SettingsRepository,
    private val notifier: CurboxTamperNotifier,
    private val clock: HabitatClock,
) : CurboxRepository {
    private val appPkg = context.applicationContext.packageName
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _snapshot = MutableStateFlow(CurboxSnapshot())
    override val snapshot: StateFlow<CurboxSnapshot> = _snapshot.asStateFlow()
    private var timerJob: Job? = null

    private val client = CurboxBinderClient(context, nowEpochMsProvider = clock::wallNowMs) { event ->
        when (event) {
            is BinderEvent.Connected -> scope.launch { refreshAll() }
            BinderEvent.Disconnected -> {
                markConnection(CurboxConnectionStatus.BINDER_DIED, "Curbox restarted — auto-rebinding on resume.")
                scope.launch { rebindOnResume() }
            }
            BinderEvent.Died -> markConnection(CurboxConnectionStatus.BINDER_DIED, "Binder died — tap Re-Bind.")
            is BinderEvent.NullBinding -> markConnection(CurboxConnectionStatus.NOT_INSTALLED, "Null binding for ${event.packageName}.")
            is BinderEvent.Changed -> scope.launch { refreshAll() }
        }
    }

    private val tamperCoordinator = CurboxTamperCoordinator(client, database, baselineDao, tamperDao, appMetaDao, timeBankRepository, notifier, clock)
    private val timerController = CurboxUnlockTimerController(appMetaDao, notifier, clock)

    override val baselines: Flow<List<CurboxBaselineRecord>> = baselineDao.observeAll().map { rows ->
        rows.map { CurboxBaselineRecord(it.groupKey, it.kind, it.displayName, it.sha256Hash, it.itemCount, it.updatedAtEpochMs) }
    }
    override val activeTamperAlerts: Flow<List<CurboxTamperAlert>> = tamperDao.observeActive().map { rows ->
        rows.mapIndexed { i, r -> CurboxTamperAlert(r.id, r.groupKey, r.summary, BluntQuotePool.tamperCalloutFor(i), r.detectedAtEpochMs, r.dismissed) }
    }

    init { scope.launch { syncTimerStateAndSchedule() } }

    override fun discoverAndConnect(preferredPackage: String?) {
        val found = client.discoverInstallations()
        if (found.isEmpty()) {
            _snapshot.update { it.copy(connection = CurboxConnectionState(CurboxConnectionStatus.NOT_INSTALLED), wireLogs = client.wireLogs()) }
            return
        }
        val chosen = preferredPackage?.let { p -> found.firstOrNull { it.packageName == p } } ?: if (found.size == 1) found.first() else null
        if (chosen == null) {
            _snapshot.update { it.copy(connection = CurboxConnectionState(CurboxConnectionStatus.PICK_INSTALLATION, installations = found, statusNote = "Multiple Curbox installs found. Choose one."), wireLogs = client.wireLogs()) }
            return
        }
        _snapshot.update { it.copy(connection = CurboxConnectionState(CurboxConnectionStatus.CONNECTING, selectedPackage = chosen.packageName, installations = found)) }
        if (preferredPackage.isNullOrBlank()) scope.launch { settingsRepository.setSelectedCurboxPackage(chosen.packageName) }
        if (!client.connect(chosen.packageName)) markConnection(CurboxConnectionStatus.BINDER_DIED, "bindService() rejected.")
    }

    override fun selectInstallation(packageName: String) {
        scope.launch { settingsRepository.setSelectedCurboxPackage(packageName); discoverAndConnect(packageName) }
    }

    override suspend fun rebindOnResume() {
        val s = settingsRepository.settings.first()
        if (s.selectedCurboxPackage.isNullOrBlank()) {
            discoverAndConnect(null)
        } else if (client.rebindIfNeeded(s.selectedCurboxPackage)) {
            refreshAll()
        }
    }

    override suspend fun refreshAll() {
        val pkg = client.currentBoundPackage() ?: return
        val version = client.apiVersion() ?: run {
            _snapshot.update { it.copy(connection = it.connection.copy(isBound = client.isBound(), isBinderAlive = client.isBinderAlive()), wireLogs = client.wireLogs()) }
            return
        }
        val granted = client.isGranted()
        if (!granted) {
            _snapshot.update { it.copy(connection = it.connection.copy(CurboxConnectionStatus.PERMISSION_NEEDED, pkg, version, isGranted = false, isBound = client.isBound(), isBinderAlive = client.isBinderAlive()), wireLogs = client.wireLogs()) }
            return
        }
        client.ensureListenerRegistered(version)
        val settings = settingsRepository.settings.first()
        val resolvedPolicy = RealTeethPolicyEngine.resolveEffectivePolicy(settings.realTeethPolicy, settings.pendingRealTeethPolicy, settings.pendingRealTeethEffectiveAtMs, clock.wallNowMs())
        if (resolvedPolicy.appliedImmediately) settingsRepository.setRealTeethTransition(resolvedPolicy.activePolicy, null, 0L)
        val focus = CurboxJsonParser.parseFocusActiveQuery(client.query("FOCUS_ACTIVE")) ?: return
        val screenTime = CurboxJsonParser.parseScreenTimeTodayQuery(client.query("SCREENTIME_TODAY"))
        val reels = CurboxJsonParser.parseReelsTodayQuery(client.query("REELS_TODAY"))
        val groups = CurboxJsonParser.parseFocusGroupsList(client.list("FOCUS_GROUPS")).orEmpty()
        val history = if (CurboxCommandGuard.supportsUsageHistory(version)) CurboxJsonParser.parseUsageHistoryList(client.list("USAGE_HISTORY")).orEmpty() else emptyList()
        val conditions = if (CurboxCommandGuard.supportsUnlockConditions(version)) CurboxJsonParser.parseUnlockConditionsList(client.list("UNLOCK_CONDITIONS")).orEmpty() else emptyList()
        val keyCheck = CurboxDualModeEngine.verifyUnlockKeyRegistration(conditions, appPkg, settings.curboxUnlockConditionId, CheckRequirementActivity::class.java.name)
        val eval = tamperCoordinator.evaluate(version, history, timerController.isActive(), settings.usageToleranceMinutes, resolvedPolicy.activePolicy, settings.tamperNotificationsEnabled)
        val activeTimer = timerController.current()
        _snapshot.update {
            it.copy(
                connection = it.connection.copy(CurboxConnectionStatus.CONNECTED, pkg, version, isGranted = true, isBound = client.isBound(), isBinderAlive = client.isBinderAlive(), statusNote = null),
                focusState = focus, focusGroups = groups, appBlockerGroups = eval.appBlockerGroups, unlockConditions = conditions,
                screenTimeTodayMinutes = screenTime, reelsToday = reels, usageHistory = history, unlockConditionRegistered = keyCheck.verified,
                baselineCount = eval.baselineCount, integrityReport = eval.report, watchedPackages = tamperCoordinator.getWatchedPackages(),
                wireLogs = client.wireLogs(), activeUnlockEndsAtMs = activeTimer?.takeIf { t -> !t.relockSent && t.endsAtEpochMs > clock.wallNowMs() }?.endsAtEpochMs ?: 0L,
                activeUnlockLabel = activeTimer?.label.orEmpty(), tamperEnforcementActive = eval.enforcementActive, streakWipedToday = eval.streakWipedToday,
                companionHostingActive = settings.companionHostEnabled && CurboxCommandGuard.supportsListenersAndCompanion(version),
            )
        }
    }

    override suspend fun registerUnlockCondition(conditionId: String, label: String): String {
        val version = client.apiVersion() ?: run { setMessage("Unlock key registration: DISCONNECTED"); return "DISCONNECTED" }
        if (!CurboxCommandGuard.supportsUnlockConditions(version)) { setMessage("Unlock key registration: REQUIRES_API_V3 (api=v$version)"); return "REQUIRES_API_V3" }
        val args = Bundle().apply { putString("id", conditionId); putString("label", label); putString("activity", CheckRequirementActivity::class.java.name) }
        val res = client.execute(CurboxCommandGuard.CMD_REGISTER_UNLOCK_CONDITION, args) ?: "FAILED"
        setMessage("Unlock key registration: $res"); refreshAll(); return res
    }

    override suspend fun verifyUnlockKeyRegistration(conditionId: String): CurboxDualModeEngine.UnlockKeyVerification {
        val version = client.apiVersion() ?: return CurboxDualModeEngine.UnlockKeyVerification(false, null, "Not bound to Curbox.")
        if (!CurboxCommandGuard.supportsUnlockConditions(version)) return CurboxDualModeEngine.UnlockKeyVerification(false, null, "Curbox API v3+ required.")
        val list = CurboxJsonParser.parseUnlockConditionsList(client.list("UNLOCK_CONDITIONS")).orEmpty()
        val check = CurboxDualModeEngine.verifyUnlockKeyRegistration(list, appPkg, conditionId, CheckRequirementActivity::class.java.name)
        _snapshot.update { it.copy(unlockConditions = list, unlockConditionRegistered = check.verified, wireLogs = client.wireLogs(), lastMessage = check.reason) }
        return check
    }

    override suspend fun removeUnlockCondition(conditionId: String): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        if (!CurboxCommandGuard.supportsUnlockConditions(version)) return "REQUIRES_API_V3"
        val res = client.execute(CurboxCommandGuard.CMD_REMOVE_UNLOCK_CONDITION, Bundle().apply { putString("id", conditionId) }) ?: "FAILED"
        setMessage("Unlock key removed: $res"); refreshAll(); return res
    }

    override suspend fun startFocus(groupId: String, minutes: Int, pomodoroRounds: Int, pomodoroBreakMinutes: Int): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        val safeMins = minutes.coerceAtLeast(1)
        val args = Bundle().apply {
            putString("target", groupId); putInt("minutes", safeMins)
            if (CurboxCommandGuard.supportsExactFocusEnd(version)) putLong("ends_at", clock.wallNowMs() + safeMins.toLong() * 60_000L)
            if (CurboxCommandGuard.supportsPomodoroAndDetails(version) && pomodoroRounds in 2..12) {
                putInt("pomodoro_rounds", pomodoroRounds); putInt("pomodoro_focus_minutes", safeMins)
                putInt("pomodoro_break_minutes", pomodoroBreakMinutes.coerceIn(1, 30)); putString("pomodoro_phase", "FOCUS")
            }
        }
        val res = client.execute(CurboxCommandGuard.CMD_START_FOCUS, args) ?: "FAILED"
        setMessage("Start focus: $res"); refreshAll(); return res
    }

    override suspend fun stopFocusIfExitable(): String {
        val current = _snapshot.value
        val activeGroup = current.focusGroups.firstOrNull { it.id == current.focusState.groupId }
        return try {
            val res = client.execute(CurboxCommandGuard.CMD_STOP_FOCUS, Bundle(), exitable = activeGroup?.exitable) ?: "FAILED"
            setMessage("Stop focus: $res"); refreshAll(); res
        } catch (ex: SecurityException) {
            setMessage(ex.message ?: "Session is unbreakable."); "DENIED_UNBREAKABLE"
        }
    }

    override suspend fun spendAndUnlockBackupMode(minutes: Int, label: String): SpendResult {
        val settings = settingsRepository.settings.first()
        val snap = _snapshot.value
        val targetGroup = snap.focusGroups.firstOrNull { it.id == settings.backupFocusGroupId }
            ?: snap.focusGroups.firstOrNull { it.id == snap.focusState.groupId }
        val exitCheck = CurboxDualModeEngine.checkFocusGroupExitable(targetGroup)
        if (!exitCheck.allowedToStop) return SpendResult.Rejected(exitCheck.reason)
        val balance = timeBankRepository.getBalanceMinutes()
        if (balance < minutes) return SpendResult.InsufficientBalance(balance, minutes)
        val txId = "backup_${clock.wallNowMs()}_$minutes"
        val pending = TwoPhaseSpendCoordinator.begin(txId, minutes)
        val raw = if (CurboxDualModeEngine.isActuallyBlocking(snap.focusState)) stopFocusIfExitable() else "OK"
        val resolved = TwoPhaseSpendCoordinator.resolveFromCurboxResult(pending, raw)
        _snapshot.update { it.copy(lastSpendTxNote = resolved.note, wireLogs = client.wireLogs()) }
        if (resolved.phase != SpendPhase.COMMITTED) return SpendResult.Rejected(resolved.note)
        val spend = timeBankRepository.spendForUnlock(minutes, label, txId, clock.wallNowMs())
        if (spend is SpendResult.Approved) startLocalUnlockTimer(minutes, label, CurboxMode.FOCUS_BACKUP, targetGroup?.id)
        return spend
    }

    override suspend fun startLocalUnlockTimer(minutes: Int, label: String, mode: CurboxMode, backupFocusGroupId: String?) {
        val timer = timerController.start(label, minutes, mode, backupFocusGroupId)
        _snapshot.update { it.copy(activeUnlockEndsAtMs = timer.endsAtEpochMs, activeUnlockLabel = timer.label) }
        syncTimerStateAndSchedule()
    }

    override suspend fun cancelUnlockAndRelock(): RefundResult {
        val active = timerController.current()
        timerController.clear()
        timerJob?.cancel()
        _snapshot.update { it.copy(activeUnlockEndsAtMs = 0L, activeUnlockLabel = "") }
        if (active?.mode == CurboxMode.FOCUS_BACKUP && active.backupFocusGroupId != null) {
            startFocus(active.backupFocusGroupId, 15)
        }
        return timeBankRepository.refundEarlyRelock(clock.wallNowMs())
    }

    override suspend fun setCompanionHosting(enabled: Boolean): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        if (!CurboxCommandGuard.supportsListenersAndCompanion(version)) return "REQUIRES_API_V6"
        val res = client.execute(CurboxCommandGuard.CMD_HOST_COMPANION, Bundle().apply { putBoolean("enable", enabled) }) ?: "FAILED"
        _snapshot.update { it.copy(companionHostingActive = enabled && res == "OK", wireLogs = client.wireLogs()) }
        return res
    }

    override suspend fun setDnd(enabled: Boolean): String =
        client.execute(CurboxCommandGuard.CMD_SET_DND, Bundle().apply { putBoolean("enable", enabled) }) ?: "FAILED"

    override suspend fun snapshotBaselines(): Int {
        val version = client.apiVersion() ?: return 0
        val count = tamperCoordinator.snapshotBaselines(version, _snapshot.value.usageHistory)
        setMessage("Snapshotted $count baseline(s)."); refreshAll(); return count
    }

    override suspend fun setWatchedPackages(packages: Set<String>) {
        tamperCoordinator.setWatchedPackages(packages)
        _snapshot.update { it.copy(watchedPackages = packages) }
        refreshAll()
    }

    override suspend fun restoreFocusGroup(groupId: String): String {
        val version = client.apiVersion() ?: return "DISCONNECTED"
        val res = tamperCoordinator.restoreFocusGroup(version, groupId)
        setMessage("Restore group: $res"); refreshAll(); return res
    }

    override suspend fun runDiagnosticsProbe(kindOrState: String): String {
        val raw = if (kindOrState == "FOCUS_ACTIVE") client.query(kindOrState) else client.list(kindOrState)
        _snapshot.update { it.copy(wireLogs = client.wireLogs(), lastMessage = "$kindOrState: ${raw?.take(60) ?: "null"}") }
        return raw ?: "null"
    }

    override suspend fun dismissTamperAlert(id: Long) = tamperDao.dismiss(id)
    override suspend fun isCurboxGranted(): Boolean = client.isGranted()
    override fun discoveredPackages(): Set<String> = client.discoverInstallations().map { it.packageName }.toSet()
    override fun recordExternalWireLog(command: String, argsSummary: String, response: String) { client.recordWireEvent(command, argsSummary, response); _snapshot.update { it.copy(wireLogs = client.wireLogs()) } }
    override fun disconnect() { timerJob?.cancel(); client.disconnect() }

    private fun syncTimerStateAndSchedule() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (timerController.activeEndsAtMs() > 0L) {
                val fired = timerController.evaluateTick { due ->
                    val relocked = if (due.mode == CurboxMode.FOCUS_BACKUP && due.backupFocusGroupId != null) startFocus(due.backupFocusGroupId, 25) == "OK" else { refreshAll(); false }
                    notifier.notifyUnlockExpired(due.label, relocked)
                    _snapshot.update { it.copy(activeUnlockEndsAtMs = 0L, activeUnlockLabel = "") }
                }
                if (fired) break
                delay(1_000L)
            }
        }
    }

    private fun markConnection(status: CurboxConnectionStatus, note: String) {
        _snapshot.update { it.copy(connection = it.connection.copy(status = status, isBound = client.isBound(), isBinderAlive = client.isBinderAlive(), statusNote = note), wireLogs = client.wireLogs()) }
    }

    private fun setMessage(msg: String) = _snapshot.update { it.copy(lastMessage = msg, wireLogs = client.wireLogs()) }
}
