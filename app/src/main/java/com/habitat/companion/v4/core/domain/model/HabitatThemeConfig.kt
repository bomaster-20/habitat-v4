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
    STANDARD("Standard", "Crisp sans-serif utility"),
    EDITORIAL("Editorial", "Serif headlines, clean sans body"),
    MONO_ACCENT("Mono Accent", "Technical mono display & labels"),
    HUMANIST("Humanist", "Warm medium-weight sans"),
    CONDENSED_HUD("HUD Tight", "Compact high-signal dashboard"),
    CLASSIC_BOOK("Book Serif", "Serif headlines and reading copy"),
    TECH_TERMINAL("Terminal", "Full monospace focus mode"),
    BOLD_POSTER("Poster", "Heavy display, crisp body"),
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
    DETACHED_FLOATING_PILL("Detached pill"),
    FLOATING_PILL("Floating pill"),
    DOCKED("Docked"),
    SIDE_RAIL("Side rail"),
}

@Serializable
enum class CelebrationStyle(val label: String) {
    EXPRESSIVE_MASCOT("Mascot burst"),
    ABSTRACT_M3E_BURST("Abstract burst"),
    STARLIGHT_SPARKS("Starlight sparks"),
    GEOMETRIC_SHARDS("Geo shards"),
    HALO_RIPPLE("Halo ripple"),
    INK_SPLAT("Ink splat"),
    RETRO_PIXEL("Retro pixel"),
    SUBTLE_CHECK_GLOW("Subtle glow"),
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
    PER_TAB("Per-tab"),
    WEEKLY_REROLL("Weekly"),
    BOSS_LINKED("Boss (soon)"),
}

@Serializable
enum class HapticStrength(val label: String) {
    OFF("Off"),
    SOFT("Soft"),
    MEDIUM("Medium"),
    CRISP("Crisp"),
}

@Serializable
enum class GearGesture(val label: String) {
    DOUBLE_TAP_SEARCH("Double-tap"),
    LONG_PRESS_SEARCH("Long-press"),
}

@Serializable
enum class BackdropPattern(val label: String) {
    RADIAL_ORBS("Orbs"),
    AURORA_SWEEP("Aurora"),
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
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val navBarStyle: HabitatNavBarStyle = HabitatNavBarStyle.DETACHED_FLOATING_PILL,
    val showLedgerTab: Boolean = false,
    val gearGesture: GearGesture = GearGesture.DOUBLE_TAP_SEARCH,
    val progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    val celebrationStyle: CelebrationStyle = CelebrationStyle.EXPRESSIVE_MASCOT,
    val hapticsEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    val iconAnimationsEnabled: Boolean = true,
    val passiveStatusMorphEnabled: Boolean = true,
    val customSeedHex: String? = null,
    val harmonyStyle: HarmonyStyle = HarmonyStyle.SAGE_V2,
    val themeLocked: Boolean = false,
    val themeRotationMode: ThemeRotationMode = ThemeRotationMode.LOCKED_CUSTOM,
    val animatedGradientEnabled: Boolean = true,
    val gradientIntensity: Float = 0.65f,
    val backdropPattern: BackdropPattern = BackdropPattern.RADIAL_ORBS,
    val smartChromeAutoHide: Boolean = true,
    val autoHideStatusCluster: Boolean = true,
    val autoHideBottomNav: Boolean = true,
    val vibeSnapshots: List<ThemeVibeSnapshot> = emptyList(),
) {
    companion object {
        val SUPPORTED_MOTION_SCALES: List<Float> = listOf(0f, 0.75f, 1.0f, 1.5f)
        val SUPPORTED_DIAL_CAPS: List<Int> = listOf(60, 90, 120)
        val SUPPORTED_TICK_STEPS: List<Int> = listOf(1, 5, 15)
        const val MAX_VIBE_SNAPSHOTS: Int = 8
    }
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, fallback: T): T =
    if (raw == null) fallback else enumValues<T>().firstOrNull { it.name == raw } ?: fallback
