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
enum class HabitatFontPairing(val label: String) {
    STANDARD("Standard"),
    MONO_ACCENT("Mono Accent"),
    EDITORIAL("Editorial"),
}

@Serializable
enum class HabitatNavBarStyle(val label: String) {
    FLOATING_PILL("Floating pill"),
    DOCKED("Docked"),
}

@Serializable
enum class CelebrationStyle(val label: String) {
    EXPRESSIVE_MASCOT("Mascot burst"),
    ABSTRACT_M3E_BURST("Abstract burst"),
}

@Serializable
data class HabitatThemeConfig(
    val baseMode: HabitatBaseMode = HabitatBaseMode.SYSTEM,
    val colorScope: HabitatColorScope = HabitatColorScope.UNIFIED,
    val presetId: HabitatPresetId = HabitatPresetId.SLATE_TEAL,
    val cornerStyle: HabitatCornerStyle = HabitatCornerStyle.BALANCED,
    val density: HabitatDensity = HabitatDensity.COZY,
    val fontPairing: HabitatFontPairing = HabitatFontPairing.STANDARD,
    val motionScale: Float = 1.0f,
    val simpleMode: Boolean = false,
    val navBarStyle: HabitatNavBarStyle = HabitatNavBarStyle.FLOATING_PILL,
    val celebrationStyle: CelebrationStyle = CelebrationStyle.EXPRESSIVE_MASCOT,
    val hapticsEnabled: Boolean = true,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SHARED_AXIS_DEPTH,
    val iconAnimationsEnabled: Boolean = true,
    val passiveStatusMorphEnabled: Boolean = true,
) {
    companion object {
        val SUPPORTED_MOTION_SCALES: List<Float> = listOf(0f, 0.75f, 1.0f, 1.5f)
    }
}

inline fun <reified T : Enum<T>> safeEnumValueOf(raw: String?, fallback: T): T =
    if (raw == null) fallback else enumValues<T>().firstOrNull { it.name == raw } ?: fallback
