package com.habitat.companion.v4.core.domain.yap

import com.habitat.companion.v4.core.domain.tags.HabitatTagPresets
import com.habitat.companion.v4.core.domain.tasks.RecurrenceEngine
import com.habitat.companion.v4.core.domain.tasks.RepeatFrequency
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AiYapTaskPayload(
    val title: String = "",
    val durationMinutes: Int = 30,
    val subtasks: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val repeat: String? = null,
)

@Serializable
data class AiYapEnvelope(
    val tasks: List<AiYapTaskPayload> = emptyList(),
)

data class ValidatedYapBatch(
    val items: List<ValidatedYapTask>,
    val usedAi: Boolean,
    val warning: String? = null,
)

data class ValidatedYapTask(
    val title: String,
    val durationMinutes: Int,
    val subtasks: List<String>,
    val tags: List<String>,
    val repeat: RepeatFrequency,
    val calendarHint: String,
    val payoutMinutes: Int,
)

/**
 * Structured AI Voice Yap validator & repair layer (Part A #16 / Part C #5):
 * - Rewrites rambling titles cleanly
 * - Splits compound thoughts & enforces 2–5 subtasks for tasks >= 30m
 * - Normalizes durations (30m default), tags, recurrence, and payouts
 * - Degrades malformed JSON cleanly to Local parser (never crashes or dumps 1 blob).
 */
object AiParseValidator {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val FILLER_PREFIX = Regex("""^(?:um+|uh+|like|basically|please|i need to|i want to|don't forget to|remember to)\s+""", RegexOption.IGNORE_CASE)

    fun validateOrFallback(
        rawAiJson: String?,
        originalTranscript: String,
        baseQuickMinutes: Int = 10,
        nowEpochMs: Long = 0L,
    ): ValidatedYapBatch {
        if (!rawAiJson.isNullOrBlank()) {
            val cleaned = stripCodeFences(rawAiJson)
            val parsed = try {
                json.decodeFromString<AiYapEnvelope>(cleaned)
            } catch (_: Exception) {
                null
            }
            if (parsed != null && parsed.tasks.isNotEmpty()) {
                val repaired = parsed.tasks.mapNotNull { t -> repairTask(t, baseQuickMinutes) }
                    .distinctBy { it.title.lowercase() }
                    .take(12)
                if (repaired.isNotEmpty()) {
                    return ValidatedYapBatch(repaired, usedAi = true)
                }
            }
        }
        val localItems = YapSplitParser.parseToReviewItems(originalTranscript, nowEpochMs, baseQuickMinutes)
        val mapped = localItems.map { item ->
            val cleanTitle = cleanTitle(item.title)
            val freq = RepeatFrequency.detectFromText(item.title)
            val subs = if (item.durationMinutes >= 30 && item.splitFactor > 1) {
                synthesizeSubtasks(cleanTitle, item.splitFactor)
            } else emptyList()
            ValidatedYapTask(
                title = cleanTitle,
                durationMinutes = item.durationMinutes.coerceIn(15, 240),
                subtasks = subs,
                tags = item.tagIds.take(3),
                repeat = freq,
                calendarHint = item.targetCalendarHint,
                payoutMinutes = item.estimatedRewardMinutes,
            )
        }
        return ValidatedYapBatch(
            items = mapped,
            usedAi = false,
            warning = if (!rawAiJson.isNullOrBlank()) "AI reply was invalid JSON — switched to Local Split" else null,
        )
    }

    private fun repairTask(raw: AiYapTaskPayload, baseQuickMinutes: Int): ValidatedYapTask? {
        val title = cleanTitle(raw.title)
        if (title.length < 2) return null
        val duration = (if (raw.durationMinutes <= 0) 30 else raw.durationMinutes).coerceIn(15, 240)
        val rawSubs = raw.subtasks.map { cleanTitle(it) }.filter { it.length >= 2 }.distinct().take(5)
        val subtasks = when {
            duration >= 30 && rawSubs.size < 2 -> (rawSubs + synthesizeSubtasks(title, 2)).distinct().take(5)
            else -> rawSubs
        }
        val matched = (raw.tags.map { it.trim().lowercase().removePrefix("#") } + HabitatTagPresets.matchFromText(title).map { it.id })
            .filter { it.isNotBlank() }.distinct().take(3)
        val freq = raw.repeat?.let(RepeatFrequency::fromId)?.takeIf { it != RepeatFrequency.NONE }
            ?: RepeatFrequency.detectFromText(title)
        val primaryTag = matched.firstOrNull()
        val mult = when {
            duration >= 90 -> 3
            duration >= 50 -> 2
            else -> 1
        }
        return ValidatedYapTask(
            title = title,
            durationMinutes = duration,
            subtasks = subtasks,
            tags = matched,
            repeat = freq,
            calendarHint = primaryTag?.let(HabitatTagPresets::routeCalendarName) ?: "Personal",
            payoutMinutes = (baseQuickMinutes * mult).coerceIn(5, 60),
        )
    }

    private fun cleanTitle(raw: String): String {
        var s = raw.trim().replace(Regex("""\s+"""), " ")
        while (FILLER_PREFIX.containsMatchIn(s)) {
            s = s.replaceFirst(FILLER_PREFIX, "").trim()
        }
        return s.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }.take(90)
    }

    private fun synthesizeSubtasks(title: String, count: Int): List<String> = when (count.coerceIn(2, 3)) {
        3 -> listOf("Setup materials for $title", "Core focus sprint: $title", "Quick review & wrap-up")
        else -> listOf("Start & outline: $title", "Finish & verify: $title")
    }

    private fun stripCodeFences(raw: String): String =
        raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
}
