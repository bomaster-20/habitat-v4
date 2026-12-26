package com.habitat.companion.v4.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val key: String,
    val value: String,
    val updatedAtEpochMs: Long,
)
