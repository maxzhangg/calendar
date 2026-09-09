package com.localfirst.calendar.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {

    @Query("SELECT * FROM events WHERE deleted_at_utc_millis IS NULL ORDER BY start_utc_millis ASC")
    fun observeActiveEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: EventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<EventEntity>)

    @Query("SELECT * FROM events")
    suspend fun getAllEventsSnapshot(): List<EventEntity>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettingsSnapshot(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    @Query("UPDATE events SET deleted_at_utc_millis = :deletedAt, updated_at_utc_millis = :updatedAt, revision = revision + 1 WHERE id = :eventId")
    suspend fun softDeleteEvent(eventId: String, deletedAt: Long, updatedAt: Long)

    @Query("DELETE FROM events")
    suspend fun clearEvents()
}
