package com.localfirst.calendar.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [EventEntity::class, SettingsEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun calendarDao(): CalendarDao
}
