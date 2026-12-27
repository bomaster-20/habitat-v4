package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.calendar.ActivityDaySummary
import com.habitat.companion.v4.core.domain.calendar.ActivityHeatmapAggregator
import com.habitat.companion.v4.core.domain.calendar.CalendarAgendaFormatter
import com.habitat.companion.v4.core.domain.calendar.CalendarEventInstance
import com.habitat.companion.v4.core.domain.calendar.HeatmapMetric
import com.habitat.companion.v4.core.domain.calendar.HeatmapMode
import com.habitat.companion.v4.core.domain.event.HabitatDomainEvent
import com.habitat.companion.v4.core.domain.event.HabitatDomainEventBus
import com.habitat.companion.v4.core.domain.mvi.HabitatUndoAction
import com.habitat.companion.v4.core.domain.time.FakeClock
import com.habitat.companion.v4.core.domain.util.HabitatResult
import com.habitat.companion.v4.core.domain.util.map
import com.habitat.companion.v4.core.domain.wrapped.WrappedOccasionPolicy
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class Slice4DomainAndCalendarTest {

    @Test
    fun domainEventBusDeliversTaskAndCalendarEvents() = runTest {
        val bus = HabitatDomainEventBus()
        val clock = FakeClock(initialWallMs = 1_766_822_400_000L)
        val received = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { bus.events.first() }
        bus.emit(HabitatDomainEvent.TaskCompleted("t1", "Circuits Lab", isFrog = true, atEpochMs = clock.wallNowMs()))
        val event = received.await()
        assertTrue(event is HabitatDomainEvent.TaskCompleted)
        assertEquals("t1", (event as HabitatDomainEvent.TaskCompleted).taskId)
    }

    @Test
    fun calendarAllDayAndTimedRangesFollowContractRules() {
        val date = LocalDate.of(2026, 12, 27)
        val (s, e) = CalendarAgendaFormatter.normalizeAllDayRange(date, 1)
        assertEquals(86_400_000L, e - s)
        val (ts, te) = CalendarAgendaFormatter.safeTimedRange(1000L, 500L)
        assertEquals(1000L, ts)
        assertTrue(te > ts)
        assertEquals(42L, CalendarAgendaFormatter.resolveTargetCalendarId("Labs", mapOf("labs" to 42L), 7L))
        assertEquals(7L, CalendarAgendaFormatter.resolveTargetCalendarId("Other", mapOf("labs" to 42L), 7L))
    }

    @Test
    fun calendarAgendaGroupingBucketsHappeningNowAndTomorrow() {
        val zone = ZoneOffset.UTC
        val now = LocalDate.of(2026, 12, 27).atTime(12, 0).toInstant(zone).toEpochMilli()
        val evNow = CalendarEventInstance("1", 1, 1, "Uni", "Lab", startEpochMs = now - 600_000L, endEpochMs = now + 600_000L)
        val evTmr = CalendarEventInstance("2", 2, 1, "Uni", "Exam", startEpochMs = now + 86_400_000L, endEpochMs = now + 90_000_000L)
        val sections = CalendarAgendaFormatter.groupAgenda(listOf(evNow, evTmr), now, zone, showAllDay = true)
        assertEquals("now", sections.first().key)
        assertEquals("tomorrow", sections.last().key)
    }

    @Test
    fun activityHeatmapAggregatesStreaksAndYearCellCount() {
        val today = LocalDate.of(2026, 12, 27)
        val map = mapOf(
            today to ActivityDaySummary(today.toString(), focusMinutes = 60, tasksCompleted = 2),
            today.minusDays(1) to ActivityDaySummary(today.minusDays(1).toString(), focusMinutes = 30),
            today.minusDays(3) to ActivityDaySummary(today.minusDays(3).toString(), proofsPassed = 1),
        )
        val year = ActivityHeatmapAggregator.build(today, HeatmapMode.YEAR, map, HeatmapMetric.ALL)
        assertEquals(364, year.cells.size)
        assertEquals(2, year.currentStreakDays)
        assertEquals(2, year.bestStreakDays)
        assertEquals(90, year.totalFocusMinutes)
    }

    @Test
    fun wrappedOccasionPolicyGatesSpecialDatesAndMilestones() {
        val dec27 = LocalDate.of(2026, 12, 27)
        val yir = WrappedOccasionPolicy.evaluate(dec27, currentStreakDays = 0, totalPassedProofs = 0, dismissedKeys = emptySet())
        assertNotNull(yir)
        assertEquals("year_review_2026", yir?.key)
        assertNull(WrappedOccasionPolicy.evaluate(dec27, 0, 0, setOf("year_review_2026")))

        val normal = LocalDate.of(2026, 5, 10)
        assertNull(WrappedOccasionPolicy.evaluate(normal, 5, 12, emptySet()))
        assertNotNull(WrappedOccasionPolicy.evaluate(normal, 30, 12, emptySet()))
        assertNotNull(WrappedOccasionPolicy.evaluate(normal, 5, 50, emptySet()))
        assertNotNull(WrappedOccasionPolicy.evaluate(LocalDate.of(2026, 5, 30), 0, 0, emptySet()))
    }

    @Test
    fun habitatResultMapAndUndoActionPreservePayloads() = runTest {
        val ok = HabitatResult.Ok(21).map { it * 2 }
        assertEquals(42, ok.getOrNull())
        val err: HabitatResult<Int> = HabitatResult.PermissionMissing(listOf("READ_CALENDAR"), "Grant read")
        assertEquals("Grant read", err.map { it * 2 }.userMessage())
        var undone = false
        val undo = HabitatUndoAction("u1", "Deleted", "Undo") { undone = true }
        undo.onUndo()
        assertTrue(undone)
    }
}
