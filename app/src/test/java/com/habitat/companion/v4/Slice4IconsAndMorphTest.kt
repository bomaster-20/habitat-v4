package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.motion.BoatTiltMath
import com.habitat.companion.v4.core.design.motion.HabitatActionId
import com.habitat.companion.v4.core.design.motion.HabitatMorphRegistry
import com.habitat.companion.v4.core.design.motion.SettingsGearMorphMath
import com.habitat.companion.v4.core.domain.icon.AppIconSwitchPlanner
import com.habitat.companion.v4.core.domain.icon.HabitatAppIconId
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Slice4IconsAndMorphTest {

    @Test
    fun iconSwitchPlannerAlwaysEnablesTargetFirstAndDisablesOtherEight() {
        assertEquals(9, HabitatAppIconId.entries.size)
        for (target in HabitatAppIconId.entries) {
            val plan = AppIconSwitchPlanner.buildPlan(target)
            assertEquals(9, plan.size)
            assertEquals(target.aliasSimpleName, plan.first().aliasSimpleName)
            assertTrue(plan.first().enable)
            assertTrue(plan.drop(1).all { !it.enable && it.aliasSimpleName != target.aliasSimpleName })
        }
        assertEquals(HabitatAppIconId.H_MATRIX, HabitatAppIconId.fromAliasOrDefault("UNKNOWN"))
    }

    @Test
    fun morphRegistryDefinesEveryPhase1ActionWithA11yLabel() {
        val all = HabitatMorphRegistry.all()
        assertEquals(HabitatActionId.entries.size, all.size)
        for (id in HabitatActionId.entries) {
            val spec = HabitatMorphRegistry.specFor(id)
            assertFalse("Missing a11y label for $id", spec.a11yLabel.isBlank())
            assertTrue("skewStrength out of bounds for $id", spec.skewStrength in 0.5f..1.5f)
        }
    }

    @Test
    fun boatTiltMathNormalizesOffsetAndRespectsOffMode() {
        assertEquals(-1f, BoatTiltMath.normalizeOffset(0f, 400f), 0.001f)
        assertEquals(0f, BoatTiltMath.normalizeOffset(200f, 400f), 0.001f)
        assertEquals(1f, BoatTiltMath.normalizeOffset(400f, 400f), 0.001f)
        assertEquals(0f to 0f, BoatTiltMath.computeTiltDeg(1f, -1f, BoatTiltStrength.OFF))
        val (rx, ry) = BoatTiltMath.computeTiltDeg(1f, 1f, BoatTiltStrength.WHISPER)
        assertTrue(rx < 0f && ry > 0f)
    }

    @Test
    fun settingsGearDualMorphMathHandlesTabSpinAndSearchTransition() {
        assertTrue(SettingsGearMorphMath.tabSpinDegrees(1f, selected = true) > 0f)
        assertTrue(SettingsGearMorphMath.tabSpinDegrees(1f, selected = false) < 0f)
        assertEquals(1f, SettingsGearMorphMath.toothAlpha(0f), 0.001f)
        assertEquals(0f, SettingsGearMorphMath.toothAlpha(1f), 0.001f)
        assertTrue(SettingsGearMorphMath.lensHandleProgress(1f) >= 1f)
    }
}
