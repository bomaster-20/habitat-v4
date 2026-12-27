package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.motion.IconMotionConfig
import com.habitat.companion.v4.core.design.motion.IconMotionKind
import com.habitat.companion.v4.core.domain.model.IconMorphCurve
import com.habitat.companion.v4.core.domain.model.TabGestureAction
import com.habitat.companion.v4.core.domain.model.TabGestureMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitatIconMorphAndTabGestureTest {

    @Test
    fun iconMorphIsPermanentlyEnabledExceptReducedMotionOrZeroScale() {
        assertTrue(IconMotionConfig.isEffectivelyEnabled(reducedMotion = false, motionScale = 1.0f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(reducedMotion = true, motionScale = 1.0f))
        assertFalse(IconMotionConfig.isEffectivelyEnabled(reducedMotion = false, motionScale = 0f))
    }

    @Test
    fun skewDegreesClampAndScaleWithStrength() {
        assertEquals(0f, IconMotionConfig.clampSkewStrength(-2f), 0.001f)
        assertEquals(IconMotionConfig.MAX_SKEW_STRENGTH, IconMotionConfig.clampSkewStrength(5f), 0.001f)
        assertEquals(0f, IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 0f), 0.001f)

        val base = IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 1.0f)
        val max = IconMotionConfig.computeSkewDegrees(IconMotionKind.NAV_TAB_POP, 0.25f, 1.5f)
        assertTrue(kotlin.math.abs(base) > 0f)
        assertEquals(base * 1.5f, max, 0.01f)
    }

    @Test
    fun morphCurvesAndNavPopScaleCurveAreValid() {
        assertEquals(3, IconMorphCurve.entries.size)
        assertEquals(1.0f, IconMotionConfig.navPopScale(0f), 0.01f)
        assertEquals(0.84f, IconMotionConfig.navPopScale(0.22f), 0.01f)
        assertEquals(1.12f, IconMotionConfig.navPopScale(0.62f), 0.01f)
        assertEquals(1.0f, IconMotionConfig.navPopScale(1f), 0.01f)
    }

    @Test
    fun settingsTabGesturesStayLockedToRootAndSearchMorph() {
        val map = TabGestureMap(
            homeDoubleTap = TabGestureAction.VOICE_YAP,
            homeLongPress = TabGestureAction.CAMERA_1_1,
            tasksDoubleTap = TabGestureAction.FOCUS_DIAL,
            tasksLongPress = TabGestureAction.PROOF_VAULT,
            proofsDoubleTap = TabGestureAction.USE_BUM_TIME,
            proofsLongPress = TabGestureAction.JUMP_TO_FROG,
        )
        assertEquals(TabGestureAction.VOICE_YAP, map.doubleTapFor("home"))
        assertEquals(TabGestureAction.CAMERA_1_1, map.longPressFor("home"))
        assertEquals(TabGestureAction.FOCUS_DIAL, map.doubleTapFor("tasks"))
        assertEquals(TabGestureAction.PROOF_VAULT, map.longPressFor("tasks"))
        assertEquals(TabGestureAction.USE_BUM_TIME, map.doubleTapFor("proofs"))
        assertEquals(TabGestureAction.JUMP_TO_FROG, map.longPressFor("proofs"))
        assertEquals(TabGestureAction.SETTINGS_ROOT, map.doubleTapFor("settings"))
        assertEquals(TabGestureAction.GLOBAL_SEARCH, map.longPressFor("settings"))
        assertEquals(TabGestureAction.NONE, map.doubleTapFor("unknown"))
    }
}
