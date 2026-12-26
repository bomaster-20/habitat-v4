package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.AppSettings
import com.habitat.companion.v4.core.domain.model.BackupPayload
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.EconomyMode
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.ModuleId
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingsEnumFallbackTest {
    @Test
    fun unknownEnumStringsFallBackSafely() {
        assertEquals(HabitatBaseMode.SYSTEM, safeEnumValueOf("UNKNOWN_MODE", HabitatBaseMode.SYSTEM))
        assertEquals(HabitatPresetId.SLATE_TEAL, safeEnumValueOf("DELETED_PRESET", HabitatPresetId.SLATE_TEAL))
        assertEquals(EconomyMode.NORMAL, safeEnumValueOf(null, EconomyMode.NORMAL))
    }

    @Test
    fun staleBackupPayloadEnumsResolveToDefaults() {
        val payload = BackupPayload(
            schemaVersion = 1,
            baseMode = "FUTURE_MODE",
            colorScope = "RAINBOW",
            presetId = "GONE_PRESET",
            cornerStyle = "HEX",
            density = "MICRO",
            fontPairing = "COMIC",
            motionScale = 9.0f,
            navBarStyle = "SIDEWAYS",
            celebrationStyle = "FIREWORKS",
            economyMode = "CHAOS",
            weekendDays = listOf("FUN_DAY"),
            enabledModules = listOf("CURBOX", "NON_EXISTENT_MODULE"),
        )

        val settings = payload.toAppSettings()

        assertEquals(HabitatBaseMode.AMOLED_DARK, settings.themeConfig.baseMode)
        assertEquals(HabitatColorScope.UNIFIED, settings.themeConfig.colorScope)
        assertEquals(HabitatPresetId.FOREST_SAGE, settings.themeConfig.presetId)
        assertEquals(HabitatCornerStyle.BALANCED, settings.themeConfig.cornerStyle)
        assertEquals(HabitatDensity.COZY, settings.themeConfig.density)
        assertEquals(HabitatFontPairing.STANDARD, settings.themeConfig.fontPairing)
        assertEquals(1.5f, settings.themeConfig.motionScale)
        assertEquals(HabitatNavBarStyle.DETACHED_FLOATING_PILL, settings.themeConfig.navBarStyle)
        assertEquals(CelebrationStyle.EXPRESSIVE_MASCOT, settings.themeConfig.celebrationStyle)
        assertEquals(EconomyMode.NORMAL, settings.economyMode)
        assertEquals(AppSettings.DEFAULT_WEEKEND_DAYS, settings.weekendDays)
        assertEquals(setOf(ModuleId.CURBOX), settings.enabledModules)
    }
}
