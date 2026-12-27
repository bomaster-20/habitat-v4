package com.habitat.companion.v4.core.design.expressive

import android.graphics.Matrix
import android.graphics.Path
import androidx.compose.ui.graphics.asComposePath
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import androidx.compose.ui.graphics.Path as ComposePath

/** Named liquid polygon presets precomputed outside `onDraw`. */
enum class HabitatMorphShapeKind {
    PILL_CIRCLE,
    SOFT_SQUIRCLE,
    COOKIE_7,
    SUNBURST_8,
}

/**
 * Pure Kotlin escalation helper for multi-tap Studio & Easter-egg controls (`×1..×10`).
 * Never cheats economy; drives visual pulse strength & haptic intensity.
 */
object HabitatMultiTapEscalator {
    fun nextCount(current: Int, lastTapMs: Long, nowMs: Long, resetWindowMs: Long = 1_400L): Int =
        if (nowMs - lastTapMs <= resetWindowMs) (current + 1).coerceAtMost(10) else 1

    fun labelFor(count: Int): String = when {
        count <= 1 -> "Feel & Test"
        count < 5 -> "Feel & Test ×$count"
        count < 10 -> "Charged ×$count"
        else -> "MAX ×10!"
    }

    fun scaleBoost(count: Int): Float = 1f + (count.coerceIn(1, 10) - 1) * 0.015f
    fun shouldBurst(count: Int): Boolean = count == 5 || count == 10
}

/**
 * Precomputed `androidx.graphics.shapes.Morph` cache keyed strictly by shape pair + viewport size.
 * Zero `RoundedPolygon(` or `Morph(` allocations occur inside `onDraw` frames.
 */
class ShapeMorphCache {
    private val polygons = mutableMapOf<HabitatMorphShapeKind, RoundedPolygon>()
    private val morphs = mutableMapOf<Pair<HabitatMorphShapeKind, HabitatMorphShapeKind>, Morph>()
    private val androidPath = Path()
    private val matrix = Matrix()

    fun polygon(kind: HabitatMorphShapeKind): RoundedPolygon = polygons.getOrPut(kind) {
        when (kind) {
            HabitatMorphShapeKind.PILL_CIRCLE -> RoundedPolygon.circle(numVertices = 12)
            HabitatMorphShapeKind.SOFT_SQUIRCLE -> RoundedPolygon(
                numVertices = 4,
                rounding = CornerRounding(radius = 0.42f, smoothing = 0.65f),
            )
            HabitatMorphShapeKind.COOKIE_7 -> RoundedPolygon.star(
                numVerticesPerRadius = 7,
                innerRadius = 0.80f,
                rounding = CornerRounding(radius = 0.28f),
            )
            HabitatMorphShapeKind.SUNBURST_8 -> RoundedPolygon.star(
                numVerticesPerRadius = 8,
                innerRadius = 0.72f,
                rounding = CornerRounding(radius = 0.22f),
            )
        }
    }

    fun morph(from: HabitatMorphShapeKind, to: HabitatMorphShapeKind): Morph =
        morphs.getOrPut(from to to) { Morph(polygon(from), polygon(to)) }

    /** Updates and returns a reused Compose [ComposePath] fitted cleanly inside `(width, height)`. */
    fun toFittedPath(
        from: HabitatMorphShapeKind,
        to: HabitatMorphShapeKind,
        progress: Float,
        width: Float,
        height: Float,
    ): ComposePath {
        val m = morph(from, to)
        androidPath.rewind()
        m.toPath(progress.coerceIn(0f, 1f), androidPath)
        val halfW = width * 0.46f
        val halfH = height * 0.46f
        matrix.reset()
        matrix.setScale(halfW, halfH)
        matrix.postTranslate(width * 0.5f, height * 0.5f)
        androidPath.transform(matrix)
        return androidPath.asComposePath()
    }
}
