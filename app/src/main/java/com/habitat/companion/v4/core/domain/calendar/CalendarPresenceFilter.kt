package com.habitat.companion.v4.core.domain.calendar

/** Filter mode for the adaptive multi-calendar picker sheet. */
enum class CalendarPickerMode(val label: String) {
    ALL("All"),
    WITH_EVENTS("With Events"),
    WRITABLE("Writable"),
    NONE("None"),
}

data class CalendarPresenceEntry(
    val calendar: CalendarAccountInfo,
    val eventCount: Int,
) {
    val hasEvents: Boolean get() = eventCount > 0
}

/**
 * Pure Kotlin smart event-presence sorter & filter for 15+ calendars:
 * - Calendars WITH events (> 0) sorted to TOP, crisp, live count pill.
 * - Calendars WITH 0 events softly grayed + strikethrough, pushed to BOTTOM.
 * Tested by CalendarPresenceFilterTest.
 */
object CalendarPresenceFilter {
    fun buildSortedEntries(
        calendars: List<CalendarAccountInfo>,
        events: List<CalendarEventInstance>,
        query: String = "",
        mode: CalendarPickerMode = CalendarPickerMode.ALL,
    ): List<CalendarPresenceEntry> {
        val countsByCalendar = events.groupingBy { it.calendarId }.eachCount()
        val q = query.trim().lowercase()
        val enriched = calendars.map { cal ->
            CalendarPresenceEntry(cal, countsByCalendar[cal.id] ?: 0)
        }
        val filtered = enriched.filter { entry ->
            val matchQuery = q.isEmpty() ||
                entry.calendar.displayName.lowercase().contains(q) ||
                entry.calendar.accountName.lowercase().contains(q)
            val matchMode = when (mode) {
                CalendarPickerMode.ALL -> true
                CalendarPickerMode.WITH_EVENTS -> entry.hasEvents
                CalendarPickerMode.WRITABLE -> entry.calendar.isWritable
                CalendarPickerMode.NONE -> false
            }
            matchQuery && matchMode
        }
        return filtered.sortedWith(
            compareByDescending<CalendarPresenceEntry> { it.hasEvents }
                .thenByDescending { it.eventCount }
                .thenBy { it.calendar.displayName.lowercase() },
        )
    }

    fun groupByAccount(entries: List<CalendarPresenceEntry>): Map<String, List<CalendarPresenceEntry>> =
        entries.groupBy { it.calendar.accountName.ifBlank { "Local Device" } }
}
