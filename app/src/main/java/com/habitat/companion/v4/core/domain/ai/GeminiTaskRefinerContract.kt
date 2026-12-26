package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Serializable
data class RefinedTaskSuggestion(
    val cleanTitle: String,
    val category: String,
    val tags: List<String>,
    val priority: TaskPriority,
    val suggestedTier: ProofTier,
    val subtasks: List<String>,
    val note: String,
)

sealed interface GeminiTaskRefineResult {
    data class Success(val suggestion: RefinedTaskSuggestion) : GeminiTaskRefineResult
    data class Failure(val error: GeminiError) : GeminiTaskRefineResult
}

/**
 * Pure-Kotlin request/response contract for optional Gemini task-dump refinement.
 * Strictly obeys gemini-3.5-flash-lite rules: NO temperature/topK/topP/penalty keys,
 * thinkingLevel = MINIMAL, responseMimeType = application/json, final role = user.
 */
object GeminiTaskRefinerContract {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun buildRequestJson(rawDump: String): String {
        val prompt = """
            You are Habitat's concise task parser.
            Turn this rough voice/text dump into ONE clean task with optional subtasks.
            CRITICAL RULE: Do NOT invent or hallucinate subtasks for a single straightforward task (e.g., 'I'm going to solve 30 MCQ questions about anatomy' MUST return 1 task with subtasks = []). ONLY return subtasks when the user explicitly lists multiple steps or asks to break the task down.
            Raw dump: "${rawDump.trim().take(400)}"
            Return JSON only:
            - cleanTitle: short imperative title
            - category: 1 word (e.g., NEU205, DIG206, END207, INT208, PAT210, Anatomy, Anki, German, Gym, Climb, General)
            - tags: 1 to 4 concise lowercase tags
            - priority: NONE | LOW | MEDIUM | HIGH
            - suggestedTier: QUICK | DEEP | HEAVY
            - subtasks: [] unless the user explicitly listed multiple steps or asked to break it down
            - note: one crisp sentence
        """.trimIndent()

        return buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put("parts", buildJsonArray { add(buildJsonObject { put("text", prompt) }) })
                        },
                    )
                },
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("thinkingConfig", buildJsonObject { put("thinkingLevel", "MINIMAL") })
                    put("responseMimeType", "application/json")
                    put("responseSchema", buildSchema())
                },
            )
        }.toString()
    }

    fun parseResponse(httpCode: Int, rawBody: String): GeminiTaskRefineResult {
        if (httpCode !in 200..299) {
            return when (httpCode) {
                401, 403 -> GeminiTaskRefineResult.Failure(GeminiError.InvalidKey(httpCode))
                429 -> GeminiTaskRefineResult.Failure(GeminiError.RateLimited())
                else -> GeminiTaskRefineResult.Failure(GeminiError.HttpError(httpCode))
            }
        }
        val root = runCatching { json.parseToJsonElement(rawBody).jsonObject }.getOrNull()
            ?: return GeminiTaskRefineResult.Failure(GeminiError.MalformedResponse("invalid envelope JSON"))
        val text = (root["candidates"] as? JsonArray)?.firstOrNull()?.jsonObject
            ?.get("content")?.jsonObject?.get("parts")?.jsonArray
            ?.firstNotNullOfOrNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull?.takeIf(String::isNotBlank) }
            ?: return GeminiTaskRefineResult.Failure(GeminiError.MalformedResponse("empty candidate text"))

        val clean = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = runCatching { json.parseToJsonElement(clean).jsonObject }.getOrNull()
            ?: return GeminiTaskRefineResult.Failure(GeminiError.MalformedResponse("invalid task JSON"))

        val title = obj["cleanTitle"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.take(140)
            ?: return GeminiTaskRefineResult.Failure(GeminiError.MalformedResponse("missing cleanTitle"))
        val category = obj["category"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.take(28) ?: "General"
        val tags = (obj["tags"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.lowercase()?.takeIf(String::isNotEmpty)?.take(24) }
            ?.distinct()?.take(5).orEmpty()
        val prioRaw = obj["priority"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
        val priority = TaskPriority.entries.firstOrNull { it.name == prioRaw } ?: TaskPriority.NONE
        val tierRaw = obj["suggestedTier"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
        val tier = ProofTier.entries.firstOrNull { it.name == tierRaw } ?: ProofTier.QUICK
        val subtasks = (obj["subtasks"] as? JsonArray)
            ?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf(String::isNotEmpty)?.take(100) }
            ?.take(8).orEmpty()
        val note = obj["note"]?.jsonPrimitive?.contentOrNull?.trim()?.take(180).orEmpty()

        return GeminiTaskRefineResult.Success(
            RefinedTaskSuggestion(title, category, tags, priority, tier, subtasks, note),
        )
    }

    private fun buildSchema(): JsonObject = buildJsonObject {
        put("type", "OBJECT")
        put(
            "properties",
            buildJsonObject {
                put("cleanTitle", buildJsonObject { put("type", "STRING") })
                put("category", buildJsonObject { put("type", "STRING") })
                put("tags", buildJsonObject { put("type", "ARRAY"); put("items", buildJsonObject { put("type", "STRING") }) })
                put("priority", buildJsonObject {
                    put("type", "STRING")
                    put("enum", JsonArray(listOf("NONE", "LOW", "MEDIUM", "HIGH").map(::JsonPrimitive)))
                })
                put("suggestedTier", buildJsonObject {
                    put("type", "STRING")
                    put("enum", JsonArray(listOf("QUICK", "DEEP", "HEAVY").map(::JsonPrimitive)))
                })
                put("subtasks", buildJsonObject { put("type", "ARRAY"); put("items", buildJsonObject { put("type", "STRING") }) })
                put("note", buildJsonObject { put("type", "STRING") })
            },
        )
        put(
            "required",
            JsonArray(
                listOf("cleanTitle", "category", "tags", "priority", "suggestedTier", "subtasks", "note").map(::JsonPrimitive),
            ),
        )
    }
}
