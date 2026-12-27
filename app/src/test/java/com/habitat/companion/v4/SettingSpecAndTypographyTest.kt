package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.settings.SettingSection
import com.habitat.companion.v4.core.domain.settings.SettingSpecRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingSpecAndTypographyTest {

    @Test
    fun registryHasUniqueKeysAndCoversAll16Sections() {
        assertEquals(SettingSpecRegistry.all.size, SettingSpecRegistry.all.map { it.key }.distinct().size)
        assertTrue(SettingSpecRegistry.count() >= 30)
        assertEquals(16, SettingSection.entries.size)
        assertFalse(SettingSpecRegistry.forKey("gemini_api_key")!!.includedInBackup)
        assertTrue(SettingSpecRegistry.guardedCount() >= 8)
    }

    @Test
    fun typographyProgressAndCelebrationCountsMatchStudioSpec() {
        assertEquals(8, HabitatFontPairing.entries.size)
        assertEquals(6, HabitatProgressStyle.entries.size)
        assertEquals(8, CelebrationStyle.entries.size)
    }
}
