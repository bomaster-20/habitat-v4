package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import com.habitat.companion.v4.core.domain.yap.YapSplitParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YapParsingAndTagPresetsTest {
    @Test
    fun tagPresetsContainExactly24UniqueEntries() {
        assertEquals(24, HabitatTagPresets.all.size)
        assertEquals(24, HabitatTagPresets.all.map { it.id }.distinct().size)
    }

    @Test
    fun tagPresetSearchAndCalendarRoutingWork() {
        val neuroMatches = HabitatTagPresets.search("neuro")
        assertTrue(neuroMatches.any { it.id == "neu205" })
        assertEquals("Lectures", HabitatTagPresets.routeCalendarName("neu205"))
        assertEquals("Labs", HabitatTagPresets.routeCalendarName("anatomy"))
        assertEquals("Exams", HabitatTagPresets.routeCalendarName("exam"))
        assertEquals("Personal", HabitatTagPresets.routeCalendarName("unknown_tag"))
    }

    @Test
    fun yapSplitParserSplitsEnglishAndArabicClauses() {
        val english = YapSplitParser.splitClauses("Solve 30 anatomy MCQs and then review physio slides 60m")
        assertEquals(2, english.size)
        assertTrue(english[0].contains("anatomy", ignoreCase = true))
        assertTrue(english[1].contains("physio", ignoreCase = true))

        val arabic = YapSplitParser.splitClauses("مراجعة محاضرة أناتومي ثم حل أسئلة فيسيو")
        assertEquals(2, arabic.size)
    }

    @Test
    fun yapReviewItemsDefaultTo30mAndComputeSplitAndReward() {
        val items = YapSplitParser.parseToReviewItems(
            rawTranscript = "Study anatomy atlas and then do NEU205 lecture 90m",
            nowEpochMs = 1_700_000_000_000L,
            baseQuickMinutes = 10,
        )
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals(30, first.durationMinutes)
        assertEquals(1, first.splitFactor)
        assertEquals("Labs", first.targetCalendarHint)
        assertEquals(10, first.estimatedRewardMinutes)

        val second = items[1]
        assertEquals(90, second.durationMinutes)
        assertEquals(3, second.splitFactor)
        assertEquals("Lectures", second.targetCalendarHint)
        assertEquals(30, second.estimatedRewardMinutes)
    }
}
