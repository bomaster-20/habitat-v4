package com.habitat.companion.v4.core.data.db.curbox

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurboxBaselineDao {
    @Query("SELECT * FROM curbox_baselines ORDER BY kind, displayName")
    fun observeAll(): Flow<List<CurboxBaselineEntity>>

    @Query("SELECT * FROM curbox_baselines")
    suspend fun getAll(): List<CurboxBaselineEntity>

    @Query("DELETE FROM curbox_baselines")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<CurboxBaselineEntity>)
}

@Dao
interface CurboxTamperDao {
    @Query("SELECT * FROM curbox_tamper_events WHERE dismissed = 0 ORDER BY detectedAtEpochMs DESC LIMIT 30")
    fun observeActive(): Flow<List<CurboxTamperEventEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(events: List<CurboxTamperEventEntity>)

    @Query("UPDATE curbox_tamper_events SET dismissed = 1 WHERE id = :id")
    suspend fun dismiss(id: Long)
}
