package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.search.HabitatSearchEngine
import com.habitat.companion.v4.core.domain.search.HabitatSearchItem
import com.habitat.companion.v4.core.domain.search.SearchFrictionFilter
import com.habitat.companion.v4.core.domain.search.SearchResultKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchIndexTest {

    private val items = listOf(
        HabitatSearchItem("1", SearchResultKind.SETTING, "Daily Earn Cap", "Economy", listOf("cap", "minutes"), isGuarded = true),
        HabitatSearchItem("2", SearchResultKind.SETTING, "Font Pairing", "Typography", listOf("serif", "mono"), isGuarded = false),
        HabitatSearchItem("3", SearchResultKind.TASK, "Circuits Lab", "Study", listOf("labs", "exam"), isGuarded = true),
        HabitatSearchItem("4", SearchResultKind.MODULE, "Curbox Option C", "Blocker", listOf("lock"), isGuarded = false),
    )

    @Test
    fun filtersByGuardedAndFreeChips() {
        val guarded = HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.GUARDED)
        assertEquals(2, guarded.size)
        assertTrue(guarded.all { it.isGuarded })

        val free = HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.FREE)
        assertEquals(2, free.size)
        assertTrue(free.none { it.isGuarded })
    }

    @Test
    fun ranksExactAndKeywordMatches() {
        val res = HabitatSearchEngine.filterAndRank(items, "labs")
        assertEquals(1, res.size)
        assertEquals("3", res.first().id)

        val exact = HabitatSearchEngine.filterAndRank(items, "font")
        assertEquals("2", exact.first().id)
    }
}
