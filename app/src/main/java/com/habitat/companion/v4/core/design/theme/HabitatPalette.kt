package com.habitat.companion.v4.core.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatPresetId

/** Identifies the 4 Slice 0 tabs for PER_TAB_ACCENT tinting without altering surface polarity. */
enum class HabitatAccentSlot {
    TODAY,
    FOCUS,
    TASKS,
    SETTINGS,
}

data class AccentSwatch(
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val containerDark: Color,
    val onContainerDark: Color,
)

data class PresetColors(
    val id: HabitatPresetId,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightOnSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val lightSurfaceLow: Color,
    val lightSurfaceCard: Color,
    val lightSurfaceHigh: Color,
    val lightOnSurface: Color,
    val lightOnSurfaceMuted: Color,
    val lightOutline: Color,
    val lightOutlineSoft: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkSurfaceLow: Color,
    val darkSurfaceCard: Color,
    val darkSurfaceHigh: Color,
    val darkOnSurface: Color,
    val darkOnSurfaceMuted: Color,
    val darkOutline: Color,
    val darkOutlineSoft: Color,
)

/**
 * SINGLE FILE in the codebase allowed to declare raw color literals.
 * All screens, dialogs, bottom sheets, and popups consume MaterialTheme.colorScheme.
 */
object HabitatPalette {
    private val AmoledCanvas = Color(0xFF000000)
    private val AmoledLow = Color(0xFF080808)
    private val AmoledCard = Color(0xFF101213)
    private val AmoledHigh = Color(0xFF181B1D)
    private val ErrorLight = Color(0xFFBA1A1A)
    private val ErrorContainerLight = Color(0xFFFFDAD6)
    private val OnErrorContainerLight = Color(0xFF410002)
    private val ErrorDark = Color(0xFFFFB4AB)
    private val OnErrorDark = Color(0xFF690005)
    private val ErrorContainerDark = Color(0xFF93000A)
    private val OnErrorContainerDark = Color(0xFFFFDAD6)

    val NestingWarning: Color = Color(0xFFE06C1F)

    val CelebrationColorsLight: List<Color> = listOf(
        Color(0xFF0E6B6B),
        Color(0xFFC2711A),
        Color(0xFF3E4EB8),
        Color(0xFF2D6A4F),
        Color(0xFFB5446E),
    )

    val CelebrationColorsDark: List<Color> = listOf(
        Color(0xFF5AD4CE),
        Color(0xFFFFB866),
        Color(0xFFB0BDFF),
        Color(0xFF7CD5A1),
        Color(0xFFFF98BA),
    )

    private val tabAccents: Map<HabitatAccentSlot, AccentSwatch> = mapOf(
        HabitatAccentSlot.TODAY to AccentSwatch(
            primaryLight = Color(0xFF0E6B6B), onPrimaryLight = Color(0xFFFFFFFF),
            containerLight = Color(0xFFBCECEB), onContainerLight = Color(0xFF002020),
            primaryDark = Color(0xFF62D6D2), onPrimaryDark = Color(0xFF003737),
            containerDark = Color(0xFF004F4F), onContainerDark = Color(0xFFBCECEB),
        ),
        HabitatAccentSlot.FOCUS to AccentSwatch(
            primaryLight = Color(0xFFA25810), onPrimaryLight = Color(0xFFFFFFFF),
            containerLight = Color(0xFFFFDCBE), onContainerLight = Color(0xFF321600),
            primaryDark = Color(0xFFFFB870), onPrimaryDark = Color(0xFF4D2700),
            containerDark = Color(0xFF6F3B00), onContainerDark = Color(0xFFFFDCBE),
        ),
        HabitatAccentSlot.TASKS to AccentSwatch(
            primaryLight = Color(0xFF3B4CB0), onPrimaryLight = Color(0xFFFFFFFF),
            containerLight = Color(0xFFDFE2FF), onContainerLight = Color(0xFF001159),
            primaryDark = Color(0xFFB9C3FF), onPrimaryDark = Color(0xFF0A2180),
            containerDark = Color(0xFF233696), onContainerDark = Color(0xFFDFE2FF),
        ),
        HabitatAccentSlot.SETTINGS to AccentSwatch(
            primaryLight = Color(0xFF2C6B4E), onPrimaryLight = Color(0xFFFFFFFF),
            containerLight = Color(0xFFB2F0CE), onContainerLight = Color(0xFF002114),
            primaryDark = Color(0xFF8AD8B1), onPrimaryDark = Color(0xFF003824),
            containerDark = Color(0xFF0D5236), onContainerDark = Color(0xFFB2F0CE),
        ),
    )

