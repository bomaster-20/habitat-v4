package com.habitat.companion.v4.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class HabitatBaseMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED_DARK("AMOLED"),
}

@Serializable
enum class HabitatColorScope(val label: String) {
    UNIFIED("Unified"),
    PER_TAB_ACCENT("Per-tab"),
}

@Serializable
enum class HabitatPresetId(val label: String) {
    SLATE_TEAL("Slate Teal"),
    WARM_AMBER("Warm Amber"),
    ROYAL_INDIGO("Royal Indigo"),
    FOREST_SAGE("Forest Sage"),
}

@Serializable
enum class HabitatCornerStyle(val label: String) {
    SHARP("Sharp"),
    BALANCED("Balanced"),
    PILL("Pill"),
}

@Serializable
enum class HabitatDensity(val label: String) {
    COMPACT("Compact"),
    COZY("Cozy"),
    SPACIOUS("Spacious"),
}

@Serializable
enum class HabitatFontPairing(val label: String, val tagline: String) {
    STANDARD("Inter Clean", "Inter sans utility across every screen"),
    EDITORIAL("Newsreader", "Newsreader serif display + Inter body"),
    MONO_ACCENT("JetBrains Accent", "JetBrains Mono labels + Space Grotesk"),
    HUMANIST("Jakarta Sans", "Plus Jakarta Sans warm geometric UI"),
    SPACE_DISPLAY("Space Grotesk", "Expressive geometric display + Inter"),
    CLASSIC_BOOK("Lora Book", "Lora literary serif headlines & copy"),
}

@Serializable
enum class HabitatProgressStyle(val label: String) {
    WAVY_EXPRESSIVE("Wavy"),
    PILL_SOLID("Solid Pill"),
    SEGMENTED_TICK("Segmented"),
    SLIM_HAIRLINE("Hairline"),
    GLOW_ENERGY("Energy Glow"),
    STEPPED_DOTS("Stepped Dots"),
}

@Serializable
enum class HabitatNavBarStyle(val label: String) {
    AUTO_RAIL_PILL("Auto (Rail/Pill)"),
    DETACHED_FLOATING_PILL("Detached pill"),
    FLOATING_PILL("Unified pill"),
    DOCKED("Docked bar"),
    SIDE_RAIL("Left rail"),
}

/** Honest kinetic celebration burst presets (zero fake mascot toggles). */
@Serializable
enum class CelebrationStyle(val label: String) {
    KINETIC_RIBBONS("Kinetic ribbons"),
    ABSTRACT_M3E_BURST("M3E squircles"),
    STARLIGHT_SPARKS("Starlight sparks"),
    GEOMETRIC_SHARDS("Geo shards"),
    HALO_RIPPLE("Halo ripple"),
    RETRO_PIXEL("Retro pixel"),
}

@Serializable
enum class HarmonyStyle(val label: String) {
    NEUTRAL("Neutral"),
    SAGE_V2("Sage V2"),
    VIBRANT("Vibrant"),
    EXPRESSIVE("Expressive"),
    MONOCHROME("Mono"),
}

@Serializable
enum class ThemeRotationMode(val label: String) {
    LOCKED_CUSTOM("Locked"),
    PER_TAB("Tab Vibes"),
    WEEKLY_REROLL("Weekly Reroll"),
    FOLLOW_MODE("Follow Mode"),
}

@Serializable
enum class HapticStrength(val label: String) {
    OFF("Off"),
    LIGHT("Light"),
    MEDIUM("Medium"),
    HEAVY("Heavy"),
}

@Serializable
enum class GearGesture(val label: String) {
    LONG_PRESS_SEARCH("Long-press"),
    DOUBLE_TAP_SEARCH("Double-tap"),
}

@Serializable
enum class BackdropPattern(val label: String) {
    RADIAL_ORBS("Corner Mesh"),
    AURORA_SWEEP("Drifting Aurora"),
    BLENDED("Mesh + Aurora"),
    FLAT_CLEAN("Flat"),
}

@Serializable
data class ThemeVibeSnapshot(
    val id: String,
    val name: String,
    val configJson: String,
)

@Serializable
data class HabitatThemeConfig(
    val baseMode: HabitatBaseMode = HabitatBaseMode.AMOLED_DARK,
    val colorScope: HabitatColorScope = HabitatColorScope.UNIFIED,
    val presetId: HabitatPresetId = HabitatPresetId.FOREST_SAGE,
    val cornerStyle: HabitatCornerStyle = HabitatCornerStyle.BALANCED,
    val density: HabitatDensity = HabitatDensity.COZY,
    val fontPairing: HabitatFontPairing = HabitatFontPairing.STANDARD,
    val textScale: Float = 1.0f,
    val letterSpacingDelta: Float = 0f,
    val boldHeadings: Boolean = false,
    val highContrastText: Boolean = false,
    val customFontPath: String? = null,
    val heroCardPreset: HeroCardPreset = HeroCardPreset.LIVING_VAULT_ARC,
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val iconMorphCurve: IconMorphCurve = IconMorphCurve.ELASTIC_EXPRESSIVE,
    val iconMorphSkewStrength: Float = 1.0f,
    val boatTiltStrength: BoatTiltStrength = BoatTiltStrength.WHISPER,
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
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val hapticChannels: HapticChannelConfig = HapticChannelConfig(),
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    val passiveStatusMorphEnabled: Boolean = true,
    val customSeedHex: String? = null,
    val harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
    val themeLocked: Boolean = false,
    val themeRotationMode: ThemeRotationMode = ThemeRotationMode.LOCKED_CUSTOM,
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
    val vibeSnapshots: List<ThemeVibeSnapshot> = emptyList(),
) {
    // Backward-compatible computed helpers for existing callers.
    val animatedGradientEnabled: Boolean get() = cornerMeshEnabled || auroraEnabled
    val gradientIntensity: Float get() = maxOf(if (cornerMeshEnabled) cornerMeshIntensity else 0f, if (auroraEnabled) auroraIntensity else 0f)
    val backdropPattern: BackdropPattern get() = when {
        cornerMeshEnabled && auroraEnabled -> BackdropPattern.BLENDED
        cornerMeshEnabled -> BackdropPattern.RADIAL_ORBS
        auroraEnabled -> BackdropPattern.AURORA_SWEEP
        else -> BackdropPattern.FLAT_CLEAN
    }

    companion object {
        val SUPPORTED_MOTION_SCALES: List<Float> = listOf(0f, 0.75f, 1.0f, 1.5f)
        val SUPPORTED_DIAL_CAPS: List<Int> = listOf(60, 90, 120)
        val SUPPORTED_TICK_STEPS: List<Int> = listOf(1, 5, 15)
        val SUPPORTED_COLLAPSE_DELAYS: List<Int> = listOf(0, 400, 600, 900)
        const val MAX_VIBE_SNAPSHOTS: Int = 8
    }
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, fallback: T): T =
    if (raw == null) fallback else enumValues<T>().firstOrNull { it.name == raw } ?: fallback
