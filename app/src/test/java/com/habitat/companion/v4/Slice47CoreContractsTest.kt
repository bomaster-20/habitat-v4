package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.motion.SettingsGearMorphMath
import com.habitat.companion.v4.core.domain.curbox.BlockerGroupId
import com.habitat.companion.v4.core.domain.curbox.FocusGroupId
import com.habitat.companion.v4.core.domain.curbox.SpendPhase
import com.habitat.companion.v4.core.domain.curbox.TwoPhaseSpendCoordinator
import com.habitat.companion.v4.core.domain.integrations.IntegrationHealthTone
import com.habitat.companion.v4.core.domain.integrations.IntegrationState
import com.habitat.companion.v4.core.domain.integrations.IntegrationStateResolver
import com.habitat.companion.v4.core.domain.meta.AppDbMeta
import com.habitat.companion.v4.core.domain.meta.CapabilityStatus
import com.habitat.companion.v4.core.domain.meta.FeatureCapabilityRegistry
import com.habitat.companion.v4.core.domain.mvi.UndoToken
import com.habitat.companion.v4.core.domain.tasks.RecurrenceEngine
import com.habitat.companion.v4.core.domain.tasks.RepeatFrequency
import com.habitat.companion.v4.core.domain.tasks.WeeklyGainBalance
import com.habitat.companion.v4.core.domain.yap.AiParseValidator
import com.habitat.companion.v4.feature.settings.SettingsSearchIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Slice47CoreContractsTest {
    @Test
    fun curboxTwoPhaseSpendCommitsDelaysAndRollsBackSafely() {
        val focusId = FocusGroupId("fg_deep")
        val blockerId = BlockerGroupId("bg_reels")
        assertNotEquals(focusId.raw, blockerId.raw)

        val pending = TwoPhaseSpendCoordinator.begin("tx_1", 15)
        assertEquals(SpendPhase.PENDING_SPEND, pending.phase)
        assertEquals(0, TwoPhaseSpendCoordinator.deductedMinutes(pending))

        val ok = TwoPhaseSpendCoordinator.resolveFromCurboxResult(pending, "OK")
        assertEquals(SpendPhase.COMMITTED, ok.phase)
        assertEquals(15, TwoPhaseSpendCoordinator.deductedMinutes(ok))

        val delayed = TwoPhaseSpendCoordinator.resolveFromCurboxResult(pending, "PENDING_DELAY:24h")
        assertEquals(SpendPhase.PENDING_DELAY, delayed.phase)
        assertEquals(0, TwoPhaseSpendCoordinator.deductedMinutes(delayed))

        val failed = TwoPhaseSpendCoordinator.resolveFromCurboxResult(pending, "UNKNOWN_COMMAND")
        assertEquals(SpendPhase.ROLLED_BACK, failed.phase)
        assertEquals(0, TwoPhaseSpendCoordinator.deductedMinutes(failed))

        val blank = TwoPhaseSpendCoordinator.resolveFromCurboxResult(pending, null)
        assertEquals(SpendPhase.ROLLED_BACK, blank.phase)
    }

    @Test
    fun integrationStateResolverNeverFalselyReportsConnected() {
        val noKey = IntegrationStateResolver.resolveGemini(hasApiKey = false, lastPingOk = null)
        assertTrue(noKey is IntegrationState.NeedsPermission)
        assertEquals(IntegrationHealthTone.AMBER, noKey.tone)

        val failedPing = IntegrationStateResolver.resolveGemini(hasApiKey = true, lastPingOk = false)
        assertTrue(failedPing is IntegrationState.Fault)
        assertEquals("Error (PING)", failedPing.label)
        assertEquals(IntegrationHealthTone.CORAL, failedPing.tone)

        val geminiReady = IntegrationStateResolver.resolveGemini(hasApiKey = true, lastPingOk = true)
        assertTrue(geminiReady is IntegrationState.Connected)
        assertEquals(IntegrationHealthTone.EMERALD, geminiReady.tone)

        val calReadOnly = IntegrationStateResolver.resolveCalendar(hasRead = true, hasWrite = false, count = 2)
        assertTrue(calReadOnly is IntegrationState.BoundIdle)
        assertEquals(IntegrationHealthTone.AMBER, calReadOnly.tone)

        val curboxIdle = IntegrationStateResolver.resolveCurbox(
            status = com.habitat.companion.v4.core.domain.curbox.CurboxConnectionStatus.CONNECTED,
            isGranted = true,
            isBound = true,
            hasTamper = false,
            activeUnlock = false,
            unlockKeyRegistered = false,
            mode = com.habitat.companion.v4.core.domain.curbox.CurboxMode.UNLOCK_PROVIDER,
        )
        assertTrue(curboxIdle is IntegrationState.BoundIdle)
        assertEquals(IntegrationHealthTone.AMBER, curboxIdle.tone)
    }

    @Test
    fun settingsSearchIndexResolvesSlice47Synonyms() {
        val queries = listOf("bar", "progress", "nav pill", "gear", "blur", "repeat", "yap", "gradient", "amoled", "icon", "heatmap", "swipe", "payout", "tag", "strictness", "backup")
        queries.forEach { q ->
            val hits = SettingsSearchIndex.filter(q)
            assertTrue("Expected hits for query '$q'", hits.isNotEmpty())
        }
    }

    @Test
    fun aiParseValidatorRepairsJsonAndDegradesCleanlyToLocal() {
        val validJson = """
            ```json
            {"tasks":[{"title":"um basically study pharmacology","durationMinutes":45,"subtasks":["Read notes"],"tags":["#med"],"repeat":"daily"}]}
            ```
        """.trimIndent()
        val ok = AiParseValidator.validateOrFallback(validJson, "study pharmacology", baseQuickMinutes = 10)
        assertTrue(ok.usedAi)
        assertEquals(1, ok.items.size)
        assertEquals("Study pharmacology", ok.items.first().title)
        assertTrue(ok.items.first().subtasks.size >= 2)
        assertEquals(RepeatFrequency.DAILY, ok.items.first().repeat)

        val fallback = AiParseValidator.validateOrFallback("{not-valid-json", "Buy milk daily", baseQuickMinutes = 10)
        assertFalse(fallback.usedAi)
        assertTrue(fallback.items.isNotEmpty())
        assertTrue(fallback.warning != null)
    }

    @Test
    fun recurrenceEngineComputesWeeklyGainBands() {
        val light = RecurrenceEngine.computeWeeklyGain(RepeatFrequency.WEEKLY, 15)
        assertEquals(15, light.weeklyMinutes)
        assertEquals(WeeklyGainBalance.LIGHT, light.balance)

        val balanced = RecurrenceEngine.computeWeeklyGain(RepeatFrequency.THREE_PER_WEEK, 25)
        assertEquals(75, balanced.weeklyMinutes)
        assertEquals(WeeklyGainBalance.BALANCED, balanced.balance)

        val grind = RecurrenceEngine.computeWeeklyGain(RepeatFrequency.DAILY, 30)
        assertEquals(210, grind.weeklyMinutes)
        assertEquals(WeeklyGainBalance.OVER_GRIND, grind.balance)
        assertEquals(1f, grind.progressFraction, 0.001f)
    }

    @Test
    fun undoTokenEnforcesSingleShotAndExpiry() {
        var count = 0
        val expired = UndoToken(id = "u0", label = "Deleted", expiresAtElapsedMs = 5_000L, onUndo = { count++ })
        assertFalse(expired.tryConsume(nowElapsedMs = 5_001L))
        assertEquals(0, count)

        val token = UndoToken(id = "u1", label = "Deleted", expiresAtElapsedMs = 5_000L, onUndo = { count++ })
        assertTrue(token.tryConsume(nowElapsedMs = 4_999L))
        assertTrue(token.isConsumed)
        assertEquals(1, count)
        assertFalse(token.tryConsume(nowElapsedMs = 4_999L))
        assertEquals(1, count)
    }

    @Test
    fun gearMorphAndCapabilityRegistryAndDbMetaHoldContracts() {
        assertEquals(800, SettingsGearMorphMath.PURE_MORPH_DURATION_MS)
        assertEquals(0f, SettingsGearMorphMath.toothAlpha(1f), 0.001f)
        assertEquals(1f, SettingsGearMorphMath.toothAlpha(0f), 0.001f)
        assertEquals(0.75f, SettingsGearMorphMath.effectiveProgress(0.3f, 0.75f), 0.001f)
        assertEquals("Room v6", AppDbMeta.SCHEMA_LABEL)
        assertTrue(FeatureCapabilityRegistry.entries.any { it.status == CapabilityStatus.FALLBACK })
        assertTrue(FeatureCapabilityRegistry.entries.any { it.status == CapabilityStatus.VENDORED_OSS })
    }
}
