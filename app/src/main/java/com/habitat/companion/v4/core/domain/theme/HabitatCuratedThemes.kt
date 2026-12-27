package com.habitat.companion.v4.core.domain.theme

import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HarmonyStyle

/** Pure-Kotlin curated vibe spec powering the V2 Theme Gallery sheet. */
data class CuratedThemeSpec(
    val id: String,
    val label: String,
    val seedHex: String,
    val secondaryHex: String,
    val harmony: HarmonyStyle,
    val family: String,
    val description: String,
    val tags: Set<String> = emptySet(),
    val suggestedBaseMode: HabitatBaseMode? = null,
    val fontPairing: HabitatFontPairing = HabitatFontPairing.STANDARD,
    val cornerStyle: HabitatCornerStyle = HabitatCornerStyle.BALANCED,
    val density: HabitatDensity = HabitatDensity.COZY,
    val progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    val gradientIntensity: Float = 0.65f,
    val presetId: HabitatPresetId? = null,
)

object HabitatCuratedThemes {
    val galleryFilters: List<String> = listOf("All", "Light", "Dark", "Paper", "AMOLED", "Vibrant", "Editorial")

    val all: List<CuratedThemeSpec> = listOf(
        CuratedThemeSpec("pine_sage", "Pine Sage", "#76B08E", "#527A63", HarmonyStyle.SAGE_V2, "Editorial", "Calm botanical sage & rounded ink", setOf("Dark", "AMOLED", "Editorial"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.STANDARD, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.68f, HabitatPresetId.FOREST_SAGE),
        CuratedThemeSpec("slate_teal", "Slate Teal", "#38BDF8", "#0EA5E9", HarmonyStyle.NEUTRAL, "Tech", "Crisp cool cyan on slate neutrals", setOf("Dark", "Light"), HabitatBaseMode.DARK, HabitatFontPairing.HUMANIST, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.60f, HabitatPresetId.SLATE_TEAL),
        CuratedThemeSpec("ocean_cobalt", "Ocean Cobalt", "#5B8DEF", "#3B6BD6", HarmonyStyle.VIBRANT, "Vibrant", "High-signal cobalt for deep focus", setOf("Dark", "Vibrant", "AMOLED"), HabitatBaseMode.DARK, HabitatFontPairing.SPACE_DISPLAY, HabitatCornerStyle.BALANCED, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.72f, HabitatPresetId.ROYAL_INDIGO),
        CuratedThemeSpec("solar_amber", "Solar Amber", "#F0A842", "#D4882A", HarmonyStyle.EXPRESSIVE, "Editorial", "Warm editorial amber & serif display", setOf("Dark", "Vibrant", "Editorial"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.EDITORIAL, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.75f, HabitatPresetId.WARM_AMBER),
        CuratedThemeSpec("berry_rose", "Berry Rose", "#EC6D98", "#C84B76", HarmonyStyle.EXPRESSIVE, "Vibrant", "Playful rose poster display", setOf("Light", "Vibrant"), HabitatBaseMode.LIGHT, HabitatFontPairing.SPACE_DISPLAY, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.72f),
        CuratedThemeSpec("mono_graphite", "Graphite", "#94A3B8", "#64748B", HarmonyStyle.MONOCHROME, "Paper", "Pure monochrome terminal precision", setOf("Dark", "AMOLED", "Paper"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SLIM_HAIRLINE, 0.30f),
        CuratedThemeSpec("violet_dusk", "Violet Dusk", "#9C7CF2", "#7452D6", HarmonyStyle.EXPRESSIVE, "Vibrant", "Twilight violet with soft aura", setOf("Dark", "Vibrant", "Editorial"), HabitatBaseMode.DARK, HabitatFontPairing.EDITORIAL, HabitatCornerStyle.PILL, HabitatDensity.SPACIOUS, HabitatProgressStyle.GLOW_ENERGY, 0.80f),
        CuratedThemeSpec("cairo_sand", "Cairo Sand", "#D4A373", "#B58355", HarmonyStyle.NEUTRAL, "Paper", "Warm limestone paper & book serif", setOf("Light", "Paper", "Editorial"), HabitatBaseMode.LIGHT, HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.SEGMENTED_TICK, 0.58f),
        CuratedThemeSpec("mint_glass", "Mint Glass", "#34D399", "#059669", HarmonyStyle.VIBRANT, "Vibrant", "Bright emerald glass sheen", setOf("Dark", "Light", "Vibrant"), HabitatBaseMode.DARK, HabitatFontPairing.HUMANIST, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.74f),
        CuratedThemeSpec("ember_crimson", "Ember", "#EF6C6C", "#DC2626", HarmonyStyle.VIBRANT, "Vibrant", "Urgent crimson exam sprint theme", setOf("Dark", "AMOLED", "Vibrant"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.SPACE_DISPLAY, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SEGMENTED_TICK, 0.70f),
        CuratedThemeSpec("nord_ice", "Nord Ice", "#7DD3FC", "#38BDF8", HarmonyStyle.SAGE_V2, "Editorial", "Frosty mono accents & airy ink", setOf("Dark", "Light", "Editorial"), HabitatBaseMode.DARK, HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.SLIM_HAIRLINE, 0.56f),
        CuratedThemeSpec("matcha_olive", "Matcha", "#A3BE8C", "#7C9B63", HarmonyStyle.SAGE_V2, "Paper", "Soft tea-house green & warm serif", setOf("Light", "Paper", "Editorial"), HabitatBaseMode.LIGHT, HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.STEPPED_DOTS, 0.52f),
        CuratedThemeSpec("cyber_lime", "Cyber Lime", "#A3E635", "#65A30D", HarmonyStyle.VIBRANT, "Vibrant", "Razor-sharp lime on AMOLED black", setOf("AMOLED", "Vibrant"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SEGMENTED_TICK, 0.68f),
        CuratedThemeSpec("deep_teal", "Deep Fjord", "#2DD4BF", "#0D9488", HarmonyStyle.SAGE_V2, "Dark", "Deep Nordic water teal glow", setOf("Dark", "AMOLED"), HabitatBaseMode.DARK, HabitatFontPairing.STANDARD, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.GLOW_ENERGY, 0.70f),
        CuratedThemeSpec("copper_clay", "Terracotta", "#E07A5F", "#B8563C", HarmonyStyle.EXPRESSIVE, "Paper", "Earth-baked clay & editorial serif", setOf("Light", "Paper", "Editorial"), HabitatBaseMode.LIGHT, HabitatFontPairing.EDITORIAL, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.66f),
        CuratedThemeSpec("orchid_bloom", "Orchid", "#C084FC", "#9333EA", HarmonyStyle.EXPRESSIVE, "Vibrant", "Luminous orchid with airy spacing", setOf("Dark", "Vibrant"), HabitatBaseMode.DARK, HabitatFontPairing.HUMANIST, HabitatCornerStyle.PILL, HabitatDensity.SPACIOUS, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.78f),
        CuratedThemeSpec("arctic_slate", "Arctic Slate", "#64748B", "#475569", HarmonyStyle.MONOCHROME, "Paper", "Low-glare cool steel minimalism", setOf("Light", "Dark", "Paper"), HabitatBaseMode.DARK, HabitatFontPairing.SPACE_DISPLAY, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SLIM_HAIRLINE, 0.34f),
        CuratedThemeSpec("paper_ink", "Paper & Ink", "#475569", "#1E293B", HarmonyStyle.MONOCHROME, "Paper", "Printed broadsheet ink on paper", setOf("Light", "Paper", "Editorial"), HabitatBaseMode.LIGHT, HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.SHARP, HabitatDensity.SPACIOUS, HabitatProgressStyle.STEPPED_DOTS, 0.22f),
        CuratedThemeSpec("electric_cyan", "Neon Cyan", "#22D3EE", "#0891B2", HarmonyStyle.VIBRANT, "Vibrant", "High-energy cyan on pitch black", setOf("AMOLED", "Vibrant"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.82f),
        CuratedThemeSpec("honey_gold", "Honey Gold", "#FBBF24", "#D97706", HarmonyStyle.VIBRANT, "Vibrant", "Sunlit amber poster typography", setOf("Light", "Vibrant"), HabitatBaseMode.LIGHT, HabitatFontPairing.SPACE_DISPLAY, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.STEPPED_DOTS, 0.70f),
        CuratedThemeSpec("moss_forest", "Moss Grove", "#4ADE80", "#16A34A", HarmonyStyle.SAGE_V2, "Dark", "Vibrant woodland green & soft pills", setOf("Dark", "AMOLED", "Vibrant"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.HUMANIST, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.62f),
        CuratedThemeSpec("rosewood", "Rosewood", "#FB7185", "#BE123C", HarmonyStyle.EXPRESSIVE, "Editorial", "Warm plum-rose literary serif", setOf("Dark", "Editorial", "Vibrant"), HabitatBaseMode.DARK, HabitatFontPairing.EDITORIAL, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.68f),
        CuratedThemeSpec("indigo_night", "Midnight", "#818CF8", "#4F46E5", HarmonyStyle.EXPRESSIVE, "Dark", "Deep starlit indigo with crisp mono", setOf("Dark", "AMOLED"), HabitatBaseMode.AMOLED_DARK, HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.BALANCED, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.76f),
        CuratedThemeSpec("sandstone", "Sandstone", "#C8A986", "#9E7E5D", HarmonyStyle.NEUTRAL, "Paper", "Muted parchment tones & classic serif", setOf("Light", "Paper", "Editorial"), HabitatBaseMode.LIGHT, HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.PILL_SOLID, 0.44f),
    )
}
