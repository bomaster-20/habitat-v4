package com.habitat.companion.v4.core.data.db.curbox

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "curbox_baselines")
data class CurboxBaselineEntity(
    @PrimaryKey val groupKey: String,
    val kind: String,
    val displayName: String,
    val sha256Hash: String,
    val itemCount: Int,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "curbox_tamper_events")
data class CurboxTamperEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupKey: String,
    val summary: String,
    val detectedAtEpochMs: Long,
    val dismissed: Boolean = false,
)
