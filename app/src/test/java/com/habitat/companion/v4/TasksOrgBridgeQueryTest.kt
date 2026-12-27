package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgQuerySpec
import com.habitat.companion.v4.core.domain.time.FakeClock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class TasksOrgBridgeQueryTest {
    private val zone = ZoneId.of("Africa/Cairo")
    private val today = LocalDate.of(2026, 4, 10)
    private val clock = FakeClock(today.atStartOfDay(zone).plusHours(12).toInstant().toEpochMilli())

    @Test
    fun selectionsAreNullSafeAndNeverDropOverdue() {
        val openSelDefault = TasksOrgQuerySpec.openTasksSelection(hasUnderscoreDeleted = false)
        val openSelWithDeleted = TasksOrgQuerySpec.openTasksSelection(hasUnderscoreDeleted = true)
        val nativeSelDefault = TasksOrgQuerySpec.tasksProviderSelection(hasUnderscoreDeleted = false)
        val nativeSelWithDeleted = TasksOrgQuerySpec.tasksProviderSelection(hasUnderscoreDeleted = true)

        assertFalse(openSelDefault.contains("deleted"))
        assertTrue(openSelDefault.contains("status IS NULL OR status NOT IN (2, 3)"))
        assertFalse(openSelDefault.contains(">="))

        assertTrue(openSelWithDeleted.contains("_deleted IS NULL OR _deleted = 0"))
        assertFalse(openSelWithDeleted.contains(" deleted "))

        assertNull(nativeSelDefault)
        assertEquals("(_deleted IS NULL OR _deleted = 0)", nativeSelWithDeleted)
        assertFalse(nativeSelWithDeleted.orEmpty().contains(">="))
    }

    @Test
    fun timestampNormalizationHandlesZeroSecondsAndMillis() {
        assertNull(TasksOrgQuerySpec.normalizeDueEpochMs(null))
        assertNull(TasksOrgQuerySpec.normalizeDueEpochMs(0L))
        assertNull(TasksOrgQuerySpec.normalizeDueEpochMs(-100L))
        assertEquals(1_700_000_000_000L, TasksOrgQuerySpec.normalizeDueEpochMs(1_700_000_000L))
        assertEquals(1_775_822_400_000L, TasksOrgQuerySpec.normalizeDueEpochMs(1_775_822_400_000L))
    }

    @Test
    fun overdueAndDueTodayClassificationUsesFakeClock() {
        val nowToday = clock.today(zone)
        val yesterdayMs = nowToday.minusDays(1).atStartOfDay(zone).plusHours(9).toInstant().toEpochMilli()
        val todayMs = nowToday.atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val overdueTask = TaskItem(id = "t1", title = "Old Lab", status = TaskStatus.TODO, dueEpochMs = yesterdayMs, hasDueTime = true, createdAtEpochMs = yesterdayMs, updatedAtEpochMs = yesterdayMs)
        val dueTodayTask = TaskItem(id = "t2", title = "Today Drill", status = TaskStatus.TODO, dueEpochMs = todayMs, hasDueTime = true, createdAtEpochMs = todayMs, updatedAtEpochMs = todayMs)
        val doneOverdue = overdueTask.copy(id = "t3", status = TaskStatus.DONE)

        assertTrue(TasksOrgQuerySpec.isOverdue(overdueTask, nowToday, zone))
        assertFalse(TasksOrgQuerySpec.isDueToday(overdueTask, nowToday, zone))
        assertFalse(TasksOrgQuerySpec.isOverdue(dueTodayTask, nowToday, zone))
        assertTrue(TasksOrgQuerySpec.isDueToday(dueTodayTask, nowToday, zone))
        assertFalse(TasksOrgQuerySpec.isOverdue(doneOverdue, nowToday, zone))
    }

    @Test
    fun allDayUtcDateDoesNotShiftAcrossTimezone() {
        val utcMs = Instant.parse("2026-04-09T00:00:00Z").toEpochMilli()
        val date = TasksOrgQuerySpec.dueLocalDate(utcMs, isAllDay = true, zoneId = ZoneId.of("America/New_York"))
        assertEquals(LocalDate.of(2026, 4, 9), date)
    }
}
