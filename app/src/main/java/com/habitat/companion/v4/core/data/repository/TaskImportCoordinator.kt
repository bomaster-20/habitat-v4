package com.habitat.companion.v4.core.data.repository

import com.habitat.companion.v4.core.data.db.HabitatDatabase
import com.habitat.companion.v4.core.data.db.tasks.TaskDao
import com.habitat.companion.v4.core.data.db.tasks.TaskEntity
import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import com.habitat.companion.v4.core.domain.proof.ProofTier
import com.habitat.companion.v4.core.domain.repository.TaskImportOutcome
import com.habitat.companion.v4.core.domain.tasks.DuplicatePreviewSummary
import com.habitat.companion.v4.core.domain.tasks.DuplicateResolutionMode
import com.habitat.companion.v4.core.domain.tasks.TaskDedupeEngine
import com.habitat.companion.v4.core.domain.tasks.TaskPriority
import com.habitat.companion.v4.core.domain.tasks.TaskStatus
import com.habitat.companion.v4.core.domain.tasks.TasksOrgImportedTask
import com.habitat.companion.v4.core.domain.time.HabitatClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Extracted coordinator for batched task imports, composite dedupe previews,
 * and configurable conflict winner resolution inside a single Room transaction.
 */
class TaskImportCoordinator(
    private val database: HabitatDatabase,
    private val taskDao: TaskDao,
    private val clock: HabitatClock,
) {
    suspend fun previewDuplicates(items: List<TasksOrgImportedTask>): DuplicatePreviewSummary =
        withContext(Dispatchers.IO) {
            val existing = taskDao.getAllSnapshot()
            val remoteIds = existing.mapNotNull { it.tasksOrgRemoteId }.toSet()
            val titles = existing.map { it.title.trim().lowercase() }.toSet()
            TaskDedupeEngine.previewDuplicates(items, remoteIds, titles)
        }

    suspend fun importBatch(
        items: List<TasksOrgImportedTask>,
        mode: DuplicateResolutionMode,
        conflictWinner: TasksConflictWinner,
    ): TaskImportOutcome = withContext(Dispatchers.IO) {
        val now = clock.wallNowMs()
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
                if (cleanTitle.isEmpty()) {
                    skipped++
                    continue
                }
                val match = byRemote[item.remoteId] ?: byTitle[cleanTitle.lowercase()]
                if (match != null && mode != DuplicateResolutionMode.KEEP_BOTH) {
                    if (mode == DuplicateResolutionMode.SKIP) {
                        skipped++
                        continue
                    }
                    val incomingWins = TaskDedupeEngine.shouldIncomingWin(
                        winner = conflictWinner,
                        localUpdatedAtMs = match.updatedAtEpochMs,
                        remoteUpdatedAtMs = now,
                    )
                    if (!incomingWins) {
                        skipped++
                        continue
                    }
                    toUpsert += match.copy(
                        title = cleanTitle,
                        notes = item.notes.ifBlank { match.notes }.take(400),
                        priority = item.priority.name,
                        dueEpochMs = item.dueEpochMs ?: match.dueEpochMs,
                        hasDueTime = item.hasDueTime,
                        status = if (item.completed) TaskStatus.DONE.name else match.status,
                        tasksOrgRemoteId = item.remoteId,
                        sourceList = item.sourceList.ifBlank { match.sourceList },
                        tagsCsv = (item.tags + match.tagsCsv.split(','))
                            .map(String::trim)
                            .filter(String::isNotEmpty)
                            .distinct()
                            .joinToString(","),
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
}
