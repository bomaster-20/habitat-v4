package com.habitat.companion.v4.core.data.time

import android.os.SystemClock
import com.habitat.companion.v4.core.domain.time.HabitatClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Single authorized production clock implementation in the entire codebase.
 * Emits a new LocalDate automatically when the device crosses midnight.
 */
class SystemHabitatClock : HabitatClock {
    override fun wallNowMs(): Long = System.currentTimeMillis()
    override fun monotonicMs(): Long = SystemClock.elapsedRealtime()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()

    override fun todayBucketFlow(zone: ZoneId): Flow<LocalDate> = flow {
        while (true) {
            val nowMs = wallNowMs()
            val todayDate = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
            emit(todayDate)
            val nextMidnightMs = todayDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val sleepMs = (nextMidnightMs - nowMs + 250L).coerceIn(1_000L, 3_600_000L)
            delay(sleepMs)
        }
    }.distinctUntilChanged()
}
