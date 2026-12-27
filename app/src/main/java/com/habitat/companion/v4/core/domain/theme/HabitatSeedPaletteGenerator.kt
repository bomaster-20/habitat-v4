package com.habitat.companion.v4.core.domain.theme

import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatCornerStyle
import com.habitat.companion.v4.core.domain.model.HabitatDensity
import com.habitat.companion.v4.core.domain.model.HabitatFontPairing
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
import com.habitat.companion.v4.core.domain.model.HabitatProgressStyle
import com.habitat.companion.v4.core.domain.model.HarmonyStyle
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

/** Pure Kotlin ARGB palette payload (zero android.* or Compose imports). */
data class SeedPaletteArgb(
    val seedArgb: Long,
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val background: Long,
    val surface: Long,
    val surfaceVariant: Long,
    val surfaceHigh: Long,
    val outline: Long,
    val outlineVariant: Long,
    val onSurface: Long,
    val onSurfaceVariant: Long,
    val gradientStart: Long,
    val gradientEnd: Long,
    val primaryContrastRatio: Double,
)

data class CuratedThemeSpec(
    val id: String,
    val label: String,
    val seedHex: String,
    val harmony: HarmonyStyle,
    val family: String,
    val fontPairing: HabitatFontPairing = HabitatFontPairing.STANDARD,
    val cornerStyle: HabitatCornerStyle = HabitatCornerStyle.BALANCED,
    val density: HabitatDensity = HabitatDensity.COZY,
    val progressStyle: HabitatProgressStyle = HabitatProgressStyle.WAVY_EXPRESSIVE,
    val gradientIntensity: Float = 0.65f,
    val presetId: HabitatPresetId? = null,
)

object HabitatSeedPaletteGenerator {
    val DEFAULT_SAGE_V2_HEX: String = "#76B08E"