    val presets: Map<HabitatPresetId, PresetColors> = mapOf(
        HabitatPresetId.SLATE_TEAL to PresetColors(
            id = HabitatPresetId.SLATE_TEAL,
            lightPrimary = Color(0xFF0E6B6B), lightOnPrimary = Color(0xFFFFFFFF),
            lightPrimaryContainer = Color(0xFFBCECEB), lightOnPrimaryContainer = Color(0xFF002020),
            lightSecondary = Color(0xFF4A6363), lightOnSecondary = Color(0xFFFFFFFF),
            lightSecondaryContainer = Color(0xFFCCE8E7), lightOnSecondaryContainer = Color(0xFF051F1F),
            lightBackground = Color(0xFFF7F7F4), lightSurface = Color(0xFFF7F7F4),
            lightSurfaceLow = Color(0xFFF1F2EE), lightSurfaceCard = Color(0xFFFFFFFF),
            lightSurfaceHigh = Color(0xFFE7EAE6), lightOnSurface = Color(0xFF171D1D),
            lightOnSurfaceMuted = Color(0xFF455050), lightOutline = Color(0xFF6F7B7A),
            lightOutlineSoft = Color(0xFFCDD5D4),
            darkPrimary = Color(0xFF62D6D2), darkOnPrimary = Color(0xFF003737),
            darkPrimaryContainer = Color(0xFF004F4F), darkOnPrimaryContainer = Color(0xFFBCECEB),
            darkSecondary = Color(0xFFB0CCCB), darkOnSecondary = Color(0xFF1B3534),
            darkSecondaryContainer = Color(0xFF324B4B), darkOnSecondaryContainer = Color(0xFFCCE8E7),
            darkBackground = Color(0xFF0E1415), darkSurface = Color(0xFF0E1415),
            darkSurfaceLow = Color(0xFF131B1C), darkSurfaceCard = Color(0xFF192223),
            darkSurfaceHigh = Color(0xFF222D2E), darkOnSurface = Color(0xFFDEE4E3),
            darkOnSurfaceMuted = Color(0xFFA2B0AF), darkOutline = Color(0xFF6E7D7C),
            darkOutlineSoft = Color(0xFF2B3738),
        ),
        HabitatPresetId.WARM_AMBER to PresetColors(
            id = HabitatPresetId.WARM_AMBER,
            lightPrimary = Color(0xFF9E550C), lightOnPrimary = Color(0xFFFFFFFF),
            lightPrimaryContainer = Color(0xFFFFDCBE), lightOnPrimaryContainer = Color(0xFF2F1500),
            lightSecondary = Color(0xFF725A43), lightOnSecondary = Color(0xFFFFFFFF),
            lightSecondaryContainer = Color(0xFFFEDDBF), lightOnSecondaryContainer = Color(0xFF291807),
            lightBackground = Color(0xFFFAF6F0), lightSurface = Color(0xFFFAF6F0),
            lightSurfaceLow = Color(0xFFF3EEE7), lightSurfaceCard = Color(0xFFFFFCF8),
            lightSurfaceHigh = Color(0xFFEBE4DA), lightOnSurface = Color(0xFF201A14),
            lightOnSurfaceMuted = Color(0xFF55473A), lightOutline = Color(0xFF827264),
            lightOutlineSoft = Color(0xFFDDD2C6),
            darkPrimary = Color(0xFFFFB870), darkOnPrimary = Color(0xFF4D2700),
            darkPrimaryContainer = Color(0xFF6F3B00), darkOnPrimaryContainer = Color(0xFFFFDCBE),
            darkSecondary = Color(0xFFE2C1A4), darkOnSecondary = Color(0xFF402C18),
            darkSecondaryContainer = Color(0xFF58422D), darkOnSecondaryContainer = Color(0xFFFEDDBF),
            darkBackground = Color(0xFF14110E), darkSurface = Color(0xFF14110E),
            darkSurfaceLow = Color(0xFF1B1612), darkSurfaceCard = Color(0xFF221D18),
            darkSurfaceHigh = Color(0xFF2D261F), darkOnSurface = Color(0xFFECE2D8),
            darkOnSurfaceMuted = Color(0xFFB5A596), darkOutline = Color(0xFF817162),
            darkOutlineSoft = Color(0xFF393027),
        ),
        HabitatPresetId.ROYAL_INDIGO to PresetColors(
            id = HabitatPresetId.ROYAL_INDIGO,
            lightPrimary = Color(0xFF3B4CB0), lightOnPrimary = Color(0xFFFFFFFF),
            lightPrimaryContainer = Color(0xFFDFE2FF), lightOnPrimaryContainer = Color(0xFF001159),
            lightSecondary = Color(0xFF5A5D72), lightOnSecondary = Color(0xFFFFFFFF),
            lightSecondaryContainer = Color(0xFFDFE1F9), lightOnSecondaryContainer = Color(0xFF171B2C),
            lightBackground = Color(0xFFF6F7FB), lightSurface = Color(0xFFF6F7FB),
            lightSurfaceLow = Color(0xFFEEEFF6), lightSurfaceCard = Color(0xFFFFFFFF),
            lightSurfaceHigh = Color(0xFFE4E6F0), lightOnSurface = Color(0xFF1A1B23),
            lightOnSurfaceMuted = Color(0xFF4A4D5F), lightOutline = Color(0xFF74778B),
            lightOutlineSoft = Color(0xFFD0D3E1),
            darkPrimary = Color(0xFFB9C3FF), darkOnPrimary = Color(0xFF0A2180),
            darkPrimaryContainer = Color(0xFF233696), darkOnPrimaryContainer = Color(0xFFDFE2FF),
            darkSecondary = Color(0xFFC2C5DD), darkOnSecondary = Color(0xFF2C2F42),
            darkSecondaryContainer = Color(0xFF424659), darkOnSecondaryContainer = Color(0xFFDFE1F9),
            darkBackground = Color(0xFF0F111A), darkSurface = Color(0xFF0F111A),
            darkSurfaceLow = Color(0xFF151824), darkSurfaceCard = Color(0xFF1B1F2E),
            darkSurfaceHigh = Color(0xFF252A3C), darkOnSurface = Color(0xFFE2E4F0),
            darkOnSurfaceMuted = Color(0xFFA7ABC2), darkOutline = Color(0xFF70748B),
            darkOutlineSoft = Color(0xFF2E3348),
        ),
        HabitatPresetId.FOREST_SAGE to PresetColors(
            id = HabitatPresetId.FOREST_SAGE,
            lightPrimary = Color(0xFF2C6B4E), lightOnPrimary = Color(0xFFFFFFFF),
            lightPrimaryContainer = Color(0xFFB2F0CE), lightOnPrimaryContainer = Color(0xFF002114),
            lightSecondary = Color(0xFF4E6357), lightOnSecondary = Color(0xFFFFFFFF),
            lightSecondaryContainer = Color(0xFFD0E8D8), lightOnSecondaryContainer = Color(0xFF0B1F16),
            lightBackground = Color(0xFFF5F8F4), lightSurface = Color(0xFFF5F8F4),
            lightSurfaceLow = Color(0xFFEDF2EC), lightSurfaceCard = Color(0xFFFFFFFF),
            lightSurfaceHigh = Color(0xFFE3EAE2), lightOnSurface = Color(0xFF171D19),
            lightOnSurfaceMuted = Color(0xFF465149), lightOutline = Color(0xFF6F7B73),
            lightOutlineSoft = Color(0xFFCBD6CD),
            darkPrimary = Color(0xFF8AD8B1), darkOnPrimary = Color(0xFF003824),
            darkPrimaryContainer = Color(0xFF0D5236), darkOnPrimaryContainer = Color(0xFFB2F0CE),
            darkSecondary = Color(0xFFB4CCBD), darkOnSecondary = Color(0xFF20352A),
            darkSecondaryContainer = Color(0xFF364B3F), darkOnSecondaryContainer = Color(0xFFD0E8D8),
            darkBackground = Color(0xFF0E1511), darkSurface = Color(0xFF0E1511),
            darkSurfaceLow = Color(0xFF131C17), darkSurfaceCard = Color(0xFF19241E),
            darkSurfaceHigh = Color(0xFF233028), darkOnSurface = Color(0xFFDEE5DF),
            darkOnSurfaceMuted = Color(0xFFA2B1A7), darkOutline = Color(0xFF6E7D73),
            darkOutlineSoft = Color(0xFF2B3930),
        ),
    )

