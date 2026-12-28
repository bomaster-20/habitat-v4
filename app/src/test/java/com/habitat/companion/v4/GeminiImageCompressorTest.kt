package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.proof.GeminiImageCompressor
import com.habitat.companion.v4.core.domain.proof.GeminiMediaResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiImageCompressorTest {
    @Test
    fun downscalesLandscapePhotoToStandard384AndPreservesAspectRatio() {
        val spec = GeminiImageCompressor.computeSpec(rawWidth = 4000, rawHeight = 3000, ocrHighDetail = false)
        assertTrue(spec.didDownscale)
        assertEquals(384, spec.targetWidth)
        assertEquals(288, spec.targetHeight)
        assertEquals(80, spec.jpegQuality)
        assertEquals(GeminiMediaResolution.STANDARD, spec.mediaResolution)
        assertEquals("MEDIA_RESOLUTION_LOW", spec.mediaResolution.apiValue)
        assertEquals(258, spec.mediaResolution.estimatedTokens)
    }

    @Test
    fun downscalesPortraitPhotoToOcr768AndPreservesAspectRatio() {
        val spec = GeminiImageCompressor.computeSpec(rawWidth = 1500, rawHeight = 3000, ocrHighDetail = true)
        assertTrue(spec.didDownscale)
        assertEquals(384, spec.targetWidth)
        assertEquals(768, spec.targetHeight)
        assertEquals(85, spec.jpegQuality)
        assertEquals(GeminiMediaResolution.OCR_HIGH_DETAIL, spec.mediaResolution)
        assertEquals("MEDIA_RESOLUTION_MEDIUM", spec.mediaResolution.apiValue)
        assertEquals(516, spec.mediaResolution.estimatedTokens)
    }

    @Test
    fun neverUpscalesImagesSmallerThanTierCap() {
        val std = GeminiImageCompressor.computeSpec(rawWidth = 300, rawHeight = 200, ocrHighDetail = false)
        assertFalse(std.didDownscale)
        assertEquals(300, std.targetWidth)
        assertEquals(200, std.targetHeight)

        val ocr = GeminiImageCompressor.computeSpec(rawWidth = 640, rawHeight = 480, ocrHighDetail = true)
        assertFalse(ocr.didDownscale)
        assertEquals(640, ocr.targetWidth)
        assertEquals(480, ocr.targetHeight)
    }

    @Test
    fun clampsZeroOrNegativeInputsSafely() {
        val spec = GeminiImageCompressor.computeSpec(rawWidth = 0, rawHeight = -10, ocrHighDetail = false)
        assertFalse(spec.didDownscale)
        assertEquals(1, spec.targetWidth)
        assertEquals(1, spec.targetHeight)
    }
}
