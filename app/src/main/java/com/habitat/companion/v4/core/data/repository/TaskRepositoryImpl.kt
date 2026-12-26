package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.tasks.SubtaskDao
import com.habitat.companion.v4.core.data.db.tasks.SubtaskEntity
import com.habitat.companion.v4.core.data.db.tasks.TaskDao
import com.habitat.companion.v4.core.data.db.tasks.TaskEntity
import com.habitat.companion.v4.core.data.db.timebank.TimeBankDao
import com.habitat.companion.v4.core.data.db.timebank.TimeBankLedgerEntity
import com.habitat.companion.v4.core.domain.ai.GeminiError
import com.habitat.companion.v4.core.domain.ai.GeminiTaskRefineResult
import com.habitat.companion.v4.core.domain.repository.SecretVault
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.SubtaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.integration.ai.GeminiProofClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Local-first TaskRepository backed by Room v4 ("habitat.db").
 * Uses atomic database transactions for parent+subtask writes and idempotent subtask micro-payouts.
 */
class TaskRepositoryImpl(
    private val database: HabitatDatabase,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val timeBankDao: TimeBankDao,
    private val settingsRepository: SettingsRepository,
    private val secretVault: SecretVault,
    private val geminiClient: GeminiProofClient,
    private val tasksOrgBridge: TasksOrgBridge,
) : TaskRepository {

    override val tasks: Flow<List<TaskItem>> = combine(
        taskDao.observeAll(),
        subtaskDao.observeAll(),
    ) { taskRows, subtaskRows ->
        val byParent = subtaskRows.groupBy(SubtaskEntity::parentTaskId)
        taskRows.map { row ->
            row.toDomain(byParent[row.id].orEmpty().map(SubtaskEntity::toDomain))
        }
    }

    override suspend fun createFromDump(dump: ParsedTaskDump, notes: String): TaskItem =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val taskId = UUID.randomUUID().toString()
            val subtasks = dump.subtasks.mapIndexed { idx, rawTitle ->
                SubtaskItem(
                    id = UUID.randomUUID().toString(),
                    parentTaskId = taskId,
                    title = rawTitle.trim().take(120),
                    isDone = false,
                    sortOrder = idx,
                )
            }
            val item = TaskItem(
                id = taskId,
                title = dump.title.trim().take(160),
                notes = notes.trim().take(400),
                category = dump.category,
                tags = dump.tags,
                priority = dump.priority,
                dueEpochMs = dump.dueEpochMs,
                hasDueTime = dump.hasDueTime,
                suggestedTier = dump.suggestedTier,
                isBumFiller = dump.isBumFiller,
                bumRoast = dump.bumRoast,
                status = TaskStatus.TODO,
                subtasks = subtasks,
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            )
            database.runInHabitatTransaction {
                taskDao.upsert(TaskEntity.fromDomain(item))
                if (subtasks.isNotEmpty()) {
                    subtaskDao.upsertAll(subtasks.map(SubtaskEntity::fromDomain))
                }
            }
            item
        }

    override suspend fun restoreTask(task: TaskItem) = withContext(Dispatchers.IO) {
        database.runInHabitatTransaction {
            taskDao.upsert(TaskEntity.fromDomain(task))
            if (task.subtasks.isNotEmpty()) {
                subtaskDao.upsertAll(task.subtasks.map(SubtaskEntity::fromDomain))
            }
        }
    }

    override suspend fun updateTask(
        taskId: String,
        title: String,
        notes: String,
        category: String,
        priority: TaskPriority,
    ) = withContext(Dispatchers.IO) {
        val current = taskDao.getById(taskId) ?: return@withContext
        val cleanTitle = title.trim().take(160).ifEmpty { current.title }
        val cleanCategory = category.trim().take(28).ifEmpty { "General" }
        taskDao.upsert(
            current.copy(
                title = cleanTitle,
                notes = notes.trim().take(400),
                category = cleanCategory,
                priority = priority.name,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun setTaskStatus(taskId: String, status: TaskStatus) = withContext(Dispatchers.IO) {
        taskDao.updateStatus(taskId, status.name, System.currentTimeMillis())
    }

    override suspend fun addSubtask(parentTaskId: String, title: String) = withContext(Dispatchers.IO) {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        database.runInHabitatTransaction {
            val parent = taskDao.getById(parentTaskId) ?: return@runInHabitatTransaction
            val nextOrder = subtaskDao.maxSortOrder(parentTaskId) + 1
            subtaskDao.upsert(
                SubtaskEntity(
                    id = UUID.randomUUID().toString(),
                    parentTaskId = parentTaskId,
                    title = clean,
                    isDone = false,
                    sortOrder = nextOrder,
                ),
            )
            taskDao.upsert(parent.copy(updatedAtEpochMs = now))
        }
    }

    override suspend fun toggleSubtask(subtaskId: String, isDone: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            val settings = settingsRepository.settings.first()
            val now = System.currentTimeMillis()
            var paidMicroMinutes = false
            database.runInHabitatTransaction {
                val sub = subtaskDao.getById(subtaskId) ?: return@runInHabitatTransaction
                val parent = taskDao.getById(sub.parentTaskId) ?: return@runInHabitatTransaction
                subtaskDao.setDone(subtaskId, isDone)
                taskDao.upsert(parent.copy(updatedAtEpochMs = now))
                val payout = settings.subtaskMicroPayoutMinutes.coerceIn(0, 15)
                if (isDone && settings.subtaskMicroPayoutEnabled && payout > 0 && !parent.isBumFiller) {
                    val inserted = timeBankDao.insertIgnore(
                        TimeBankLedgerEntity(
                            deltaMinutes = payout,
                            type = TimeBankEntryType.EARN.name,
                            label = "Subtask: ${sub.title.take(56)}",
                            idempotencyKey = "subtask_done_$subtaskId",
                            createdAtEpochMs = now,
                        ),
                    )
                    paidMicroMinutes = inserted > 0L
                }
            }
            paidMicroMinutes
        }

    override suspend fun deleteSubtask(subtaskId: String) = withContext(Dispatchers.IO) {
        subtaskDao.deleteById(subtaskId)
    }

    override suspend fun deleteTask(taskId: String): TaskItem? = withContext(Dispatchers.IO) {
        database.runInHabitatTransaction {
            val entity = taskDao.getById(taskId) ?: return@runInHabitatTransaction null
            val subs = subtaskDao.listForTask(taskId).map(SubtaskEntity::toDomain)
            taskDao.deleteById(taskId)
            entity.toDomain(subs)
        }
    }

    override suspend fun syncTaskToTasksOrg(taskId: String): TasksOrgSyncResult =
        withContext(Dispatchers.IO) {
            val entity = taskDao.getById(taskId)
                ?: return@withContext TasksOrgSyncResult(TasksOrgSyncStatus.ERROR, message = "Task not found.")
            val subs = subtaskDao.listForTask(taskId).map(SubtaskEntity::toDomain)
            val syncEnabled = settingsRepository.settings.first().tasksOrgSyncEnabled
            val result = tasksOrgBridge.pushTask(entity.toDomain(subs), syncEnabled)
            if (result.status == TasksOrgSyncStatus.SYNCED && !result.remoteId.isNullOrBlank()) {
                taskDao.updateRemoteId(taskId, result.remoteId, System.currentTimeMillis())
            }
            result
        }

    override fun probeTasksOrgStatus(syncEnabled: Boolean): TasksOrgSyncStatus =
        tasksOrgBridge.probeStatus(syncEnabled)

    override suspend fun refineWithGemini(rawDump: String): GeminiTaskRefineResult =
        withContext(Dispatchers.IO) {
            val settings = settingsRepository.settings.first()
            if (!settings.voiceAiRefineEnabled) {
                return@withContext GeminiTaskRefineResult.Failure(
                    GeminiError.HttpError(0, "Voice AI refine is disabled in Settings."),
                )
            }
            val apiKey = secretVault.readApiKey()
                ?: return@withContext GeminiTaskRefineResult.Failure(GeminiError.MissingKey)
            geminiClient.refineTaskDump(apiKey, settings.geminiModelId, rawDump)
        }
}
