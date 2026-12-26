package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.ai.GeminiError
import com.habitat.companion.v4.core.domain.ai.GeminiParseResult
import com.habitat.companion.v4.core.domain.ai.GeminiResponseParser
import com.habitat.companion.v4.core.domain.ai.VerdictDecision
import com.habitat.companion.v4.core.domain.proof.ProofTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiResponseParserTest {

    @Test
    fun parsesValidPassAndFailVerdicts() {
        val envelope = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"verdict\":\"PASS\",\"confidence\":92,\"category\":\"Study\",\"tags\":[\"physics\",\"notes\"],\"roastOrNote\":\"Clean pages.\",\"suggestedTier\":\"DEEP\"}"
                  }]
                }
              }]
            }
        """.trimIndent()

        val pass = GeminiResponseParser.parseProofResponse(200, envelope)
        assertTrue(pass is GeminiParseResult.Success)
        val verdict = (pass as GeminiParseResult.Success).verdict
        assertEquals(VerdictDecision.PASS, verdict.verdict)
        assertEquals(92, verdict.confidence)
        assertEquals("Study", verdict.category)
        assertEquals(listOf("physics", "notes"), verdict.tags)
        assertEquals(ProofTier.DEEP, verdict.suggestedTier)

        val failEnv = envelope.replace("PASS", "FAIL").replace("Clean pages.", "Blurry carpet.")
        val fail = GeminiResponseParser.parseProofResponse(200, failEnv) as GeminiParseResult.Success
        assertEquals(VerdictDecision.FAIL, fail.verdict.verdict)
    }

    @Test
    fun forcesFailWhenEvidenceOrAntiCheatIsFalseAndParsesWhatISaw() {
        val challengeFailEnv = """
            {
              "candidates": [{
                "content": {
                  "parts": [{
                    "text": "{\"verdict\":\"PASS\",\"confidence\":88,\"category\":\"Study\",\"tags\":[\"mcq\"],\"whatISaw\":\"Laptop screen showing quiz results, no fingers visible.\",\"taskEvidencePresent\":true,\"antiCheatChallengeMet\":false,\"roastOrNote\":\"Looks good otherwise.\",\"suggestedTier\":\"QUICK\"}"
                  }]
                }
              }]
            }
        """.trimIndent()
        val res1 = GeminiResponseParser.parseProofResponse(200, challengeFailEnv) as GeminiParseResult.Success
        assertEquals(VerdictDecision.FAIL, res1.verdict.verdict)
        assertEquals("Laptop screen showing quiz results, no fingers visible.", res1.verdict.whatISaw)
        assertEquals(false, res1.verdict.antiCheatChallengeMet)

        val evidenceFailEnv = challengeFailEnv
            .replace("\\\"taskEvidencePresent\\\":true", "\\\"taskEvidencePresent\\\":false")
            .replace("\\\"antiCheatChallengeMet\\\":false", "\\\"antiCheatChallengeMet\\\":true")
        val res2 = GeminiResponseParser.parseProofResponse(200, evidenceFailEnv) as GeminiParseResult.Success
        assertEquals(VerdictDecision.FAIL, res2.verdict.verdict)
        assertEquals(false, res2.verdict.taskEvidencePresent)
    }

    @Test
    fun mapsHttpAndMalformedResponsesCleanly() {
        val err401 = GeminiResponseParser.parseProofResponse(401, """{"error":{"message":"API key invalid"}}""")
        assertTrue((err401 as GeminiParseResult.Failure).error is GeminiError.InvalidKey)

        val err429 = GeminiResponseParser.parseProofResponse(429, """{"error":{"message":"Quota exceeded"}}""")
        assertTrue((err429 as GeminiParseResult.Failure).error is GeminiError.RateLimited)

        val emptyCandidates = GeminiResponseParser.parseProofResponse(200, """{"candidates":[]}""")
        assertTrue((emptyCandidates as GeminiParseResult.Failure).error is GeminiError.MalformedResponse)

        val badJson = GeminiResponseParser.parseProofResponse(200, """not-json""")
        assertTrue((badJson as GeminiParseResult.Failure).error is GeminiError.MalformedResponse)

        val blocked = GeminiResponseParser.parseProofResponse(200, """{"promptFeedback":{"blockReason":"SAFETY"}}""")
        assertTrue((blocked as GeminiParseResult.Failure).error is GeminiError.MalformedResponse)
    }
}
