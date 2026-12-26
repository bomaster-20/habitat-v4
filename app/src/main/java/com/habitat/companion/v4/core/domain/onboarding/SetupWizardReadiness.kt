package com.habitat.companion.v4.core.domain.onboarding

enum class SetupNodeId(val label: String, val stepNumber: Int) {
    TASKS_ORG("Tasks.org", 4),
    CAMERA_X("CameraX", 1),
    GEMINI("Gemini", 3),
    BUM_TIME("Bum Time", 5),
    CURBOX("Curbox", 2),
}

enum class SetupNodeStatus(val label: String) {
    READY("Ready"),
    PARTIAL("Partial"),
    NEEDS_ACTION("Setup Needed"),
}

data class SetupNodeState(
    val id: SetupNodeId,
    val status: SetupNodeStatus,
    val summary: String,
)

data class SetupReadinessInput(
    val cameraGranted: Boolean,
    val notificationsGranted: Boolean,
    val curboxInstalled: Boolean,
    val curboxPermissionGranted: Boolean,
    val curboxGroupSelected: Boolean,
    val geminiKeyPresent: Boolean,
    val tasksOrgInstalled: Boolean,
    val tasksOrgReadGranted: Boolean,
    val tasksImportedCount: Int,
)

data class SetupReadinessReport(
    val nodes: List<SetupNodeState>,
    val readyCount: Int,
    val allCoreReady: Boolean,
)

object SetupWizardReadiness {
    fun evaluate(input: SetupReadinessInput): SetupReadinessReport {
        val tasksNode = when {
            input.tasksOrgInstalled && input.tasksOrgReadGranted -> SetupNodeState(
                SetupNodeId.TASKS_ORG,
                SetupNodeStatus.READY,
                "Live Tasks.org bridge authorized (${input.tasksImportedCount} local tasks)",
            )
            input.tasksOrgInstalled || input.tasksImportedCount > 0 -> SetupNodeState(
                SetupNodeId.TASKS_ORG,
                SetupNodeStatus.PARTIAL,
                if (input.tasksOrgInstalled) "Installed — grant read permission or import JSON"
                else "${input.tasksImportedCount} imported/local tasks ready",
            )
            else -> SetupNodeState(
                SetupNodeId.TASKS_ORG,
                SetupNodeStatus.NEEDS_ACTION,
                "Optional: install Tasks.org or import a .json backup",
            )
        }

        val cameraNode = when {
            input.cameraGranted && input.notificationsGranted -> SetupNodeState(
                SetupNodeId.CAMERA_X,
                SetupNodeStatus.READY,
                "Camera & alerts granted",
            )
            input.cameraGranted -> SetupNodeState(
                SetupNodeId.CAMERA_X,
                SetupNodeStatus.PARTIAL,
                "Camera ready — notifications optional",
            )
            else -> SetupNodeState(
                SetupNodeId.CAMERA_X,
                SetupNodeStatus.NEEDS_ACTION,
                "Grant Camera for in-app proof studio",
            )
        }

        val geminiNode = if (input.geminiKeyPresent) {
            SetupNodeState(SetupNodeId.GEMINI, SetupNodeStatus.READY, "API key stored in Keystore vault")
        } else {
            SetupNodeState(SetupNodeId.GEMINI, SetupNodeStatus.NEEDS_ACTION, "Add BYOK Gemini key in Step 3")
        }

        val curboxNode = when {
            input.curboxInstalled && input.curboxPermissionGranted && input.curboxGroupSelected -> SetupNodeState(
                SetupNodeId.CURBOX,
                SetupNodeStatus.READY,
                "Option C linked with Focus Group",
            )
            input.curboxInstalled && input.curboxPermissionGranted -> SetupNodeState(
                SetupNodeId.CURBOX,
                SetupNodeStatus.PARTIAL,
                "Linked — pick default Focus Group",
            )
            input.curboxInstalled -> SetupNodeState(
                SetupNodeId.CURBOX,
                SetupNodeStatus.PARTIAL,
                "Installed — request Option C permission",
            )
            else -> SetupNodeState(
                SetupNodeId.CURBOX,
                SetupNodeStatus.NEEDS_ACTION,
                "Curbox not detected on device",
            )
        }

        val bumTimeReady = input.cameraGranted && input.geminiKeyPresent && curboxNode.status == SetupNodeStatus.READY
        val bumTimeNode = when {
            bumTimeReady -> SetupNodeState(SetupNodeId.BUM_TIME, SetupNodeStatus.READY, "Full earn -> verify -> unlock loop active")
            input.cameraGranted || input.geminiKeyPresent -> SetupNodeState(SetupNodeId.BUM_TIME, SetupNodeStatus.PARTIAL, "Local ledger active; finish Gemini + Curbox")
            else -> SetupNodeState(SetupNodeId.BUM_TIME, SetupNodeStatus.NEEDS_ACTION, "Complete Steps 1-3 to arm the loop")
        }

        val ordered = listOf(tasksNode, cameraNode, geminiNode, bumTimeNode, curboxNode)
        val ready = ordered.count { it.status == SetupNodeStatus.READY }
        val coreReady = cameraNode.status != SetupNodeStatus.NEEDS_ACTION && geminiNode.status == SetupNodeStatus.READY
        return SetupReadinessReport(ordered, ready, coreReady)
    }
}
