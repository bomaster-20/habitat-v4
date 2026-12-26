package com.habitat.companion.v4.core.domain.proof

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin EXIF orientation & JPEG downscale math shared by ProofPhotoStore
 * and JVM unit tests (zero android.* imports).
 */
object ProofRotationHelper {
    // Standard Android/EXIF orientation tag integer constants
    const val EXIF_NORMAL = 1
    const val EXIF_ROTATE_180 = 3
    const val EXIF_ROTATE_90 = 6
    const val EXIF_ROTATE_270 = 8

    fun exifOrientationToDegrees(exifOrientation: Int): Int = when (exifOrientation) {
        EXIF_ROTATE_90 -> 90
        EXIF_ROTATE_180 -> 180
        EXIF_ROTATE_270 -> 270
        else -> 0
    }

    /**
     * Computes target width/height after applying rotation degrees and capping
     * the longest edge to [maxEdgePx] while preserving aspect ratio.
     */
    fun targetScaledDimensions(
        rawWidth: Int,
        rawHeight: Int,
        rotationDegrees: Int,
        maxEdgePx: Int,
    ): Pair<Int, Int> {
        val safeW = rawWidth.coerceAtLeast(1)
        val safeH = rawHeight.coerceAtLeast(1)
        val normDeg = ((rotationDegrees % 360) + 360) % 360
        val uprightW = if (normDeg == 90 || normDeg == 270) safeH else safeW
        val uprightH = if (normDeg == 90 || normDeg == 270) safeW else safeH
        val largest = max(uprightW, uprightH)
        if (maxEdgePx <= 0 || largest <= maxEdgePx) return uprightW to uprightH
        val ratio = maxEdgePx.toFloat() / largest.toFloat()
        return (uprightW * ratio).roundToInt().coerceAtLeast(1) to
            (uprightH * ratio).roundToInt().coerceAtLeast(1)
    }
}
