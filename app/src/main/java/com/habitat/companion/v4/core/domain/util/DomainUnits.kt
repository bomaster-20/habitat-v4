package com.habitat.companion.v4.core.domain.util

/** Compile-time-safe inline domain units (erased to primitives by R8 — zero runtime/DEX cost). */
@JvmInline value class Minutes(val value: Int) {
    operator fun plus(other: Minutes): Minutes = Minutes(value + other.value)
    operator fun minus(other: Minutes): Minutes = Minutes(value - other.value)
    fun nonNegative(): Minutes = Minutes(value.coerceAtLeast(0))
}

@JvmInline value class EpochMs(val value: Long)
@JvmInline value class TaskId(val value: String)
@JvmInline value class CalendarId(val value: Long)
@JvmInline value class EventId(val value: Long)
@JvmInline value class SeedHex(val value: String)
@JvmInline value class AliasId(val value: String)
