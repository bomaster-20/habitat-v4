package com.habitat.companion.v4.integration.ai

import com.habitat.companion.v4.core.domain.ai.GeminiError
import com.habitat.companion.v4.core.domain.ai.GeminiModelPresets
import com.habitat.companion.v4.core.domain.ai.GeminiParseResult
import com.habitat.companion.v4.core.domain.ai.GeminiPingResult
import com.habitat.companion.v4.core.domain.ai.GeminiRequestBuilder
import com.habitat.companion.v4.core.domain.ai.GeminiResponseParser
import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefinerContract
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Built-in HTTPS REST client (HttpURLConnection) for Gemini v1beta generateContent.
 * Sends the BYOK API key ONLY via the x-goog-api-key header — never in query params or logs.
 */
class GeminiProofClient {

    suspend fun verifyProof(
        apiKey: String,
        modelId: String,
        taskTitle: String,
        tier: ProofTier,
        strictness: ProofStrictness,
        jpegBase64: String,
        antiCheatChallenge: String = "",
        mediaResolution: String = "MEDIA_RESOLUTION_LOW",
    ): GeminiParseResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext GeminiParseResult.Failure(GeminiError.MissingKey)
        val safeModel = GeminiModelPresets.sanitizeModelId(modelId)
        val payload = GeminiRequestBuilder.buildProofVerificationJson(
            taskTitle = taskTitle,
            selectedTier = tier,
            strictness = strictness,
            jpegBase64 = jpegBase64,
            antiCheatChallenge = antiCheatChallenge,
            mediaResolution = mediaResolution,
        )
        executePost(safeModel, apiKey, payload).fold(
            onSuccess = { (code, body) -> GeminiResponseParser.parseProofResponse(code, body) },
            onFailure = { error -> GeminiParseResult.Failure(error) },
        )
    }

    suspend fun refineTaskDump(
        apiKey: String,
        modelId: String,
        rawDump: String,
    ): GeminiTaskRefineResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext GeminiTaskRefineResult.Failure(GeminiError.MissingKey)
        val safeModel = GeminiModelPresets.sanitizeModelId(modelId)
        val payload = GeminiTaskRefinerContract.buildRequestJson(rawDump)
        executePost(safeModel, apiKey, payload).fold(
            onSuccess = { (code, body) -> GeminiTaskRefinerContract.parseResponse(code, body) },
            onFailure = { error -> GeminiTaskRefineResult.Failure(error) },
        )
    }

    suspend fun ping(apiKey: String, modelId: String): GeminiPingResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext GeminiPingResult.Failed(GeminiError.MissingKey)
        val safeModel = GeminiModelPresets.sanitizeModelId(modelId)
        val started = System.currentTimeMillis()
        executePost(safeModel, apiKey, GeminiRequestBuilder.buildPingJson()).fold(
            onSuccess = { (code, body) ->
                val error = GeminiResponseParser.parsePingResponse(code, body)
                if (error == null) {
                    GeminiPingResult.Ok(safeModel, (System.currentTimeMillis() - started).coerceAtLeast(1L))
                } else {
                    GeminiPingResult.Failed(error)
                }
            },
            onFailure = { error -> GeminiPingResult.Failed(error) },
        )
    }

    private fun executePost(
        safeModel: String,
        apiKey: String,
        jsonBody: String,
    ): SimpleHttpResult {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$safeModel:generateContent")
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", apiKey.trim())
            }
            connection.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            SimpleHttpResult.Ok(statusCode, body)
        } catch (io: IOException) {
            SimpleHttpResult.Fail(GeminiError.Offline(io.javaClass.simpleName))
        } catch (ex: Exception) {
            SimpleHttpResult.Fail(GeminiError.HttpError(0, ex.javaClass.simpleName))
        } finally {
            connection?.disconnect()
        }
    }

    private sealed interface SimpleHttpResult {
        data class Ok(val code: Int, val body: String) : SimpleHttpResult
        data class Fail(val error: GeminiError) : SimpleHttpResult

        inline fun <T> fold(
            onSuccess: (Pair<Int, String>) -> T,
            onFailure: (GeminiError) -> T,
        ): T = when (this) {
            is Ok -> onSuccess(code to body)
            is Fail -> onFailure(error)
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
