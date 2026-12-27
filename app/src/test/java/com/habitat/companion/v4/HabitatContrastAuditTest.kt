package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Audits ALL 24 curated Full-Vibe palettes across LIGHT, DARK, AMOLED_DARK for WCAG contrast. */
class HabitatContrastAuditTest {

    @Test
    fun all24ThemesPassContrastFloorAcrossAllBaseModes() {
        val themes = HabitatSeedPaletteGenerator.curatedThemes
        assertEquals(24, themes.size)
        val modes = listOf(HabitatBaseMode.LIGHT, HabitatBaseMode.DARK, HabitatBaseMode.AMOLED_DARK)

        for (theme in themes) {
            for (mode in modes) {
                val p = HabitatSeedPaletteGenerator.generate(
                    seedHex = theme.seedHex,
                    harmony = theme.harmony,
                    baseMode = mode,
                    isSystemDark = mode != HabitatBaseMode.LIGHT,
                    highContrastText = false,
                )
                assertTrue("${theme.id}/$mode onSurface/bg", HabitatSeedPaletteGenerator.contrastRatio(p.onSurface, p.background) >= 4.5)
                assertTrue("${theme.id}/$mode onPrimary/primary", HabitatSeedPaletteGenerator.contrastRatio(p.onPrimary, p.primary) >= 4.5)
                assertTrue("${theme.id}/$mode onPrimaryContainer/primaryContainer", HabitatSeedPaletteGenerator.contrastRatio(p.onPrimaryContainer, p.primaryContainer) >= 4.5)
                assertTrue("${theme.id}/$mode onSurface/surface", HabitatSeedPaletteGenerator.contrastRatio(p.onSurface, p.surface) >= 4.5)

                val hc = HabitatSeedPaletteGenerator.generate(
                    seedHex = theme.seedHex,
                    harmony = theme.harmony,
                    baseMode = mode,
                    isSystemDark = mode != HabitatBaseMode.LIGHT,
                    highContrastText = true,
                )
                assertTrue("${theme.id}/$mode highContrast onSurface/bg", HabitatSeedPaletteGenerator.contrastRatio(hc.onSurface, hc.background) >= 7.0)
            }
        }
    }
}
