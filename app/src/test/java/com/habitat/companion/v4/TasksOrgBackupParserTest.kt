package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TasksOrgBackupParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TasksOrgBackupParserTest {

    @Test
    fun parsesCalendarsTasksTagsPriorityAndTimeFlags() {
        val sampleJson = """
            {
              "data": {
                "caldavCalendars": [
                  { "uuid": "cal-1", "name": "CS Labs" },
                  { "cdl_uuid": "cal-2", "cdl_name": "Exams" }
                ],
                "caldavTasks": [
                  { "task": "101", "calendar": "cal-1" }
                ],
                "tagData": [
                  { "remoteId": "tag-uid-1", "name": "urgent" }
                ],
                "tags": [
                  { "task": "101", "tagUid": "tag-uid-1" },
                  { "task": "102", "name": "anki" }
                ],
                "tasks": [
                  {
                    "task": {
                      "id": "101",
                      "remoteId": "rem-101",
                      "title": "Finish OS lab report",
                      "notes": "Include benchmarks",
                      "importance": 0,
                      "dueDate": 1767225600001,
                      "completionDate": 0,
                      "recurrence": "RRULE:FREQ=WEEKLY"
                    }
                  },
                  {
                    "task": {
                      "id": "102",
                      "remoteId": "rem-102",
                      "title": "Review Anki deck",
                      "priority": 1,
                      "dueDate": 1767225600000,
                      "completionDate": 1767225660000
                    },
                    "caldavTasks": [
                      { "cd_calendar": "cal-2" }
                    ],
                    "tags": ["spaced"]
                  },
                  {
                    "task": {
                      "id": "103",
                      "title": "   "
                    }
                  }
                ]
              }
            }
        """.trimIndent()

        val result = TasksOrgBackupParser.parseBackupJson(
            rawJson = sampleJson,
            existingRemoteIds = setOf("rem-101"),
            existingTitlesLower = setOf("review anki deck"),
        )
        assertTrue(result.isSuccess)
        val preview = result.getOrThrow()

        assertEquals(2, preview.tasks.size)
        assertEquals(1, preview.skippedEmptyCount)
        assertEquals(2, preview.duplicateCount)
        assertEquals(listOf("CS Labs", "Exams"), preview.listNames)

        val first = preview.tasks[0]
        assertEquals("rem-101", first.remoteId)
        assertEquals(TaskPriority.HIGH, first.priority)
        assertTrue(first.hasDueTime)
        assertFalse(first.completed)
        assertEquals("CS Labs", first.sourceList)
        assertEquals("Labs", first.category)
        assertEquals(listOf("urgent"), first.tags)
        assertEquals("RRULE:FREQ=WEEKLY", first.recurrenceRule)

        val second = preview.tasks[1]
        assertEquals(TaskPriority.MEDIUM, second.priority)
        assertFalse(second.hasDueTime)
        assertTrue(second.completed)
        assertEquals("Exams", second.sourceList)
        assertEquals("Anki", second.category)
        assertEquals(listOf("spaced", "anki"), second.tags)
    }

    @Test
    fun mapsAllPriorityLevels() {
        assertEquals(TaskPriority.HIGH, TasksOrgBackupParser.mapTasksOrgPriority(0))
        assertEquals(TaskPriority.MEDIUM, TasksOrgBackupParser.mapTasksOrgPriority(1))
        assertEquals(TaskPriority.LOW, TasksOrgBackupParser.mapTasksOrgPriority(2))
        assertEquals(TaskPriority.NONE, TasksOrgBackupParser.mapTasksOrgPriority(3))
        assertEquals(TaskPriority.NONE, TasksOrgBackupParser.mapTasksOrgPriority(null))
    }

    @Test
    fun rejectsMalformedJsonGracefully() {
        val result = TasksOrgBackupParser.parseBackupJson("{not-json")
        assertTrue(result.isFailure)
    }
}
