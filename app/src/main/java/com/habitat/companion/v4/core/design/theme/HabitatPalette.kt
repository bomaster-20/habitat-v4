package com.habitat.companion.v4.core.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator

/** Identifies tabs for PER_TAB_ACCENT tinting without altering surface polarity. */
enum class HabitatAccentSlot(val perTabSeedHex: String) {
    HOME("#76B08E"),
    TASKS("#6A8EF0"),
    CALENDAR("#4BA3E3"),
    PROOFS("#F0A842"),
    LEDGER("#5EC4B6"),
    SETTINGS("#94A3B8"),
}

/**
 * SINGLE FILE in the codebase allowed to declare raw color literals.
 * Bridges pure-Kotlin HabitatSeedPaletteGenerator ARGB outputs into Material 3 ColorSchemes.
 */
object HabitatPalette {
    private val ErrorLight = Color(0xFFBA1A1A)
    private val ErrorContainerLight = Color(0xFFFFDAD6)
    private val OnErrorContainerLight = Color(0xFF410002)
    private val ErrorDark = Color(0xFFFFB4AB)
    private val OnErrorDark = Color(0xFF690005)
    private val ErrorContainerDark = Color(0xFF93000A)
    private val OnErrorContainerDark = Color(0xFFFFDAD6)
    private val PureWhite = Color(0xFFFFFFFF)
    private val BlackAmoled = Color(0xFF000000)

    val NestingWarning: Color = Color(0xFFE06C1F)

    val CelebrationColorsLight: List<Color> = listOf(
        Color(0xFF0E6B6B), Color(0xFFC2711A), Color(0xFF3E4EB8), Color(0xFF2D6A4F), Color(0xFFB5446E),
    )

    val CelebrationColorsDark: List<Color> = listOf(
        Color(0xFF5AD4CE), Color(0xFFFFB866), Color(0xFFB0BDFF), Color(0xFF7CD5A1), Color(0xFFFF98BA),
    )

    val HueWheelColors: List<Color> = listOf(0f, 60f, 120f, 180f, 240f, 300f, 360f).map { hue ->
        HabitatSeedPaletteGenerator.hsvToRgb(hue, 0.85f, 0.95f).toComposeColor()
    }

    private fun Long.toComposeColor(): Color = Color(this.toInt())

    fun swatchForHex(hex: String): Color =
        (HabitatSeedPaletteGenerator.parseHex(hex) ?: 0xFF76B08EL).toComposeColor()

    fun swatchFor(presetId: HabitatPresetId, dark: Boolean): Color {
        val hex = HabitatSeedPaletteGenerator.presetSeedHex(presetId)
        val gen = HabitatSeedPaletteGenerator.generate(
            seedHex = hex,
            harmony = HarmonyStyle.SAGE_V2,
            baseMode = if (dark) HabitatBaseMode.DARK else HabitatBaseMode.LIGHT,
            isSystemDark = dark,
        )
        return gen.primary.toComposeColor()
    }

    fun gradientPair(
        seedHex: String,
        harmony: HarmonyStyle,
        baseMode: HabitatBaseMode,
        systemInDarkTheme: Boolean,
    ): Pair<Color, Color> {
        val p = HabitatSeedPaletteGenerator.generate(seedHex, harmony, baseMode, systemInDarkTheme)
        return p.gradientStart.toComposeColor() to p.gradientEnd.toComposeColor()
    }

