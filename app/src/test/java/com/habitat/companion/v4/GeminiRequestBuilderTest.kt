package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.ai.GeminiRequestBuilder
import com.habitat.companion.v4.core.domain.proof.ProofStrictness
import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiRequestBuilderTest {

    @Test
    fun proofPayloadOmitsForbiddenSamplingParamsAndSetsMinimalThinking() {
        val raw = GeminiRequestBuilder.buildProofVerificationJson(
            taskTitle = "Completed physics problem set",
            selectedTier = ProofTier.DEEP,
            strictness = ProofStrictness.STRICT,
            jpegBase64 = "AAAA",
        )
        val root = Json.parseToJsonElement(raw).jsonObject
        val genConfig = root["generationConfig"]!!.jsonObject

        // Forbidden params on gemini-3.5-flash-lite
        listOf("temperature", "topK", "topP", "frequencyPenalty", "presencePenalty").forEach { key ->
            assertFalse("Must omit $key", genConfig.containsKey(key))
        }

        assertEquals(
            "MINIMAL",
            genConfig["thinkingConfig"]!!.jsonObject["thinkingLevel"]!!.jsonPrimitive.content,
        )
        assertEquals("application/json", genConfig["responseMimeType"]!!.jsonPrimitive.content)
        assertTrue(genConfig.containsKey("responseSchema"))

        val contents = root["contents"]!!.jsonArray
        assertTrue(contents.isNotEmpty())
        assertEquals("user", contents.last().jsonObject["role"]!!.jsonPrimitive.content)
    }

    @Test
    fun proofPayloadIncludesAntiCheatChallengeAndVisualObservationSchema() {
        val challenge = "Hold up 2 fingers next to your work"
        val raw = GeminiRequestBuilder.buildProofVerificationJson(
            taskTitle = "Solved 30 anatomy MCQs",
            selectedTier = ProofTier.QUICK,
            strictness = ProofStrictness.STRICT,
            jpegBase64 = "AAAA",
            antiCheatChallenge = challenge,
        )
        assertTrue(raw.contains(challenge))
        assertTrue(raw.contains("whatISaw"))
        assertTrue(raw.contains("taskEvidencePresent"))
        assertTrue(raw.contains("antiCheatChallengeMet"))
    }

    @Test
    fun pingPayloadUsesUserRoleAndMinimalThinking() {
        val raw = GeminiRequestBuilder.buildPingJson()
        val root = Json.parseToJsonElement(raw).jsonObject
        val genConfig = root["generationConfig"]!!.jsonObject

        assertFalse(genConfig.containsKey("temperature"))
        assertEquals("MINIMAL", genConfig["thinkingConfig"]!!.jsonObject["thinkingLevel"]!!.jsonPrimitive.content)
        assertEquals("user", root["contents"]!!.jsonArray.last().jsonObject["role"]!!.jsonPrimitive.content)
    }
}
