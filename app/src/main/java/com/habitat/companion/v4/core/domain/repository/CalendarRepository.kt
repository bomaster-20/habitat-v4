package com.habitat.companion.v4.core.domain.repository

import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarEventDraft
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarEventLink
import com.habitat.companion.v4.core.domain.util.HabitatResult
import kotlinx.coroutines.flow.Flow

interface CalendarRepository {
    val links: Flow<List<CalendarEventLink>>
    val revision: Flow<Long>

    fun hasReadPermission(): Boolean
    fun hasWritePermission(): Boolean

    suspend fun loadCalendars(): HabitatResult<List<CalendarAccountInfo>>
    suspend fun loadInstances(
        startEpochMs: Long,
        endEpochMs: Long,
        selectedCalendarIds: Set<Long>,
    ): HabitatResult<List<CalendarEventInstance>>

    suspend fun createEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance>
    suspend fun updateEvent(draft: CalendarEventDraft): HabitatResult<CalendarEventInstance>
    suspend fun deleteEvent(eventId: Long, calendarId: Long, linkedEntityKey: Pair<String, String>? = null): HabitatResult<Unit>
    suspend fun linkForEntity(entityType: String, entityId: String): CalendarEventLink?
    suspend fun findEventById(eventId: Long): HabitatResult<CalendarEventInstance?>
    fun notifyChanged()
}
