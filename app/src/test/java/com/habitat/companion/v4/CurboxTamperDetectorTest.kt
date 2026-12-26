package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.curbox.CurboxFocusGroupDetail
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupCountSummary
import com.habitat.companion.v4.core.domain.curbox.CurboxGroupKind
import com.habitat.companion.v4.core.domain.curbox.CurboxTamperDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurboxTamperDetectorTest {
    @Test
    fun focusDetailHashIsOrderInvariantAndDetectsSwaps() {
        val a = CurboxFocusGroupDetail(
            id = "fg1",
            name = "Study",
            appsCount = 2,
            packages = listOf("com.b", "com.a"),
            websites = listOf("youtube.com", "reddit.com"),
        )
        val aReordered = a.copy(
            packages = listOf("com.a", "com.b"),
            websites = listOf("reddit.com", "YOUTUBE.COM"),
        )
        val swapped = a.copy(packages = listOf("com.a", "com.c"))

        assertEquals(
            CurboxTamperDetector.computeFocusDetailHash(a),
            CurboxTamperDetector.computeFocusDetailHash(aReordered),
        )
        assertNotEquals(
            CurboxTamperDetector.computeFocusDetailHash(a),
            CurboxTamperDetector.computeFocusDetailHash(swapped),
        )
    }

    @Test
    fun detectsFocusHashMismatchAndStandaloneCountChangesHonestly() {
        val baseDetail = CurboxFocusGroupDetail(
            id = "fg1", name = "Deep", appsCount = 2,
            packages = listOf("com.a", "com.b"), websites = listOf("x.com"),
        )
        val baseStandalone = CurboxGroupCountSummary(
            id = "ab1", kind = CurboxGroupKind.APP_BLOCKER, name = "Social", isActive = true, itemCount = 4,
        )
        val baselines = CurboxTamperDetector.buildBaselines(listOf(baseDetail), listOf(baseStandalone), 1_000L)

        val alerts = CurboxTamperDetector.detectChanges(
            baselines = baselines,
            currentFocusDetails = listOf(baseDetail.copy(packages = listOf("com.a"))),
            currentStandalone = listOf(baseStandalone.copy(itemCount = 3)),
            nowEpochMs = 2_000L,
        )
        assertEquals(2, alerts.size)
        assertTrue(alerts.any { it.summary.contains("hash mismatch") })
        assertTrue(alerts.any { it.summary.contains("exact app names unavailable") })
    }
}