    /** 24 curated Full-Vibe presets bundling seed, harmony, font, corners, density & progress style. */
    val curatedThemes: List<CuratedThemeSpec> = listOf(
        CuratedThemeSpec("pine_sage", "Pine Sage", "#76B08E", HarmonyStyle.SAGE_V2, "Calm", HabitatFontPairing.STANDARD, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.68f, HabitatPresetId.FOREST_SAGE),
        CuratedThemeSpec("slate_teal", "Slate Teal", "#38BDF8", HarmonyStyle.NEUTRAL, "Tech", HabitatFontPairing.HUMANIST, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.60f, HabitatPresetId.SLATE_TEAL),
        CuratedThemeSpec("ocean_cobalt", "Ocean Cobalt", "#5B8DEF", HarmonyStyle.VIBRANT, "Tech", HabitatFontPairing.CONDENSED_HUD, HabitatCornerStyle.BALANCED, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.72f, HabitatPresetId.ROYAL_INDIGO),
        CuratedThemeSpec("solar_amber", "Solar Amber", "#F0A842", HarmonyStyle.EXPRESSIVE, "Warm", HabitatFontPairing.EDITORIAL, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.75f, HabitatPresetId.WARM_AMBER),
        CuratedThemeSpec("berry_rose", "Berry Rose", "#EC6D98", HarmonyStyle.EXPRESSIVE, "Vibrant", HabitatFontPairing.BOLD_POSTER, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.72f),
        CuratedThemeSpec("mono_graphite", "Graphite", "#94A3B8", HarmonyStyle.MONOCHROME, "Mono", HabitatFontPairing.TECH_TERMINAL, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SLIM_HAIRLINE, 0.25f),
        CuratedThemeSpec("violet_dusk", "Violet Dusk", "#9C7CF2", HarmonyStyle.EXPRESSIVE, "Vibrant", HabitatFontPairing.EDITORIAL, HabitatCornerStyle.PILL, HabitatDensity.SPACIOUS, HabitatProgressStyle.GLOW_ENERGY, 0.80f),
        CuratedThemeSpec("cairo_sand", "Cairo Sand", "#D4A373", HarmonyStyle.NEUTRAL, "Warm", HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.SEGMENTED_TICK, 0.58f),
        CuratedThemeSpec("mint_glass", "Mint Glass", "#34D399", HarmonyStyle.VIBRANT, "Calm", HabitatFontPairing.HUMANIST, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.74f),
        CuratedThemeSpec("ember_crimson", "Ember", "#EF6C6C", HarmonyStyle.VIBRANT, "Warm", HabitatFontPairing.BOLD_POSTER, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SEGMENTED_TICK, 0.70f),
        CuratedThemeSpec("nord_ice", "Nord Ice", "#7DD3FC", HarmonyStyle.SAGE_V2, "Calm", HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.SLIM_HAIRLINE, 0.56f),
        CuratedThemeSpec("matcha_olive", "Matcha", "#A3BE8C", HarmonyStyle.SAGE_V2, "Calm", HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.STEPPED_DOTS, 0.52f),
        CuratedThemeSpec("cyber_lime", "Cyber Lime", "#A3E635", HarmonyStyle.VIBRANT, "Tech", HabitatFontPairing.TECH_TERMINAL, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SEGMENTED_TICK, 0.68f),
        CuratedThemeSpec("deep_teal", "Deep Fjord", "#2DD4BF", HarmonyStyle.SAGE_V2, "Calm", HabitatFontPairing.STANDARD, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.GLOW_ENERGY, 0.70f),
        CuratedThemeSpec("copper_clay", "Terracotta", "#E07A5F", HarmonyStyle.EXPRESSIVE, "Warm", HabitatFontPairing.EDITORIAL, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.66f),
        CuratedThemeSpec("orchid_bloom", "Orchid", "#C084FC", HarmonyStyle.EXPRESSIVE, "Vibrant", HabitatFontPairing.HUMANIST, HabitatCornerStyle.PILL, HabitatDensity.SPACIOUS, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.78f),
        CuratedThemeSpec("arctic_slate", "Arctic Slate", "#64748B", HarmonyStyle.MONOCHROME, "Mono", HabitatFontPairing.CONDENSED_HUD, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.SLIM_HAIRLINE, 0.30f),
        CuratedThemeSpec("paper_ink", "Paper & Ink", "#475569", HarmonyStyle.MONOCHROME, "Mono", HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.SHARP, HabitatDensity.SPACIOUS, HabitatProgressStyle.STEPPED_DOTS, 0.18f),
        CuratedThemeSpec("electric_cyan", "Neon Cyan", "#22D3EE", HarmonyStyle.VIBRANT, "Tech", HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.SHARP, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.82f),
        CuratedThemeSpec("honey_gold", "Honey Gold", "#FBBF24", HarmonyStyle.VIBRANT, "Warm", HabitatFontPairing.BOLD_POSTER, HabitatCornerStyle.PILL, HabitatDensity.COZY, HabitatProgressStyle.STEPPED_DOTS, 0.70f),
        CuratedThemeSpec("moss_forest", "Moss Grove", "#4ADE80", HarmonyStyle.SAGE_V2, "Calm", HabitatFontPairing.HUMANIST, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.PILL_SOLID, 0.62f),
        CuratedThemeSpec("rosewood", "Rosewood", "#FB7185", HarmonyStyle.EXPRESSIVE, "Warm", HabitatFontPairing.EDITORIAL, HabitatCornerStyle.BALANCED, HabitatDensity.COZY, HabitatProgressStyle.WAVY_EXPRESSIVE, 0.68f),
        CuratedThemeSpec("indigo_night", "Midnight", "#818CF8", HarmonyStyle.EXPRESSIVE, "Tech", HabitatFontPairing.MONO_ACCENT, HabitatCornerStyle.BALANCED, HabitatDensity.COMPACT, HabitatProgressStyle.GLOW_ENERGY, 0.76f),
        CuratedThemeSpec("sandstone", "Sandstone", "#C8A986", HarmonyStyle.NEUTRAL, "Mono", HabitatFontPairing.CLASSIC_BOOK, HabitatCornerStyle.BALANCED, HabitatDensity.SPACIOUS, HabitatProgressStyle.PILL_SOLID, 0.44f),
    )

    fun presetSeedHex(presetId: HabitatPresetId): String =
        curatedThemes.firstOrNull { it.presetId == presetId }?.seedHex ?: DEFAULT_SAGE_V2_HEX

    fun parseHex(raw: String): Long? {
        val clean = raw.trim().removePrefix("#").uppercase()
        if (clean.length != 6 && clean.length != 8) return null
        val value = clean.toLongOrNull(16) ?: return null
        return if (clean.length == 6) 0xFF000000L or value else value or 0xFF000000L
    }

    fun formatHex(argb: Long): String =
        "#${(argb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')}"

    fun rerollSeedHex(currentHex: String?, random: Random = Random.Default): String {
        val currentHue = currentHex?.let(::parseHex)?.let(::rgbToHsv)?.get(0) ?: 140f
        val shift = 38f + random.nextFloat() * 240f
        val nextHue = (currentHue + shift) % 360f
        return formatHex(hsvToRgb(nextHue, 0.40f + random.nextFloat() * 0.36f, 0.68f + random.nextFloat() * 0.22f))
    }

