package com.habitat.companion.v4

import com.habitat.companion.v4.core.data.backup.SettingsBackupCodec
import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HabitatWeekday
import com.habitat.companion.v4.core.domain.model.ModuleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsBackupCodecTest {
    private val codec = SettingsBackupCodec()

    @Test
    fun roundTripPreservesValidSettings() {
        val original = AppSettings(
            themeConfig = HabitatThemeConfig(
                baseMode = HabitatBaseMode.AMOLED_DARK,
                colorScope = HabitatColorScope.PER_TAB_ACCENT,
                presetId = HabitatPresetId.ROYAL_INDIGO,
                cornerStyle = HabitatCornerStyle.PILL,
                density = HabitatDensity.SPACIOUS,
                fontPairing = HabitatFontPairing.MONO_ACCENT,
                motionScale = 0.75f,
                simpleMode = true,
                navBarStyle = HabitatNavBarStyle.DOCKED,
                celebrationStyle = CelebrationStyle.ABSTRACT_M3E_BURST,
                hapticsEnabled = false,
            ),
            economyMode = EconomyMode.EXAM_BOTTLENECK,
            weekendDays = setOf(HabitatWeekday.FRIDAY, HabitatWeekday.SATURDAY),
            onboardingComplete = true,
            geminiModelId = "gemini-3.5-flash-lite",
            selectedCurboxPackage = "neth.iecal.curbox",
            enabledModules = setOf(ModuleId.CURBOX, ModuleId.ANKI),
        )

        val encoded = codec.encode(original)
        val decoded = codec.decode(encoded)

        assertTrue(decoded.isSuccess)
        assertEquals(original, decoded.getOrThrow().toAppSettings())
    }

    @Test
    fun rejectsWrongSchemaVersion() {
        val wrongVersion = """{"schemaVersion": 99, "baseMode": "DARK"}"""
        val result = codec.decode(wrongVersion)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("schemaVersion") == true)
    }

    @Test
    fun rejectsMalformedJsonWithoutThrowing() {
        val result = codec.decode("{not-valid-json")
        assertTrue(result.isFailure)
    }

    @Test
    fun containsNoSecretFieldsAndIgnoresInjectedKeys() {
        val encoded = codec.encode(AppSettings())
        val lower = encoded.lowercase()
        assertFalse(lower.contains("apikey"))
        assertFalse(lower.contains("api_key"))
        assertFalse(lower.contains("secret"))
        assertFalse(lower.contains("token"))
        assertFalse(lower.contains("password"))

        val injected = """{"schemaVersion": 1, "apiKey": "leaked-value", "baseMode": "LIGHT"}"""
        val decoded = codec.decode(injected)
        assertTrue(decoded.isSuccess)
        assertEquals(HabitatBaseMode.LIGHT, decoded.getOrThrow().toAppSettings().themeConfig.baseMode)
    }
}
