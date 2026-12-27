package com.habitat.companion.v4.core.design.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconMotionConfigTest {
    @Test
    fun allElevenMotionKindsPresent() {
        assertEquals(11, IconMotionKind.entries.size)
    }

    @Test
    fun reducedMotionOrZeroScaleDisablesIcons() {
        assertFalse(IconMotionConfig.isEffectivelyEnabled(reducedMotion = true, motionScale = 1f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(reducedMotion = false, motionScale = 0f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(reducedMotion = false, motionScale = 1f, localEnabled = false))
        assertTrue(IconMotionConfig.isEffectivelyEnabled(reducedMotion = false, motionScale = 1f))
    }

    @Test
    fun passiveMorphRequiresPassiveToggleAndActiveMotion() {
        assertFalse(IconMotionConfig.isPassiveEnabled(false, false, 1f))
        assertFalse(IconMotionConfig.isPassiveEnabled(true, true, 1f))
        assertFalse(IconMotionConfig.isPassiveEnabled(true, false, 0f))
        assertTrue(IconMotionConfig.isPassiveEnabled(true, false, 1f))
    }

    @Test
    fun skewStrengthClampsAndScalesDeterministically() {
        assertEquals(0f, IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 0f), 0.001f)
        val normal = IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 1f)
        val maxClamped = IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 9f)
        assertEquals(normal * 1.5f, maxClamped, 0.01f)
        assertTrue(IconMotionConfig.navPopScale(0.22f) < 0.90f)
        assertTrue(IconMotionConfig.navPopScale(0.62f) > 1.08f)
        assertEquals(1.0f, IconMotionConfig.navPopScale(1.0f), 0.001f)
    }
}
