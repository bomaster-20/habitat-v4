package com.habitat.companion.v4.core.domain.tasks

import com.habitat.companion.v4.core.domain.proof.ProofTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class LocalTaskDumpParserTest {

    private val zone = ZoneId.of("UTC")
    private val fixedNow = LocalDate.of(2026, 5, 10).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun parsesModuleCategoryPriorityTimeAndCommaSubtasks() {
        val parsed = LocalTaskDumpParser.parse(
            rawInput = "NEU205 Ch 3 tomorrow 5pm high priority #exam: read notes, Anki deck, quiz",
            nowEpochMs = fixedNow,
            zoneId = zone,
        )
        assertEquals("NEU205", parsed.category)
        assertEquals(TaskPriority.HIGH, parsed.priority)
        assertTrue(parsed.hasDueTime)
        assertNotNull(parsed.dueEpochMs)
        val dueDateTime = Instant.ofEpochMilli(parsed.dueEpochMs!!).atZone(zone)
        assertEquals(LocalDate.of(2026, 5, 11), dueDateTime.toLocalDate())
        assertEquals(17, dueDateTime.hour)
        assertEquals(listOf("read notes", "Anki deck", "quiz"), parsed.subtasks)
        assertTrue(parsed.tags.contains("exam"))
        assertTrue(parsed.tags.contains("neu205"))
        assertEquals(ProofTier.HEAVY, parsed.suggestedTier)
        assertFalse(parsed.isBumFiller)
    }

    @Test
    fun parsesArrowAndMultilineChecklistSubtasks() {
        val arrow = LocalTaskDumpParser.parse("Anatomy skull -> maxilla -> mandible -> sphenoid", fixedNow, zone)
        assertEquals("Anatomy", arrow.category)
        assertEquals(listOf("maxilla", "mandible", "sphenoid"), arrow.subtasks)

        val multi = LocalTaskDumpParser.parse(
            """
            German review #vocab
            - [ ] nouns list
            - [x] verb tables
            """.trimIndent(),
            fixedNow,
            zone,
        )
        assertEquals("German", multi.category)
        assertEquals(listOf("nouns list", "verb tables"), multi.subtasks)
    }

    @Test
    fun flagsBumFillerTaskWithZeroCreditRoast() {
        val parsed = LocalTaskDumpParser.parse("doomscroll reels", fixedNow, zone)
        assertTrue(parsed.isBumFiller)
        assertNotNull(parsed.bumRoast)
        assertEquals("Filler", parsed.category)
        assertTrue(parsed.tags.contains("0m"))
        assertEquals(TaskPriority.NONE, parsed.priority)
    }
}
