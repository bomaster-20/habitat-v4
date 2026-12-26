package com.habitat.companion.v4.core.data.db.tasks

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.habitat.companion.v4.core.domain.model.safeEnumValueOf
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.tasks.SubtaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val category: String,
    val tagsCsv: String,
    val priority: String,
    val dueEpochMs: Long?,
    val hasDueTime: Boolean,
    val recurrenceRule: String?,
    val suggestedTier: String,
    val isBumFiller: Boolean,
    val bumRoast: String?,
    val status: String,
    val tasksOrgRemoteId: String?,
    val linkedProofId: String?,
    val isFrog: Boolean = false,
    val aiProofRequired: Boolean = true,
    val sourceList: String = "Local",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(subtasks: List<SubtaskItem>): TaskItem = TaskItem(
        id = id,
        title = title,
        notes = notes,
        category = category,
        tags = tagsCsv.split(',').map(String::trim).filter(String::isNotEmpty),
        priority = safeEnumValueOf(priority, TaskPriority.NONE),
        dueEpochMs = dueEpochMs,
        hasDueTime = hasDueTime,
        recurrenceRule = recurrenceRule,
        suggestedTier = safeEnumValueOf(suggestedTier, ProofTier.QUICK),
        isBumFiller = isBumFiller,
        bumRoast = bumRoast,
        status = safeEnumValueOf(status, TaskStatus.TODO),
        subtasks = subtasks.sortedBy(SubtaskItem::sortOrder),
        tasksOrgRemoteId = tasksOrgRemoteId,
        linkedProofId = linkedProofId,
        isFrog = isFrog,
        aiProofRequired = aiProofRequired,
        sourceList = sourceList.ifBlank { "Local" },
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
    )

    companion object {
        fun fromDomain(item: TaskItem): TaskEntity = TaskEntity(
            id = item.id,
            title = item.title,
            notes = item.notes,
            category = item.category,
            tagsCsv = item.tags.joinToString(","),
            priority = item.priority.name,
            dueEpochMs = item.dueEpochMs,
            hasDueTime = item.hasDueTime,
            recurrenceRule = item.recurrenceRule,
            suggestedTier = item.suggestedTier.name,
            isBumFiller = item.isBumFiller,
            bumRoast = item.bumRoast,
            status = item.status.name,
            tasksOrgRemoteId = item.tasksOrgRemoteId,
            linkedProofId = item.linkedProofId,
            isFrog = item.isFrog,
            aiProofRequired = item.aiProofRequired,
            sourceList = item.sourceList.ifBlank { "Local" },
            createdAtEpochMs = item.createdAtEpochMs,
            updatedAtEpochMs = item.updatedAtEpochMs,
        )
    }
}

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentTaskId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["parentTaskId"])],
)
data class SubtaskEntity(
    @PrimaryKey val id: String,
    val parentTaskId: String,
    val title: String,
    val isDone: Boolean,
    val sortOrder: Int,
) {
    fun toDomain(): SubtaskItem = SubtaskItem(
        id = id,
        parentTaskId = parentTaskId,
        title = title,
        isDone = isDone,
        sortOrder = sortOrder,
    )

    companion object {
        fun fromDomain(item: SubtaskItem): SubtaskEntity = SubtaskEntity(
            id = item.id,
            parentTaskId = item.parentTaskId,
            title = item.title,
            isDone = item.isDone,
            sortOrder = item.sortOrder,
        )
    }
}
