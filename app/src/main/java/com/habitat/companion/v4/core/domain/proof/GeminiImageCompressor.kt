package com.habitat.companion.v4.core.domain.proof

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Resolution tiers for Gemini proof image uploads.
 * Standard (384px) keeps proof checks cheap (~258 tokens); OCR (768px) preserves small handwriting/text.
 */
enum class GeminiMediaResolution(
    val apiValue: String,
    val maxEdgePx: Int,
    val jpegQuality: Int,
    val estimatedTokens: Int,
    val label: String,
) {
    STANDARD(
        apiValue = "MEDIA_RESOLUTION_LOW",
        maxEdgePx = 384,
        jpegQuality = 80,
        estimatedTokens = 258,
        label = "Standard (384 px)",
    ),
    OCR_HIGH_DETAIL(
        apiValue = "MEDIA_RESOLUTION_MEDIUM",
        maxEdgePx = 768,
        jpegQuality = 85,
        estimatedTokens = 516,
        label = "OCR / Small Text (768 px)",
    ),
    ;

    companion object {
        fun forOcr(ocrHighDetail: Boolean): GeminiMediaResolution =
            if (ocrHighDetail) OCR_HIGH_DETAIL else STANDARD
    }
}

data class CompressionSpec(
    val targetWidth: Int,
    val targetHeight: Int,
    val jpegQuality: Int,
    val mediaResolution: GeminiMediaResolution,
    val didDownscale: Boolean,
)

/**
 * Pure-Kotlin dimension & JPEG quality planner for proof image uploads.
 * Never upscales images smaller than the target edge cap.
 */
object GeminiImageCompressor {
    fun computeSpec(
        rawWidth: Int,
        rawHeight: Int,
        ocrHighDetail: Boolean,
    ): CompressionSpec {
        val tier = GeminiMediaResolution.forOcr(ocrHighDetail)
        val safeW = rawWidth.coerceAtLeast(1)
        val safeH = rawHeight.coerceAtLeast(1)
        val largest = max(safeW, safeH)
        if (largest <= tier.maxEdgePx) {
            return CompressionSpec(
                targetWidth = safeW,
                targetHeight = safeH,
                jpegQuality = tier.jpegQuality,
                mediaResolution = tier,
                didDownscale = false,
            )
        }
        val scale = tier.maxEdgePx.toDouble() / largest.toDouble()
        val outW = (safeW * scale).roundToInt().coerceAtLeast(1)
        val outH = (safeH * scale).roundToInt().coerceAtLeast(1)
        return CompressionSpec(
            targetWidth = outW,
            targetHeight = outH,
            jpegQuality = tier.jpegQuality,
            mediaResolution = tier,
            didDownscale = true,
        )
    }
}
