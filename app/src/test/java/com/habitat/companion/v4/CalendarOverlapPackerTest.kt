package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.CalendarOverlapPacker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CalendarOverlapPackerTest {
    private fun event(key: String, startMin: Long, endMin: Long): CalendarEventInstance = CalendarEventInstance(
        instanceKey = key,
        eventId = key.hashCode().toLong(),
        calendarId = 1L,
        calendarName = "Study",
        title = key,
        startEpochMs = startMin * 60_000L,
        endEpochMs = endMin * 60_000L,
    )

    @Test
    fun nonOverlappingEventsStaySingleColumn() {
        val slots = CalendarOverlapPacker.pack(
            listOf(event("a", 0, 30), event("b", 30, 60), event("c", 90, 120)),
        )
        assertEquals(CalendarOverlapPacker.Slot(0, 1), slots["a"])
        assertEquals(CalendarOverlapPacker.Slot(0, 1), slots["b"])
        assertEquals(CalendarOverlapPacker.Slot(0, 1), slots["c"])
    }

    @Test
    fun twoOverlappingEventsSplitIntoTwoColumns() {
        val slots = CalendarOverlapPacker.pack(
            listOf(event("a", 0, 60), event("b", 30, 90)),
        )
        assertEquals(2, slots["a"]?.totalColumns)
        assertEquals(2, slots["b"]?.totalColumns)
        assertNotEquals(slots["a"]?.columnIndex, slots["b"]?.columnIndex)
    }

    @Test
    fun threeWayChainReusesFreedColumnCleanly() {
        val slots = CalendarOverlapPacker.pack(
            listOf(event("a", 0, 60), event("b", 20, 40), event("c", 45, 90)),
        )
        assertEquals(2, slots["a"]?.totalColumns)
        assertEquals(2, slots["b"]?.totalColumns)
        assertEquals(2, slots["c"]?.totalColumns)
        assertEquals(slots["b"]?.columnIndex, slots["c"]?.columnIndex)
    }

    @Test
    fun simultaneousThreeWayOverlapUsesThreeColumns() {
        val slots = CalendarOverlapPacker.pack(
            listOf(event("a", 0, 60), event("b", 10, 50), event("c", 20, 70)),
        )
        assertEquals(3, slots["a"]?.totalColumns)
        assertEquals(3, slots["b"]?.totalColumns)
        assertEquals(3, slots["c"]?.totalColumns)
        assertEquals(setOf(0, 1, 2), setOf(slots["a"]?.columnIndex, slots["b"]?.columnIndex, slots["c"]?.columnIndex))
    }
}
