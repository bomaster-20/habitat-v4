package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.CameraProofSnapMath
import com.habitat.companion.v4.core.domain.model.CameraSnapDetent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraProofSnapMathTest {

    @Test
    fun heightsScaleWithinSensibleBounds() {
        assertEquals(180f, CameraProofSnapMath.heightForDetent(CameraSnapDetent.COMPACT, 400f, 800f), 0.1f)
        assertEquals(376f, CameraProofSnapMath.heightForDetent(CameraSnapDetent.SQUARE_1_1, 400f, 800f), 0.1f)
        assertEquals(744f, CameraProofSnapMath.heightForDetent(CameraSnapDetent.FULL, 400f, 800f), 0.1f)
        assertTrue(CameraProofSnapMath.squareHeightDp(200f) >= 280f)
        assertTrue(CameraProofSnapMath.squareHeightDp(1000f) <= 520f)
    }

    @Test
    fun snapDetentHonorsNearestAndVelocityFlick() {
        assertEquals(CameraSnapDetent.COMPACT, CameraProofSnapMath.snapDetent(200f, 0f, 400f, 800f))
        assertEquals(CameraSnapDetent.SQUARE_1_1, CameraProofSnapMath.snapDetent(360f, 0f, 400f, 800f))
        assertEquals(CameraSnapDetent.FULL, CameraProofSnapMath.snapDetent(700f, 0f, 400f, 800f))

        // Strong upward flick from compact should jump to square or full.
        assertEquals(CameraSnapDetent.SQUARE_1_1, CameraProofSnapMath.snapDetent(210f, 1200f, 400f, 800f))
        // Strong downward flick from square should collapse to compact.
        assertEquals(CameraSnapDetent.COMPACT, CameraProofSnapMath.snapDetent(350f, -1500f, 400f, 800f))
    }
}