    fun generate(
        seedHex: String,
        harmony: HarmonyStyle,
        baseMode: HabitatBaseMode,
        isSystemDark: Boolean,
        highContrastText: Boolean = false,
    ): SeedPaletteArgb {
        val seedArgb = parseHex(seedHex) ?: parseHex(DEFAULT_SAGE_V2_HEX)!!
        val dark = when (baseMode) {
            HabitatBaseMode.LIGHT -> false
            HabitatBaseMode.DARK, HabitatBaseMode.AMOLED_DARK -> true
            HabitatBaseMode.SYSTEM -> isSystemDark
        }
        val amoled = baseMode == HabitatBaseMode.AMOLED_DARK
        val hsv = rgbToHsv(seedArgb)
        val h = hsv[0]
        val baseSat = when (harmony) {
            HarmonyStyle.MONOCHROME -> 0.04f
            HarmonyStyle.NEUTRAL -> min(hsv[1], 0.32f)
            HarmonyStyle.SAGE_V2 -> hsv[1].coerceIn(0.24f, 0.44f)
            HarmonyStyle.VIBRANT -> hsv[1].coerceIn(0.48f, 0.78f)
            HarmonyStyle.EXPRESSIVE -> hsv[1].coerceIn(0.42f, 0.72f)
        }
        val secHue = (h + when (harmony) {
            HarmonyStyle.EXPRESSIVE -> 36f; HarmonyStyle.VIBRANT -> 24f; HarmonyStyle.SAGE_V2 -> 18f; else -> 12f
        }) % 360f
        val tertHue = (h + when (harmony) {
            HarmonyStyle.EXPRESSIVE -> 152f; HarmonyStyle.VIBRANT -> 205f; HarmonyStyle.SAGE_V2 -> 44f
            HarmonyStyle.MONOCHROME -> 0f; HarmonyStyle.NEUTRAL -> 62f
        }) % 360f
        val secSat = if (harmony == HarmonyStyle.MONOCHROME) 0.04f else (baseSat * 0.72f).coerceIn(0.08f, 0.6f)
        val tertSat = if (harmony == HarmonyStyle.MONOCHROME) 0.08f else (baseSat * 0.85f).coerceIn(0.18f, 0.7f)

        val primary = hsvToRgb(h, if (dark) baseSat * 0.92f else min(0.88f, baseSat + 0.14f), if (dark) 0.86f else 0.40f)
        val secondary = hsvToRgb(secHue, secSat, if (dark) 0.78f else 0.44f)
        val tertiary = hsvToRgb(tertHue, tertSat, if (dark) 0.82f else 0.44f)

        val bg = when {
            amoled -> 0xFF000000L
            dark -> hsvToRgb(h, min(baseSat * 0.25f, 0.14f), 0.07f)
            else -> hsvToRgb(h, min(baseSat * 0.10f, 0.05f), 0.97f)
        }
        val surface = when {
            amoled -> 0xFF0A0D0BL
            dark -> hsvToRgb(h, min(baseSat * 0.24f, 0.13f), 0.10f)
            else -> hsvToRgb(h, min(baseSat * 0.08f, 0.04f), 0.99f)
        }
        val surfaceVar = when {
            amoled -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.12f)
            dark -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.14f)
            else -> hsvToRgb(h, min(baseSat * 0.14f, 0.09f), 0.93f)
        }
        val surfaceHigh = when {
            amoled -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.17f)
            dark -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.20f)
            else -> hsvToRgb(h, min(baseSat * 0.18f, 0.11f), 0.89f)
        }
        val outline = if (dark) hsvToRgb(h, min(baseSat * 0.18f, 0.12f), 0.30f) else hsvToRgb(h, min(baseSat * 0.16f, 0.10f), 0.70f)
        val outlineVar = if (dark) hsvToRgb(h, min(baseSat * 0.18f, 0.12f), 0.20f) else hsvToRgb(h, min(baseSat * 0.14f, 0.09f), 0.84f)

        val bodyFloor = if (highContrastText) 7.0 else 4.5
        val variantFloor = if (highContrastText) 4.8 else 3.5

        val rawOnSurface = if (dark) 0xFFF0F4F1L else 0xFF131815L
        val rawOnSurfaceVar = if (dark) 0xFFB2BDB6L else 0xFF435048L
        val onSurface = ensureMinContrast(rawOnSurface, surfaceHigh, bodyFloor)
        val onSurfaceVar = ensureMinContrast(rawOnSurfaceVar, surfaceHigh, variantFloor)

        val primContainer = hsvToRgb(h, min(baseSat * 0.75f, 0.52f), if (dark) 0.24f else 0.88f)
        val secContainer = hsvToRgb(secHue, min(secSat * 0.8f, 0.45f), if (dark) 0.22f else 0.90f)
        val tertContainer = hsvToRgb(tertHue, min(tertSat * 0.75f, 0.48f), if (dark) 0.24f else 0.89f)
        val gradStart = hsvToRgb(h, min(baseSat * 0.78f, 0.62f), if (dark) 0.42f else 0.82f)
        val gradEnd = hsvToRgb(tertHue, min(tertSat * 0.68f, 0.54f), if (dark) 0.30f else 0.88f)

        return SeedPaletteArgb(
            seedArgb = seedArgb,
            primary = primary,
            onPrimary = ensureMinContrast(pickHighContrastInk(primary), primary, bodyFloor),
            primaryContainer = primContainer,
            onPrimaryContainer = ensureMinContrast(pickHighContrastInk(primContainer), primContainer, bodyFloor),
            secondary = secondary,
            onSecondary = ensureMinContrast(pickHighContrastInk(secondary), secondary, bodyFloor),
            secondaryContainer = secContainer,
            onSecondaryContainer = ensureMinContrast(pickHighContrastInk(secContainer), secContainer, bodyFloor),
            tertiary = tertiary,
            onTertiary = ensureMinContrast(pickHighContrastInk(tertiary), tertiary, bodyFloor),
            tertiaryContainer = tertContainer,
            onTertiaryContainer = ensureMinContrast(pickHighContrastInk(tertContainer), tertContainer, bodyFloor),
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVar,
            surfaceHigh = surfaceHigh,
            outline = outline,
            outlineVariant = outlineVar,
            onSurface = ensureMinContrast(onSurface, bg, bodyFloor),
            onSurfaceVariant = ensureMinContrast(onSurfaceVar, bg, variantFloor),
            gradientStart = gradStart,
            gradientEnd = gradEnd,
            primaryContrastRatio = contrastRatio(primary, bg),
        )
    }

    /** Nudges [fgArgb] toward pure white or near-black until WCAG contrast against [bgArgb] >= [minRatio]. */
    fun ensureMinContrast(fgArgb: Long, bgArgb: Long, minRatio: Double): Long {
        if (contrastRatio(fgArgb, bgArgb) >= minRatio) return fgArgb
        val bgLum = relativeLuminance(bgArgb)
        val target = if (bgLum < 0.45) 0xFFFFFFFFL else 0xFF0A0F0CL
        for (step in 1..20) {
            val blended = lerpArgb(fgArgb, target, step / 20f)
            if (contrastRatio(blended, bgArgb) >= minRatio) return blended
        }
        return target
    }

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun lerpArgb(a: Long, b: Long, t: Float): Long {
        val f = t.coerceIn(0f, 1f)
        val ar = (a shr 16) and 0xFFL; val ag = (a shr 8) and 0xFFL; val ab = a and 0xFFL
        val br = (b shr 16) and 0xFFL; val bg = (b shr 8) and 0xFFL; val bb = b and 0xFFL
        val r = (ar + (br - ar) * f).roundToInt().coerceIn(0, 255).toLong()
        val g = (ag + (bg - ag) * f).roundToInt().coerceIn(0, 255).toLong()
        val bl = (ab + (bb - ab) * f).roundToInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or bl
    }

    private fun pickHighContrastInk(bgArgb: Long): Long {
        val darkInk = 0xFF0A0F0CL
        val lightInk = 0xFFF7FAF8L
        return if (contrastRatio(darkInk, bgArgb) >= contrastRatio(lightInk, bgArgb)) darkInk else lightInk
    }

    private fun relativeLuminance(argb: Long): Double {
        fun lin(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = ((argb shr 16) and 0xFFL).toInt()
        val g = ((argb shr 8) and 0xFFL).toInt()
        val b = (argb and 0xFFL).toInt()
        return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    }

    fun rgbToHsv(argb: Long): FloatArray {
        val r = ((argb shr 16) and 0xFFL) / 255f
        val g = ((argb shr 8) and 0xFFL) / 255f
        val b = (argb and 0xFFL) / 255f
        val maxV = max(r, max(g, b)); val minV = min(r, min(g, b)); val delta = maxV - minV
        val h = when {
            delta < 1e-5f -> 0f
            abs(maxV - r) < 1e-5f -> 60f * (((g - b) / delta) % 6f)
            abs(maxV - g) < 1e-5f -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        return floatArrayOf(h, if (maxV < 1e-5f) 0f else delta / maxV, maxV)
    }

    fun hsvToRgb(hDeg: Float, s: Float, v: Float): Long {
        val h = ((hDeg % 360f) + 360f) % 360f
        val sc = s.coerceIn(0f, 1f); val vc = v.coerceIn(0f, 1f)
        val c = vc * sc; val x = c * (1f - abs((h / 60f) % 2f - 1f)); val m = vc - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f); h < 120f -> Triple(x, c, 0f); h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c); h < 300f -> Triple(x, 0f, c); else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }
}
