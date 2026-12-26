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
    fun evaluatesAllNeedsActionWhenNothingConfigured() {
        val report = SetupWizardReadiness.evaluate(
            SetupReadinessInput(
                cameraGranted = false,
                notificationsGranted = false,
                curboxInstalled = false,
                curboxPermissionGranted = false,
                curboxGroupSelected = false,
                geminiKeyPresent = false,
                tasksOrgInstalled = false,
                tasksOrgReadGranted = false,
                tasksImportedCount = 0,
            ),
        )
        assertEquals(5, report.nodes.size)
        assertEquals(0, report.readyCount)
        assertFalse(report.allCoreReady)
        assertTrue(report.nodes.all { it.status == SetupNodeStatus.NEEDS_ACTION })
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
                tasksOrgInstalled = true,
                tasksOrgReadGranted = false,
                tasksImportedCount = 3,
            ),
        )
        val byId = report.nodes.associateBy { it.id }
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.CAMERA_X]?.status)
        assertEquals(SetupNodeStatus.READY, byId[SetupNodeId.GEMINI]?.status)
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.CURBOX]?.status)
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.TASKS_ORG]?.status)
        assertEquals(SetupNodeStatus.PARTIAL, byId[SetupNodeId.BUM_TIME]?.status)
        assertEquals(1, report.readyCount)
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
                tasksOrgInstalled = true,
                tasksOrgReadGranted = true,
                tasksImportedCount = 12,
            ),
        )
        assertEquals(5, report.readyCount)
        assertTrue(report.allCoreReady)
        assertTrue(report.nodes.all { it.status == SetupNodeStatus.READY })
    }
}
