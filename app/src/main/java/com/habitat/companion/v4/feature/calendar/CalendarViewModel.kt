package com.habitat.companion.v4.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarViewMode
import com.habitat.companion.v4.core.domain.mvi.HabitatMviHost
import com.habitat.companion.v4.core.domain.mvi.HabitatUndoAction
import com.habitat.companion.v4.core.domain.repository.CalendarRepository
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.time.HabitatClock
import com.habitat.companion.v4.core.domain.util.HabitatResult
import com.habitat.companion.v4.core.domain.util.SingleFlightAction
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId

/** MVI ViewModel for the full R/W Calendar tab & Voice Yap batch event creation. */
class CalendarViewModel(
    private val calendarRepository: CalendarRepository,
    private val settingsRepository: SettingsRepository,
    private val clock: HabitatClock,
    private val singleFlight: SingleFlightAction,
) : ViewModel(), HabitatMviHost<CalendarUiState, CalendarIntent, CalendarEffect> {

    private val zoneId: ZoneId = ZoneId.systemDefault()
    private val _uiState = MutableStateFlow(
        CalendarUiState(
            today = clock.today(zoneId),
            selectedDate = clock.today(zoneId),
            nowEpochMs = clock.wallNowMs(),
            hasReadPermission = calendarRepository.hasReadPermission(),
            hasWritePermission = calendarRepository.hasWritePermission(),
        ),
    )
    override val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private val _effects = Channel<CalendarEffect>(Channel.BUFFERED)
    override val effects: Flow<CalendarEffect> = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collectLatest { s ->
                _uiState.update { it.copy(settings = s) }
                refreshInternal()
            }
        }
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            calendarRepository.revision.debounce(300L).collectLatest {
                if (_uiState.value.hasReadPermission) refreshInternal()
            }
        }
    }

    override fun onIntent(intent: CalendarIntent) {
        when (intent) {
            CalendarIntent.Refresh -> viewModelScope.launch { refreshInternal() }
            CalendarIntent.PermissionsChanged -> {
                _uiState.update {
                    it.copy(
                        hasReadPermission = calendarRepository.hasReadPermission(),
                        hasWritePermission = calendarRepository.hasWritePermission(),
                    )
                }
                viewModelScope.launch { refreshInternal() }
            }
            is CalendarIntent.SetViewMode -> _uiState.update { it.copy(viewMode = intent.mode) }
            is CalendarIntent.SelectDate -> {
                _uiState.update { it.copy(selectedDate = intent.date) }
                viewModelScope.launch { refreshInternal() }
            }
            CalendarIntent.JumpToToday -> {
                val today = clock.today(zoneId)
                _uiState.update { it.copy(today = today, selectedDate = today) }
                viewModelScope.launch { refreshInternal() }
            }
            is CalendarIntent.ShiftPeriod -> {
                val current = _uiState.value
                val next = when (current.viewMode) {
                    CalendarViewMode.DAY -> current.selectedDate.plusDays(intent.delta.toLong())
                    CalendarViewMode.WEEK -> current.selectedDate.plusWeeks(intent.delta.toLong())
                    CalendarViewMode.MONTH -> current.selectedDate.plusMonths(intent.delta.toLong())
                    CalendarViewMode.AGENDA -> current.selectedDate.plusDays(intent.delta.toLong() * 7L)
                }
                _uiState.update { it.copy(selectedDate = next) }
                viewModelScope.launch { refreshInternal() }
            }
            is CalendarIntent.FilterCalendar -> {
                _uiState.update { it.copy(activeFilterCalendarId = intent.calendarId) }
                viewModelScope.launch { refreshInternal() }
            }
            is CalendarIntent.ToggleAllDay -> viewModelScope.launch { settingsRepository.setShowAllDayEvents(intent.show) }
            is CalendarIntent.OpenCreate -> _uiState.update {
                it.copy(
                    sheetOpen = true, editingEvent = null,
                    prefillTitle = intent.title, prefillEntityType = intent.entityType,
                    prefillEntityId = intent.entityId, prefillSourceList = intent.sourceList,
                )
            }
            is CalendarIntent.OpenEdit -> _uiState.update {
                it.copy(sheetOpen = true, editingEvent = intent.event, prefillTitle = "", prefillEntityType = null, prefillEntityId = null, prefillSourceList = null)
            }
            CalendarIntent.CloseSheet -> _uiState.update {
                it.copy(sheetOpen = false, editingEvent = null, prefillTitle = "", prefillEntityType = null, prefillEntityId = null, prefillSourceList = null)
            }
            is CalendarIntent.SaveDraft -> saveDraft(intent.draft)
            is CalendarIntent.SaveBatchDrafts -> saveBatchDrafts(intent.drafts)
            is CalendarIntent.DeleteEvent -> deleteEvent(intent.event)
            is CalendarIntent.RescheduleByMinutes -> reschedule(intent.event, intent.deltaMinutes)
        }
    }

    private suspend fun refreshInternal() {
        val read = calendarRepository.hasReadPermission()
        val write = calendarRepository.hasWritePermission()
        if (!read) {
            _uiState.update { it.copy(hasReadPermission = false, hasWritePermission = write, isLoading = false, events = emptyList(), agendaSections = emptyList()) }
            return
        }
        _uiState.update { it.copy(hasReadPermission = true, hasWritePermission = write, isLoading = true, lastError = null) }
        val calRes = calendarRepository.loadCalendars()
        val calendars = calRes.getOrNull().orEmpty()
        val state = _uiState.value
        val filterSet = when {
            state.activeFilterCalendarId != null -> setOf(state.activeFilterCalendarId)
            state.settings.selectedReadCalendarIds.isNotEmpty() -> state.settings.selectedReadCalendarIds
            else -> emptySet()
        }
        val anchor = state.selectedDate
        val start = anchor.withDayOfMonth(1).minusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = anchor.withDayOfMonth(anchor.lengthOfMonth()).plusDays(14).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val evRes = calendarRepository.loadInstances(start, end, filterSet)
        val now = clock.wallNowMs()
        if (evRes is HabitatResult.Ok) {
            val sections = CalendarAgendaFormatter.groupAgenda(evRes.value, now, zoneId, state.settings.showAllDayEvents)
            _uiState.update { it.copy(calendars = calendars, events = evRes.value, agendaSections = sections, isLoading = false, nowEpochMs = now, lastError = if (calRes is HabitatResult.Ok) null else calRes) }
        } else {
            _uiState.update { it.copy(calendars = calendars, isLoading = false, nowEpochMs = now, lastError = evRes) }
        }
    }

    private fun saveDraft(draft: CalendarEventDraft) {
        viewModelScope.launch {
            singleFlight.runExclusive("cal_save") {
                val res = if (draft.existingEventId != null && !draft.updateWholeSeries) {
                    calendarRepository.updateEvent(draft)
                } else calendarRepository.createEvent(draft.copy(existingEventId = null))
                if (res is HabitatResult.Ok) {
                    _uiState.update { it.copy(sheetOpen = false, editingEvent = null, lastError = null) }
                    _effects.trySend(CalendarEffect.Toast(if (draft.existingEventId == null) "Event added" else "Event updated"))
                    refreshInternal()
                } else _uiState.update { it.copy(lastError = res) }
            }
        }
    }

    private fun saveBatchDrafts(drafts: List<CalendarEventDraft>) {
        if (drafts.isEmpty()) return
        viewModelScope.launch {
            singleFlight.runExclusive("cal_batch") {
                var ok = 0
                drafts.forEach { d -> if (calendarRepository.createEvent(d) is HabitatResult.Ok) ok++ }
                _effects.trySend(CalendarEffect.Toast("Scheduled $ok event${if (ok == 1) "" else "s"}"))
                refreshInternal()
            }
        }
    }

    private fun deleteEvent(event: CalendarEventInstance) {
        viewModelScope.launch {
            val linked = event.linkedEntityType?.let { t -> event.linkedEntityId?.let { t to it } }
            val res = calendarRepository.deleteEvent(event.eventId, event.calendarId, linked)
            if (res is HabitatResult.Ok) {
                _uiState.update { it.copy(sheetOpen = false, editingEvent = null) }
                _effects.trySend(CalendarEffect.Undo(HabitatUndoAction("del_ev_${event.eventId}", "Deleted \"${event.title}\"", "Undo") {
                    calendarRepository.createEvent(event.toDraft(existingId = null))
                    refreshInternal()
                }))
                refreshInternal()
            } else _uiState.update { it.copy(lastError = res) }
        }
    }

    private fun reschedule(event: CalendarEventInstance, deltaMinutes: Int) {
        viewModelScope.launch {
            val dMs = deltaMinutes * 60_000L
            val res = calendarRepository.updateEvent(event.toDraft(existingId = event.eventId, start = event.startEpochMs + dMs, end = event.endEpochMs + dMs))
            if (res is HabitatResult.Ok) {
                _effects.trySend(CalendarEffect.Undo(HabitatUndoAction("resched_${event.eventId}", "Moved \"${event.title}\" +${deltaMinutes}m", "Undo") {
                    calendarRepository.updateEvent(event.toDraft(existingId = event.eventId))
                    refreshInternal()
                }))
                refreshInternal()
            } else _uiState.update { it.copy(lastError = res) }
        }
    }

    private fun CalendarEventInstance.toDraft(existingId: Long? = eventId, start: Long = startEpochMs, end: Long = endEpochMs) =
        CalendarEventDraft(existingId, calendarId, title, description, location, start, end, isAllDay, linkedEntityType = linkedEntityType, linkedEntityId = linkedEntityId)

    companion object {
        fun factory(
            calendarRepository: CalendarRepository,
            settingsRepository: SettingsRepository,
            clock: HabitatClock,
            singleFlight: SingleFlightAction,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CalendarViewModel(calendarRepository, settingsRepository, clock, singleFlight) as T
        }
    }
}
