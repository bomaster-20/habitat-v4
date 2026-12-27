package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.model.CelebrationEvent
import com.habitat.companion.v4.core.domain.model.CelebrationPolicy
import com.habitat.companion.v4.core.domain.model.CelebrationStyle
import com.habitat.companion.v4.core.domain.model.CelebrationTier
import com.habitat.companion.v4.core.domain.model.TaskCelebrationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CelebrationTierPolicyTest {

    @Test
    fun simpleTasksStayLocalizedWhileMajorWinsTriggerKineticBurst() {
        assertEquals(CelebrationTier.CARD_PULSE, CelebrationPolicy.tierFor(CelebrationEvent.SIMPLE_TASK))
        assertEquals(CelebrationTier.KINETIC_BURST, CelebrationPolicy.tierFor(CelebrationEvent.PROOF_PASS))
        assertEquals(CelebrationTier.KINETIC_BURST, CelebrationPolicy.tierFor(CelebrationEvent.FOCUS_COMPLETE))
        assertEquals(CelebrationTier.KINETIC_BURST, CelebrationPolicy.tierFor(CelebrationEvent.FROG_COMPLETE))
        assertEquals(CelebrationTier.KINETIC_BURST, CelebrationPolicy.tierFor(CelebrationEvent.MANUAL_PREVIEW_BURST))
    }

    @Test
    fun noFakeMascotCelebrationStylesExist() {
        assertEquals(6, CelebrationStyle.entries.size)
        for (style in CelebrationStyle.entries) {
            assertFalse(style.name.contains("MASCOT", ignoreCase = true))
            assertFalse(style.label.contains("mascot", ignoreCase = true))
        }
        assertEquals(
            listOf(TaskCelebrationMode.CARD_PULSE, TaskCelebrationMode.TOAST_ONLY),
            TaskCelebrationMode.entries,
        )
    }
}
