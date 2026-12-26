package com.habitat.companion.v4.core.domain.theme

import com.habitat.companion.v4.core.domain.model.HabitatBaseMode
import com.habitat.companion.v4.core.domain.model.HabitatPresetId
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
    val presetId: HabitatPresetId? = null,
)

object HabitatSeedPaletteGenerator {
    val DEFAULT_SAGE_V2_HEX: String = "#76B08E"

    val curatedThemes: List<CuratedThemeSpec> = listOf(
        CuratedThemeSpec("pine_sage", "Pine Sage", "#76B08E", HarmonyStyle.SAGE_V2, HabitatPresetId.FOREST_SAGE),
        CuratedThemeSpec("slate_teal", "Slate Teal", "#38BDF8", HarmonyStyle.NEUTRAL, HabitatPresetId.SLATE_TEAL),
        CuratedThemeSpec("ocean_cobalt", "Ocean Cobalt", "#5B8DEF", HarmonyStyle.VIBRANT, HabitatPresetId.ROYAL_INDIGO),
        CuratedThemeSpec("solar_amber", "Solar Amber", "#F0A842", HarmonyStyle.EXPRESSIVE, HabitatPresetId.WARM_AMBER),
        CuratedThemeSpec("berry_rose", "Berry Rose", "#EC6D98", HarmonyStyle.EXPRESSIVE),
        CuratedThemeSpec("mono_graphite", "Graphite", "#94A3B8", HarmonyStyle.MONOCHROME),
        CuratedThemeSpec("midnight_violet", "Violet Dusk", "#9C7CF2", HarmonyStyle.EXPRESSIVE),
        CuratedThemeSpec("cairo_sand", "Cairo Sand", "#D4A373", HarmonyStyle.NEUTRAL),
        CuratedThemeSpec("emerald_mint", "Mint Glass", "#34D399", HarmonyStyle.VIBRANT),
        CuratedThemeSpec("crimson_ember", "Ember", "#EF6C6C", HarmonyStyle.VIBRANT),
        CuratedThemeSpec("nord_ice", "Nord Ice", "#7DD3FC", HarmonyStyle.SAGE_V2),
        CuratedThemeSpec("matcha_olive", "Matcha", "#A3BE8C", HarmonyStyle.SAGE_V2),
    )

    fun presetSeedHex(presetId: HabitatPresetId): String =
        curatedThemes.firstOrNull { it.presetId == presetId }?.seedHex ?: DEFAULT_SAGE_V2_HEX

    fun parseHex(raw: String): Long? {
        val clean = raw.trim().removePrefix("#").uppercase()
        if (clean.length != 6 && clean.length != 8) return null
        val value = clean.toLongOrNull(16) ?: return null
        return if (clean.length == 6) 0xFF000000L or value else value or 0xFF000000L
    }

