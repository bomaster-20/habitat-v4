package com.habitat.companion.v4.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habitat.companion.v4.core.design.components.LocalHabitatChromeCommand
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.habitatPagerPageTransition
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.feature.calendar.CalendarIntent
import com.habitat.companion.v4.feature.calendar.CalendarScreen
import com.habitat.companion.v4.feature.calendar.CalendarViewModel
import com.habitat.companion.v4.feature.calendar.SettingsCalendarScreen
import com.habitat.companion.v4.feature.calendar.TodayAgendaCard
import com.habitat.companion.v4.feature.ledger.BumTimeBankSheet
import com.habitat.companion.v4.feature.ledger.LedgerScreen
import com.habitat.companion.v4.feature.ledger.LedgerViewModel
import com.habitat.companion.v4.feature.proof.ProofGallerySheet
import com.habitat.companion.v4.feature.proof.ProofViewModel
import com.habitat.companion.v4.feature.tasks.TasksScreen
import com.habitat.companion.v4.feature.tasks.TasksViewModel
import com.habitat.companion.v4.feature.today.TodayScreen
import com.habitat.companion.v4.feature.today.TodayViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Adaptive HorizontalPager hosting HOME, TASKS, CALENDAR, PROOFS (+ optional LEDGER).
 * Keeps zero cross-feature imports by connecting TodayAgendaCard and Task scheduling at app level.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitatTabPager(
    selectedTab: HabitatDestination,
    onSelectTab: (HabitatDestination) -> Unit,
    container: AppContainer,
    onOpenFocusDial: () -> Unit,
    onOpenProofSubmit: (String?, ProofTier?) -> Unit,
    onOpenWrapped: () -> Unit,
    onOpenSetupWizard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalHabitatDesignTokens.current
    val reduced = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val tabs = remember(tokens.showLedgerTab) { HabitatDestination.visibleTabs(tokens.showLedgerTab) }
    val safeTab = if (selectedTab in tabs) selectedTab else HabitatDestination.HOME
    val currentTab by rememberUpdatedState(safeTab)
    val pagerState = rememberPagerState(initialPage = tabs.indexOf(safeTab).coerceAtLeast(0), pageCount = { tabs.size })
    var bumTimeBankOpen by remember { mutableStateOf(false) }
    var historySheetOpen by remember { mutableStateOf(false) }
    var calSettingsOpen by remember { mutableStateOf(false) }

    val chromeCommand = LocalHabitatChromeCommand.current
    LaunchedEffect(chromeCommand.seq) {
        if (chromeCommand.seq > 0 && chromeCommand.action == TabGestureAction.USE_BUM_TIME) bumTimeBankOpen = true
    }

    LaunchedEffect(safeTab, tokens.pageTransitionStyle, reduced, tokens.motionScale) {
        val target = tabs.indexOf(safeTab).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            if (reduced) pagerState.scrollToPage(target)
            else pagerState.animateScrollToPage(
                page = target,
                animationSpec = HabitatPageTransitions.pagerScrollSpec(tokens.pageTransitionStyle, false, tokens.motionScale),
            )
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { page ->
            tabs.getOrNull(page)?.let { dest -> if (dest != currentTab) onSelectTab(dest) }
        }
    }

    val ledgerVm: LedgerViewModel = viewModel(
        factory = LedgerViewModel.factory(container.timeBankRepository, container.settingsRepository, container.proofRepository),
    )
    val calendarVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.factory(container.calendarRepository, container.settingsRepository, container.clock, container.singleFlight),
    )
    val calState by calendarVm.uiState.collectAsStateWithLifecycle()

    HorizontalPager(state = pagerState, beyondViewportPageCount = 1, modifier = modifier.fillMaxSize()) { page ->
        val pageModifier = Modifier.fillMaxSize().habitatPagerPageTransition(
            style = tokens.pageTransitionStyle,
            pageOffsetProvider = { (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction },
            reduced = reduced,
        )

        when (tabs[page]) {
            HabitatDestination.HOME -> {
                val vm: TodayViewModel = viewModel(
                    factory = TodayViewModel.factory(
                        container.settingsRepository, container.metaRepository, container.timeBankRepository,
                        container.curboxRepository, container.proofRepository, container.taskRepository,
                    ),
                )
                TodayScreen(
                    viewModel = vm,
                    onOpenBumTimeBank = { bumTimeBankOpen = true },
                    onOpenFocusDial = onOpenFocusDial,
                    onOpenProofCamera = { task -> onOpenProofSubmit(task?.title, null) },
                    onOpenTasksTab = { onSelectTab(HabitatDestination.TASKS) },
                    onOpenProofsTab = { onSelectTab(HabitatDestination.PROOFS) },
                    onOpenSetupWizard = onOpenSetupWizard,
                    onOpenWrapped = onOpenWrapped,
                    todayAgendaSlot = if (calState.settings.showCalendarOnHome && calState.settings.calendarEnabled) {
                        {
                            TodayAgendaCard(
                                events = calState.todayEvents,
                                hasReadPermission = calState.hasReadPermission,
                                onOpenCalendar = { onSelectTab(HabitatDestination.CALENDAR) },
                            )
                        }
                    } else null,
                    modifier = pageModifier,
                )
            }
            HabitatDestination.TASKS -> {
                val vm: TasksViewModel = viewModel(
                    factory = TasksViewModel.factory(container.settingsRepository, container.taskRepository, container.clock, container.singleFlight),
                )
                TasksScreen(
                    viewModel = vm,
                    speechController = container.speechController,
                    onOpenProofsTab = { onSelectTab(HabitatDestination.PROOFS) },
                    onOpenFocusDial = onOpenFocusDial,
                    onOpenProofCamera = { task -> onOpenProofSubmit(task.title, null) },
                    onScheduleTask = { task ->
                        onSelectTab(HabitatDestination.CALENDAR)
                        calendarVm.onIntent(
                            CalendarIntent.OpenCreate(
                                title = task.title,
                                entityType = CalendarAgendaFormatter.ENTITY_TASK,
                                entityId = task.id,
                                sourceList = task.sourceList,
                            ),
                        )
                    },
                    todayAgendaSlot = if (calState.settings.calendarEnabled) {
                        {
                            TodayAgendaCard(
                                events = calState.todayEvents,
                                hasReadPermission = calState.hasReadPermission,
                                onOpenCalendar = { onSelectTab(HabitatDestination.CALENDAR) },
                                collapsible = true,
                            )
                        }
                    } else null,
                    modifier = pageModifier,
                )
            }
            HabitatDestination.CALENDAR -> {
                CalendarScreen(
                    viewModel = calendarVm,
                    onOpenCalendarSettings = { calSettingsOpen = true },
                    modifier = pageModifier,
                )
            }
            HabitatDestination.PROOFS -> {
                val vm: ProofViewModel = viewModel(
                    factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository),
                )
                ProofGallerySheet(
                    viewModel = vm,
                    onOpenSubmitProof = { onOpenProofSubmit(null, null) },
                    onOpenWrapped = onOpenWrapped,
                    onBack = null,
                    modifier = pageModifier,
                )
            }
            HabitatDestination.LEDGER -> {
                LedgerScreen(viewModel = ledgerVm, onOpenBumTimeBank = { bumTimeBankOpen = true }, modifier = pageModifier)
            }
            HabitatDestination.SETTINGS -> Unit
        }
    }

    if (calSettingsOpen) {
        SettingsCalendarScreen(
            settings = calState.settings,
            calendars = calState.calendars,
            onToggleCalendarEnabled = { scope.launch { container.settingsRepository.setCalendarEnabled(it) } },
            onToggleReadCalendar = { id ->
                scope.launch {
                    val cur = calState.settings.selectedReadCalendarIds
                    container.settingsRepository.setSelectedReadCalendarIds(if (id in cur) cur - id else cur + id)
                }
            },
            onSelectWriteCalendar = { id -> scope.launch { container.settingsRepository.setDefaultWriteCalendarId(id) } },
            onSetHorizonDays = { d -> scope.launch { container.settingsRepository.setCalendarHorizonDays(d) } },
            onToggleAllDay = { scope.launch { container.settingsRepository.setShowAllDayEvents(it) } },
            onToggleShowOnHome = { scope.launch { container.settingsRepository.setShowCalendarOnHome(it) } },
            onToggleAutoLogFocus = { scope.launch { container.settingsRepository.setAutoLogFocusSessionsToCalendar(it) } },
            onDismiss = { calSettingsOpen = false },
        )
    }

    if (bumTimeBankOpen) {
        BumTimeBankSheet(
            viewModel = ledgerVm,
            onDismiss = { bumTimeBankOpen = false },
            onOpenHistory = {
                bumTimeBankOpen = false
                if (tokens.showLedgerTab) onSelectTab(HabitatDestination.LEDGER) else historySheetOpen = true
            },
        )
    }

    if (historySheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { historySheetOpen = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            LedgerScreen(viewModel = ledgerVm, onOpenBumTimeBank = { historySheetOpen = false; bumTimeBankOpen = true }, modifier = Modifier.fillMaxSize())
        }
    }
}
