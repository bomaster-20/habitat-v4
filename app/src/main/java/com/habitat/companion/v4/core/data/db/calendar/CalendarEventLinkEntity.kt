package com.habitat.companion.v4.core.data.db.calendar

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "calendar_event_links",
    indices = [Index(value = ["entityType", "entityId"], unique = true)],
)
data class CalendarEventLinkEntity(
    @PrimaryKey val linkId: String,
    val entityType: String,
    val entityId: String,
    val calendarId: Long,
    val eventId: Long,
    val lastScheduledStartMs: Long,
    val lastScheduledEndMs: Long,
    val lastHash: String,
    val updatedAtMs: Long,
)

@Dao
interface CalendarEventLinkDao {
    @Query("SELECT * FROM calendar_event_links ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<CalendarEventLinkEntity>>

    @Query("SELECT * FROM calendar_event_links WHERE entityType = :entityType AND entityId = :entityId LIMIT 1")
    suspend fun findByEntity(entityType: String, entityId: String): CalendarEventLinkEntity?

    @Query("SELECT * FROM calendar_event_links WHERE eventId = :eventId LIMIT 1")
    suspend fun findByEventId(eventId: Long): CalendarEventLinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CalendarEventLinkEntity)

    @Query("DELETE FROM calendar_event_links WHERE entityType = :entityType AND entityId = :entityId")
    suspend fun deleteByEntity(entityType: String, entityId: String)

    @Query("DELETE FROM calendar_event_links WHERE eventId = :eventId")
    suspend fun deleteByEventId(eventId: Long)
}
