package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.feature.calendar.CalendarTimelineMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CalendarTimelineOverlapLayoutTest {
    @Test
    fun staggeredOverlappingEventsComputeDistinctOffsetsAndColumns() {
        val zone = ZoneId.of("UTC")
        fun ev(id: String, startH: Int, startM: Int, endH: Int, endM: Int): CalendarEventInstance {
            val s = ZonedDateTime.of(2026, 12, 28, startH, startM, 0, 0, zone).toInstant().toEpochMilli()
            val e = ZonedDateTime.of(2026, 12, 28, endH, endM, 0, 0, zone).toInstant().toEpochMilli()
            return CalendarEventInstance(
                instanceKey = id,
                eventId = id.hashCode().toLong(),
                calendarId = 1L,
                calendarName = "Study",
                title = id,
                description = "",
                location = "",
                startEpochMs = s,
                endEpochMs = e,
                isAllDay = false,
                colorArgb = 0,
            )
        }

        val layouts = CalendarTimelineMath.layoutBlocks(
            events = listOf(
                ev("a", 10, 0, 12, 0),
                ev("b", 11, 0, 13, 0),
                ev("c", 11, 30, 12, 30),
            ),
            zoneId = zone,
        )

        assertEquals(3, layouts.size)
        assertTrue(layouts["b"]!!.topOffsetDp > layouts["a"]!!.topOffsetDp)
        assertTrue(layouts["c"]!!.topOffsetDp > layouts["b"]!!.topOffsetDp)
        assertTrue(layouts["a"]!!.heightDp > layouts["c"]!!.heightDp)
        assertTrue(layouts.values.all { it.totalColumns >= 2 })
    }
}
