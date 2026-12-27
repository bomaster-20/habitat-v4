package com.habitat.companion.v4.core.design.theme

import android.app.Activity
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.habitat.companion.v4.R
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import java.io.File

/** Adds tabular numerals ("tnum") so counters, timers, and numeric chips never jitter. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

/** Single source of truth mapping bundled open-source SIL OFL `.ttf` assets in res/font/. */
object HabitatBundledFonts {
    val Inter: FontFamily = FontFamily(Font(R.font.inter, FontWeight.Normal))
    val Newsreader: FontFamily = FontFamily(Font(R.font.newsreader, FontWeight.Normal))
    val JetBrainsMono: FontFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
    val SpaceGrotesk: FontFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
    val PlusJakartaSans: FontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
    val Lora: FontFamily = FontFamily(Font(R.font.lora, FontWeight.Normal))

    val resourceIdsByPairing: Map<HabitatFontPairing, Int> = mapOf(
        HabitatFontPairing.STANDARD to R.font.inter,
        HabitatFontPairing.EDITORIAL to R.font.newsreader,
        HabitatFontPairing.MONO_ACCENT to R.font.jetbrains_mono,
        HabitatFontPairing.HUMANIST to R.font.plus_jakarta_sans,
        HabitatFontPairing.SPACE_DISPLAY to R.font.space_grotesk,
        HabitatFontPairing.CLASSIC_BOOK to R.font.lora,
    )

    fun displayFamily(pairing: HabitatFontPairing): FontFamily = when (pairing) {
        HabitatFontPairing.STANDARD -> Inter
        HabitatFontPairing.EDITORIAL -> Newsreader
        HabitatFontPairing.MONO_ACCENT -> SpaceGrotesk
        HabitatFontPairing.HUMANIST -> PlusJakartaSans
        HabitatFontPairing.SPACE_DISPLAY -> SpaceGrotesk
        HabitatFontPairing.CLASSIC_BOOK -> Lora
    }

    fun bodyFamily(pairing: HabitatFontPairing): FontFamily = when (pairing) {
        HabitatFontPairing.STANDARD -> Inter
        HabitatFontPairing.EDITORIAL -> Inter
        HabitatFontPairing.MONO_ACCENT -> Inter
        HabitatFontPairing.HUMANIST -> PlusJakartaSans
        HabitatFontPairing.SPACE_DISPLAY -> Inter
        HabitatFontPairing.CLASSIC_BOOK -> Lora
    }

    fun labelFamily(pairing: HabitatFontPairing): FontFamily = when (pairing) {
        HabitatFontPairing.MONO_ACCENT -> JetBrainsMono
        HabitatFontPairing.HUMANIST -> PlusJakartaSans
        HabitatFontPairing.SPACE_DISPLAY -> SpaceGrotesk
        else -> Inter
    }
}

private fun loadCustomFontFamily(path: String?): FontFamily? {
    if (path.isNullOrBlank()) return null
    val f = File(path)
    if (!f.exists() || !f.isFile) return null
    return runCatching { FontFamily(Typeface.createFromFile(f)) }.getOrNull()
}

