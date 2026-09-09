package com.localfirst.calendar.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val color: String,
    @ColumnInfo(name = "is_all_day")
    val isAllDay: Boolean,
    @ColumnInfo(name = "start_utc_millis")
    val startUtcMillis: Long,
    @ColumnInfo(name = "end_utc_millis")
    val endUtcMillis: Long,
    @ColumnInfo(name = "source_tzid")
    val sourceTzid: String,
    @ColumnInfo(name = "source_local_start")
    val sourceLocalStart: String,
    @ColumnInfo(name = "source_local_end")
    val sourceLocalEnd: String,
    @ColumnInfo(name = "source_offset_start_min")
    val sourceOffsetStartMinutes: Int,
    @ColumnInfo(name = "source_offset_end_min")
    val sourceOffsetEndMinutes: Int,
    @ColumnInfo(name = "dst_fold_start")
    val dstFoldStart: Int,
    @ColumnInfo(name = "dst_fold_end")
    val dstFoldEnd: Int,
    @ColumnInfo(name = "created_at_utc_millis")
    val createdAtUtcMillis: Long,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
    @ColumnInfo(name = "deleted_at_utc_millis")
    val deletedAtUtcMillis: Long?,
    val revision: Int,
)
