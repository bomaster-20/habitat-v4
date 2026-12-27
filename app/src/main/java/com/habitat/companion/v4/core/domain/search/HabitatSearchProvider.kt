package com.habitat.companion.v4.core.domain.search

import kotlinx.serialization.Serializable

/** Accurate result badges — ZERO generic "Action"! */
@Serializable
enum class SearchResultKind(val label: String, val groupTitle: String) {
    ACTION("Run", "Quick Actions"),
    NAVIGATE("Open", "Navigate"),
    TASK("Task", "Tasks"),
    EVENT("Event", "Calendar"),
    SETTING("Setting", "Settings & 30s Rules"),
    FRICTION_RULE("30s Guard", "Settings & 30s Rules"),
    MODULE("Module", "Settings & 30s Rules"),
    PROOF("Proof", "Proof Log"),
}

@Serializable
enum class SearchFrictionFilter(val label: String) {
    ALL("All"),
    SETTINGS("Settings"),
    TASKS("Tasks"),
    EVENTS("Events"),
    GUARDED("Guarded (30s)"),
    FREE("Free"),
    NEEDS_SETUP("Needs Setup"),
}

@Serializable
data class HabitatSearchItem(
    val id: String,
    val kind: SearchResultKind,
    val title: String,
    val subtitle: String,
    val keywords: List<String> = emptyList(),
    val isGuarded: Boolean = false,
    val needsSetup: Boolean = false,
    val routeHint: String = "",
)

/**
 * Pure extensible search index scoring titles, subtitles, tags, and keywords,
 * with accurate badges, integrated filter chips, and grouped section ordering.
 */
object HabitatSearchEngine {
    val groupOrder: List<String> = listOf(
        "Quick Actions",
        "Navigate",
        "Tasks",
        "Calendar",
        "Settings & 30s Rules",
        "Proof Log",
    )

    fun filterAndRank(
        items: List<HabitatSearchItem>,
        query: String,
        frictionFilter: SearchFrictionFilter = SearchFrictionFilter.ALL,
        limit: Int = 50,
    ): List<HabitatSearchItem> {
        val q = query.trim().lowercase()
        val scoped = when (frictionFilter) {
            SearchFrictionFilter.ALL -> items
            SearchFrictionFilter.SETTINGS -> items.filter {
                it.kind == SearchResultKind.SETTING || it.kind == SearchResultKind.FRICTION_RULE || it.kind == SearchResultKind.MODULE
            }
            SearchFrictionFilter.TASKS -> items.filter { it.kind == SearchResultKind.TASK }
            SearchFrictionFilter.EVENTS -> items.filter { it.kind == SearchResultKind.EVENT }
            SearchFrictionFilter.GUARDED -> items.filter { it.isGuarded }
            SearchFrictionFilter.FREE -> items.filter { !it.isGuarded }
            SearchFrictionFilter.NEEDS_SETUP -> items.filter { it.needsSetup }
        }
        if (q.isEmpty()) return scoped.take(limit)

        val tokens = q.split(Regex("""\s+""")).filter { it.isNotBlank() }
        return scoped
            .mapNotNull { item ->
                val score = score(item, q, tokens)
                if (score > 0) item to score else null
            }
            .sortedWith(compareByDescending<Pair<HabitatSearchItem, Int>> { it.second }.thenBy { it.first.title })
            .take(limit)
            .map { it.first }
    }

    fun groupResults(items: List<HabitatSearchItem>): List<Pair<String, List<HabitatSearchItem>>> =
        groupOrder.mapNotNull { group ->
            val hits = items.filter { it.kind.groupTitle == group }
            if (hits.isEmpty()) null else group to hits
        }

    private fun score(item: HabitatSearchItem, fullQuery: String, tokens: List<String>): Int {
        val title = item.title.lowercase()
        val subtitle = item.subtitle.lowercase()
        val kw = item.keywords.joinToString(" ").lowercase()
        val haystack = "$title $subtitle $kw"
        if (tokens.any { it !in haystack }) return 0

        var points = 10
        if (title == fullQuery) points += 100
        else if (title.startsWith(fullQuery)) points += 60
        else if (fullQuery in title) points += 40
        if (item.keywords.any { it.lowercase() == fullQuery }) points += 35
        if (fullQuery in kw) points += 20
        if (fullQuery in subtitle) points += 10
        return points
    }
}
