package com.habitat.companion.v4

import com.habitat.companion.v4.core.design.motion.BoatTiltMath
import com.habitat.companion.v4.core.domain.model.BoatTiltStrength
import com.habitat.companion.v4.core.domain.model.HapticChannelConfig
import com.habitat.companion.v4.core.domain.model.HapticStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitatHapticsAndBoatTiltTest {

    @Test
    fun whisperIsSubtleAndDefault() {
        assertEquals(2.2f, BoatTiltStrength.WHISPER.maxDeg, 0.001f)
        assertEquals(0.985f, BoatTiltStrength.WHISPER.sinkScale, 0.001f)
        assertTrue(BoatTiltStrength.WHISPER.maxDeg < BoatTiltStrength.BALANCED.maxDeg)
        assertTrue(BoatTiltStrength.BALANCED.maxDeg < BoatTiltStrength.TILT_HEAVY.maxDeg)
    }

    @Test
    fun boatTiltOffReturnsZeroAndCornersOpposeProperly() {
        assertEquals(0f to 0f, BoatTiltMath.computeTiltDeg(1f, 1f, BoatTiltStrength.OFF))
        val (rotXBottomRight, rotYBottomRight) = BoatTiltMath.computeTiltDeg(1f, 1f, BoatTiltStrength.WHISPER)
        assertEquals(-2.2f, rotXBottomRight, 0.001f)
        assertEquals(2.2f, rotYBottomRight, 0.001f)

        val (rotXClamped, rotYClamped) = BoatTiltMath.computeTiltDeg(-5f, -5f, BoatTiltStrength.TILT_HEAVY)
        assertEquals(5.5f, rotXClamped, 0.001f)
        assertEquals(-5.5f, rotYClamped, 0.001f)
    }

    @Test
    fun hapticChannelsDefaultOnAndStrengthModesComplete() {
        val channels = HapticChannelConfig()
        assertTrue(channels.dialTicks)
        assertTrue(channels.cardTouches)
        assertTrue(channels.taskComplete)
        assertTrue(channels.tabGestures)
        assertTrue(channels.cameraSnaps)
        assertTrue(channels.celebrations)
        assertEquals(
            listOf(HapticStrength.OFF, HapticStrength.LIGHT, HapticStrength.MEDIUM, HapticStrength.HEAVY),
            HapticStrength.entries,
        )
    }
}
