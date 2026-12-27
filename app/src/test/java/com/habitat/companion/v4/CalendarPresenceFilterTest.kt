package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.calendar.CalendarAccountInfo
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarPickerMode
import com.habitat.companion.v4.core.domain.calendar.CalendarPresenceFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarPresenceFilterTest {
    private val calA = CalendarAccountInfo(1L, "Empty Cal", "uni@example.edu", "com.google", 0, 500, true)
    private val calB = CalendarAccountInfo(2L, "Exams", "uni@example.edu", "com.google", 0, 500, true)
    private val calC = CalendarAccountInfo(3L, "Holidays", "local", "local", 0, 200, true)
    private val events = listOf(
        CalendarEventInstance("e10", 10L, 2L, "Exams", "Physiology Midterm", "", "", 1000L, 2000L, false, true),
        CalendarEventInstance("e11", 11L, 2L, "Exams", "Lab Quiz", "", "", 3000L, 4000L, false, true),
        CalendarEventInstance("e12", 12L, 3L, "Holidays", "Spring Break", "", "", 5000L, 6000L, true, false),
    )

    @Test
    fun activeCalendarsSortFirstDescendingByEventCountAndEmptyLast() {
        val sorted = CalendarPresenceFilter.buildSortedEntries(listOf(calA, calB, calC), events)
        assertEquals(listOf("Exams", "Holidays", "Empty Cal"), sorted.map { it.calendar.displayName })
        assertEquals(listOf(2, 1, 0), sorted.map { it.eventCount })
        assertTrue(sorted.first().hasEvents)
        assertFalse(sorted.last().hasEvents)
    }

    @Test
    fun filterModesAndSearchQueryScopeCleanly() {
        val withEvents = CalendarPresenceFilter.buildSortedEntries(listOf(calA, calB, calC), events, mode = CalendarPickerMode.WITH_EVENTS)
        assertEquals(2, withEvents.size)
        val writable = CalendarPresenceFilter.buildSortedEntries(listOf(calA, calB, calC), events, mode = CalendarPickerMode.WRITABLE)
        assertEquals(2, writable.size)
        val searched = CalendarPresenceFilter.buildSortedEntries(listOf(calA, calB, calC), events, query = "holi")
        assertEquals(listOf("Holidays"), searched.map { it.calendar.displayName })
        assertTrue(CalendarPresenceFilter.buildSortedEntries(listOf(calA, calB), events, mode = CalendarPickerMode.NONE).isEmpty())
    }
}
