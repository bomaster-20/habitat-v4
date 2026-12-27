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
 * Slice 4.6 fix:
 * - Zero bare `deleted` column reference (`Task_View` filters `_deleted=0` internally and has no bare column).
 * - Resolves columns dynamically from `cursor.columnNames` via [resolveColumnIndex].
 * - Zero `due >= todayStart` filter so ALL overdue tasks import cleanly.
 */
object TasksOrgQuerySpec {
    const val AUTH_TASKS_PROVIDER = "org.tasks.tasksprovider"
    const val AUTH_OPENTASKS = "org.tasks.opentasks"

    /**
     * NULL-safe selection for OpenTasks — excludes only terminal statuses (2 = completed, 3 = cancelled).
     * Includes `_deleted` clause ONLY if the provider schema actually exposes `_deleted`.
     */
    fun openTasksSelection(hasUnderscoreDeleted: Boolean = false): String = buildList {
        if (hasUnderscoreDeleted) add("(_deleted IS NULL OR _deleted = 0)")
        add("(status IS NULL OR status NOT IN (2, 3))")
    }.joinToString(" AND ")

    /**
     * Safe selection for Tasks.org native provider — Task_View already filters `_deleted=0` internally.
     * Pass `hasUnderscoreDeleted = true` only when schema inspection confirms the column exists.
     */
    fun tasksProviderSelection(hasUnderscoreDeleted: Boolean = false): String? =
        if (hasUnderscoreDeleted) "(_deleted IS NULL OR _deleted = 0)" else null

    /**
     * Explicit minimal non-null base projection guaranteed across Tasks.org / OpenTasks versions.
     * Optional columns (notes, due, priority, status, `_deleted`) are probed safely via [resolveColumnIndex].
     */
    fun minimalProjection(): Array<String> = arrayOf("_id", "title")

    /**
     * Preferred explicit non-null column maps per authority — zero bare `deleted` column!
     * Fallback reader inspects `cursor.columnNames` before querying extended fields.
     */
    fun projectionFor(authority: String): Array<String> =
        if (authority == AUTH_OPENTASKS) {
            arrayOf("_id", "title", "description", "due", "dtstart", "priority", "status", "is_allday", "list_id", "parent_id")
        } else {
            arrayOf("_id", "title", "notes", "dueDate", "importance", "completed")
        }

    /** Finds the first matching column index case-insensitively across schema variants. */
    fun resolveColumnIndex(columnNames: Array<String>, vararg candidates: String): Int {
        for (candidate in candidates) {
            val exact = columnNames.indexOf(candidate)
            if (exact >= 0) return exact
            val ci = columnNames.indexOfFirst { it.equals(candidate, ignoreCase = true) }
            if (ci >= 0) return ci
        }
        return -1
    }

    /** Filters [requested] columns down to only those actually present in [available]. */
    fun filterAvailableColumns(requested: Array<String>, available: Set<String>): Array<String> {
        val lower = available.map { it.lowercase() }.toSet()
        return requested.filter { it.lowercase() in lower }.toTypedArray().ifEmpty { minimalProjection() }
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
