package com.habitat.companion.v4.core.data.db.proofs

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProofDao {
    @Query("SELECT * FROM proof_records ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<ProofRecordEntity>>

    @Query("SELECT * FROM proof_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProofRecordEntity?

    @Query("SELECT * FROM proof_records WHERE status = :status ORDER BY createdAtEpochMs ASC")
    suspend fun listByStatus(status: String): List<ProofRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProofRecordEntity)

    @Update
    suspend fun update(entity: ProofRecordEntity)

    @Query("DELETE FROM proof_records WHERE id = :id")
    suspend fun deleteById(id: String)
}
