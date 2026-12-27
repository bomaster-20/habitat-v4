package com.habitat.companion.v4.core.domain.calendar

/**
 * Pure-Kotlin interval sweep packer for Day/Week Calendar overlap columns.
 * Returns `(instanceKey -> Pair(columnIndex, totalColumns))` so overlapping events render side-by-side cleanly.
 */
object CalendarOverlapPacker {
    data class Slot(val columnIndex: Int, val totalColumns: Int)

    fun pack(events: List<CalendarEventInstance>): Map<String, Slot> {
        if (events.isEmpty()) return emptyMap()
        val sorted = events.sortedWith(compareBy<CalendarEventInstance> { it.startEpochMs }.thenByDescending { it.endEpochMs })
        val result = mutableMapOf<String, Slot>()
        var cluster = mutableListOf<CalendarEventInstance>()
        var clusterEnd = Long.MIN_VALUE

        fun flushCluster() {
            if (cluster.isEmpty()) return
            val columnEndTimes = mutableListOf<Long>()
            val assignedCols = IntArray(cluster.size)
            cluster.forEachIndexed { idx, ev ->
                val endMs = maxOf(ev.endEpochMs, ev.startEpochMs + 1L)
                var col = columnEndTimes.indexOfFirst { it <= ev.startEpochMs }
                if (col == -1) {
                    col = columnEndTimes.size
                    columnEndTimes.add(endMs)
                } else {
                    columnEndTimes[col] = endMs
                }
                assignedCols[idx] = col
            }
            val totalCols = columnEndTimes.size.coerceAtLeast(1)
            cluster.forEachIndexed { idx, ev ->
                result[ev.instanceKey] = Slot(assignedCols[idx], totalCols)
            }
            cluster = mutableListOf()
            clusterEnd = Long.MIN_VALUE
        }

        sorted.forEach { ev ->
            if (cluster.isNotEmpty() && ev.startEpochMs >= clusterEnd) {
                flushCluster()
            }
            cluster.add(ev)
            val endMs = maxOf(ev.endEpochMs, ev.startEpochMs + 1L)
            if (endMs > clusterEnd) clusterEnd = endMs
        }
        flushCluster()
        return result
    }
}
