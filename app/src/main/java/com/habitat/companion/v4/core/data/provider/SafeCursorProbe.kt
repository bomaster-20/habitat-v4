package com.habitat.companion.v4.core.data.provider

import android.database.Cursor

/** Exact row-drop accounting shared by Tasks.org, Calendar & future Slice 5 AnkiDroid. */
data class DropStats(
    val raw: Int = 0,
    val droppedDeleted: Int = 0,
    val droppedStatus: Int = 0,
    val droppedBlankTitle: Int = 0,
    val droppedList: Int = 0,
    val droppedParseError: Int = 0,
    val open: Int = 0,
    val overdue: Int = 0,
    val imported: Int = 0,
) {
    val totalDropped: Int
        get() = droppedDeleted + droppedStatus + droppedBlankTitle + droppedList + droppedParseError
}

data class CursorSampleRow(
    val columnValues: Map<String, String>,
)

data class CursorProbeSnapshot(
    val columnNames: List<String>,
    val rowCount: Int,
    val sampleRows: List<CursorSampleRow>,
)

/**
 * Reusable schema-aware ContentProvider cursor probe (Part A #4):
 * - Snapshots `cursor.columnNames` ONCE per query
 * - Caches column indices in an `IntArray`
 * - NEVER calls `getColumnIndexOrThrow`
 * - Treats missing optional columns permissively (-1)
 */
object SafeCursorProbe {
    fun buildIndexMap(cursor: Cursor, vararg candidates: String): IntArray {
        val cols = cursor.columnNames
        return IntArray(candidates.size) { i ->
            val target = candidates[i]
            cols.indexOfFirst { it.equals(target, ignoreCase = true) }
        }
    }

    fun readStringSafe(cursor: Cursor, index: Int): String? {
        if (index < 0 || cursor.isNull(index)) return null
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index).toString()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toString()
            else -> null
        }
    }

    fun readLongSafe(cursor: Cursor, index: Int): Long? {
        if (index < 0 || cursor.isNull(index)) return null
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)?.toLongOrNull()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toLong()
            else -> null
        }
    }

    fun readIntSafe(cursor: Cursor, index: Int): Int? {
        if (index < 0 || cursor.isNull(index)) return null
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_INTEGER -> cursor.getInt(index)
            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)?.toIntOrNull()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toInt()
            else -> null
        }
    }

    fun captureSampleRows(
        cursor: Cursor,
        maxRows: Int = 3,
        preferredColumns: List<String> = emptyList(),
    ): CursorProbeSnapshot {
        val cols = cursor.columnNames.toList()
        val chosen = if (preferredColumns.isEmpty()) cols.take(12)
        else preferredColumns.filter { p -> cols.any { it.equals(p, ignoreCase = true) } }.ifEmpty { cols.take(12) }
        val savedPos = cursor.position
        val rows = mutableListOf<CursorSampleRow>()
        if (cursor.moveToFirst()) {
            var count = 0
            do {
                if (count >= maxRows) break
                val map = linkedMapOf<String, String>()
                chosen.forEach { name ->
                    val idx = cols.indexOfFirst { it.equals(name, ignoreCase = true) }
                    map[name] = readStringSafe(cursor, idx) ?: "<null>"
                }
                rows += CursorSampleRow(map)
                count++
            } while (cursor.moveToNext())
        }
        if (savedPos >= 0 && savedPos < cursor.count) cursor.moveToPosition(savedPos) else cursor.moveToPosition(-1)
        return CursorProbeSnapshot(cols, cursor.count, rows)
    }

    fun normalizeEpochMs(raw: Long?): Long? {
        if (raw == null || raw <= 0L) return null
        return if (raw < 10_000_000_000L) raw * 1_000L else raw
    }
}
