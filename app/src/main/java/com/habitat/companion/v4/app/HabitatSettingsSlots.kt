package com.habitat.companion.v4.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.TasksOrgDiagnostic
import com.habitat.companion.v4.feature.calendar.CalendarIntent
import com.habitat.companion.v4.feature.calendar.CalendarPickerSheet
import com.habitat.companion.v4.feature.calendar.CalendarViewModel
import com.habitat.companion.v4.feature.proof.ProofGallerySheet
import com.habitat.companion.v4.feature.proof.ProofViewModel
import com.habitat.companion.v4.feature.settings.SettingsCalendarIntegrationCard
import com.habitat.companion.v4.feature.settings.SettingsTasksDiagnosticCard
import kotlinx.coroutines.launch

/**
 * App-layer slot builders bridging Settings sub-pages to Proof Log, Calendar Integration,
 * and Tasks.org live diagnostics without any cross-feature imports.
 */
@Composable
internal fun SettingsProofLogSlot(
    container: AppContainer,
    onOpenFloatingProof: (String?, ProofTier?) -> Unit,
    onOpenWrapped: () -> Unit,
) {
    val vm: ProofViewModel = viewModel(factory = ProofViewModel.factory(container.settingsRepository, container.proofRepository))
    ProofGallerySheet(
        viewModel = vm,
        onOpenSubmitProof = { onOpenFloatingProof(null, null) },
        onOpenWrapped = onOpenWrapped,
        embedInSettings = true,
    )
}

@Composable
internal fun SettingsCalendarSlot(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val settings by container.settingsRepository.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
    val calVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.factory(container.calendarRepository, container.settingsRepository, container.clock, container.singleFlight),
    )
    val calState by calVm.uiState.collectAsStateWithLifecycle()
    var pickerOpen by remember { mutableStateOf(false) }

    SettingsCalendarIntegrationCard(
        settings = settings,
        calendars = calState.calendars,
        hasReadPermission = calState.hasReadPermission,
        hasWritePermission = calState.hasWritePermission,
        onToggleEnabled = { scope.launch { container.settingsRepository.setCalendarEnabled(it) } },
        onToggleAllDay = { scope.launch { container.settingsRepository.setShowAllDayEvents(it) } },
        onToggleShowOnHome = { scope.launch { container.settingsRepository.setShowCalendarOnHome(it) } },
        onToggleAutoLogFocus = { scope.launch { container.settingsRepository.setAutoLogFocusSessionsToCalendar(it) } },
        onSetHorizonDays = { scope.launch { container.settingsRepository.setCalendarHorizonDays(it) } },
        onSelectWriteCalendar = { scope.launch { container.settingsRepository.setDefaultWriteCalendarId(it) } },
        onOpenVisiblePicker = { pickerOpen = true },
        onRefresh = { calVm.onIntent(CalendarIntent.Refresh) },
    )

    if (pickerOpen) {
        CalendarPickerSheet(
            calendars = calState.calendars,
            events = calState.events,
            selectedCalendarIds = settings.selectedReadCalendarIds,
            onToggleCalendar = { id ->
                scope.launch {
                    val cur = settings.selectedReadCalendarIds.ifEmpty { calState.calendars.map { it.id }.toSet() }
                    container.settingsRepository.setSelectedReadCalendarIds(if (id in cur) cur - id else cur + id)
                }
            },
            onSelectAll = { scope.launch { container.settingsRepository.setSelectedReadCalendarIds(calState.calendars.map { it.id }.toSet()) } },
            onSelectNone = { scope.launch { container.settingsRepository.setSelectedReadCalendarIds(emptySet()) } },
            onDismiss = { pickerOpen = false },
        )
    }
}

@Composable
internal fun SettingsTasksDiagnosticSlot(container: AppContainer) {
    val scope = rememberCoroutineScope()
    var syncing by remember { mutableStateOf(false) }
    var diag by remember { mutableStateOf<TasksOrgDiagnostic>(container.tasksOrgBridgeImpl.lastDiagnostic) }
    SettingsTasksDiagnosticCard(
        diagnostic = diag,
        isSyncing = syncing,
        onForceReimport = {
            if (syncing) return@SettingsTasksDiagnosticCard
            syncing = true
            scope.launch {
                container.taskRepository.pullFromTasksOrg()
                diag = container.tasksOrgBridgeImpl.lastDiagnostic
                syncing = false
            }
        },
    )
}
