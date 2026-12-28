package com.habitat.companion.v4

import com.habitat.companion.v4.core.domain.onboarding.SetupNodeId
import com.habitat.companion.v4.core.domain.onboarding.SetupNodeStatus
import com.habitat.companion.v4.core.domain.onboarding.SetupReadinessInput
import com.habitat.companion.v4.core.domain.onboarding.SetupWizardReadiness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupWizardReadinessTest {

    @Test
    fun evaluatesNeedsActionWhenExternalIntegrationsUnconfigured() {
        val report = SetupWizardReadiness.evaluate(
            SetupReadinessInput(
                cameraGranted = false,
                notificationsGranted = false,
                curboxInstalled = false,
                curboxPermissionGranted = false,
                curboxGroupSelected = false,
                geminiKeyPresent = false,
                tasksImportedCount = 0,
            ),
        )
        val byId = report.nodes.associateBy { it.id }
        assertEquals(5, report.nodes.size)
        assertEquals(1, report.readyCount)
        assertFalse(report.allCoreReady)
        assertEquals(SetupNodeStatus.READY, byId[SetupNodeId.TASKS_LOCAL]?.status)
        assertEquals(SetupNodeStatus.NEEDS_ACTION, byId[SetupNodeId.CAMERA_X]?.status)
        assertEquals(SetupNodeStatus.NEEDS_ACTION, byId[SetupNodeId.GEMINI]?.status)
        assertEquals(SetupNodeStatus.NEEDS_ACTION, byId[SetupNodeId.CURBOX]?.status)
        assertEquals(SetupNodeStatus.NEEDS_ACTION, byId[SetupNodeId.BUM_TIME]?.status)
    }

    @Test
    fun evaluatesPartialStatesCleanly() {
        val report = SetupWizardReadiness.evaluate(
            SetupReadinessInput(
                cameraGranted = true,
                notificationsGranted = false,
                curboxInstalled = true,
                curboxPermissionGranted = true,
                curboxGroupSelected = false,
                geminiKeyPresent = true,
                tasksImportedCount = 3,
            ),
        )
        val byId = report.nodes.associateBy { it.id }
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.CAMERA_X]?.status)
        assertEquals(SetupNodeStatus.READY, byId[SetupNodeId.GEMINI]?.status)
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.CURBOX]?.status)
        assertEquals(SetupNodeStatus.READY, byId[SetupNodeId.TASKS_LOCAL]?.status)
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.BUM_TIME]?.status)
        assertEquals(2, report.readyCount)
        assertTrue(report.allCoreReady)
    }

    @Test
    fun evaluatesAllFiveReadyWhenComplete() {
        val report = SetupWizardReadiness.evaluate(
            SetupReadinessInput(
                cameraGranted = true,
                notificationsGranted = true,
                curboxInstalled = true,
                curboxPermissionGranted = true,
                curboxGroupSelected = true,
                geminiKeyPresent = true,
                tasksImportedCount = 12,
            ),
        )
        assertEquals(5, report.readyCount)
        assertTrue(report.allCoreReady)
        assertTrue(report.nodes.all { it.status == SetupNodeStatus.READY })
    }
}
