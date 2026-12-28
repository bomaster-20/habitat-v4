package com.habitat.companion.v4.integration.curbox

import android.os.Bundle
import com.habitat.companion.v4.core.domain.curbox.CurboxWireLogEntry
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import neth.iecal.curbox.api.ICurboxApi

/**
 * Unified single-flight AIDL wrapper for Curbox API v7:
 * - Mutex-serialized calls (no concurrent binder corruption)
 * - Pre-flight `isBinderAlive && isGranted()` check
 * - Off-main-thread `withTimeoutOrNull(3_000L)`
 * - Strict JSON-string decoder for `query()` (all values in v7 are JSON strings!)
 * - ZERO blind mutation retries after lost replies
 * - Rolling 10-entry redacted wire ring buffer with timestamps
 */
class SingleFlightBinderClient(
    private val nowEpochMsProvider: () -> Long,
    private val timeoutMs: Long = 3_000L,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val ringBuffer = ArrayDeque<CurboxWireLogEntry>(MAX_LOG_ENTRIES)

    fun wireHistory(): List<CurboxWireLogEntry> = synchronized(ringBuffer) { ringBuffer.toList().asReversed() }

    fun clearWireHistory() = synchronized(ringBuffer) { ringBuffer.clear() }

    fun recordExternal(command: String, argsSummary: String, rawResponse: String) =
        record(command, argsSummary, rawResponse)

    private fun record(cmd: String, argsSummary: String, rawResponse: String) {
        val safeArgs = TwoPhaseSpendCoordinator.redactWireText(argsSummary).take(120)
        val safeResp = TwoPhaseSpendCoordinator.redactWireText(rawResponse).take(180)
        synchronized(ringBuffer) {
            if (ringBuffer.size >= MAX_LOG_ENTRIES) ringBuffer.removeFirst()
            ringBuffer.addLast(
                CurboxWireLogEntry(
                    timestampEpochMs = nowEpochMsProvider(),
                    command = cmd,
                    argsSummary = safeArgs,
                    response = safeResp,
                ),
            )
        }
    }

    suspend fun apiVersion(api: ICurboxApi?): Int? = mutex.withLock {
        if (api == null || !api.asBinder().isBinderAlive) return@withLock null
        withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                try {
                    api.apiVersion()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    record("API_VERSION", "", "ERR:${e.javaClass.simpleName}")
                    null
                }
            }
        }
    }

    suspend fun preflightGranted(api: ICurboxApi?): Boolean = mutex.withLock {
        preflightGrantedLocked(api)
    }

    private suspend fun preflightGrantedLocked(api: ICurboxApi?): Boolean {
        if (api == null) return false
        val binder = api.asBinder()
        if (!binder.isBinderAlive) return false
        return withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                try {
                    api.isGranted
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    record("PREFLIGHT", "", "ERR:${e.javaClass.simpleName}")
                    false
                }
            }
        } ?: false
    }

    suspend fun executeOnce(api: ICurboxApi?, command: String, args: Bundle = Bundle()): String? = mutex.withLock {
        val argsSummary = summarizeBundle(args)
        if (api == null || !api.asBinder().isBinderAlive) {
            record(command, argsSummary, "ERR:BINDER_DEAD")
            return@withLock null
        }
        if (!preflightGrantedLocked(api)) {
            record(command, argsSummary, "DENIED:PREFLIGHT")
            return@withLock "DENIED"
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
        record(command, argsSummary, res)
        res
    }

    suspend fun queryRaw(api: ICurboxApi?, state: String): String? = mutex.withLock {
        if (api == null || !api.asBinder().isBinderAlive) {
            record("QUERY:$state", "", "ERR:BINDER_DEAD")
            return@withLock null
        }
        if (!preflightGrantedLocked(api)) {
            record("QUERY:$state", "", "DENIED:PREFLIGHT")
            return@withLock null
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
        }
        record("QUERY:$state", "", raw ?: "null")
        raw?.takeIf { !it.startsWith("ERR:") }
    }

    suspend fun queryJsonStrings(api: ICurboxApi?, state: String): Map<String, String> {
        val raw = queryRaw(api, state) ?: return emptyMap()
        if (!raw.trimStart().startsWith("{")) return emptyMap()
        return try {
            json.parseToJsonElement(raw).jsonObject.mapValues { (_, v) ->
                (v as? JsonPrimitive)?.contentOrNull ?: v.toString().trim('"')
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    suspend fun listRaw(api: ICurboxApi?, kind: String): String? = mutex.withLock {
        if (api == null || !api.asBinder().isBinderAlive) {
            record("LIST:$kind", "", "ERR:BINDER_DEAD")
            return@withLock null
        }
        if (!preflightGrantedLocked(api)) {
            record("LIST:$kind", "", "DENIED:PREFLIGHT")
            return@withLock null
        }
        val raw = withTimeoutOrNull(timeoutMs) {
            withContext(Dispatchers.IO) {
                try {
                    api.list(kind)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    "ERR:${e.javaClass.simpleName}"
                }
            }
        }
        record("LIST:$kind", "", raw ?: "null")
        raw?.takeIf { !it.startsWith("ERR:") }
    }

    private fun summarizeBundle(bundle: Bundle): String {
        val keys = bundle.keySet().sorted()
        if (keys.isEmpty()) return ""
        return keys.joinToString(",") { key ->
            val v = bundle.get(key)
            val rendered = when (v) {
                is ArrayList<*> -> "[${v.size}]"
                null -> "null"
                else -> v.toString()
            }
            "$key=$rendered"
        }
    }

    companion object {
        const val MAX_LOG_ENTRIES = 10
    }
}