    fun colorSchemeFor(
        presetId: HabitatPresetId,
        baseMode: HabitatBaseMode,
        systemInDarkTheme: Boolean,
        customSeedHex: String? = null,
        harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
        accentSlot: HabitatAccentSlot? = null,
        highContrastText: Boolean = false,
    ): ColorScheme {
        val activeHex = accentSlot?.perTabSeedHex
            ?: customSeedHex?.takeIf { HabitatSeedPaletteGenerator.parseHex(it) != null }
            ?: HabitatSeedPaletteGenerator.presetSeedHex(presetId)
        val effectiveHarmony = if (accentSlot != null) HarmonyStyle.SAGE_V2 else harmonyStyle
        val p = HabitatSeedPaletteGenerator.generate(
            seedHex = activeHex,
            harmony = effectiveHarmony,
            baseMode = baseMode,
            isSystemDark = systemInDarkTheme,
            highContrastText = highContrastText,
        )
        val useDark = when (baseMode) {
            HabitatBaseMode.LIGHT -> false
            HabitatBaseMode.DARK, HabitatBaseMode.AMOLED_DARK -> true
            HabitatBaseMode.SYSTEM -> systemInDarkTheme
        }
        val amoled = baseMode == HabitatBaseMode.AMOLED_DARK
        return if (!useDark) {
            lightColorScheme(
                primary = p.primary.toComposeColor(),
                onPrimary = p.onPrimary.toComposeColor(),
                primaryContainer = p.primaryContainer.toComposeColor(),
                onPrimaryContainer = p.onPrimaryContainer.toComposeColor(),
                secondary = p.secondary.toComposeColor(),
                onSecondary = p.onSecondary.toComposeColor(),
                secondaryContainer = p.secondaryContainer.toComposeColor(),
                onSecondaryContainer = p.onSecondaryContainer.toComposeColor(),
                tertiary = p.tertiary.toComposeColor(),
                onTertiary = p.onTertiary.toComposeColor(),
                tertiaryContainer = p.tertiaryContainer.toComposeColor(),
                onTertiaryContainer = p.onTertiaryContainer.toComposeColor(),
                background = p.background.toComposeColor(),
                onBackground = p.onSurface.toComposeColor(),
                surface = p.surface.toComposeColor(),
                onSurface = p.onSurface.toComposeColor(),
                surfaceVariant = p.surfaceVariant.toComposeColor(),
                onSurfaceVariant = p.onSurfaceVariant.toComposeColor(),
                surfaceContainerLowest = PureWhite,
                surfaceContainerLow = p.surface.toComposeColor(),
                surfaceContainer = p.surfaceVariant.toComposeColor(),
                surfaceContainerHigh = p.surfaceHigh.toComposeColor(),
                surfaceContainerHighest = p.surfaceHigh.toComposeColor(),
                outline = p.outline.toComposeColor(),
                outlineVariant = p.outlineVariant.toComposeColor(),
                error = ErrorLight,
                onError = PureWhite,
                errorContainer = ErrorContainerLight,
                onErrorContainer = OnErrorContainerLight,
            )
        } else {
            darkColorScheme(
                primary = p.primary.toComposeColor(),
                onPrimary = p.onPrimary.toComposeColor(),
                primaryContainer = p.primaryContainer.toComposeColor(),
                onPrimaryContainer = p.onPrimaryContainer.toComposeColor(),
                secondary = p.secondary.toComposeColor(),
                onSecondary = p.onSecondary.toComposeColor(),
                secondaryContainer = p.secondaryContainer.toComposeColor(),
                onSecondaryContainer = p.onSecondaryContainer.toComposeColor(),
                tertiary = p.tertiary.toComposeColor(),
                onTertiary = p.onTertiary.toComposeColor(),
                tertiaryContainer = p.tertiaryContainer.toComposeColor(),
                onTertiaryContainer = p.onTertiaryContainer.toComposeColor(),
                background = if (amoled) BlackAmoled else p.background.toComposeColor(),
                onBackground = p.onSurface.toComposeColor(),
                surface = if (amoled) BlackAmoled else p.surface.toComposeColor(),
                onSurface = p.onSurface.toComposeColor(),
                surfaceVariant = p.surfaceVariant.toComposeColor(),
                onSurfaceVariant = p.onSurfaceVariant.toComposeColor(),
                surfaceContainerLowest = if (amoled) BlackAmoled else p.background.toComposeColor(),
                surfaceContainerLow = p.surface.toComposeColor(),
                surfaceContainer = p.surfaceVariant.toComposeColor(),
                surfaceContainerHigh = p.surfaceHigh.toComposeColor(),
                surfaceContainerHighest = p.surfaceHigh.toComposeColor(),
                outline = p.outline.toComposeColor(),
                outlineVariant = p.outlineVariant.toComposeColor(),
                error = ErrorDark,
                onError = OnErrorDark,
                errorContainer = ErrorContainerDark,
                onErrorContainer = OnErrorContainerDark,
            )
        }
    }
}
