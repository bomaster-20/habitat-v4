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
import com.habitat.companion.v4.core.design.gestures.ProvideSwipeLockCoordinator
import com.habitat.companion.v4.core.design.gestures.SwipeLockCoordinator
import com.habitat.companion.v4.core.design.motion.HabitatPageTransitions
import com.habitat.companion.v4.core.design.motion.habitatPagerPageTransition
import com.habitat.companion.v4.core.design.theme.LocalHabitatDesignTokens
import com.habitat.companion.v4.core.design.theme.LocalReducedMotion
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.yap.YapSplitParser
import com.habitat.companion.v4.feature.calendar.CalendarIntent
import com.habitat.companion.v4.feature.calendar.CalendarScreen
import com.habitat.companion.v4.feature.calendar.CalendarViewModel
import com.habitat.companion.v4.feature.calendar.TodayAgendaCard
import com.habitat.companion.v4.feature.ledger.BumTimeBankSheet
import com.habitat.companion.v4.feature.ledger.LedgerScreen
import com.habitat.companion.v4.feature.ledger.LedgerViewModel
import com.habitat.companion.v4.feature.tasks.TasksScreen
import com.habitat.companion.v4.feature.tasks.TasksViewModel
import com.habitat.companion.v4.feature.tasks.VoiceYapSheet
import com.habitat.companion.v4.feature.today.TodayScreen
import com.habitat.companion.v4.feature.today.TodayViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Adaptive HorizontalPager hosting HOME, TASKS, CALENDAR (+ optional LEDGER).
 * Proofs tab destroyed (Slice 4.5): Camera floats at root, full Proof Log lives in Settings -> Data & Proof Log.
 * Calendar settings live strictly in Settings -> Integrations -> Calendar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitatTabPager(
    selectedTab: HabitatDestination,
    pendingTab: HabitatDestination? = null,
    onPendingTabConsumed: () -> Unit = {},
    onSelectTab: (HabitatDestination) -> Unit,
    container: AppContainer,
    onOpenFocusDial: () -> Unit,
    onOpenFloatingProof: (String?, ProofTier?) -> Unit,
    onOpenProofLog: () -> Unit,
    onConfigureGeminiKey: () -> Unit = {},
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
    val swipeLock = remember { SwipeLockCoordinator() }
    var bumTimeBankOpen by remember { mutableStateOf(false) }
    var historySheetOpen by remember { mutableStateOf(false) }
    var calendarVoiceYapOpen by remember { mutableStateOf(false) }

    val chromeCommand = LocalHabitatChromeCommand.current
    LaunchedEffect(chromeCommand.seq) {
        if (chromeCommand.seq > 0 && chromeCommand.action == TabGestureAction.USE_BUM_TIME) bumTimeBankOpen = true
    }

    LaunchedEffect(pendingTab, tabs) {
        val requested = pendingTab ?: return@LaunchedEffect
        val target = tabs.indexOf(requested).takeIf { it >= 0 }
        if (target != null) {
            pagerState.scrollToPage(target)
        }
        onPendingTabConsumed()
    }

    LaunchedEffect(safeTab, tokens.pageTransitionStyle, reduced, tokens.motionScale) {
        if (pendingTab != null) return@LaunchedEffect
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
            if (pendingTab == null) {
                tabs.getOrNull(page)?.let { dest -> if (dest != currentTab) onSelectTab(dest) }
            }
        }
    }

    val ledgerVm: LedgerViewModel = viewModel(
        factory = LedgerViewModel.factory(container.timeBankRepository, container.settingsRepository, container.proofRepository, container.curboxRepository),
    )
    val calendarVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.factory(container.calendarRepository, container.settingsRepository, container.clock, container.singleFlight),
    )
    val calState by calendarVm.uiState.collectAsStateWithLifecycle()

    ProvideSwipeLockCoordinator(coordinator = swipeLock) {
    HorizontalPager(
        state = pagerState,
        userScrollEnabled = !swipeLock.isLocked,
        beyondViewportPageCount = 1,
        modifier = modifier.fillMaxSize(),
    ) { page ->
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
                    onOpenProofCamera = { task -> onOpenFloatingProof(task?.title, null) },
                    onOpenTasksTab = { onSelectTab(HabitatDestination.TASKS) },
                    onOpenProofLog = onOpenProofLog,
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
                    factory = TasksViewModel.factory(container.settingsRepository, container.taskRepository, container.clock),
                )
                TasksScreen(
                    viewModel = vm,
                    speechController = container.speechController,
                    onOpenFocusDial = onOpenFocusDial,
                    onOpenProofCamera = { task -> onOpenFloatingProof(task.title, null) },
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
                    hasGeminiKey = container.proofRepository.hasApiKey(),
                    onConfigureGeminiKey = onConfigureGeminiKey,
                    modifier = pageModifier,
                )
            }
            HabitatDestination.CALENDAR -> {
                CalendarScreen(
                    viewModel = calendarVm,
                    onToggleReadCalendar = { id ->
                        scope.launch {
                            val cur = calState.settings.selectedReadCalendarIds.ifEmpty { calState.calendars.map { it.id }.toSet() }
                            container.settingsRepository.setSelectedReadCalendarIds(if (id in cur) cur - id else cur + id)
                        }
                    },
                    onSelectAllCalendars = { scope.launch { container.settingsRepository.setSelectedReadCalendarIds(calState.calendars.map { it.id }.toSet()) } },
                    onSelectNoCalendars = { scope.launch { container.settingsRepository.setSelectedReadCalendarIds(emptySet()) } },
                    onOpenVoiceYap = { calendarVoiceYapOpen = true },
                    modifier = pageModifier,
                )
            }
            HabitatDestination.LEDGER -> {
                LedgerScreen(viewModel = ledgerVm, onOpenBumTimeBank = { bumTimeBankOpen = true }, modifier = pageModifier)
            }
            HabitatDestination.SETTINGS -> Unit
        }
    }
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

    if (calendarVoiceYapOpen) {
        val writableCalId = calState.settings.defaultWriteCalendarId ?: calState.writableCalendars.firstOrNull()?.id
        VoiceYapSheet(
            controller = container.speechController,
            initialLanguage = calState.settings.speechLanguageMode,
            initialAutoRestart = calState.settings.speechAutoRestart,
            hintText = "Yap events & times (e.g. Exam Friday 10am 2h)…",
            onApplyTranscript = { text ->
                calendarVoiceYapOpen = false
                if (writableCalId != null && text.isNotBlank()) {
                    val baseMs = container.clock.wallNowMs() + 3_600_000L
                    val drafts = YapSplitParser.parseToReviewItems(text, baseMs).mapIndexed { i, item ->
                        val start = item.parsedDump.dueEpochMs ?: (baseMs + i * 3_600_000L)
                        CalendarEventDraft(calendarId = writableCalId, title = item.title, description = item.tagIds.joinToString(" ") { "#$it" }, startEpochMs = start, endEpochMs = start + item.durationMinutes * 60_000L)
                    }
                    calendarVm.onIntent(CalendarIntent.SaveBatchDrafts(drafts))
                } else {
                    calendarVm.onIntent(CalendarIntent.OpenCreate(title = text))
                }
            },
            onApplyBatch = { dumps ->
                calendarVoiceYapOpen = false
                if (writableCalId != null && dumps.isNotEmpty()) {
                    val baseMs = container.clock.wallNowMs() + 3_600_000L
                    val drafts = dumps.mapIndexed { i, dump ->
                        val start = dump.dueEpochMs ?: (baseMs + i * 3_600_000L)
                        CalendarEventDraft(calendarId = writableCalId, title = dump.title, description = dump.tags.joinToString(" ") { "#$it" }, startEpochMs = start, endEpochMs = start + 1_800_000L)
                    }
                    calendarVm.onIntent(CalendarIntent.SaveBatchDrafts(drafts))
                }
            },
            onDismiss = { calendarVoiceYapOpen = false },
            hasGeminiKey = container.proofRepository.hasApiKey(),
            onConfigureGeminiKey = onConfigureGeminiKey,
        )
    }
}
