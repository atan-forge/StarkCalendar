package com.stark.calendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "holiday_datasets")
data class HolidayDatasetEntity(
    @PrimaryKey val year: Int
)
