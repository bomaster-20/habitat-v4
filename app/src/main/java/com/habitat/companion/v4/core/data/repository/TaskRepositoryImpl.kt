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
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.repository.SecretVault
import com.habitat.companion.v4.core.domain.repository.SettingsRepository
import com.habitat.companion.v4.core.domain.repository.TaskImportOutcome
import com.habitat.companion.v4.core.domain.repository.TaskRepository
import com.habitat.companion.v4.core.domain.repository.TasksOrgBridge
import com.habitat.companion.v4.core.domain.tasks.ParsedTaskDump
import com.habitat.companion.v4.core.domain.tasks.SubtaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskItem
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.tasks.TasksOrgProbeReport
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncResult
import com.habitat.companion.v4.core.domain.tasks.TasksOrgSyncStatus
import com.habitat.companion.v4.core.domain.timebank.TimeBankCapsAndPiggyBank
import com.habitat.companion.v4.core.domain.timebank.TimeBankEntryType
import com.habitat.companion.v4.integration.ai.GeminiProofClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Local-first TaskRepository backed by Room v5 ("habitat.db").
 * Uses atomic database transactions for parent+subtask writes, frog pin, imports, and subtask payouts.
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
        taskRows.map { row -> row.toDomain(byParent[row.id].orEmpty().map(SubtaskEntity::toDomain)) }
    }

    override suspend fun createFromDump(dump: ParsedTaskDump, notes: String): TaskItem =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val taskId = UUID.randomUUID().toString()
            val subtasks = dump.subtasks.mapIndexed { idx, rawTitle ->
                SubtaskItem(UUID.randomUUID().toString(), taskId, rawTitle.trim().take(120), false, idx)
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
                aiProofRequired = !dump.isBumFiller,
                sourceList = "Local",
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            )
            database.runInHabitatTransaction {
                taskDao.upsert(TaskEntity.fromDomain(item))
                if (subtasks.isNotEmpty()) subtaskDao.upsertAll(subtasks.map(SubtaskEntity::fromDomain))
            }
            item
        }

    override suspend fun restoreTask(task: TaskItem) = withContext(Dispatchers.IO) {
        database.runInHabitatTransaction {
            taskDao.upsert(TaskEntity.fromDomain(task))
            if (task.subtasks.isNotEmpty()) subtaskDao.upsertAll(task.subtasks.map(SubtaskEntity::fromDomain))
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
        taskDao.upsert(
            current.copy(
                title = title.trim().take(160).ifEmpty { current.title },
                notes = notes.trim().take(400),
                category = category.trim().take(28).ifEmpty { "General" },
                priority = priority.name,
                updatedAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun setTaskStatus(taskId: String, status: TaskStatus) = withContext(Dispatchers.IO) {
        taskDao.updateStatus(taskId, status.name, System.currentTimeMillis())
    }

    override suspend fun setFrog(taskId: String, isFrog: Boolean) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        database.runInHabitatTransaction {
            if (isFrog) taskDao.clearOtherFrogs(taskId)
            taskDao.setFrog(taskId, isFrog, now)
        }
    }

    override suspend fun setAiProofRequired(taskId: String, required: Boolean) = withContext(Dispatchers.IO) {
        taskDao.setAiProofRequired(taskId, required, System.currentTimeMillis())
    }

    override suspend fun snoozeToTomorrow(taskId: String) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val tomorrow9am = TimeBankCapsAndPiggyBank.startOfDayEpochMs(now) + 86_400_000L + 9L * 3_600_000L
        taskDao.updateDue(taskId, tomorrow9am, hasDueTime = false, updatedAtEpochMs = now)
    }

    override suspend fun addSubtask(parentTaskId: String, title: String) = withContext(Dispatchers.IO) {
        val clean = title.trim().take(120)
        if (clean.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        database.runInHabitatTransaction {
            val parent = taskDao.getById(parentTaskId) ?: return@runInHabitatTransaction
            val nextOrder = subtaskDao.maxSortOrder(parentTaskId) + 1
            subtaskDao.upsert(SubtaskEntity(UUID.randomUUID().toString(), parentTaskId, clean, false, nextOrder))
            taskDao.upsert(parent.copy(updatedAtEpochMs = now))
        }
    }

    override suspend fun toggleSubtask(subtaskId: String, isDone: Boolean): Boolean = withContext(Dispatchers.IO) {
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

    override suspend fun syncTaskToTasksOrg(taskId: String): TasksOrgSyncResult = withContext(Dispatchers.IO) {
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

    override suspend fun importTasksBatch(
        items: List<TasksOrgImportedTask>,
        skipDuplicates: Boolean,
    ): TaskImportOutcome = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var inserted = 0
        var updated = 0
        var skipped = 0
        database.runInHabitatTransaction {
            val existing = taskDao.getAllSnapshot()
            val byRemote = existing.mapNotNull { e -> e.tasksOrgRemoteId?.let { it to e } }.toMap()
            val byTitle = existing.associateBy { it.title.trim().lowercase() }
            val toUpsert = mutableListOf<TaskEntity>()
            for (item in items) {
                val cleanTitle = item.title.trim().take(160)
                if (cleanTitle.isEmpty()) { skipped++; continue }
                val match = byRemote[item.remoteId] ?: byTitle[cleanTitle.lowercase()]
                if (match != null) {
                    if (skipDuplicates) { skipped++; continue }
                    toUpsert += match.copy(
                        title = cleanTitle,
                        notes = item.notes.ifBlank { match.notes }.take(400),
                        priority = item.priority.name,
                        dueEpochMs = item.dueEpochMs ?: match.dueEpochMs,
                        hasDueTime = item.hasDueTime,
                        status = if (item.completed) TaskStatus.DONE.name else match.status,
                        tasksOrgRemoteId = item.remoteId,
                        sourceList = item.sourceList.ifBlank { match.sourceList },
                        tagsCsv = (item.tags + match.tagsCsv.split(',')).map(String::trim).filter(String::isNotEmpty).distinct().joinToString(","),
                        updatedAtEpochMs = now,
                    )
                    updated++
                } else {
                    toUpsert += TaskEntity(
                        id = UUID.randomUUID().toString(),
                        title = cleanTitle,
                        notes = item.notes.take(400),
                        category = item.category.ifBlank { "General" }.take(28),
                        tagsCsv = item.tags.joinToString(","),
                        priority = item.priority.name,
                        dueEpochMs = item.dueEpochMs,
                        hasDueTime = item.hasDueTime,
                        recurrenceRule = item.recurrenceRule,
                        suggestedTier = if (item.priority == TaskPriority.HIGH) ProofTier.DEEP.name else ProofTier.QUICK.name,
                        isBumFiller = false,
                        bumRoast = null,
                        status = if (item.completed) TaskStatus.DONE.name else TaskStatus.TODO.name,
                        tasksOrgRemoteId = item.remoteId,
                        linkedProofId = null,
                        isFrog = false,
                        aiProofRequired = true,
                        sourceList = item.sourceList.ifBlank { "Tasks.org" },
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    )
                    inserted++
                }
            }
            if (toUpsert.isNotEmpty()) taskDao.upsertAll(toUpsert)
        }
        TaskImportOutcome(inserted, updated, skipped, "Imported $inserted, updated $updated, skipped $skipped.")
    }

    override suspend fun pullFromTasksOrg(skipDuplicates: Boolean): Result<TaskImportOutcome> =
        tasksOrgBridge.pullTasks().map { imported -> importTasksBatch(imported, skipDuplicates) }

    override suspend fun probeTasksOrgReport(syncEnabled: Boolean): TasksOrgProbeReport =
        tasksOrgBridge.probeReport(syncEnabled)

    override fun probeTasksOrgStatus(syncEnabled: Boolean): TasksOrgSyncStatus =
        tasksOrgBridge.probeStatus(syncEnabled)

    override suspend fun refineWithGemini(rawDump: String): GeminiTaskRefineResult = withContext(Dispatchers.IO) {
        val settings = settingsRepository.settings.first()
        if (!settings.voiceAiRefineEnabled) {
            return@withContext GeminiTaskRefineResult.Failure(GeminiError.HttpError(0, "Voice AI refine is disabled in Settings."))
        }
        val apiKey = secretVault.readApiKey()
            ?: return@withContext GeminiTaskRefineResult.Failure(GeminiError.MissingKey)
        geminiClient.refineTaskDump(apiKey, settings.geminiModelId, rawDump)
    }
}
