package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Safe pure-Kotlin parser for Gemini generateContent REST responses. */
object GeminiResponseParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseProofResponse(httpCode: Int, rawBody: String): GeminiParseResult {
        mapHttpFailure(httpCode, rawBody)?.let { return GeminiParseResult.Failure(it) }
        val root = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("invalid envelope JSON"))

        val blockReason = root["promptFeedback"]?.jsonObject
            ?.get("blockReason")?.jsonPrimitive?.contentOrNull
        if (!blockReason.isNullOrBlank()) {
            return GeminiParseResult.Failure(GeminiError.MalformedResponse("blocked: $blockReason"))
        }

        val candidates = root["candidates"] as? JsonArray
            ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("missing candidates"))
        val firstCandidate = candidates.firstOrNull()?.jsonObject
            ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("empty candidates"))
        val parts = firstCandidate["content"]?.jsonObject?.get("parts") as? JsonArray
            ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("missing content parts"))
        val text = parts.firstNotNullOfOrNull { element ->
            element.jsonObject["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        } ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("empty text part"))

        val cleanText = stripCodeFence(text)
        val verdictObj = runCatching { json.parseToJsonElement(cleanText).jsonObject }.getOrNull()
            ?: return GeminiParseResult.Failure(GeminiError.MalformedResponse("invalid verdict JSON"))

        return parseVerdictObject(verdictObj)
    }

    fun parsePingResponse(httpCode: Int, rawBody: String): GeminiError? {
        mapHttpFailure(httpCode, rawBody)?.let { return it }
        val root = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            ?: return GeminiError.MalformedResponse("invalid ping JSON")
        val hasCandidate = (root["candidates"] as? JsonArray)?.isNotEmpty() == true
        return if (hasCandidate) null else GeminiError.MalformedResponse("no candidates returned")
    }

    private fun parseVerdictObject(obj: JsonObject): GeminiParseResult {
        val decisionRaw = obj["verdict"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
        val rawDecision = when (decisionRaw) {
            "PASS" -> VerdictDecision.PASS
            "FAIL" -> VerdictDecision.FAIL
            else -> return GeminiParseResult.Failure(
                GeminiError.MalformedResponse("unknown verdict '${decisionRaw ?: "null"}'"),
            )
        }
        val evidencePresent = obj["taskEvidencePresent"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: true
        val challengeMet = obj["antiCheatChallengeMet"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() ?: true
        val decision = if (!evidencePresent || !challengeMet) VerdictDecision.FAIL else rawDecision
        val whatISaw = obj["whatISaw"]?.jsonPrimitive?.contentOrNull?.trim()?.take(240).orEmpty()

        val confidence = (obj["confidence"]?.jsonPrimitive?.intOrNull ?: 50).coerceIn(0, 100)
        val category = obj["category"]?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotEmpty() }?.take(32) ?: "General"
        val tags = (obj["tags"] as? JsonArray)
            ?.mapNotNull { el ->
                el.jsonPrimitive.contentOrNull?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.take(24)
            }
            ?.distinct()
            ?.take(6)
            .orEmpty()
        val rawNote = obj["roastOrNote"]?.jsonPrimitive?.contentOrNull?.trim()
            ?.takeIf { it.isNotEmpty() }?.take(240)
            ?: if (decision == VerdictDecision.PASS) "Evidence checks out." else "Not convincing enough."
        val enforcedNote = when {
            !evidencePresent && !challengeMet -> "Missing task evidence and anti-cheat challenge. $rawNote"
            !evidencePresent -> "Task evidence missing in frame. $rawNote"
            !challengeMet -> "Anti-cheat challenge not visible in frame. $rawNote"
            else -> rawNote
        }.take(240)
        val tierRaw = obj["suggestedTier"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
        val suggestedTier = ProofTier.entries.firstOrNull { it.name == tierRaw } ?: ProofTier.QUICK

        return GeminiParseResult.Success(
            ProofVerdict(
                verdict = decision,
                confidence = confidence,
                category = category,
                tags = tags,
                roastOrNote = enforcedNote,
                suggestedTier = suggestedTier,
                whatISaw = whatISaw,
                taskEvidencePresent = evidencePresent,
                antiCheatChallengeMet = challengeMet,
            ),
        )
    }

    private fun mapHttpFailure(httpCode: Int, rawBody: String): GeminiError? {
        if (httpCode in 200..299) return null
        val detail = extractErrorMessage(rawBody)
        return when (httpCode) {
            401, 403 -> GeminiError.InvalidKey(httpCode, detail)
            429 -> GeminiError.RateLimited(detail)
            else -> GeminiError.HttpError(httpCode, detail)
        }
    }

    private fun extractErrorMessage(rawBody: String): String? = runCatching {
        val obj = json.parseToJsonElement(rawBody).jsonObject
        obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.take(140)
    }.getOrNull()

    private fun stripCodeFence(text: String): String {
        val trimmed = text.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
    }
}