    fun formatHex(argb: Long): String {
        val rgb = (argb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
        return "#$rgb"
    }

    fun rerollSeedHex(currentHex: String?, random: Random = Random.Default): String {
        val currentHue = currentHex?.let(::parseHex)?.let(::rgbToHsv)?.get(0) ?: 140f
        val shift = 38f + random.nextFloat() * 240f
        val nextHue = (currentHue + shift) % 360f
        val sat = 0.36f + random.nextFloat() * 0.38f
        val v = 0.68f + random.nextFloat() * 0.22f
        return formatHex(hsvToRgb(nextHue, sat, v))
    }

    fun generate(
        seedHex: String,
        harmony: HarmonyStyle,
        baseMode: HabitatBaseMode,
        isSystemDark: Boolean,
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
        val secHue = when (harmony) {
            HarmonyStyle.EXPRESSIVE -> (h + 36f) % 360f
            HarmonyStyle.VIBRANT -> (h + 24f) % 360f
            HarmonyStyle.SAGE_V2 -> (h + 18f) % 360f
            else -> (h + 12f) % 360f
        }
        val tertHue = when (harmony) {
            HarmonyStyle.EXPRESSIVE -> (h + 152f) % 360f
            HarmonyStyle.VIBRANT -> (h + 205f) % 360f
            HarmonyStyle.SAGE_V2 -> (h + 44f) % 360f
            HarmonyStyle.MONOCHROME -> h
            HarmonyStyle.NEUTRAL -> (h + 62f) % 360f
        }
        val secSat = if (harmony == HarmonyStyle.MONOCHROME) 0.04f else (baseSat * 0.72f).coerceIn(0.08f, 0.6f)
        val tertSat = if (harmony == HarmonyStyle.MONOCHROME) 0.08f else (baseSat * 0.85f).coerceIn(0.18f, 0.7f)

        val primary = hsvToRgb(h, if (dark) baseSat * 0.92f else min(0.88f, baseSat + 0.14f), if (dark) 0.86f else 0.42f)
        val secondary = hsvToRgb(secHue, secSat, if (dark) 0.76f else 0.46f)
        val tertiary = hsvToRgb(tertHue, tertSat, if (dark) 0.80f else 0.48f)

        val bg = when {
            amoled -> 0xFF000000L
            dark -> hsvToRgb(h, min(baseSat * 0.25f, 0.14f), 0.07f)
            else -> hsvToRgb(h, min(baseSat * 0.10f, 0.05f), 0.97f)
        }
        val surface = when {
            amoled -> 0xFF090B0AL
            dark -> hsvToRgb(h, min(baseSat * 0.24f, 0.13f), 0.10f)
            else -> hsvToRgb(h, min(baseSat * 0.08f, 0.04f), 0.99f)
        }
        val surfaceVar = when {
            amoled -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.11f)
            dark -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.14f)
            else -> hsvToRgb(h, min(baseSat * 0.14f, 0.09f), 0.93f)
        }
        val surfaceHigh = when {
            amoled -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.16f)
            dark -> hsvToRgb(h, min(baseSat * 0.22f, 0.14f), 0.19f)
            else -> hsvToRgb(h, min(baseSat * 0.18f, 0.11f), 0.89f)
        }
        val outline = if (dark) hsvToRgb(h, min(baseSat * 0.18f, 0.12f), 0.28f) else hsvToRgb(h, min(baseSat * 0.16f, 0.10f), 0.72f)
        val outlineVar = if (dark) hsvToRgb(h, min(baseSat * 0.18f, 0.12f), 0.18f) else hsvToRgb(h, min(baseSat * 0.14f, 0.09f), 0.85f)
        val onSurface = if (dark) 0xFFECEFECL else 0xFF131815L
        val onSurfaceVar = if (dark) 0xFFA6B0AAL else 0xFF4A564FL

        val primContainer = hsvToRgb(h, min(baseSat * 0.75f, 0.52f), if (dark) 0.24f else 0.88f)
        val secContainer = hsvToRgb(secHue, min(secSat * 0.8f, 0.45f), if (dark) 0.22f else 0.90f)
        val tertContainer = hsvToRgb(tertHue, min(tertSat * 0.75f, 0.48f), if (dark) 0.24f else 0.89f)

        val gradStart = hsvToRgb(h, min(baseSat * 0.65f, 0.45f), if (dark) 0.30f else 0.84f)
        val gradEnd = hsvToRgb(tertHue, min(tertSat * 0.55f, 0.38f), if (dark) 0.22f else 0.90f)

        val onPrimary = pickHighContrastInk(primary)
        val onSecondary = pickHighContrastInk(secondary)
        val onTertiary = pickHighContrastInk(tertiary)
        return SeedPaletteArgb(
            seedArgb = seedArgb,
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primContainer,
            onPrimaryContainer = pickHighContrastInk(primContainer),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secContainer,
            onSecondaryContainer = pickHighContrastInk(secContainer),
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertContainer,
            onTertiaryContainer = pickHighContrastInk(tertContainer),
            background = bg,
            surface = surface,
            surfaceVariant = surfaceVar,
            surfaceHigh = surfaceHigh,
            outline = outline,
            outlineVariant = outlineVar,
            onSurface = onSurface,
            onSurfaceVariant = onSurfaceVar,
            gradientStart = gradStart,
            gradientEnd = gradEnd,
            primaryContrastRatio = contrastRatio(primary, bg),
        )
    }

    fun contrastRatio(fgArgb: Long, bgArgb: Long): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val light = max(l1, l2)
        val dark = min(l1, l2)
        return (light + 0.05) / (dark + 0.05)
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
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val delta = maxV - minV
        val h = when {
            delta < 1e-5f -> 0f
            abs(maxV - r) < 1e-5f -> 60f * (((g - b) / delta) % 6f)
            abs(maxV - g) < 1e-5f -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (maxV < 1e-5f) 0f else delta / maxV
        return floatArrayOf(h, s, maxV)
    }

    fun hsvToRgb(hDeg: Float, s: Float, v: Float): Long {
        val h = ((hDeg % 360f) + 360f) % 360f
        val sc = s.coerceIn(0f, 1f)
        val vc = v.coerceIn(0f, 1f)
        val c = vc * sc
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = vc - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255).toLong()
        return 0xFF000000L or (r shl 16) or (g shl 8) or b
    }
}
