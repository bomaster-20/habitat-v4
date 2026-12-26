package com.habitat.companion.v4.core.data.db.timebank

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TimeBankDao {
    @Query("SELECT COALESCE(SUM(deltaMinutes), 0) FROM time_bank_ledger")
    fun observeBalanceMinutes(): Flow<Int>

    @Query("SELECT COALESCE(SUM(deltaMinutes), 0) FROM time_bank_ledger")
    suspend fun getBalanceMinutes(): Int

    @Query("SELECT * FROM time_bank_ledger ORDER BY createdAtEpochMs DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 40): Flow<List<TimeBankLedgerEntity>>

    @Query("SELECT * FROM time_bank_ledger ORDER BY createdAtEpochMs DESC, id DESC")
    fun observeAll(): Flow<List<TimeBankLedgerEntity>>

    @Query("SELECT COALESCE(SUM(deltaMinutes), 0) FROM time_bank_ledger WHERE deltaMinutes > 0 AND createdAtEpochMs >= :sinceEpochMs")
    fun observeEarnedSince(sinceEpochMs: Long): Flow<Int>

    @Query("SELECT COALESCE(ABS(SUM(deltaMinutes)), 0) FROM time_bank_ledger WHERE deltaMinutes < 0 AND createdAtEpochMs >= :sinceEpochMs AND type != 'EXPIRED'")
    fun observeSpentSince(sinceEpochMs: Long): Flow<Int>

    @Query("SELECT COALESCE(ABS(SUM(deltaMinutes)), 0) FROM time_bank_ledger WHERE type = 'EXPIRED' AND createdAtEpochMs >= :sinceEpochMs")
    fun observeExpiredSince(sinceEpochMs: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(deltaMinutes), 0) FROM time_bank_ledger WHERE type = 'EARN' AND label LIKE :prefix AND createdAtEpochMs >= :sinceEpochMs")
    suspend fun sumEarnedByPrefixSince(prefix: String, sinceEpochMs: Long): Int

    @Query("SELECT * FROM time_bank_ledger WHERE idempotencyKey = :key LIMIT 1")
    suspend fun findByIdempotencyKey(key: String): TimeBankLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entry: TimeBankLedgerEntity): Long
}
