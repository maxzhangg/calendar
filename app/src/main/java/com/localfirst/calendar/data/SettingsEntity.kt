package com.localfirst.calendar.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "theme_bg_color")
    val themeBgColor: String,
    @ColumnInfo(name = "theme_text_color")
    val themeTextColor: String,
    @ColumnInfo(name = "auto_contrast_guard")
    val autoContrastGuard: Boolean,
    @ColumnInfo(name = "week_start_day")
    val weekStartDay: String,
    @ColumnInfo(name = "default_event_tzid")
    val defaultEventTzid: String,
    @ColumnInfo(name = "show_dual_time_in_details")
    val showDualTimeInDetails: Boolean,
    @ColumnInfo(name = "updated_at_utc_millis")
    val updatedAtUtcMillis: Long,
)

fun defaultSettings(nowUtcMillis: Long): SettingsEntity =
    SettingsEntity(
        themeBgColor = "#F4F7FB",
        themeTextColor = "#1B1F24",
        autoContrastGuard = true,
        weekStartDay = "SUNDAY",
        defaultEventTzid = java.time.ZoneId.systemDefault().id,
        showDualTimeInDetails = true,
        updatedAtUtcMillis = nowUtcMillis,
    )
