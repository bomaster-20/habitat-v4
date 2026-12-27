package com.habitat.companion.v4.core.domain.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Prevents double-taps and concurrent duplicate mutations (proof submits, unlocks, syncs, imports)
 * via keyed coroutine Mutex guards and observable activeKeys for disabled/progress UI state.
 */
class SingleFlightAction {
    private val mapGuard = Mutex()
    private val mutexes = mutableMapOf<String, Mutex>()
    private val _activeKeys = MutableStateFlow<Set<String>>(emptySet())
    val activeKeys: StateFlow<Set<String>> = _activeKeys.asStateFlow()

    fun isActive(key: String): Boolean = key in _activeKeys.value

    /**
     * Executes [block] exclusively for [key]. If another call with the same [key] is already
     * running, returns null immediately without launching duplicate work.
     */
    suspend fun <T> runExclusive(key: String, block: suspend () -> T): T? {
        val keyMutex = mapGuard.withLock {
            mutexes.getOrPut(key) { Mutex() }
        }
        if (!keyMutex.tryLock()) return null
        _activeKeys.update { it + key }
        return try {
            block()
        } finally {
            _activeKeys.update { it - key }
            keyMutex.unlock()
        }
    }

    /** Suspends until any in-flight call for [key] completes, then runs [block]. */
    suspend fun <T> runQueued(key: String, block: suspend () -> T): T {
        val keyMutex = mapGuard.withLock {
            mutexes.getOrPut(key) { Mutex() }
        }
        return keyMutex.withLock {
            _activeKeys.update { it + key }
            try {
                block()
            } finally {
                _activeKeys.update { it - key }
            }
        }
    }
}
