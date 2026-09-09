package com.localfirst.calendar

import android.app.Application
import androidx.room.Room
import com.localfirst.calendar.data.AppDatabase
import com.localfirst.calendar.data.CalendarRepository

class CalendarApp : Application() {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "calendar.db").build()
    }

    val repository: CalendarRepository by lazy {
        CalendarRepository(
            database = database,
            dao = database.calendarDao(),
        )
    }
}
