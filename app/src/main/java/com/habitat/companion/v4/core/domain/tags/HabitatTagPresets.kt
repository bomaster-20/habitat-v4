package com.habitat.companion.v4.core.domain.tags

import kotlinx.serialization.Serializable

enum class TagPresetGroup(val label: String) {
    STUDY("Study"),
    CLINICAL("Clinical"),
    LIFE("Life"),
    FOCUS("Focus"),
}

@Serializable
data class HabitatTagPreset(
    val id: String,
    val label: String,
    val group: TagPresetGroup,
    val calendarHint: String,
    val defaultMinutes: Int = 30,
    val defaultMultiplier: Int = 1,
    val keywords: List<String> = emptyList(),
)

/**
 * 24 built-in searchable Tag Presets (zero Room schema bump; stays strictly at v6).
 * Used by Voice Yap Quick Review, Task Dump, Calendar Event Sheet, and Global Search.
 */
object HabitatTagPresets {
    val all: List<HabitatTagPreset> = listOf(
        HabitatTagPreset("neu205", "NEU205", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("neuro", "brain", "nerve")),
        HabitatTagPreset("dig206", "DIG206", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("digest", "gi", "gut")),
        HabitatTagPreset("end207", "END207", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("endocrine", "hormone")),
        HabitatTagPreset("int208", "INT208", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("integument", "skin")),
        HabitatTagPreset("pat210", "PAT210", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("path", "pathology")),
        HabitatTagPreset("anatomy", "Anatomy", TagPresetGroup.STUDY, "Labs", 45, 2, listOf("cadaver", "atlas", "muscle")),
        HabitatTagPreset("physio", "Physio", TagPresetGroup.STUDY, "Lectures", 45, 2, listOf("physiology", "mechanism")),
        HabitatTagPreset("histo", "Histo", TagPresetGroup.STUDY, "Labs", 45, 2, listOf("histology", "slide", "microscope")),
        HabitatTagPreset("mcq", "MCQ", TagPresetGroup.STUDY, "Study", 30, 2, listOf("questions", "quiz", "uworld")),
        HabitatTagPreset("anki", "Anki", TagPresetGroup.STUDY, "Study", 25, 1, listOf("cards", "deck", "review")),
        HabitatTagPreset("lecture", "Lecture", TagPresetGroup.STUDY, "Lectures", 60, 2, listOf("lec", "slides")),
        HabitatTagPreset("lab", "Lab", TagPresetGroup.CLINICAL, "Labs", 90, 3, listOf("practical", "bench", "report")),
        HabitatTagPreset("exam", "Exam", TagPresetGroup.CLINICAL, "Exams", 90, 3, listOf("midterm", "final", "test", "osce")),
        HabitatTagPreset("rounds", "Rounds", TagPresetGroup.CLINICAL, "Labs", 60, 2, listOf("ward", "clinic", "patient")),
        HabitatTagPreset("notes", "Notes", TagPresetGroup.FOCUS, "Study", 30, 1, listOf("summary", "outline")),
        HabitatTagPreset("deep", "Deep Work", TagPresetGroup.FOCUS, "Study", 60, 3, listOf("focus", "grind", "sprint")),
        HabitatTagPreset("research", "Research", TagPresetGroup.FOCUS, "Study", 60, 2, listOf("paper", "pubmed", "reading")),
        HabitatTagPreset("german", "German", TagPresetGroup.LIFE, "Personal", 30, 1, listOf("deutsch", "vocab")),
        HabitatTagPreset("gym", "Gym", TagPresetGroup.LIFE, "Health", 60, 1, listOf("workout", "lift", "training")),
        HabitatTagPreset("climb", "Climb", TagPresetGroup.LIFE, "Health", 90, 1, listOf("boulder", "climbing")),
        HabitatTagPreset("errands", "Errands", TagPresetGroup.LIFE, "Personal", 30, 1, listOf("buy", "groceries", "call")),
        HabitatTagPreset("admin", "Admin", TagPresetGroup.LIFE, "Personal", 20, 1, listOf("email", "form", "pay")),
        HabitatTagPreset("pc", "PC", TagPresetGroup.FOCUS, "Personal", 30, 1, listOf("setup", "code", "backup")),
        HabitatTagPreset("break", "Reset", TagPresetGroup.LIFE, "Personal", 15, 1, listOf("walk", "stretch", "rest")),
    )

    fun search(query: String): List<HabitatTagPreset> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { preset ->
            preset.id.contains(q) ||
                preset.label.lowercase().contains(q) ||
                preset.group.label.lowercase().contains(q) ||
                preset.keywords.any { it.contains(q) }
        }
    }

    fun matchFromText(text: String): List<HabitatTagPreset> {
        val lower = text.lowercase()
        return all.filter { preset ->
            lower.contains(preset.id) ||
                lower.contains(preset.label.lowercase()) ||
                preset.keywords.any { kw -> kw.length >= 3 && lower.contains(kw) }
        }.distinctBy { it.id }.take(4)
    }

    fun routeCalendarName(tagId: String): String =
        all.firstOrNull { it.id.equals(tagId, ignoreCase = true) }?.calendarHint ?: "Personal"
}
