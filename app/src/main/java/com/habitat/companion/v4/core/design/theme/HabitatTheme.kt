package com.habitat.companion.v4.core.design.theme

import android.app.Activity
import android.graphics.Typeface
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatColorScope
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.ThemeRotationMode
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator
import java.io.File

/** Adds tabular numerals ("tnum") so counters, timers, and numeric chips never jitter. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun loadCustomFontFamily(path: String?): FontFamily? {
    if (path.isNullOrBlank()) return null
    val f = File(path)
    if (!f.exists() || !f.isFile) return null
    return runCatching { FontFamily(Typeface.createFromFile(f)) }.getOrNull()
}

private fun buildTypography(config: HabitatThemeConfig): Typography {
    val custom = loadCustomFontFamily(config.customFontPath)
    val (display, body, label) = if (custom != null) {
        Triple(custom, custom, custom)
    } else when (config.fontPairing) {
        HabitatFontPairing.STANDARD -> Triple(FontFamily.SansSerif, FontFamily.SansSerif, FontFamily.SansSerif)
        HabitatFontPairing.EDITORIAL -> Triple(FontFamily.Serif, FontFamily.SansSerif, FontFamily.SansSerif)
        HabitatFontPairing.MONO_ACCENT -> Triple(FontFamily.Monospace, FontFamily.SansSerif, FontFamily.Monospace)
        HabitatFontPairing.HUMANIST -> Triple(FontFamily.SansSerif, FontFamily.SansSerif, FontFamily.SansSerif)
        HabitatFontPairing.CONDENSED_HUD -> Triple(FontFamily.SansSerif, FontFamily.SansSerif, FontFamily.Monospace)
        HabitatFontPairing.CLASSIC_BOOK -> Triple(FontFamily.Serif, FontFamily.Serif, FontFamily.SansSerif)
        HabitatFontPairing.TECH_TERMINAL -> Triple(FontFamily.Monospace, FontFamily.Monospace, FontFamily.Monospace)
        HabitatFontPairing.BOLD_POSTER -> Triple(FontFamily.SansSerif, FontFamily.SansSerif, FontFamily.SansSerif)
    }
    val sc = config.textScale.coerceIn(0.85f, 1.30f)
    val ls = config.letterSpacingDelta.coerceIn(-0.04f, 0.12f)
    val extraBold = config.boldHeadings || config.fontPairing == HabitatFontPairing.BOLD_POSTER
    val compactTrack = if (config.fontPairing == HabitatFontPairing.CONDENSED_HUD) -0.02f else 0f
    val headW = if (extraBold) FontWeight.Bold else if (config.fontPairing == HabitatFontPairing.HUMANIST) FontWeight.Medium else FontWeight.SemiBold
    val titleW = if (extraBold) FontWeight.SemiBold else FontWeight.Medium

    fun s(size: Float, lh: Float, family: FontFamily, weight: FontWeight, baseTrack: Float = 0f) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * sc).sp,
        lineHeight = (lh * sc).sp,
        letterSpacing = ((baseTrack + compactTrack + ls) * size).sp,
    )

    return Typography(
        displaySmall = s(34f, 40f, display, headW, -0.02f),
        headlineLarge = s(30f, 36f, display, headW, -0.015f),
        headlineMedium = s(24f, 30f, display, headW, -0.01f),
        titleLarge = s(20f, 26f, display, titleW),
        titleMedium = s(16f, 22f, body, if (extraBold) FontWeight.Bold else FontWeight.SemiBold),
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
        buildDesignTokens(
            cornerStyle = config.cornerStyle, density = config.density, fontPairing = config.fontPairing,
            navBarStyle = config.navBarStyle, celebrationStyle = config.celebrationStyle,
            pageTransitionStyle = config.pageTransitionStyle, iconAnimationsEnabled = config.iconAnimationsEnabled,
            passiveStatusMorphEnabled = config.passiveStatusMorphEnabled, activeSeedHex = activeSeedHex,
            harmonyStyle = config.harmonyStyle, animatedGradientEnabled = config.animatedGradientEnabled,
            gradientIntensity = config.gradientIntensity, backdropPattern = config.backdropPattern,
            smartChromeAutoHide = config.smartChromeAutoHide, autoHideStatusCluster = config.autoHideStatusCluster,
            autoHideBottomNav = config.autoHideBottomNav, showLedgerTab = config.showLedgerTab,
            gearGesture = config.gearGesture, progressStyle = config.progressStyle,
            textScale = config.textScale, letterSpacingDelta = config.letterSpacingDelta,
            boldHeadings = config.boldHeadings, highContrastText = config.highContrastText,
            motionScale = config.motionScale, simpleMode = config.simpleMode,
            hapticsEnabled = config.hapticsEnabled, hapticStrength = config.hapticStrength,
            isDark = isDark, isAmoled = isAmoled,
        )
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
            content = content,
        )
    }
}
