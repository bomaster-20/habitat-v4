package com.habitat.companion.v4.core.domain.ai

import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiTaskRefinerTest {

    @Test
    fun requestJsonOmitsForbiddenSamplingParamsAndUsesMinimalThinking() {
        val body = GeminiTaskRefinerContract.buildRequestJson("finish neu205 ch3 tomorrow")
        assertFalse(body.contains("\"temperature\""))
        assertFalse(body.contains("\"topK\""))
        assertFalse(body.contains("\"topP\""))
        assertFalse(body.contains("\"presencePenalty\""))
        assertFalse(body.contains("\"frequencyPenalty\""))
        assertTrue(body.contains("\"thinkingLevel\":\"MINIMAL\""))
        assertTrue(body.contains("\"responseMimeType\":\"application/json\""))
        assertTrue(body.contains("\"role\":\"user\""))
    }

    @Test
    fun requestJsonForbidsInventingSubtasksForSingleStraightforwardTasks() {
        val body = GeminiTaskRefinerContract.buildRequestJson(
            "I'm going to solve 30 MCQ questions about anatomy",
        )
        assertTrue(body.contains("CRITICAL RULE"))
        assertTrue(body.contains("MUST return 1 task with subtasks = []"))
        assertTrue(body.contains("30 MCQ"))
    }

    @Test
    fun parsesValidRefinedTaskEnvelope() {
        val envelope = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"cleanTitle\":\"Review NEU205 Ch 3\",\"category\":\"NEU205\",\"tags\":[\"exam\",\"neuro\"],\"priority\":\"HIGH\",\"suggestedTier\":\"DEEP\",\"subtasks\":[\"Skim slides\",\"Do Anki\"],\"note\":\"Focus on tracts.\"}"
                  }]
                }
              }]
            }
        """.trimIndent()
        val result = GeminiTaskRefinerContract.parseResponse(200, envelope)
        assertTrue(result is GeminiTaskRefineResult.Success)
        val suggestion = (result as GeminiTaskRefineResult.Success).suggestion
        assertEquals("Review NEU205 Ch 3", suggestion.cleanTitle)
        assertEquals("NEU205", suggestion.category)
        assertEquals(TaskPriority.HIGH, suggestion.priority)
        assertEquals(ProofTier.DEEP, suggestion.suggestedTier)
        assertEquals(listOf("Skim slides", "Do Anki"), suggestion.subtasks)
        assertEquals(listOf("exam", "neuro"), suggestion.tags)
    }

    @Test
    fun mapsAuthAndMalformedResponsesToErrors() {
        val auth = GeminiTaskRefinerContract.parseResponse(401, "{}")
        assertTrue(auth is GeminiTaskRefineResult.Failure && auth.error is GeminiError.InvalidKey)

        val badJson = GeminiTaskRefinerContract.parseResponse(200, "{not-json")
        assertTrue(badJson is GeminiTaskRefineResult.Failure && badJson.error is GeminiError.MalformedResponse)
    }
}