    fun swatchFor(presetId: HabitatPresetId, dark: Boolean): Color =
        presets.getValue(presetId).let { if (dark) it.darkPrimary else it.lightPrimary }

    fun colorSchemeFor(
        presetId: HabitatPresetId,
        baseMode: HabitatBaseMode,
        systemInDarkTheme: Boolean,
        accentSlot: HabitatAccentSlot? = null,
    ): ColorScheme {
        val p = presets.getValue(presetId)
        val useDark = when (baseMode) {
            HabitatBaseMode.LIGHT -> false
            HabitatBaseMode.DARK, HabitatBaseMode.AMOLED_DARK -> true
            HabitatBaseMode.SYSTEM -> systemInDarkTheme
        }
        val amoled = baseMode == HabitatBaseMode.AMOLED_DARK
        val accent = accentSlot?.let { tabAccents[it] }
        return if (!useDark) {
            lightColorScheme(
                primary = accent?.primaryLight ?: p.lightPrimary,
                onPrimary = accent?.onPrimaryLight ?: p.lightOnPrimary,
                primaryContainer = accent?.containerLight ?: p.lightPrimaryContainer,
                onPrimaryContainer = accent?.onContainerLight ?: p.lightOnPrimaryContainer,
                secondary = p.lightSecondary,
                onSecondary = p.lightOnSecondary,
                secondaryContainer = p.lightSecondaryContainer,
                onSecondaryContainer = p.lightOnSecondaryContainer,
                tertiary = p.lightPrimary,
                onTertiary = p.lightOnPrimary,
                background = p.lightBackground,
                onBackground = p.lightOnSurface,
                surface = p.lightSurface,
                onSurface = p.lightOnSurface,
                surfaceVariant = p.lightSurfaceHigh,
                onSurfaceVariant = p.lightOnSurfaceMuted,
                surfaceContainerLowest = p.lightSurfaceCard,
                surfaceContainerLow = p.lightSurfaceLow,
                surfaceContainer = p.lightSurfaceCard,
                surfaceContainerHigh = p.lightSurfaceHigh,
                surfaceContainerHighest = p.lightSurfaceHigh,
                outline = p.lightOutline,
                outlineVariant = p.lightOutlineSoft,
                error = ErrorLight,
                onError = Color(0xFFFFFFFF),
                errorContainer = ErrorContainerLight,
                onErrorContainer = OnErrorContainerLight,
            )
        } else {
            darkColorScheme(
                primary = accent?.primaryDark ?: p.darkPrimary,
                onPrimary = accent?.onPrimaryDark ?: p.darkOnPrimary,
                primaryContainer = accent?.containerDark ?: p.darkPrimaryContainer,
                onPrimaryContainer = accent?.onContainerDark ?: p.darkOnPrimaryContainer,
                secondary = p.darkSecondary,
                onSecondary = p.darkOnSecondary,
                secondaryContainer = p.darkSecondaryContainer,
                onSecondaryContainer = p.darkOnSecondaryContainer,
                tertiary = p.darkPrimary,
                onTertiary = p.darkOnPrimary,
                background = if (amoled) AmoledCanvas else p.darkBackground,
                onBackground = p.darkOnSurface,
                surface = if (amoled) AmoledCanvas else p.darkSurface,
                onSurface = p.darkOnSurface,
                surfaceVariant = if (amoled) AmoledHigh else p.darkSurfaceHigh,
                onSurfaceVariant = p.darkOnSurfaceMuted,
                surfaceContainerLowest = if (amoled) AmoledCanvas else p.darkBackground,
                surfaceContainerLow = if (amoled) AmoledLow else p.darkSurfaceLow,
                surfaceContainer = if (amoled) AmoledCard else p.darkSurfaceCard,
                surfaceContainerHigh = if (amoled) AmoledHigh else p.darkSurfaceHigh,
                surfaceContainerHighest = if (amoled) AmoledHigh else p.darkSurfaceHigh,
                outline = p.darkOutline,
                outlineVariant = p.darkOutlineSoft,
                error = ErrorDark,
                onError = OnErrorDark,
                errorContainer = ErrorContainerDark,
                onErrorContainer = OnErrorContainerDark,
            )
        }
    }
}
