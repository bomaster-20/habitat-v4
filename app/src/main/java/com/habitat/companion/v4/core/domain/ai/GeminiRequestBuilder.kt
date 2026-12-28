package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Pure-Kotlin request payload builder for Gemini v1beta generateContent.
 * Omits temperature/topK/topP/frequencyPenalty/presencePenalty so gemini-3.5-flash-lite
 * never rejects the payload, sets thinkingLevel = MINIMAL, and enforces JSON responseSchema.
 */
object GeminiRequestBuilder {

    fun buildProofVerificationJson(
        taskTitle: String,
        selectedTier: ProofTier,
        strictness: ProofStrictness,
        jpegBase64: String,
        antiCheatChallenge: String = "",
        mediaResolution: String = "MEDIA_RESOLUTION_LOW",
    ): String {
        val prompt = buildPrompt(taskTitle, selectedTier, strictness, antiCheatChallenge)
        val body: JsonObject = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put(
                                "parts",
                                buildJsonArray {
                                    add(buildJsonObject { put("text", prompt) })
                                    add(
                                        buildJsonObject {
                                            put(
                                                "inlineData",
                                                buildJsonObject {
                                                    put("mimeType", "image/jpeg")
                                                    put("data", jpegBase64)
                                                },
                                            )
                                        },
                                    )
                                },
                            )
                        },
                    )
                },
            )
            put("generationConfig", buildProofGenerationConfig(mediaResolution))
        }
        return body.toString()
    }

    fun buildPingJson(): String {
        val body: JsonObject = buildJsonObject {
            put(
                "contents",
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put(
                                "parts",
                                buildJsonArray {
                                    add(buildJsonObject { put("text", "Reply with OK.") })
                                },
                            )
                        },
                    )
                },
            )
            put(
                "generationConfig",
                buildJsonObject {
                    put("thinkingConfig", buildJsonObject { put("thinkingLevel", "MINIMAL") })
                    put("maxOutputTokens", 16)
                },
            )
        }
        return body.toString()
    }

    private fun buildProofGenerationConfig(mediaResolution: String): JsonObject = buildJsonObject {
        put("thinkingConfig", buildJsonObject { put("thinkingLevel", "MINIMAL") })
        put("mediaResolution", mediaResolution)
        put("responseMimeType", "application/json")
        put(
            "responseSchema",
            buildJsonObject {
                put("type", "OBJECT")
                put(
                    "properties",
                    buildJsonObject {
                        put(
                            "verdict",
                            buildJsonObject {
                                put("type", "STRING")
                                put("enum", JsonArray(listOf(JsonPrimitive("PASS"), JsonPrimitive("FAIL"))))
                            },
                        )
                        put("confidence", buildJsonObject { put("type", "INTEGER") })
                        put("category", buildJsonObject { put("type", "STRING") })
                        put(
                            "tags",
                            buildJsonObject {
                                put("type", "ARRAY")
                                put("items", buildJsonObject { put("type", "STRING") })
                            },
                        )
                        put("roastOrNote", buildJsonObject { put("type", "STRING") })
                        put("whatISaw", buildJsonObject { put("type", "STRING") })
                        put("taskEvidencePresent", buildJsonObject { put("type", "BOOLEAN") })
                        put("antiCheatChallengeMet", buildJsonObject { put("type", "BOOLEAN") })
                        put(
                            "suggestedTier",
                            buildJsonObject {
                                put("type", "STRING")
                                put(
                                    "enum",
                                    JsonArray(listOf(JsonPrimitive("QUICK"), JsonPrimitive("DEEP"), JsonPrimitive("HEAVY"))),
                                )
                            },
                        )
                    },
                )
                put(
                    "required",
                    JsonArray(
                        listOf(
                            JsonPrimitive("verdict"),
                            JsonPrimitive("taskEvidencePresent"),
                            JsonPrimitive("antiCheatChallengeMet"),
                            JsonPrimitive("whatISaw"),
                            JsonPrimitive("confidence"),
                            JsonPrimitive("category"),
                            JsonPrimitive("tags"),
                            JsonPrimitive("roastOrNote"),
                            JsonPrimitive("suggestedTier"),
                        ),
                    ),
                )
            },
        )
    }

    private fun buildPrompt(
        taskTitle: String,
        tier: ProofTier,
        strictness: ProofStrictness,
        antiCheatChallenge: String,
    ): String {
        val bar = when (strictness) {
            ProofStrictness.STRICT ->
                "Grade STRICTLY. Reject blurry, unrelated, blank, meme, old-screenshot, or social-media images. Require clear tangible evidence of completing the task."
            ProofStrictness.BALANCED ->
                "Grade fairly. Pass genuine visible effort matching the task; fail unrelated, empty, or clearly filler photos."
            ProofStrictness.LENIENT ->
                "Grade leniently, but still fail obviously unrelated photos, memes, or blank frames."
        }
        val challengeBlock = if (antiCheatChallenge.isNotBlank()) {
            "Anti-cheat liveness challenge REQUIRED in frame: \"${antiCheatChallenge.trim().take(160)}\"."
        } else {
            "Anti-cheat liveness check: verify this looks like a real live desk/task photo, not a stock image or blank frame."
        }
        return """
            You are Habitat's blunt, strict visual task-proof verifier.
            Task claimed: "${taskTitle.trim().take(200)}"
            Tier claimed: ${tier.name}
            $challengeBlock
            $bar
            Inspect the actual image pixels carefully. Set verdict = "FAIL" if taskEvidencePresent is false OR antiCheatChallengeMet is false.
            Return JSON only matching the schema:
            - whatISaw: 1 concrete factual sentence describing what is literally visible inside the photo
            - taskEvidencePresent: true only if clear visual evidence of the claimed task appears
            - antiCheatChallengeMet: true only if the requested liveness challenge is literally visible in the photo
            - verdict: "PASS" or "FAIL"
            - confidence: integer 0..100
            - category: 1-2 word category (e.g., "Study", "Coding", "Notes", "Chores", "Fitness")
            - tags: 1 to 4 concise lowercase tags
            - roastOrNote: one punchy sentence (dry compliment on PASS, deadpan roast on FAIL)
            - suggestedTier: "QUICK", "DEEP", or "HEAVY"
        """.trimIndent()
    }
}
