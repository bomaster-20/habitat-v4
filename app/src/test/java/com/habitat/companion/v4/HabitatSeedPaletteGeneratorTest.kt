package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitatSeedPaletteGeneratorTest {

    @Test
    fun parsesAndFormatsHexRoundTrip() {
        val argb = HabitatSeedPaletteGenerator.parseHex("#76b08e")
        assertNotNull(argb)
        assertEquals("#76B08E", HabitatSeedPaletteGenerator.formatHex(argb!!))
        assertEquals("#38BDF8", HabitatSeedPaletteGenerator.formatHex(HabitatSeedPaletteGenerator.parseHex("38BDF8")!!))
        assertNull(HabitatSeedPaletteGenerator.parseHex("not-a-color"))
        assertNull(HabitatSeedPaletteGenerator.parseHex("#1234"))
    }

    @Test
    fun hsvRoundTripPreservesRgbCloseToOriginal() {
        val original = HabitatSeedPaletteGenerator.parseHex("#5B8DEF")!!
        val hsv = HabitatSeedPaletteGenerator.rgbToHsv(original)
        val reconstructed = HabitatSeedPaletteGenerator.hsvToRgb(hsv[0], hsv[1], hsv[2])
        assertEquals(original, reconstructed)
    }

    @Test
    fun generatesPalettesForAllHarmoniesAndModesWithLegibleContrast() {
        assertEquals(12, HabitatSeedPaletteGenerator.curatedThemes.size)
        for (harmony in HarmonyStyle.entries) {
            val dark = HabitatSeedPaletteGenerator.generate("#76B08E", harmony, HabitatBaseMode.DARK, isSystemDark = true)
            val light = HabitatSeedPaletteGenerator.generate("#76B08E", harmony, HabitatBaseMode.LIGHT, isSystemDark = false)
            val amoled = HabitatSeedPaletteGenerator.generate("#76B08E", harmony, HabitatBaseMode.AMOLED_DARK, isSystemDark = true)

            assertEquals(0xFF000000L, amoled.background)
            assertTrue("Dark contrast too low for $harmony: ${dark.primaryContrastRatio}", dark.primaryContrastRatio >= 4.5)
            assertTrue("Light contrast too low for $harmony: ${light.primaryContrastRatio}", light.primaryContrastRatio >= 4.5)
            assertTrue(HabitatSeedPaletteGenerator.contrastRatio(dark.onPrimary, dark.primary) >= 4.5)
            assertTrue(HabitatSeedPaletteGenerator.contrastRatio(light.onPrimary, light.primary) >= 4.5)
        }
    }

    @Test
    fun rerollShiftsHexAwayFromCurrentSeed() {
        val next = HabitatSeedPaletteGenerator.rerollSeedHex("#76B08E", Random(42))
        assertNotNull(HabitatSeedPaletteGenerator.parseHex(next))
        assertNotEquals("#76B08E", next)
    }
}
