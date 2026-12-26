package com.habitat.companion.v4.core.design.theme

import android.app.Activity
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

/** Adds tabular numerals ("tnum") so counters, timers, and numeric chips never jitter. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

private fun buildTypography(pairing: HabitatFontPairing): Typography {
    val display = when (pairing) {
        HabitatFontPairing.STANDARD -> FontFamily.SansSerif
        HabitatFontPairing.MONO_ACCENT -> FontFamily.Monospace
        HabitatFontPairing.EDITORIAL -> FontFamily.Serif
    }
    val body = FontFamily.SansSerif
    val label = if (pairing == HabitatFontPairing.MONO_ACCENT) FontFamily.Monospace else FontFamily.SansSerif
    return Typography(
        headlineLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp,
            letterSpacing = (-0.25).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = display, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 26.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = label, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = label, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = label, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp,
        ),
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
        config.themeRotationMode == com.habitat.companion.v4.core.domain.model.ThemeRotationMode.PER_TAB
    ) accentSlot else null
    val activeSeedHex = remember(config.customSeedHex, config.presetId) {
        config.customSeedHex?.takeIf {
            com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator.parseHex(it) != null
        } ?: com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator.presetSeedHex(config.presetId)
    }

    val colorScheme = remember(config.presetId, config.baseMode, systemDark, activeSeedHex, config.harmonyStyle, resolvedAccent) {
        HabitatPalette.colorSchemeFor(
            presetId = config.presetId,
            baseMode = config.baseMode,
            systemInDarkTheme = systemDark,
            customSeedHex = activeSeedHex,
            harmonyStyle = config.harmonyStyle,
            accentSlot = resolvedAccent,
        )
    }

    val tokens = remember(config, isDark, isAmoled, activeSeedHex) {
        buildDesignTokens(
            cornerStyle = config.cornerStyle,
            density = config.density,
            fontPairing = config.fontPairing,
            navBarStyle = config.navBarStyle,
            celebrationStyle = config.celebrationStyle,
            pageTransitionStyle = config.pageTransitionStyle,
            iconAnimationsEnabled = config.iconAnimationsEnabled,
            passiveStatusMorphEnabled = config.passiveStatusMorphEnabled,
            activeSeedHex = activeSeedHex,
            harmonyStyle = config.harmonyStyle,
            animatedGradientEnabled = config.animatedGradientEnabled,
            gradientIntensity = config.gradientIntensity,
            smartChromeAutoHide = config.smartChromeAutoHide,
            motionScale = config.motionScale,
            simpleMode = config.simpleMode,
            hapticsEnabled = config.hapticsEnabled,
            isDark = isDark,
            isAmoled = isAmoled,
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

    val typography = remember(config.fontPairing) { buildTypography(config.fontPairing) }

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