private fun buildTypography(config: HabitatThemeConfig): Typography {
    val custom = loadCustomFontFamily(config.customFontPath)
    val display = custom ?: HabitatBundledFonts.displayFamily(config.fontPairing)
    val body = custom ?: HabitatBundledFonts.bodyFamily(config.fontPairing)
    val label = custom ?: HabitatBundledFonts.labelFamily(config.fontPairing)
    val sc = config.textScale.coerceIn(0.85f, 1.30f)
    val ls = config.letterSpacingDelta.coerceIn(-0.04f, 0.12f)
    val headW = if (config.boldHeadings) FontWeight.Bold else FontWeight.SemiBold
    val titleW = if (config.boldHeadings) FontWeight.SemiBold else FontWeight.Medium

    fun s(size: Float, lh: Float, family: FontFamily, weight: FontWeight, baseTrack: Float = 0f) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * sc).sp,
        lineHeight = (lh * sc).sp,
        letterSpacing = ((baseTrack + ls) * size).sp,
    )

    return Typography(
        displayLarge = s(48f, 52f, display, headW, -0.025f),
        displaySmall = s(34f, 40f, display, headW, -0.02f),
        headlineLarge = s(30f, 36f, display, headW, -0.015f),
        headlineMedium = s(24f, 30f, display, headW, -0.01f),
        headlineSmall = s(20f, 26f, display, headW, -0.01f),
        titleLarge = s(20f, 26f, display, titleW),
        titleMedium = s(16f, 22f, body, if (config.boldHeadings) FontWeight.Bold else FontWeight.SemiBold),
        titleSmall = s(14f, 20f, body, FontWeight.SemiBold),
        bodyLarge = s(15f, 22f, body, FontWeight.Normal),
        bodyMedium = s(14f, 20f, body, FontWeight.Normal),
        bodySmall = s(12f, 16f, body, FontWeight.Normal),
        labelLarge = s(13f, 18f, label, FontWeight.Medium),
        labelMedium = s(12f, 16f, label, FontWeight.Medium),
        labelSmall = s(11f, 14f, label, FontWeight.Medium),
    )
}

@Composable
fun HabitatTheme(
    config: HabitatThemeConfig,
    accentSlot: HabitatAccentSlot = HabitatAccentSlot.HOME,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (config.baseMode) {
        HabitatBaseMode.LIGHT -> false
        HabitatBaseMode.DARK, HabitatBaseMode.AMOLED_DARK -> true
        HabitatBaseMode.SYSTEM -> systemDark
    }
    val isAmoled = config.baseMode == HabitatBaseMode.AMOLED_DARK
    val resolvedAccent = if (
        config.colorScope == HabitatColorScope.PER_TAB_ACCENT ||
        config.themeRotationMode == ThemeRotationMode.PER_TAB
    ) accentSlot else null
    val activeSeedHex = remember(config.customSeedHex, config.presetId) {
        config.customSeedHex?.takeIf { HabitatSeedPaletteGenerator.parseHex(it) != null }
            ?: HabitatSeedPaletteGenerator.presetSeedHex(config.presetId)
    }
    val colorScheme = remember(
        config.presetId, config.baseMode, systemDark, activeSeedHex, config.harmonyStyle, resolvedAccent, config.highContrastText,
    ) {
        HabitatPalette.colorSchemeFor(
            presetId = config.presetId,
            baseMode = config.baseMode,
            systemInDarkTheme = systemDark,
            customSeedHex = activeSeedHex,
            harmonyStyle = config.harmonyStyle,
            accentSlot = resolvedAccent,
            highContrastText = config.highContrastText,
        )
    }
    val tokens = remember(config, isDark, isAmoled, activeSeedHex) {
        buildDesignTokens(config, activeSeedHex, isDark, isAmoled)
    }
    val shapes = remember(tokens.cardCornerRadius, tokens.chipCornerRadius, tokens.pillCornerRadius) {
        Shapes(
            small = RoundedCornerShape(tokens.chipCornerRadius),
            medium = RoundedCornerShape(tokens.cardCornerRadius),
            large = RoundedCornerShape(tokens.pillCornerRadius),
            extraLarge = RoundedCornerShape(tokens.pillCornerRadius),
        )
    }
    val typography = remember(
        config.fontPairing, config.textScale, config.letterSpacingDelta, config.boldHeadings, config.customFontPath,
    ) { buildTypography(config) }

    val context = LocalContext.current
    val osScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
    }
    val reducedMotion = osScale == 0f || config.simpleMode || config.motionScale <= 0.01f

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(
        LocalHabitatDesignTokens provides tokens,
        LocalReducedMotion provides reducedMotion,
        LocalHabitatCardNestingDepth provides 0,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
