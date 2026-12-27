package com.habitat.companion.v4.core.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habitat.companion.v4.core.domain.model.BackdropPattern
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.GearGesture
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatNavBarStyle
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HabitatThemeConfig
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import com.habitat.companion.v4.core.domain.model.HeroCardPreset
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import com.habitat.companion.v4.core.domain.model.PageTransitionStyle
import com.habitat.companion.v4.core.domain.model.SeasonalEffectMode
import com.habitat.companion.v4.core.domain.model.StatusClusterMode
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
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
    val heroCardPreset: HeroCardPreset = HeroCardPreset.LIVING_VAULT_ARC,
    val navBarStyle: HabitatNavBarStyle = HabitatNavBarStyle.AUTO_RAIL_PILL,
    val gearOnLeft: Boolean = false,
    val showLedgerTab: Boolean = false,
    val statusClusterMode: StatusClusterMode = StatusClusterMode.CONTRACTIONS,
    val gearGesture: GearGesture = GearGesture.LONG_PRESS_SEARCH,
    val tabGestures: TabGestureMap = TabGestureMap(),
    val cameraDoubleTapFlipEnabled: Boolean = true,
    val cameraDefaultDetent: CameraSnapDetent = CameraSnapDetent.SQUARE_1_1,
    val progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    val taskCelebrationMode: TaskCelebrationMode = TaskCelebrationMode.CARD_PULSE,
    val celebrationStyle: CelebrationStyle = CelebrationStyle.KINETIC_RIBBONS,
    val taskCollapseDelayMs: Int = 600,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    val iconMorphCurve: IconMorphCurve = IconMorphCurve.ELASTIC_EXPRESSIVE,
    val iconMorphSkewStrength: Float = 1.0f,
    val boatTiltStrength: BoatTiltStrength = BoatTiltStrength.WHISPER,
    val passiveStatusMorphEnabled: Boolean = true,
    val activeSeedHex: String = HabitatSeedPaletteGenerator.DEFAULT_SAGE_V2_HEX,
    val harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
    val cornerMeshEnabled: Boolean = true,
    val cornerMeshIntensity: Float = 0.70f,
    val auroraEnabled: Boolean = true,
    val auroraIntensity: Float = 0.55f,
    val auroraSpeed: Float = 1.0f,
    val cardOpacity: Float = 0.92f,
    val seasonalEffectMode: SeasonalEffectMode = SeasonalEffectMode.AUTO_BY_MONTH,
    val seasonalIntensity: Float = 0.55f,
    val smartChromeAutoHide: Boolean = true,
    val autoHideStatusCluster: Boolean = true,
    val autoHideBottomNav: Boolean = true,
    val playfulVibesEnabled: Boolean = true,
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val hapticChannels: HapticChannelConfig = HapticChannelConfig(),
    val isDark: Boolean = true,
    val isAmoled: Boolean = true,
) {
    val animatedGradientEnabled: Boolean get() = cornerMeshEnabled || auroraEnabled
    val gradientIntensity: Float get() = maxOf(if (cornerMeshEnabled) cornerMeshIntensity else 0f, if (auroraEnabled) auroraIntensity else 0f)
    val backdropPattern: BackdropPattern get() = when {
        cornerMeshEnabled && auroraEnabled -> BackdropPattern.BLENDED
        cornerMeshEnabled -> BackdropPattern.RADIAL_ORBS
        auroraEnabled -> BackdropPattern.AURORA_SWEEP
        else -> BackdropPattern.FLAT_CLEAN
    }
}

