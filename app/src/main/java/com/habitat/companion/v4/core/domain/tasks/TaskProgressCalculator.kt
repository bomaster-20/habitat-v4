package com.habitat.companion.v4.core.domain.tasks

/** Progress snapshot for a task's subtask checklist (gracefully handles 0 subtasks). */
data class TaskProgress(
    val completedCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val allSubtasksDone: Boolean,
)

object TaskProgressCalculator {

    fun calculate(subtasks: List<SubtaskItem>, parentStatus: TaskStatus = TaskStatus.TODO): TaskProgress {
        val total = subtasks.size
        if (total == 0) {
            val done = parentStatus == TaskStatus.DONE
            return TaskProgress(
                completedCount = if (done) 1 else 0,
                totalCount = 0,
                progressFraction = if (done) 1f else 0f,
                allSubtasksDone = done,
            )
        }
        val completed = subtasks.count { it.isDone }
        val fraction = (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        return TaskProgress(
            completedCount = completed,
            totalCount = total,
            progressFraction = fraction,
            allSubtasksDone = completed == total,
        )
    }
}
