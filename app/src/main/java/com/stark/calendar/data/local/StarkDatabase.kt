package com.stark.calendar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.stark.calendar.data.local.dao.EventDao
import com.stark.calendar.data.local.dao.HolidayDao
import com.stark.calendar.data.local.entity.EventEntity
import com.stark.calendar.data.local.entity.HolidayDatasetEntity
import com.stark.calendar.data.local.entity.HolidayEntity

@Database(
    entities = [EventEntity::class, HolidayEntity::class, HolidayDatasetEntity::class],
    version = 4,
    exportSchema = true
)
abstract class StarkDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
    abstract fun holidayDao(): HolidayDao

    companion object {
        const val DATABASE_NAME = "stark_calendar_db"
    }
}
