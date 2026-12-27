package com.habitat.companion.v4.core.domain.util

/** Typed error boundary replacing silent empty catches across integration/ and core/data/. */
sealed interface HabitatResult<out T> {
    data class Ok<T>(val value: T) : HabitatResult<T>
    data class PermissionMissing(val permissions: List<String>, val message: String) : HabitatResult<Nothing>
    data class ReadOnlyTarget(val target: String, val message: String) : HabitatResult<Nothing>
    data class ProviderUnavailable(val provider: String, val message: String) : HabitatResult<Nothing>
    data class Conflict(val summary: String) : HabitatResult<Nothing>
    data class InvalidInput(val field: String, val message: String) : HabitatResult<Nothing>
    data class IoFailure(val message: String, val causeSummary: String? = null) : HabitatResult<Nothing>

    val isOk: Boolean get() = this is Ok
    fun getOrNull(): T? = (this as? Ok)?.value

    fun userMessage(): String = when (this) {
        is Ok -> ""
        is PermissionMissing -> message
        is ReadOnlyTarget -> message
        is ProviderUnavailable -> message
        is Conflict -> summary
        is InvalidInput -> message
        is IoFailure -> message
    }
}

inline fun <T, R> HabitatResult<T>.map(transform: (T) -> R): HabitatResult<R> = when (this) {
    is HabitatResult.Ok -> HabitatResult.Ok(transform(value))
    is HabitatResult.PermissionMissing -> this
    is HabitatResult.ReadOnlyTarget -> this
    is HabitatResult.ProviderUnavailable -> this
    is HabitatResult.Conflict -> this
    is HabitatResult.InvalidInput -> this
    is HabitatResult.IoFailure -> this
}
