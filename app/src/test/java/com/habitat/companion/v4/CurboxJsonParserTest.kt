package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.curbox.CurboxFocusPhase
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupKind
import com.habitat.companion.v4.core.domain.curbox.CurboxJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CurboxJsonParserTest {
    @Test
    fun parsesStringValuedQueryAndPomodoroBreakPhase() {
        val raw = """
            {"active":"true","focus_group":"Study","focus_remaining":"4","focus_group_id":"fg-1","focus_ends_at":"1767225600000","focus_phase":"BREAK","pomodoro_focus_minutes":"25","pomodoro_break_minutes":"5","pomodoro_rounds":"4","pomodoro_completed":"1"}
        """.trimIndent()
        val state = CurboxJsonParser.parseFocusActiveQuery(raw)
        assertNotNull(state)
        state!!
        assertTrue(state.active)
        assertEquals(CurboxFocusPhase.BREAK, state.focusPhase)
        assertFalse(state.isActivelyBlocking)
        assertEquals(4, state.remainingMinutes)
        assertEquals("fg-1", state.groupId)
        assertEquals(1, state.pomodoroCompleted)
        assertEquals(73, CurboxJsonParser.parseScreenTimeTodayQuery("""{"screentime":"73"}"""))
        assertEquals(42, CurboxJsonParser.parseReelsTodayQuery("""{"reels":"42"}"""))
    }

    @Test
    fun preservesNullVsEmptyArrayAndParsesTypedLists() {
        assertNull(CurboxJsonParser.parseFocusGroupsList(null))
        assertEquals(emptyList<Any>(), CurboxJsonParser.parseFocusGroupsList("[]"))
        assertNull(CurboxJsonParser.parseUsageHistoryList(null))

        val groupsRaw = """[{"id":"g1","name":"Deep","apps":6,"websites":2,"blockMode":"BLOCK_SELECTED","exitable":false,"autoTurnOnDnd":true}]"""
        val groups = CurboxJsonParser.parseFocusGroupsList(groupsRaw)
        assertEquals(1, groups?.size)
        assertEquals(false, groups?.first()?.exitable)
        assertEquals(6, groups?.first()?.appsCount)

        val keywordRaw = """[{"id":"k1","name":"Web","isActive":true,"keywords":8}]"""
        val kw = CurboxJsonParser.parseStandaloneGroupsList(keywordRaw, CurboxGroupKind.KEYWORD)
        assertEquals(8, kw?.first()?.itemCount)
        assertEquals(true, kw?.first()?.isActive)
    }
}
