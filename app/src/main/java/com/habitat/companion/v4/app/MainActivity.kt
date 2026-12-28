package com.habitat.companion.v4.app

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habitat.companion.v4.core.design.components.HabitatBottomNavigation
import com.habitat.companion.v4.core.design.components.HabitatChromeCommand
import com.habitat.companion.v4.core.design.components.HabitatInlineStatusData
import com.habitat.companion.v4.core.design.components.HabitatSideNavigationRail
import com.habitat.companion.v4.core.design.components.HabitatStaticGradientBackdrop
import com.habitat.companion.v4.core.design.components.HabitatTopFloatingChrome
import com.habitat.companion.v4.core.design.components.HabitatUndoController
import com.habitat.companion.v4.core.design.components.HabitatUndoHost
import com.habitat.companion.v4.core.design.components.LocalFrictionGate
import com.habitat.companion.v4.core.design.components.LocalHabitatChromeCommand
import com.habitat.companion.v4.core.design.components.LocalHabitatInlineStatus
import com.habitat.companion.v4.core.design.components.LocalHabitatUndo
import com.habitat.companion.v4.core.design.components.rememberHabitatChromeScrollController
import com.habitat.companion.v4.core.design.layout.HabitatLayoutProfile
import com.habitat.companion.v4.core.design.layout.LocalHabitatLayout
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.habitatSheetBackdropDepth
import com.habitat.companion.v4.core.design.theme.HabitatTheme
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.curbox.CurboxDualModeEngine
import com.habitat.companion.v4.core.domain.integrations.IntegrationState
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.repository.CurboxSnapshot
import com.habitat.companion.v4.core.domain.timebank.TimeBankSummary
import com.habitat.companion.v4.feature.calendar.CalendarViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as HabitatApplication).container
        setContent { HabitatRootApp(container = container) }
    }

    override fun onStop() {
        super.onStop()
        val container = (application as HabitatApplication).container
        container.appIconSwitcher.applyPendingIconIfQueued()
    }
}

