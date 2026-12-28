package com.habitat.companion.v4.feature.calendar

import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaSection
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarViewMode
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.mvi.HabitatUiEffect
import com.habitat.companion.v4.core.domain.mvi.HabitatUiIntent
import com.habitat.companion.v4.core.domain.mvi.HabitatUndoAction
import com.habitat.companion.v4.core.domain.util.HabitatResult
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarUiState(
    val settings: AppSettings = AppSettings(),
    val viewMode: CalendarViewMode = CalendarViewMode.AGENDA,
    val selectedDate: LocalDate = LocalDate.of(2026, 1, 1),
    val today: LocalDate = LocalDate.of(2026, 1, 1),
    val hasReadPermission: Boolean = false,
    val hasWritePermission: Boolean = false,
    val isLoading: Boolean = false,
    val calendars: List<CalendarAccountInfo> = emptyList(),
    val activeFilterCalendarId: Long? = null,
    val events: List<CalendarEventInstance> = emptyList(),
    val agendaSections: List<CalendarAgendaSection> = emptyList(),
    val lastError: HabitatResult<*>? = null,
    val editingEvent: CalendarEventInstance? = null,
    val sheetOpen: Boolean = false,
    val prefillTitle: String = "",
    val prefillEntityType: String? = null,
    val prefillEntityId: String? = null,
    val prefillSourceList: String? = null,
    val nowEpochMs: Long = 0L,
) {
    val writableCalendars: List<CalendarAccountInfo> get() = calendars.filter { it.isWritable }
    val todayEvents: List<CalendarEventInstance>
        get() = events.filter {
            val d = if (it.isAllDay) Instant.ofEpochMilli(it.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
            else Instant.ofEpochMilli(it.startEpochMs).atZone(ZoneId.systemDefault()).toLocalDate()
            d == today
        }
}

sealed interface CalendarIntent : HabitatUiIntent {
    data object Refresh : CalendarIntent
    data object PermissionsChanged : CalendarIntent
    data class SetViewMode(val mode: CalendarViewMode) : CalendarIntent
    data class SelectDate(val date: LocalDate) : CalendarIntent
    data object JumpToToday : CalendarIntent
    data class ShiftPeriod(val delta: Int) : CalendarIntent
    data class FilterCalendar(val calendarId: Long?) : CalendarIntent
    data class ToggleAllDay(val show: Boolean) : CalendarIntent
    data class OpenCreate(
        val title: String = "",
        val entityType: String? = null,
        val entityId: String? = null,
        val sourceList: String? = null,
    ) : CalendarIntent
    data class OpenEdit(val event: CalendarEventInstance) : CalendarIntent
    data object CloseSheet : CalendarIntent
    data class SaveDraft(val draft: CalendarEventDraft) : CalendarIntent
    data class SaveBatchDrafts(val drafts: List<CalendarEventDraft>) : CalendarIntent
    data class DeleteEvent(val event: CalendarEventInstance) : CalendarIntent
    data class RescheduleByMinutes(val event: CalendarEventInstance, val deltaMinutes: Int) : CalendarIntent
}

sealed interface CalendarEffect : HabitatUiEffect {
    data class Undo(val action: HabitatUndoAction) : CalendarEffect
    data class Toast(val message: String) : CalendarEffect
}
