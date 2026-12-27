package com.habitat.companion.v4.core.domain.time

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure Kotlin clock abstraction so domain/data code never touches wall-clock globals directly.
 * Monotonic time backs tamper-resistant friction countdowns; wall time backs ledger/due dates.
 */
interface HabitatClock {
    fun wallNowMs(): Long
    fun monotonicMs(): Long
    fun zoneId(): ZoneId = ZoneId.systemDefault()
    fun today(zone: ZoneId = zoneId()): LocalDate =
        Instant.ofEpochMilli(wallNowMs()).atZone(zone).toLocalDate()
    fun todayBucketFlow(zone: ZoneId = zoneId()): Flow<LocalDate>
}

/** Deterministic controllable clock for unit tests and preview fixtures. */
class FakeClock(
    initialWallMs: Long = 1_767_225_600_000L,
    initialMonotonicMs: Long = 10_000L,
    private val zone: ZoneId = ZoneId.of("UTC"),
) : HabitatClock {
    private val wallState = MutableStateFlow(initialWallMs)
    private val monoState = MutableStateFlow(initialMonotonicMs)

    override fun wallNowMs(): Long = wallState.value
    override fun monotonicMs(): Long = monoState.value
    override fun zoneId(): ZoneId = zone

    override fun todayBucketFlow(zone: ZoneId): Flow<LocalDate> =
        wallState.map { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }.distinctUntilChanged()

    fun advanceByMs(deltaMs: Long) {
        wallState.value += deltaMs
        monoState.value += deltaMs
    }

    fun jumpWallTo(epochMs: Long) {
        wallState.value = epochMs
    }

    fun advanceMonotonicOnly(deltaMs: Long) {
        monoState.value += deltaMs
    }
}
