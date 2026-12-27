package com.habitat.companion.v4.core.domain.search

import kotlinx.serialization.Serializable

@Serializable
enum class SearchResultKind(val label: String) {
    ACTION("Action"),
    TASK("Task"),
    SETTING("Setting"),
    FRICTION_RULE("Rule"),
    MODULE("Module"),
    PROOF("Proof"),
}

@Serializable
enum class SearchFrictionFilter(val label: String) {
    ALL("All"),
    GUARDED("Guarded (30s)"),
    FREE("Free"),
}

@Serializable
data class HabitatSearchItem(
    val id: String,
    val kind: SearchResultKind,
    val title: String,
    val subtitle: String,
    val keywords: List<String> = emptyList(),
    val isGuarded: Boolean = false,
    val routeHint: String = "",
)

/**
 * Pure extensible search index scoring titles, subtitles, tags, and keywords.
 */
object HabitatSearchEngine {
    fun filterAndRank(
        items: List<HabitatSearchItem>,
        query: String,
        frictionFilter: SearchFrictionFilter = SearchFrictionFilter.ALL,
        limit: Int = 40,
    ): List<HabitatSearchItem> {
        val q = query.trim().lowercase()
        val frictionFiltered = when (frictionFilter) {
            SearchFrictionFilter.ALL -> items
            SearchFrictionFilter.GUARDED -> items.filter { it.isGuarded }
            SearchFrictionFilter.FREE -> items.filter { !it.isGuarded }
        }
        if (q.isEmpty()) return frictionFiltered.take(limit)

        val tokens = q.split(Regex("""\s+""")).filter { it.isNotBlank() }
        return frictionFiltered
            .mapNotNull { item ->
                val score = score(item, q, tokens)
                if (score > 0) item to score else null
            }
            .sortedWith(compareByDescending<Pair<HabitatSearchItem, Int>> { it.second }.thenBy { it.first.title })
            .take(limit)
            .map { it.first }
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
