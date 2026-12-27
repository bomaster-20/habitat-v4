package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.search.HabitatSearchEngine
import com.habitat.companion.v4.core.domain.search.HabitatSearchItem
import com.habitat.companion.v4.core.domain.search.SearchFrictionFilter
import com.habitat.companion.v4.core.domain.search.SearchResultKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchAndSettingsFilterTest {
    private val items = listOf(
        HabitatSearchItem("a1", SearchResultKind.ACTION, "Start Focus Dial", "Lock in", routeHint = "focus_dial"),
        HabitatSearchItem("t1", SearchResultKind.TASK, "Finish Anatomy Notes", "University", isGuarded = true),
        HabitatSearchItem("e1", SearchResultKind.EVENT, "Biochem Lecture", "Hall B"),
        HabitatSearchItem("s1", SearchResultKind.SETTING, "Economy Mode", "Strictness", isGuarded = true),
        HabitatSearchItem("m1", SearchResultKind.MODULE, "Curbox Option C", "Blocker", needsSetup = true),
    )

    @Test
    fun badgesNeverUseGenericActionLabel() {
        SearchResultKind.entries.forEach { kind ->
            assertFalse("Badge must not be generic 'Action'", kind.label.equals("Action", ignoreCase = true))
        }
        assertEquals("Run", SearchResultKind.ACTION.label)
        assertEquals("30s Guard", SearchResultKind.FRICTION_RULE.label)
    }

    @Test
    fun integratedFiltersAndGroupingWorkAccurately() {
        assertEquals(listOf("t1"), HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.TASKS).map { it.id })
        assertEquals(listOf("e1"), HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.EVENTS).map { it.id })
        assertEquals(setOf("t1", "s1"), HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.GUARDED).map { it.id }.toSet())
        assertEquals(listOf("m1"), HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.NEEDS_SETUP).map { it.id })
        assertEquals(setOf("s1", "m1"), HabitatSearchEngine.filterAndRank(items, "", SearchFrictionFilter.SETTINGS).map { it.id }.toSet())
        val groups = HabitatSearchEngine.groupResults(items).map { it.first }
        assertTrue(groups.indexOf("Quick Actions") < groups.indexOf("Settings & 30s Rules"))
    }
}
