package com.habitat.companion.v4.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.BackdropPattern
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.theme.HabitatSeedPaletteGenerator

@Immutable
data class HabitatDesignTokens(
    val cardCornerRadius: Dp = 20.dp,
    val chipCornerRadius: Dp = 12.dp,
    val pillCornerRadius: Dp = 28.dp,
    val screenHorizontalPadding: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val sectionGap: Dp = 16.dp,
    val itemGap: Dp = 12.dp,
    val hairlineWidth: Dp = 1.dp,
    val cornerStyle: HabitatCornerStyle = HabitatCornerStyle.BALANCED,
    val density: HabitatDensity = HabitatDensity.COZY,
    val fontPairing: HabitatFontPairing = HabitatFontPairing.STANDARD,
    val textScale: Float = 1.0f,
    val letterSpacingDelta: Float = 0f,
    val boldHeadings: Boolean = false,
    val highContrastText: Boolean = false,
    val navBarStyle: HabitatNavBarStyle = HabitatNavBarStyle.DETACHED_FLOATING_PILL,
    val showLedgerTab: Boolean = false,
    val gearGesture: GearGesture = GearGesture.DOUBLE_TAP_SEARCH,
    val progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    val celebrationStyle: CelebrationStyle = CelebrationStyle.EXPRESSIVE_MASCOT,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    val iconAnimationsEnabled: Boolean = true,
    val passiveStatusMorphEnabled: Boolean = true,
    val activeSeedHex: String = HabitatSeedPaletteGenerator.DEFAULT_SAGE_V2_HEX,
    val harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
    val animatedGradientEnabled: Boolean = true,
    val gradientIntensity: Float = 0.65f,
    val backdropPattern: BackdropPattern = BackdropPattern.RADIAL_ORBS,
    val smartChromeAutoHide: Boolean = true,
    val autoHideStatusCluster: Boolean = true,
    val autoHideBottomNav: Boolean = true,
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val isDark: Boolean = true,
    val isAmoled: Boolean = true,
)

fun buildDesignTokens(
    cornerStyle: HabitatCornerStyle,
    density: HabitatDensity,
    fontPairing: HabitatFontPairing,
    navBarStyle: HabitatNavBarStyle,
    celebrationStyle: CelebrationStyle,
    pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    iconAnimationsEnabled: Boolean = true,
    passiveStatusMorphEnabled: Boolean = true,
    activeSeedHex: String = HabitatSeedPaletteGenerator.DEFAULT_SAGE_V2_HEX,
    harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
    animatedGradientEnabled: Boolean = true,
    gradientIntensity: Float = 0.65f,
    backdropPattern: BackdropPattern = BackdropPattern.RADIAL_ORBS,
    smartChromeAutoHide: Boolean = true,
    autoHideStatusCluster: Boolean = true,
    autoHideBottomNav: Boolean = true,
    showLedgerTab: Boolean = false,
    gearGesture: GearGesture = GearGesture.DOUBLE_TAP_SEARCH,
    progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    textScale: Float = 1.0f,
    letterSpacingDelta: Float = 0f,
    boldHeadings: Boolean = false,
    highContrastText: Boolean = false,
    motionScale: Float,
    simpleMode: Boolean,
    hapticsEnabled: Boolean,
    hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    isDark: Boolean,
    isAmoled: Boolean,
): HabitatDesignTokens {
    val cardRadius = when (cornerStyle) {
        HabitatCornerStyle.SHARP -> 10.dp
        HabitatCornerStyle.BALANCED -> 20.dp
        HabitatCornerStyle.PILL -> 28.dp
    }
    val chipRadius = when (cornerStyle) {
        HabitatCornerStyle.SHARP -> 6.dp
        HabitatCornerStyle.BALANCED -> 12.dp
        HabitatCornerStyle.PILL -> 24.dp
    }
    val (pad, cardPad, secGap, itemGap) = when (density) {
        HabitatDensity.COMPACT -> listOf(12.dp, 12.dp, 12.dp, 8.dp)
        HabitatDensity.COZY -> listOf(16.dp, 16.dp, 16.dp, 12.dp)
        HabitatDensity.SPACIOUS -> listOf(20.dp, 20.dp, 22.dp, 14.dp)
    }
    return HabitatDesignTokens(
        cardCornerRadius = cardRadius,
        chipCornerRadius = chipRadius,
        pillCornerRadius = if (cornerStyle == HabitatCornerStyle.SHARP) 12.dp else 28.dp,
        screenHorizontalPadding = pad,
        cardPadding = cardPad,
        sectionGap = secGap,
        itemGap = itemGap,
        hairlineWidth = 1.dp,
        cornerStyle = cornerStyle,
        density = density,
        fontPairing = fontPairing,
        textScale = textScale.coerceIn(0.85f, 1.30f),
        letterSpacingDelta = letterSpacingDelta.coerceIn(-0.04f, 0.12f),
        boldHeadings = boldHeadings,
        highContrastText = highContrastText,
        navBarStyle = navBarStyle,
        showLedgerTab = showLedgerTab,
        gearGesture = gearGesture,
        progressStyle = progressStyle,
        celebrationStyle = celebrationStyle,
        pageTransitionStyle = pageTransitionStyle,
        iconAnimationsEnabled = iconAnimationsEnabled,
        passiveStatusMorphEnabled = passiveStatusMorphEnabled,
        activeSeedHex = activeSeedHex,
        harmonyStyle = harmonyStyle,
        animatedGradientEnabled = animatedGradientEnabled,
        gradientIntensity = gradientIntensity.coerceIn(0f, 1f),
        backdropPattern = backdropPattern,
        smartChromeAutoHide = smartChromeAutoHide,
        autoHideStatusCluster = autoHideStatusCluster,
        autoHideBottomNav = autoHideBottomNav,
        motionScale = motionScale,
        simpleMode = simpleMode,
        hapticsEnabled = hapticsEnabled,
        hapticStrength = hapticStrength,
        isDark = isDark,
        isAmoled = isAmoled,
    )
}

val LocalHabitatDesignTokens = staticCompositionLocalOf { HabitatDesignTokens() }

val LocalHabitatCardNestingDepth = compositionLocalOf { 0 }

val LocalReducedMotion = staticCompositionLocalOf { false }
