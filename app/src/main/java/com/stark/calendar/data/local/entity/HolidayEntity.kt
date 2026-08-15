package com.stark.calendar.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "holidays")
@Serializable
data class HolidayEntity(
    @PrimaryKey val date: String,
    val name: String,
    val isNational: Boolean
)
