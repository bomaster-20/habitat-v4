package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Type-safe zero-allocation domain units so minutes, epoch millis, task IDs,
 * and hex seeds can never be accidentally swapped at call sites.
 */
@JvmInline
@Serializable
value class Minutes(val value: Int) : Comparable<Minutes> {
    init {
        require(value >= -10_000 && value <= 10_000) { "Minutes out of safe bounds: $value" }
    }

    override fun compareTo(other: Minutes): Int = value.compareTo(other.value)
    operator fun plus(other: Minutes): Minutes = Minutes(value + other.value)
    operator fun minus(other: Minutes): Minutes = Minutes(value - other.value)
    fun coerceAtLeast(min: Int): Minutes = Minutes(value.coerceAtLeast(min))
    fun formatCompact(): String = "${value}m"
}

@JvmInline
@Serializable
value class EpochMs(val value: Long) : Comparable<EpochMs> {
    override fun compareTo(other: EpochMs): Int = value.compareTo(other.value)
    operator fun minus(other: EpochMs): Long = value - other.value
    operator fun plus(deltaMs: Long): EpochMs = EpochMs(value + deltaMs)
}

@JvmInline
@Serializable
value class TaskId(val value: String) {
    init {
        require(value.isNotBlank()) { "TaskId must not be blank" }
    }
}

@JvmInline
@Serializable
value class SeedHex(val value: String) {
    val normalized: String
        get() = value.trim().removePrefix("#").uppercase().let { "#$it" }

    fun isValid(): Boolean {
        val clean = value.trim().removePrefix("#")
        return (clean.length == 6 || clean.length == 8) && clean.toLongOrNull(16) != null
    }
}
