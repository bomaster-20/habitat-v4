package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TypographyBundlingTest {

    @Test
    fun allSixFontPairingsAreDistinctAndHaveBundledTtfAssets() {
        val pairings = HabitatFontPairing.entries
        assertEquals(6, pairings.size)
        assertEquals(6, pairings.map { it.label }.toSet().size)
        assertEquals(6, pairings.map { it.tagline }.toSet().size)

        val expectedFonts = listOf(
            "inter.ttf",
            "newsreader.ttf",
            "jetbrains_mono.ttf",
            "plus_jakarta_sans.ttf",
            "space_grotesk.ttf",
            "lora.ttf",
        )
        val fontDir = File("src/main/res/font").takeIf { it.exists() }
            ?: File("app/src/main/res/font")
        assertTrue("Expected res/font directory at ${fontDir.path}", fontDir.isDirectory)
        for (name in expectedFonts) {
            val file = File(fontDir, name)
            assertTrue("Missing bundled font $name", file.exists() && file.length() > 1024L)
        }
    }
}
