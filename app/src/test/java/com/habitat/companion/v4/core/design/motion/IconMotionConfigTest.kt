package com.habitat.companion.v4.core.design.motion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IconMotionConfigTest {
    @Test
    fun allTenMotionKindsPresent() {
        assertEquals(10, IconMotionKind.entries.size)
    }

    @Test
    fun reducedMotionOrZeroScaleDisablesIcons() {
        assertFalse(IconMotionConfig.isEffectivelyEnabled(globalIconAnimationsEnabled = true, reducedMotion = true, motionScale = 1f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(globalIconAnimationsEnabled = true, reducedMotion = false, motionScale = 0f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(globalIconAnimationsEnabled = false, reducedMotion = false, motionScale = 1f))
        assertTrue(IconMotionConfig.isEffectivelyEnabled(globalIconAnimationsEnabled = true, reducedMotion = false, motionScale = 1f))
    }

    @Test
    fun passiveMorphRequiresBothGlobalAndPassiveToggles() {
        assertFalse(IconMotionConfig.isPassiveEnabled(true, false, false, 1f))
        assertFalse(IconMotionConfig.isPassiveEnabled(false, true, false, 1f))
        assertFalse(IconMotionConfig.isPassiveEnabled(true, true, true, 1f))
        assertTrue(IconMotionConfig.isPassiveEnabled(true, true, false, 1f))
    }
}
