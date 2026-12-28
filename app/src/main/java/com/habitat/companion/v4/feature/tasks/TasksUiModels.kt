package com.habitat.companion.v4.feature.tasks

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportPreview
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

enum class TaskFilter(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    ANYTIME("Anytime"),
    DONE("Done"),
}

data class TasksUiState(
    val settings: AppSettings = AppSettings(),
    val allTasks: List<TaskItem> = emptyList(),
    val filteredTasks: List<TaskItem> = emptyList(),
    val overdueTasks: List<TaskItem> = emptyList(),
    val dueTodayTasks: List<TaskItem> = emptyList(),
    val todayCount: Int = 0,
    val overdueCount: Int = 0,
    val upcomingCount: Int = 0,
    val availableLists: List<String> = listOf("All"),
    val selectedList: String = "All",
    val activeFilter: TaskFilter = TaskFilter.TODAY,
    val searchQuery: String = "",
    val searchOpen: Boolean = false,
    val dumpDraft: String = "",
    val parsedPreview: ParsedTaskDump? = null,
    val refinedNote: String = "",
    val refiningWithAi: Boolean = false,
    val dumpSheetOpen: Boolean = false,
    val importSheetOpen: Boolean = false,
    val detailTask: TaskItem? = null,
    val importPreview: TasksOrgImportPreview? = null,
    val importing: Boolean = false,
    val feedbackMessage: String? = null,
    val undoCandidate: TaskItem? = null,
    val celebrationTrigger: Int = 0,
)

internal fun taskDueDateOf(task: TaskItem, zone: ZoneId): LocalDate? {
    val raw = task.dueEpochMs ?: return null
    if (raw <= 0L) return null
    val epochMs = if (raw < 10_000_000_000L) raw * 1000L else raw
    val targetZone = if (!task.hasDueTime) ZoneOffset.UTC else zone
    return Instant.ofEpochMilli(epochMs).atZone(targetZone).toLocalDate()
}

internal fun filterAndSortTasks(
    tasks: List<TaskItem>,
    filter: TaskFilter,
    list: String,
    query: String,
    today: LocalDate,
    zone: ZoneId,
): List<TaskItem> {
    val q = query.trim().lowercase()
    return tasks.filter { t ->
        val due = taskDueDateOf(t, zone)
        val matchFilter = when (filter) {
            TaskFilter.TODAY -> t.status != TaskStatus.DONE && due != null && !due.isAfter(today)
            TaskFilter.UPCOMING -> t.status != TaskStatus.DONE && due != null && due.isAfter(today)
            TaskFilter.ANYTIME -> t.status != TaskStatus.DONE && due == null
            TaskFilter.DONE -> t.status == TaskStatus.DONE
        }
        val matchList = list == "All" || t.sourceList.ifBlank { "Local" } == list
        val matchQ = q.isEmpty() || t.title.lowercase().contains(q) || t.category.lowercase().contains(q) || t.tags.any { it.lowercase().contains(q) }
        matchFilter && matchList && matchQ
    }.sortedWith(compareByDescending<TaskItem> { it.isFrog }.thenByDescending { it.priority.sortRank }.thenBy { it.dueEpochMs ?: Long.MAX_VALUE })
}
