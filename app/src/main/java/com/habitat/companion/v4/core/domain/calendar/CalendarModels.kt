package com.habitat.companion.v4.core.domain.calendar

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Serializable
enum class CalendarViewMode(val label: String) {
    AGENDA("Agenda"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
}

@Serializable
enum class CalendarReminderOption(val label: String, val minutesBefore: Int?) {
    NONE("None", null),
    TEN_MIN("10m", 10),
    THIRTY_MIN("30m", 30),
    ONE_HOUR("1h", 60),
}

@Serializable
data class CalendarAccountInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val colorArgb: Int,
    val accessLevel: Int,
    val isVisible: Boolean = true,
) {
    /** Android CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR == 500. */
    val isWritable: Boolean get() = accessLevel >= 500
}

@Serializable
data class CalendarEventInstance(
    val instanceKey: String,
    val eventId: Long,
    val calendarId: Long,
    val calendarName: String,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isAllDay: Boolean = false,
    val isWritable: Boolean = false,
    val hasRecurrenceRule: Boolean = false,
    val colorArgb: Int = 0,
    val linkedEntityType: String? = null,
    val linkedEntityId: String? = null,
) {
    val durationMinutes: Int get() = (((endEpochMs - startEpochMs) / 60_000L).toInt()).coerceAtLeast(1)
    fun progressAt(nowEpochMs: Long): Float {
        val span = (endEpochMs - startEpochMs).coerceAtLeast(1L)
        return ((nowEpochMs - startEpochMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

@Serializable
data class CalendarEventDraft(
    val existingEventId: Long? = null,
    val calendarId: Long,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long,
    val isAllDay: Boolean = false,
    val reminderMinutes: Int? = null,
    val updateWholeSeries: Boolean = false,
    val linkedEntityType: String? = null,
    val linkedEntityId: String? = null,
)

@Serializable
data class CalendarEventLink(
    val linkId: String,
    val entityType: String,
    val entityId: String,
    val calendarId: Long,
    val eventId: Long,
    val lastScheduledStartMs: Long,
    val lastScheduledEndMs: Long,
    val lastHash: String,
    val updatedAtMs: Long,
)

@Serializable
data class CalendarAgendaSection(
    val key: String,
    val title: String,
    val events: List<CalendarEventInstance>,
)

object CalendarAgendaFormatter {
    const val ENTITY_TASK = "TASK"
    const val ENTITY_FOCUS_LOG = "FOCUS_LOG"
    const val ENTITY_EVENT = "EVENT"
    private val timeFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** Normalizes all-day events strictly to UTC midnight boundaries (CalendarContract rule). */
    fun normalizeAllDayRange(localDate: LocalDate, days: Int = 1): Pair<Long, Long> {
        val start = localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val end = localDate.plusDays(days.coerceAtLeast(1).toLong()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        return start to end
    }

    /** Ensures DTEND is always strictly > DTSTART (never writes DURATION alongside DTEND). */
    fun safeTimedRange(startEpochMs: Long, endEpochMs: Long): Pair<Long, Long> {
        val safeEnd = if (endEpochMs > startEpochMs) endEpochMs else startEpochMs + 30 * 60_000L
        return startEpochMs to safeEnd
    }

    /** Resolves optional per-list task calendar routing, falling back to defaultWriteCalendarId. */
    fun resolveTargetCalendarId(
        sourceList: String,
        routes: Map<String, Long>,
        defaultWriteCalendarId: Long?,
    ): Long? = routes[sourceList] ?: routes.entries.firstOrNull { it.key.equals(sourceList, ignoreCase = true) }?.value ?: defaultWriteCalendarId

    /** Stable content hash for decoupled schedule-slot link comparison. */
    fun linkHash(title: String, startMs: Long, endMs: Long, isAllDay: Boolean): String {
        val raw = "${title.trim()}|$startMs|$endMs|$isAllDay"
        return raw.hashCode().toUInt().toString(16)
    }

    fun formatTimeRange(event: CalendarEventInstance, zoneId: ZoneId): String {
        if (event.isAllDay) return "All day"
        val start = Instant.ofEpochMilli(event.startEpochMs).atZone(zoneId).toLocalTime()
        val end = Instant.ofEpochMilli(event.endEpochMs).atZone(zoneId).toLocalTime()
        return "${start.format(timeFmt)} – ${end.format(timeFmt)}"
    }

    fun groupAgenda(
        events: List<CalendarEventInstance>,
        nowEpochMs: Long,
        zoneId: ZoneId,
        showAllDay: Boolean,
    ): List<CalendarAgendaSection> {
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val tomorrow = today.plusDays(1)
        val filtered = events
            .filter { showAllDay || !it.isAllDay }
            .sortedBy { it.startEpochMs }

        val nowBucket = mutableListOf<CalendarEventInstance>()
        val laterToday = mutableListOf<CalendarEventInstance>()
        val tomorrowBucket = mutableListOf<CalendarEventInstance>()
        val upcomingBucket = mutableListOf<CalendarEventInstance>()

        for (ev in filtered) {
            val evDate = if (ev.isAllDay) {
                Instant.ofEpochMilli(ev.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
            } else {
                Instant.ofEpochMilli(ev.startEpochMs).atZone(zoneId).toLocalDate()
            }
            when {
                !ev.isAllDay && nowEpochMs in ev.startEpochMs..ev.endEpochMs -> nowBucket += ev
                evDate == today && (ev.isAllDay || ev.endEpochMs > nowEpochMs) -> laterToday += ev
                evDate == tomorrow -> tomorrowBucket += ev
                evDate.isAfter(tomorrow) -> upcomingBucket += ev
            }
        }

        val sections = mutableListOf<CalendarAgendaSection>()
        if (nowBucket.isNotEmpty()) sections += CalendarAgendaSection("now", "Happening Now", nowBucket)
        if (laterToday.isNotEmpty()) {
            val firstUpcoming = laterToday.firstOrNull { !it.isAllDay }
            if (nowBucket.isEmpty() && firstUpcoming != null) {
                sections += CalendarAgendaSection("next", "Next Up", listOf(firstUpcoming))
                val rest = laterToday.filterNot { it.instanceKey == firstUpcoming.instanceKey }
                if (rest.isNotEmpty()) sections += CalendarAgendaSection("today", "Later Today", rest)
            } else {
                sections += CalendarAgendaSection("today", "Later Today", laterToday)
            }
        }
        if (tomorrowBucket.isNotEmpty()) sections += CalendarAgendaSection("tomorrow", "Tomorrow", tomorrowBucket)
        if (upcomingBucket.isNotEmpty()) sections += CalendarAgendaSection("upcoming", "Upcoming", upcomingBucket)
        return sections
    }
}
