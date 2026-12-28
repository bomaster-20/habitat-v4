package com.habitat.companion.v4.integration.curbox

import android.os.Bundle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import neth.iecal.curbox.api.ICurboxApi

data class CurboxWireEntry(
    val elapsedMs: Long,
    val command: String,
    val rawResult: String,
)

/**
 * Serialized single-flight AIDL wrapper for Curbox API v7 (Part A #5):
 * - Mutex-serialized calls (no concurrent binder corruption)
 * - Pre-flight `isBinderAlive && isGranted()` check
 * - Off-main-thread `withTimeoutOrNull(3_000L)`
 * - Strict JSON-string decoder for `query()` (all values in v7 are JSON strings!)
 * - ZERO blind mutation retries after lost replies
 * - 10-entry live wire ring buffer for `:apitester`-style Diagnostic Console.
 */
class SingleFlightBinderClient(
    private val elapsedMsProvider: () -> Long,
    private val timeoutMs: Long = 3_000L,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val ringBuffer = ArrayDeque<CurboxWireEntry>(10)

    fun wireHistory(): List<CurboxWireEntry> = synchronized(ringBuffer) { ringBuffer.toList().asReversed() }

    private fun record(cmd: String, raw: String) {
        synchronized(ringBuffer) {
            if (ringBuffer.size >= 10) ringBuffer.removeFirst()
            ringBuffer.addLast(CurboxWireEntry(elapsedMsProvider(), cmd, raw.take(180)))
        }
    }

    suspend fun preflight(api: ICurboxApi?): Boolean = mutex.withLock {
        if (api == null) return@withLock false
        val binder = api.asBinder()
        if (!binder.isBinderAlive) return@withLock false
        withContext(Dispatchers.IO) {
            try {
                api.isGranted
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                record("PREFLIGHT", "ERR:${e.javaClass.simpleName}")
                false
            }
        }
    }

    suspend fun executeOnce(api: ICurboxApi?, command: String, args: Bundle = Bundle()): String? = mutex.withLock {
        if (api == null || !api.asBinder().isBinderAlive) {
            record(command, "ERR:BINDER_DEAD")
            return@withLock null
        }
        val res = withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                try {
                    api.execute(command, args)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "ERR:${e.javaClass.simpleName}:${e.message.orEmpty()}"
                }
            }
        } ?: "ERR:TIMEOUT_${timeoutMs}MS"
        record(command, res)
        res
    }

    suspend fun queryJsonStrings(api: ICurboxApi?, state: String): Map<String, String> = mutex.withLock {
        if (api == null || !api.asBinder().isBinderAlive) {
            record("QUERY:$state", "ERR:BINDER_DEAD")
            return@withLock emptyMap()
        }
        val raw = withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                try {
                    api.query(state)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "ERR:${e.javaClass.simpleName}"
                }
            }
        } ?: "ERR:TIMEOUT"
        record("QUERY:$state", raw)
        if (!raw.trimStart().startsWith("{")) return@withLock emptyMap()
        try {
            json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) ->
                (v as? JsonPrimitive)?.contentOrNull ?: v.toString().trim('"')
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun decodeBool(map: Map<String, String>, key: String): Boolean? =
        map[key]?.let { JsonPrimitive(it).booleanOrNull ?: it.equals("true", ignoreCase = true) }

    fun decodeLong(map: Map<String, String>, key: String): Long? =
        map[key]?.let { JsonPrimitive(it).longOrNull ?: it.toLongOrNull() }
}
