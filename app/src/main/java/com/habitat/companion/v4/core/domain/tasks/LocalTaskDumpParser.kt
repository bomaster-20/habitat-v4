package com.habitat.companion.v4.core.domain.tasks

import com.habitat.companion.v4.core.domain.friction.BumTaskRoast
import com.habitat.companion.v4.core.domain.proof.ProofTier
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Fast offline task dump parser extracting dates/times, priority words, module categories,
 * #hashtags, inline subtasks (newline / comma / -> / checklist markers), and BumTaskRoast checks.
 */
object LocalTaskDumpParser {

    private val HASHTAG_REGEX = Regex("#([A-Za-z0-9_]{2,24})")
    private val TIME_24H_REGEX = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
    private val TIME_12H_REGEX = Regex("""\b(?:at\s+)?(1[0-2]|0?[1-9])(?::([0-5]\d))?\s*(am|pm)\b""", RegexOption.IGNORE_CASE)
    private val CHECKLIST_MARKER_REGEX = Regex("""^\s*[-*]\s*\[\s*[xX ]?\s*]\s*""")

    private val MODULE_CATEGORIES: List<Pair<String, String>> = listOf(
        "neu205" to "NEU205",
        "dig206" to "DIG206",
        "end207" to "END207",
        "int208" to "INT208",
        "pat210" to "PAT210",
        "anatomy" to "Anatomy",
        "physio" to "Physio",
        "histo" to "Histo",
        "anki" to "Anki",
        "german" to "German",
        "gym" to "Gym",
        "climb" to "Climb",
        "pc" to "PC",
    )

    fun parse(
        rawInput: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ParsedTaskDump {
        val trimmed = rawInput.trim()
        val lines = trimmed.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val lower = trimmed.lowercase()

        // Extract #hashtags first
        val hashtags = HASHTAG_REGEX.findAll(trimmed)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .toList()

        // Split parent title vs inline subtasks
        val (titlePart, subtasks) = extractTitleAndSubtasks(lines)
        val cleanTitle = stripInlineTokens(titlePart).ifBlank {
            titlePart.ifBlank { "Untitled task" }
        }.take(140)

        // Category + keyword tags
        val matchedKeywords = MODULE_CATEGORIES.filter { (key, _) ->
            Regex("""\b${Regex.escape(key)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
        }
        val category = matchedKeywords.firstOrNull()?.second ?: "General"
        val keywordTags = matchedKeywords.map { it.first }
        val allTags = (hashtags + keywordTags).distinct().take(6)

        // Priority
        val priority = when {
            listOf("high priority", "urgent", "asap", "critical").any { lower.contains(it) } -> TaskPriority.HIGH
            listOf("low priority", "someday", "later").any { lower.contains(it) } -> TaskPriority.LOW
            listOf("medium priority", "important").any { lower.contains(it) } -> TaskPriority.MEDIUM
            else -> TaskPriority.NONE
        }

        // Date / time
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val (date, hasDate) = extractDate(lower, today)
        val time = extractTime(trimmed)
        val dueEpochMs = when {
            date != null && time != null -> date.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
            date != null -> date.atTime(LocalTime.of(18, 0)).atZone(zoneId).toInstant().toEpochMilli()
            time != null -> today.atTime(time).atZone(zoneId).toInstant().toEpochMilli()
            else -> null
        }

        // BumTaskRoast check
        val roast = BumTaskRoast.roastOrNull(trimmed)
        val isBum = roast != null

        // Suggested tier heuristic
        val tier = when {
            isBum -> ProofTier.QUICK
            subtasks.size >= 4 || priority == TaskPriority.HIGH && subtasks.size >= 2 -> ProofTier.HEAVY
            subtasks.size >= 2 || listOf("chapter", "lecture", "exam", "lab", "deck").any { lower.contains(it) } -> ProofTier.DEEP
            else -> ProofTier.QUICK
        }

        return ParsedTaskDump(
            rawInput = rawInput,
            title = cleanTitle,
            category = if (isBum) "Filler" else category,
            tags = if (isBum) (allTags + "0m").distinct().take(6) else allTags,
            priority = if (isBum) TaskPriority.NONE else priority,
            dueEpochMs = dueEpochMs,
            hasDueTime = time != null,
            suggestedTier = tier,
            subtasks = subtasks.take(12),
            isBumFiller = isBum,
            bumRoast = roast,
        )
    }

    private fun extractTitleAndSubtasks(lines: List<String>): Pair<String, List<String>> {
        if (lines.isEmpty()) return "" to emptyList()
        if (lines.size > 1) {
            val head = lines.first().replace(CHECKLIST_MARKER_REGEX, "").trim()
            val tail = lines.drop(1)
                .map { it.replace(CHECKLIST_MARKER_REGEX, "").replace(Regex("""^[-*•]\s*"""), "").trim() }
                .filter { it.isNotEmpty() }
            return head to tail
        }
        val single = lines.first()
        if (single.contains("->")) {
            val parts = single.split("->").map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) return parts.first() to parts.drop(1)
        }
        if (single.contains(":") && single.substringAfter(":").contains(",")) {
            val head = single.substringBefore(":").trim()
            val tail = single.substringAfter(":").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (head.isNotEmpty() && tail.isNotEmpty()) return head to tail
        }
        return single to emptyList()
    }

    private fun extractDate(lower: String, today: LocalDate): Pair<LocalDate?, Boolean> = when {
        Regex("""\btomorrow\b""").containsMatchIn(lower) -> today.plusDays(1) to true
        Regex("""\btoday\b""").containsMatchIn(lower) -> today to true
        Regex("""\b(fri|friday)\b""").containsMatchIn(lower) ->
            today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY)) to true
        Regex("""\b(sat|saturday)\b""").containsMatchIn(lower) ->
            today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)) to true
        Regex("""\b(sun|sunday)\b""").containsMatchIn(lower) ->
            today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)) to true
        Regex("""\b(mon|monday)\b""").containsMatchIn(lower) ->
            today.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)) to true
        else -> null to false
    }

    private fun extractTime(input: String): LocalTime? {
        TIME_12H_REGEX.find(input)?.let { m ->
            val rawHour = m.groupValues[1].toIntOrNull() ?: return null
            val minute = m.groupValues[2].toIntOrNull() ?: 0
            val ampm = m.groupValues[3].lowercase()
            val hour24 = when {
                ampm == "pm" && rawHour < 12 -> rawHour + 12
                ampm == "am" && rawHour == 12 -> 0
                else -> rawHour
            }
            return LocalTime.of(hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
        }
        TIME_24H_REGEX.find(input)?.let { m ->
            val hour = m.groupValues[1].toIntOrNull() ?: return null
            val minute = m.groupValues[2].toIntOrNull() ?: return null
            return LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        }
        return null
    }

    private fun stripInlineTokens(raw: String): String = raw
        .replace(HASHTAG_REGEX, "")
        .replace(TIME_12H_REGEX, "")
        .replace(TIME_24H_REGEX, "")
        .replace(Regex("""\b(high priority|low priority|medium priority|urgent|asap|tomorrow|today)\b""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\bat\s*$""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s{2,}"""), " ")
        .trim(' ', ',', '-', '•')
}
