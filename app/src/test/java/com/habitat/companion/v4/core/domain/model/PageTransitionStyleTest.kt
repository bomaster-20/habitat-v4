package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageTransitionStyleTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun allFivePresetsDefined() {
        assertEquals(5, PageTransitionStyle.entries.size)
        val names = PageTransitionStyle.entries.map { it.name }.toSet()
        assertTrue(names.contains("SHARED_AXIS_DEPTH"))
        assertTrue(names.contains("SPRING_CAROUSEL"))
        assertTrue(names.contains("IRIS_FOCUS"))
        assertTrue(names.contains("TACTILE_LIFT"))
        assertTrue(names.contains("BLOCKY_SHUTTER"))
    }

    @Test
    fun unknownStoredValueFallsBackSafely() {
        assertEquals(
            PageTransitionStyle.SHARED_AXIS_DEPTH,
            PageTransitionStyle.fromStored("NON_EXISTENT_PRESET"),
        )
        assertEquals(
            PageTransitionStyle.SHARED_AXIS_DEPTH,
            PageTransitionStyle.fromStored(null),
        )
    }

    @Test
    fun legacyBackupJsonDecodesWithSlice36Defaults() {
        val legacyJson = """{"schemaVersion":1,"baseMode":"DARK"}"""
        val payload = json.decodeFromString<BackupPayload>(legacyJson)
        assertEquals(PageTransitionStyle.SHARED_AXIS_DEPTH.name, payload.pageTransitionStyle)
        assertEquals(true, payload.iconAnimationsEnabled)
        assertEquals(true, payload.passiveStatusMorphEnabled)
    }
}
