package com.habitat.companion.v4.core.domain.yap

import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import com.habitat.companion.v4.core.domain.tasks.LocalTaskDumpParser
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump

data class YapReviewItem(
    val id: String,
    val title: String,
    val selected: Boolean = true,
    val durationMinutes: Int = 30,
    val splitFactor: Int = 1,
    val tagIds: List<String> = emptyList(),
    val targetCalendarHint: String = "Personal",
    val estimatedRewardMinutes: Int = 10,
    val parsedDump: ParsedTaskDump,
)

/**
 * Aggressive EN/AR multi-clause splitter for 2-step Voice Yap (Tasks & Calendar).
 * Splits messy speech transcripts into clean actionable items with 30m default duration.
 */
object YapSplitParser {
    private val SPLIT_REGEX = Regex(
        pattern = """(?:\r?\n|;|•|\bthen\b|\band then\b|\balso\b|\bplus\b|\bafter that\b|(?<=\s)و(?=\s)|ثم|وبعدين|وكمان)""",
        option = RegexOption.IGNORE_CASE,
    )
    private val DURATION_REGEX = Regex("""\b(\d{1,3})\s*(?:m|min|mins|minutes|دقيقة)\b""", RegexOption.IGNORE_CASE)
    private val HOURS_REGEX = Regex("""\b(\d)\s*(?:h|hr|hrs|hour|hours|ساعة)\b""", RegexOption.IGNORE_CASE)

    fun splitClauses(rawTranscript: String): List<String> {
        val normalized = rawTranscript.trim()
        if (normalized.isEmpty()) return emptyList()
        val rawParts = normalized.split(SPLIT_REGEX)
            .flatMap { part ->
                if (part.contains(" -> ")) part.split(" -> ")
                else listOf(part)
            }
            .map { it.trim(' ', ',', '-', '.', '،') }
            .filter { it.length >= 2 }
        return rawParts.ifEmpty { listOf(normalized) }.take(12)
    }

    fun parseToReviewItems(
        rawTranscript: String,
        nowEpochMs: Long,
        baseQuickMinutes: Int = 10,
    ): List<YapReviewItem> {
        return splitClauses(rawTranscript).mapIndexed { idx, clause ->
            val dump = LocalTaskDumpParser.parse(clause, nowEpochMs)
            val matchedTags = HabitatTagPresets.matchFromText(clause).map { it.id }
            val mergedTags = (matchedTags + dump.tags).distinct().take(3)
            val duration = extractDurationMinutes(clause) ?: 30
            val splitFactor = when {
                duration >= 90 -> 3
                duration >= 50 -> 2
                else -> 1
            }
            val primaryTag = mergedTags.firstOrNull()
            val reward = if (dump.isBumFiller) 0 else (baseQuickMinutes * splitFactor).coerceIn(5, 60)
            YapReviewItem(
                id = "yap_$idx",
                title = dump.title.ifBlank { clause.take(80) },
                selected = true,
                durationMinutes = duration,
                splitFactor = splitFactor,
                tagIds = mergedTags,
                targetCalendarHint = primaryTag?.let(HabitatTagPresets::routeCalendarName) ?: "Personal",
                estimatedRewardMinutes = reward,
                parsedDump = dump.copy(tags = mergedTags),
            )
        }
    }

    private fun extractDurationMinutes(text: String): Int? {
        DURATION_REGEX.find(text)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return it.coerceIn(15, 240)
        }
        HOURS_REGEX.find(text)?.groupValues?.get(1)?.toIntOrNull()?.let {
            return (it * 60).coerceIn(15, 240)
        }
        return null
    }
}