fun buildDesignTokens(
    config: HabitatThemeConfig,
    activeSeedHex: String,
    isDark: Boolean,
    isAmoled: Boolean,
): HabitatDesignTokens {
    val cardRadius = when (config.cornerStyle) {
        HabitatCornerStyle.SHARP -> 10.dp
        HabitatCornerStyle.BALANCED -> 20.dp
        HabitatCornerStyle.PILL -> 28.dp
    }
    val chipRadius = when (config.cornerStyle) {
        HabitatCornerStyle.SHARP -> 6.dp
        HabitatCornerStyle.BALANCED -> 12.dp
        HabitatCornerStyle.PILL -> 24.dp
    }
    val (pad, cardPad, secGap, itemGap) = when (config.density) {
        HabitatDensity.COMPACT -> listOf(12.dp, 12.dp, 12.dp, 8.dp)
        HabitatDensity.COZY -> listOf(16.dp, 16.dp, 16.dp, 12.dp)
        HabitatDensity.SPACIOUS -> listOf(20.dp, 20.dp, 22.dp, 14.dp)
    }
    return HabitatDesignTokens(
        cardCornerRadius = cardRadius,
        chipCornerRadius = chipRadius,
        pillCornerRadius = if (config.cornerStyle == HabitatCornerStyle.SHARP) 12.dp else 28.dp,
        screenHorizontalPadding = pad,
        cardPadding = cardPad,
        sectionGap = secGap,
        itemGap = itemGap,
        hairlineWidth = 1.dp,
        cornerStyle = config.cornerStyle,
        density = config.density,
        fontPairing = config.fontPairing,
        textScale = config.textScale.coerceIn(0.85f, 1.30f),
        letterSpacingDelta = config.letterSpacingDelta.coerceIn(-0.04f, 0.12f),
        boldHeadings = config.boldHeadings,
        highContrastText = config.highContrastText,
        heroCardPreset = config.heroCardPreset,
        navBarStyle = config.navBarStyle,
        gearOnLeft = config.gearOnLeft,
        showLedgerTab = config.showLedgerTab,
        statusClusterMode = config.statusClusterMode,
        gearGesture = config.gearGesture,
        tabGestures = config.tabGestures,
        cameraDoubleTapFlipEnabled = config.cameraDoubleTapFlipEnabled,
        cameraDefaultDetent = config.cameraDefaultDetent,
        progressStyle = config.progressStyle,
        taskCelebrationMode = config.taskCelebrationMode,
        celebrationStyle = config.celebrationStyle,
        taskCollapseDelayMs = config.taskCollapseDelayMs.coerceIn(0, 1200),
        pageTransitionStyle = config.pageTransitionStyle,
        iconMorphCurve = config.iconMorphCurve,
        iconMorphSkewStrength = config.iconMorphSkewStrength.coerceIn(0f, 1.5f),
        boatTiltStrength = config.boatTiltStrength,
        passiveStatusMorphEnabled = config.passiveStatusMorphEnabled,
        activeSeedHex = activeSeedHex,
        harmonyStyle = config.harmonyStyle,
        cornerMeshEnabled = config.cornerMeshEnabled,
        cornerMeshIntensity = config.cornerMeshIntensity.coerceIn(0f, 1f),
        auroraEnabled = config.auroraEnabled,
        auroraIntensity = config.auroraIntensity.coerceIn(0f, 1f),
        auroraSpeed = config.auroraSpeed.coerceIn(0.25f, 2.0f),
        cardOpacity = config.cardOpacity.coerceIn(0.55f, 1.0f),
        seasonalEffectMode = config.seasonalEffectMode,
        seasonalIntensity = config.seasonalIntensity.coerceIn(0f, 1f),
        smartChromeAutoHide = config.smartChromeAutoHide,
        autoHideStatusCluster = config.autoHideStatusCluster,
        autoHideBottomNav = config.autoHideBottomNav,
        playfulVibesEnabled = config.playfulVibesEnabled,
        motionScale = config.motionScale,
        simpleMode = config.simpleMode,
        hapticsEnabled = config.hapticsEnabled,
        hapticStrength = config.hapticStrength,
        hapticChannels = config.hapticChannels,
        isDark = isDark,
        isAmoled = isAmoled,
    )
}

val LocalHabitatDesignTokens = staticCompositionLocalOf { HabitatDesignTokens() }

val LocalHabitatCardNestingDepth = compositionLocalOf { 0 }

val LocalReducedMotion = staticCompositionLocalOf { false }
