package com.habitat.companion.v4.core.domain.tasks

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** Live diagnostic snapshot surfaced in Settings -> Integrations -> Tasks.org. */
data class TasksOrgDiagnostic(
    val installed: Boolean = false,
    val resolvedAuthority: String? = null,
    val permissionGranted: Boolean = false,
    val rawRows: Int = 0,
    val openRows: Int = 0,
    val overdueRows: Int = 0,
    val importedRows: Int = 0,
    val lastError: String? = null,
)

/**
 * Pure-Kotlin query spec & timestamp normalizer for Tasks.org dual-authority import.
 * Fixes the classic SQL NULL trap (DELETED = 0 drops NULL rows!) and preserves ALL overdue tasks.
 */
object TasksOrgQuerySpec {
    const val AUTH_TASKS_PROVIDER = "org.tasks.tasksprovider"
    const val AUTH_OPENTASKS = "org.tasks.opentasks"

    /** NULL-safe selection for OpenTasks — ZERO `due >= todayStart` filter so ALL overdue tasks import! */
    fun openTasksSelection(): String =
        "(deleted IS NULL OR deleted = 0) AND (status IS NULL OR status NOT IN (2, 3))"

    /** NULL-safe selection for Tasks.org native provider — ZERO `due >= todayStart` filter! */
    fun tasksProviderSelection(): String =
        "(deleted IS NULL OR deleted = 0)"

    /** Explicit non-null column maps per authority (supports both lower & upper case column probes). */
    fun projectionFor(authority: String): Array<String> =
        if (authority == AUTH_OPENTASKS) {
            arrayOf("_id", "title", "description", "due", "dtstart", "priority", "status", "deleted", "is_allday", "list_id", "parent_id")
        } else {
            arrayOf("_id", "title", "notes", "dueDate", "importance", "completed", "deleted")
        }

    /**
     * Normalizes Tasks.org/OpenTasks timestamps safely:
     * - 0 or negative -> null (undated)
     * - seconds (10-digit epoch < 10_000_000_000) -> millis (* 1000)
     * - millis (>= 10_000_000_000) -> millis unchanged
     */
    fun normalizeDueEpochMs(raw: Long?): Long? {
        if (raw == null || raw <= 0L) return null
        return if (raw < 10_000_000_000L) raw * 1000L else raw
    }

    /** Resolves LocalDate accounting for UTC floating all-day flags. */
    fun dueLocalDate(dueEpochMs: Long?, isAllDay: Boolean, zoneId: ZoneId): LocalDate? {
        val ms = normalizeDueEpochMs(dueEpochMs) ?: return null
        return if (isAllDay) Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
        else Instant.ofEpochMilli(ms).atZone(zoneId).toLocalDate()
    }

    /** True if task is incomplete and strictly overdue (`dueDate < today`). */
    fun isOverdue(task: TaskItem, today: LocalDate, zoneId: ZoneId): Boolean {
        if (task.status == TaskStatus.DONE) return false
        val d = dueLocalDate(task.dueEpochMs, !task.hasDueTime, zoneId) ?: return false
        return d.isBefore(today)
    }

    /** True if task is incomplete and due today (`dueDate == today`). */
    fun isDueToday(task: TaskItem, today: LocalDate, zoneId: ZoneId): Boolean {
        if (task.status == TaskStatus.DONE) return false
        val d = dueLocalDate(task.dueEpochMs, !task.hasDueTime, zoneId) ?: return false
        return d.isEqual(today)
    }
}
