package com.habitat.companion.v4.core.domain.proof

import org.junit.Assert.assertEquals
import org.junit.Test

class ProofRotationHelperTest {
    @Test
    fun exifOrientationMapsToCorrectDegrees() {
        assertEquals(0, ProofRotationHelper.exifOrientationToDegrees(ProofRotationHelper.EXIF_NORMAL))
        assertEquals(90, ProofRotationHelper.exifOrientationToDegrees(ProofRotationHelper.EXIF_ROTATE_90))
        assertEquals(180, ProofRotationHelper.exifOrientationToDegrees(ProofRotationHelper.EXIF_ROTATE_180))
        assertEquals(270, ProofRotationHelper.exifOrientationToDegrees(ProofRotationHelper.EXIF_ROTATE_270))
        assertEquals(0, ProofRotationHelper.exifOrientationToDegrees(99))
    }

    @Test
    fun rotatedImageSwapsDimensionsAndCapsLongestEdge() {
        val (w, h) = ProofRotationHelper.targetScaledDimensions(
            rawWidth = 4000,
            rawHeight = 2000,
            rotationDegrees = 90,
            maxEdgePx = 1280,
        )
        assertEquals(640, w)
        assertEquals(1280, h)
    }

    @Test
    fun smallerImageIsNotUpscaled() {
        val (w, h) = ProofRotationHelper.targetScaledDimensions(
            rawWidth = 800,
            rawHeight = 600,
            rotationDegrees = 0,
            maxEdgePx = 1280,
        )
        assertEquals(800, w)
        assertEquals(600, h)
    }
}
