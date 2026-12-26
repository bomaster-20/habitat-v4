package com.habitat.companion.v4.core.data.db.timebank

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "time_bank_ledger",
    indices = [Index(value = ["idempotencyKey"], unique = true)],
)
data class TimeBankLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val deltaMinutes: Int,
    val type: String,
    val label: String,
    val idempotencyKey: String,
    val createdAtEpochMs: Long,
)
