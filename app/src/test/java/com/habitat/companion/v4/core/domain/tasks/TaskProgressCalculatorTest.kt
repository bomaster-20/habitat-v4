package com.habitat.companion.v4.core.domain.tasks

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskProgressCalculatorTest {

    @Test
    fun emptySubtasksFollowParentStatus() {
        val todo = TaskProgressCalculator.calculate(emptyList(), TaskStatus.TODO)
        assertEquals(0, todo.totalCount)
        assertEquals(0f, todo.progressFraction, 0.0001f)
        assertFalse(todo.allSubtasksDone)

        val done = TaskProgressCalculator.calculate(emptyList(), TaskStatus.DONE)
        assertEquals(1f, done.progressFraction, 0.0001f)
        assertTrue(done.allSubtasksDone)
    }

    @Test
    fun partialAndCompleteSubtasksComputeExactFraction() {
        val items = listOf(
            SubtaskItem("1", "t1", "Read", isDone = true, sortOrder = 0),
            SubtaskItem("2", "t1", "Highlight", isDone = true, sortOrder = 1),
            SubtaskItem("3", "t1", "Anki", isDone = false, sortOrder = 2),
            SubtaskItem("4", "t1", "Quiz", isDone = false, sortOrder = 3),
        )
        val half = TaskProgressCalculator.calculate(items)
        assertEquals(2, half.completedCount)
        assertEquals(4, half.totalCount)
        assertEquals(0.5f, half.progressFraction, 0.0001f)
        assertFalse(half.allSubtasksDone)

        val full = TaskProgressCalculator.calculate(items.map { it.copy(isDone = true) })
        assertEquals(1f, full.progressFraction, 0.0001f)
        assertTrue(full.allSubtasksDone)
    }
}
