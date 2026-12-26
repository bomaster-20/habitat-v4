package com.habitat.companion.v4.core.data.db.tasks

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY updatedAtEpochMs DESC, createdAtEpochMs DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE tasksOrgRemoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE tasks SET status = :status, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAtEpochMs: Long)

    @Query("UPDATE tasks SET tasksOrgRemoteId = :remoteId, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun updateRemoteId(id: String, remoteId: String, updatedAtEpochMs: Long)

    @Query("UPDATE tasks SET isFrog = 0 WHERE isFrog = 1 AND id != :keepId")
    suspend fun clearOtherFrogs(keepId: String)

    @Query("UPDATE tasks SET isFrog = :isFrog, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun setFrog(id: String, isFrog: Boolean, updatedAtEpochMs: Long)

    @Query("UPDATE tasks SET aiProofRequired = :required, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun setAiProofRequired(id: String, required: Boolean, updatedAtEpochMs: Long)

    @Query("UPDATE tasks SET dueEpochMs = :dueEpochMs, hasDueTime = :hasDueTime, updatedAtEpochMs = :updatedAtEpochMs WHERE id = :id")
    suspend fun updateDue(id: String, dueEpochMs: Long?, hasDueTime: Boolean, updatedAtEpochMs: Long)
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE parentTaskId = :parentTaskId ORDER BY sortOrder ASC, id ASC")
    suspend fun listForTask(parentTaskId: String): List<SubtaskEntity>

    @Query("SELECT * FROM subtasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SubtaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubtaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<SubtaskEntity>)

    @Query("UPDATE subtasks SET isDone = :isDone WHERE id = :id")
    suspend fun setDone(id: String, isDone: Boolean)

    @Query("DELETE FROM subtasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subtasks WHERE parentTaskId = :parentTaskId")
    suspend fun maxSortOrder(parentTaskId: String): Int
}
