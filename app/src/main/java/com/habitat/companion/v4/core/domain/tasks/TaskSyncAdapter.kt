package com.habitat.companion.v4.core.domain.tasks

/**
 * Minimal future-ready task sync seam keeping Habitat Room v6 as the sole source of truth.
 * Slice B ships only [LocalRoomOnly] (zero external task-provider permissions or background sync).
 */
interface TaskSyncAdapter {
    val adapterId: String
    val displayLabel: String
    suspend fun syncNow(): Result<String>
}

object LocalRoomOnly : TaskSyncAdapter {
    override val adapterId: String = "local_room_v6"
    override val displayLabel: String = "Local Room v6 (No external sync)"
    override suspend fun syncNow(): Result<String> =
        Result.success("Habitat local database is the sole task source.")
}
