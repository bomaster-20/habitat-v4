package com.habitat.companion.v4.core.domain.tasks

import com.habitat.companion.v4.core.domain.model.TasksConflictWinner
import kotlinx.serialization.Serializable

/**
 * Clean source-adapter contract allowing Tasks.org (dual-authority) or future providers
 * to share composite dedupe keys and conflict resolution.
 */
interface TaskSourceAdapter {
    val providerId: String
    suspend fun discoverProviders(): List<DetectedTaskProvider>
    suspend fun pullFromProviders(selectedAuthorities: Set<String>): Result<List<TasksOrgImportedTask>>
}

@Serializable
data class DetectedTaskProvider(
    val authority: String,
    val label: String,
    val reachable: Boolean,
    val taskCount: Int = 0,
    val accountsOrLists: List<String> = emptyList(),
)

@Serializable
data class DuplicatePreviewSummary(
    val totalIncoming: Int,
    val newCount: Int,
    val duplicateCount: Int,
    val sampleDuplicates: List<String> = emptyList(),
)

@Serializable
enum class DuplicateResolutionMode(val label: String) {
    SKIP("Skip dupes"),
    MERGE("Merge"),
    KEEP_BOTH("Keep both"),
}

/** Pure composite dedupe key & conflict winner helper (zero android.* imports). */
object TaskDedupeEngine {
    fun compositeKey(
        sourceProvider: String,
        accountName: String,
        remoteListId: String,
        remoteTaskId: String,
    ): String = listOf(sourceProvider, accountName, remoteListId, remoteTaskId)
        .joinToString("|") { it.trim().lowercase() }

    fun previewDuplicates(
        incoming: List<TasksOrgImportedTask>,
        existingRemoteIds: Set<String>,
        existingLowerTitles: Set<String>,
    ): DuplicatePreviewSummary {
        var dupes = 0
        val samples = mutableListOf<String>()
        for (item in incoming) {
            val isDupe = item.remoteId in existingRemoteIds ||
                item.title.trim().lowercase() in existingLowerTitles
            if (isDupe) {
                dupes++
                if (samples.size < 4) samples += item.title.trim()
            }
        }
        return DuplicatePreviewSummary(
            totalIncoming = incoming.size,
            newCount = (incoming.size - dupes).coerceAtLeast(0),
            duplicateCount = dupes,
            sampleDuplicates = samples,
        )
    }

    /** Returns true when incoming remote task should overwrite local fields. */
    fun shouldIncomingWin(
        winner: TasksConflictWinner,
        localUpdatedAtMs: Long,
        remoteUpdatedAtMs: Long,
    ): Boolean = when (winner) {
        TasksConflictWinner.TASKS_ORG -> true
        TasksConflictWinner.HABITAT -> false
        TasksConflictWinner.NEWER_TIMESTAMP -> remoteUpdatedAtMs >= localUpdatedAtMs
    }
}
