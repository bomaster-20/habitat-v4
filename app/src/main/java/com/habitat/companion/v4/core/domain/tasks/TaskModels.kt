package com.habitat.companion.v4.core.domain.tasks

import com.habitat.companion.v4.core.domain.proof.ProofTier
import kotlinx.serialization.Serializable

@Serializable
enum class TaskPriority(val label: String, val sortRank: Int) {
    NONE("None", 0),
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
}

@Serializable
enum class TaskStatus(val label: String) {
    TODO("To do"),
    IN_PROGRESS("Active"),
    DONE("Done"),
}

@Serializable
data class SubtaskItem(
    val id: String,
    val parentTaskId: String,
    val title: String,
    val isDone: Boolean = false,
    val sortOrder: Int = 0,
)

@Serializable
data class TaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val category: String = "General",
    val tags: List<String> = emptyList(),
    val priority: TaskPriority = TaskPriority.NONE,
    val dueEpochMs: Long? = null,
    val hasDueTime: Boolean = false,
    val recurrenceRule: String? = null,
    val suggestedTier: ProofTier = ProofTier.QUICK,
    val isBumFiller: Boolean = false,
    val bumRoast: String? = null,
    val status: TaskStatus = TaskStatus.TODO,
    val subtasks: List<SubtaskItem> = emptyList(),
    val tasksOrgRemoteId: String? = null,
    val linkedProofId: String? = null,
    val isFrog: Boolean = false,
    val aiProofRequired: Boolean = true,
    val sourceList: String = "Local",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Serializable
data class ParsedTaskDump(
    val rawInput: String,
    val title: String,
    val category: String,
    val tags: List<String>,
    val priority: TaskPriority,
    val dueEpochMs: Long?,
    val hasDueTime: Boolean,
    val suggestedTier: ProofTier,
    val subtasks: List<String>,
    val isBumFiller: Boolean,
    val bumRoast: String?,
)

@Serializable
enum class TasksOrgSyncStatus(val label: String) {
    DISABLED("Sync Off"),
    SYNCED("Synced"),
    NOT_INSTALLED("Not Installed"),
    PERMISSION_REQUIRED("Permission Needed"),
    ERROR("Provider Error"),
}

@Serializable
data class TasksOrgProbeReport(
    val status: TasksOrgSyncStatus,
    val packageInstalled: Boolean,
    val resolvedAuthority: String?,
    val readPermissionGranted: Boolean,
    val writePermissionGranted: Boolean,
    val diagnosticMessage: String,
)

@Serializable
data class TasksOrgImportedTask(
    val remoteId: String,
    val title: String,
    val notes: String = "",
    val priority: TaskPriority = TaskPriority.NONE,
    val dueEpochMs: Long? = null,
    val hasDueTime: Boolean = false,
    val completed: Boolean = false,
    val tags: List<String> = emptyList(),
    val sourceList: String = "Tasks.org",
    val category: String = "General",
    val recurrenceRule: String? = null,
)

@Serializable
data class TasksOrgSyncResult(
    val status: TasksOrgSyncStatus,
    val remoteId: String? = null,
    val message: String,
)