@Composable
private fun HabitatRootApp(container: AppContainer) {
    val context = LocalContext.current
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val curbox by container.curboxRepository.snapshot.collectAsStateWithLifecycle(initialValue = CurboxSnapshot())
    val bank by container.timeBankRepository.summary.collectAsStateWithLifecycle(initialValue = TimeBankSummary())
    val tasks by container.taskRepository.tasks.collectAsStateWithLifecycle(initialValue = emptyList())
    val proofs by container.proofRepository.proofs.collectAsStateWithLifecycle(initialValue = emptyList())
    val calendarVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.factory(container.calendarRepository, container.settingsRepository, container.clock, container.singleFlight),
    )
    val calState by calendarVm.uiState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val onTabsRoute = currentRoute == null || currentRoute == ROUTE_TABS
    val isFullscreenRoute = currentRoute == ROUTE_FOCUS_DIAL || currentRoute == ROUTE_SETUP_WIZARD
    var settingsSubRoute by remember { mutableStateOf<String?>(null) }
    val hideNavForSettingsSub = currentRoute == ROUTE_SETTINGS && (settingsSubRoute == "STUDIO" || settingsSubRoute == "INTEGRATIONS")

    var selectedTabName by rememberSaveable { mutableStateOf(HabitatDestination.HOME.name) }
    val selectedTab = HabitatDestination.entries.firstOrNull { it.name == selectedTabName } ?: HabitatDestination.HOME
    var searchOpen by remember { mutableStateOf(false) }
    var heatmapOpen by remember { mutableStateOf(false) }
    var floatingProofOpen by remember { mutableStateOf(false) }
    var floatingProofTitle by remember { mutableStateOf<String?>(null) }
    var floatingProofTier by remember { mutableStateOf<ProofTier?>(null) }
    var chromeCommand by remember { mutableStateOf(HabitatChromeCommand()) }
    var commandSeq by remember { mutableIntStateOf(0) }
    var settingsSeq by remember { mutableIntStateOf(0) }
    val appScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, container) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) appScope.launch { container.curboxRepository.rebindOnResume() }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val undoController = remember(container.singleFlight, appScope) { HabitatUndoController(container.singleFlight, appScope) }

    val openFloatingProof: (String?, ProofTier?) -> Unit = remember {
        { title, tier -> floatingProofTitle = title; floatingProofTier = tier; floatingProofOpen = true }
    }
    val visibleTabs = remember(settings.themeConfig.showLedgerTab) { HabitatDestination.visibleTabs(settings.themeConfig.showLedgerTab) }
    val pillItems = remember(visibleTabs) { visibleTabs.map { it.toChromeItem() } }
    val settingsItem = remember { HabitatDestination.SETTINGS.toChromeItem() }
    val railItems = remember(visibleTabs) { (visibleTabs + HabitatDestination.SETTINGS).map { it.toChromeItem() } }

    val jumpSettingsTo: (String) -> Unit = remember(navController) {
        { target ->
            settingsSeq++
            chromeCommand = chromeCommand.copy(settingsTargetRoute = target, settingsSeq = settingsSeq)
            selectedTabName = HabitatDestination.SETTINGS.name
            if (navController.currentDestination?.route != ROUTE_SETTINGS) {
                navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
            }
        }
    }
    val selectTab: (HabitatDestination) -> Unit = remember(navController, jumpSettingsTo) {
        { dest ->
            if (dest == HabitatDestination.SETTINGS) {
                if (navController.currentDestination?.route == ROUTE_SETTINGS) jumpSettingsTo("ROOT")
                else {
                    selectedTabName = dest.name
                    navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                }
            } else {
                selectedTabName = dest.name
                if (navController.currentDestination?.route != ROUTE_TABS) navController.popBackStack(ROUTE_TABS, false)
            }
        }
    }
    val selectTabByRoute: (String) -> Unit = remember(selectTab, navController, jumpSettingsTo, openFloatingProof) {
        { route ->
            when (route) {
                ROUTE_FOCUS_DIAL -> navController.navigate(ROUTE_FOCUS_DIAL) { launchSingleTop = true }
                ROUTE_SETUP_WIZARD -> navController.navigate(ROUTE_SETUP_WIZARD) { launchSingleTop = true }
                "proof_floating" -> openFloatingProof(null, null)
                "settings_proof_log" -> jumpSettingsTo("PROOF_LOG")
                "settings_integrations" -> jumpSettingsTo("INTEGRATIONS")
                else -> selectTab(HabitatDestination.fromRoute(route))
            }
        }
    }
    val handleGestureAction: (TabGestureAction) -> Unit = remember(selectTab, navController, jumpSettingsTo, openFloatingProof) {
        { action ->
            when (action) {
                TabGestureAction.FOCUS_DIAL -> navController.navigate(ROUTE_FOCUS_DIAL) { launchSingleTop = true }
                TabGestureAction.CAMERA_1_1 -> openFloatingProof(null, null)
                TabGestureAction.PROOF_VAULT -> jumpSettingsTo("PROOF_LOG")
                TabGestureAction.GLOBAL_SEARCH -> searchOpen = true
                TabGestureAction.SETTINGS_ROOT -> jumpSettingsTo("ROOT")
                TabGestureAction.USE_BUM_TIME -> { selectTab(HabitatDestination.HOME); commandSeq++; chromeCommand = chromeCommand.copy(action = action, seq = commandSeq) }
                TabGestureAction.JUMP_TO_FROG, TabGestureAction.VOICE_YAP -> { selectTab(HabitatDestination.TASKS); commandSeq++; chromeCommand = chromeCommand.copy(action = action, seq = commandSeq) }
                TabGestureAction.NONE -> Unit
            }
        }
    }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val urgentTimer = curbox.focusState.active || bank.activeSession != null
    val chromeController = rememberHabitatChromeScrollController(
        autoHideEnabled = settings.themeConfig.autoHideBottomNav && settings.themeConfig.smartChromeAutoHide,
        urgentTimerActive = urgentTimer,
        forceHidden = isFullscreenRoute || imeVisible || hideNavForSettingsSub,
    )
    val tasksReady = remember(context) { ContextCompat.checkSelfPermission(context, "org.tasks.permission.READ_TASKS") == PackageManager.PERMISSION_GRANTED }
    val calendarReady = remember(context) { container.calendarRepository.hasReadPermission() }
    val inlineStatus = remember(curbox, bank, tasksReady, calendarReady, settings.curboxMode, settings.themeConfig.statusClusterMode, settings.themeConfig.playfulVibesEnabled) {
        val resolvedCurbox = IntegrationStateResolver.resolveCurbox(curbox.connection.status, curbox.connection.isGranted, curbox.connection.isBound, curbox.integrityReport.hasTamper, curbox.activeUnlockEndsAtMs > 0L, curbox.unlockConditionRegistered, settings.curboxMode)
        HabitatInlineStatusData(
            isFocusing = CurboxDualModeEngine.isActuallyBlocking(curbox.focusState),
            focusEndsAtEpochMs = curbox.focusState.endsAtEpochMs.takeIf { it > 0L },
            unlockEndsAtEpochMs = curbox.activeUnlockEndsAtMs.takeIf { it > 0L } ?: bank.activeSession?.endsAtEpochMs,
            bankMinutes = bank.balanceMinutes, todayActiveMinutes = bank.earnedTodayMinutes,
            curboxReady = resolvedCurbox is IntegrationState.Connected || resolvedCurbox is IntegrationState.PendingExternalDelay,
            geminiReady = container.proofRepository.hasApiKey(), tasksOrgReady = tasksReady, calendarReady = calendarReady,
            mode = settings.themeConfig.statusClusterMode, playfulVibesEnabled = settings.themeConfig.playfulVibesEnabled,
            onRoastMessage = { msg -> undoController.showMessage(msg) },
            onTapStatus = { navController.navigate(ROUTE_FOCUS_DIAL) { launchSingleTop = true } },
            onTapHeatmap = { heatmapOpen = true },
            onTapDots = { jumpSettingsTo("INTEGRATIONS") },
        )
    }

    HabitatTheme(config = settings.themeConfig, accentSlot = selectedTab.accentSlot) {
        val tokens = LocalHabitatDesignTokens.current
        val reduced = LocalReducedMotion.current
        CompositionLocalProvider(
            LocalFrictionGate provides container.frictionGate,
            LocalHabitatInlineStatus provides inlineStatus,
            LocalHabitatChromeCommand provides chromeCommand,
            LocalHabitatUndo provides undoController,
        ) {
            HabitatStaticGradientBackdrop {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize().nestedScroll(chromeController.connection)
                        .habitatSheetBackdropDepth(if (searchOpen || heatmapOpen) 1f else 0f),
                ) {
                    val layoutProfile = HabitatLayoutProfile.fromConstraints(maxWidth, maxHeight)
                    val navStyle = settings.themeConfig.navBarStyle
                    val useRail = navStyle == HabitatNavBarStyle.SIDE_RAIL || (navStyle == HabitatNavBarStyle.AUTO_RAIL_PILL && layoutProfile.isTwoPane)
                    val floatingStyle = !useRail && navStyle != HabitatNavBarStyle.DOCKED
                    val showBottomChrome = !useRail && (onTabsRoute || currentRoute == ROUTE_SETTINGS) && !imeVisible && !hideNavForSettingsSub
                    val currentNavId = if (currentRoute == ROUTE_SETTINGS) HabitatDestination.SETTINGS.route else selectedTab.route
                    val showTopFloating = !isFullscreenRoute && !floatingProofOpen && currentRoute != ROUTE_SETTINGS

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (showBottomChrome && !floatingStyle) {
                                    HabitatBottomNavigation(
                                        items = pillItems, selectedId = currentNavId, style = navStyle,
                                        detachedSettingsItem = settingsItem, gearOnLeft = settings.themeConfig.gearOnLeft,
                                        tabGestures = settings.themeConfig.tabGestures, onSelect = selectTabByRoute,
                                        onGestureAction = handleGestureAction, onOpenSearch = { searchOpen = true },
                                        onSettingsRoot = { jumpSettingsTo("ROOT") },
                                        onRevealFromSlim = { chromeController.revealFromSlim() },
                                        visible = chromeController.state.bottomChromeVisible,
                                    )
                                }
                            },
                        ) { innerPadding ->
                            Row(modifier = Modifier.fillMaxSize().padding(innerPadding).windowInsetsPadding(WindowInsets.displayCutout)) {
                                if (useRail && !isFullscreenRoute) {
                                    HabitatSideNavigationRail(
                                        items = railItems, selectedId = currentNavId,
                                        extendedLabels = this@BoxWithConstraints.maxWidth >= 720.dp,
                                        tabGestures = settings.themeConfig.tabGestures, onSelect = selectTabByRoute,
                                        onGestureAction = handleGestureAction, onOpenSearch = { searchOpen = true },
                                        onSettingsRoot = { jumpSettingsTo("ROOT") },
                                    )
                                }
                                CompositionLocalProvider(LocalHabitatLayout provides layoutProfile) {
                                    AppNavHost(
                                        navController = navController, container = container, selectedTab = selectedTab,
                                        onSelectTab = selectTab, onOpenFloatingProof = openFloatingProof,
                                        onOpenProofLog = { jumpSettingsTo("PROOF_LOG") },
                                        onSettingsSubRouteChanged = { settingsSubRoute = it },
                                        modifier = Modifier.weight(1f).fillMaxSize(),
                                    )
                                }
                            }
                        }

                        if (showTopFloating) {
                            HabitatTopFloatingChrome(visible = chromeController.state.topChromeVisible, onRevealStatusZone = chromeController::revealTop, modifier = Modifier.align(Alignment.TopCenter))
                        }
                        if (floatingStyle) {
                            AnimatedVisibility(visible = showBottomChrome, enter = HabitatPageTransitions.floatingPillEnter(reduced, tokens.motionScale), exit = HabitatPageTransitions.floatingPillExit(reduced, tokens.motionScale), modifier = Modifier.align(Alignment.BottomCenter)) {
                                HabitatBottomNavigation(pillItems, currentNavId, navStyle, selectTabByRoute, { searchOpen = true }, settingsItem, settings.themeConfig.gearOnLeft, settings.themeConfig.tabGestures, handleGestureAction, { jumpSettingsTo("ROOT") }, chromeController::revealFromSlim, chromeController.state.bottomChromeVisible)
                            }
                        }
                        HabitatUndoHost(controller = undoController, modifier = Modifier.align(Alignment.TopCenter))
                    }
                }
                HabitatRootOverlays(container, searchOpen, heatmapOpen, floatingProofOpen, floatingProofTitle, floatingProofTier, settings.enabledModules, tasks, calState.events, proofs, bank.earnedTodayMinutes, container.clock, container.frictionGate, selectTabByRoute, { jumpSettingsTo("PROOF_LOG") }, { jumpSettingsTo("INTEGRATIONS") }, { searchOpen = false }, { heatmapOpen = false }, { floatingProofOpen = false })
            }
        }
    }
}
