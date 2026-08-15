package com.stark.calendar.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurrence_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recurrence_id"])]
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "is_all_day") val isAllDay: Boolean,
    @ColumnInfo(name = "start_datetime") val startDateTime: String,
    @ColumnInfo(name = "end_datetime") val endDateTime: String,
    @ColumnInfo(name = "color_label") val colorLabel: String,
    @ColumnInfo(name = "recurrence_rule") val recurrenceRule: String? = null,
    @ColumnInfo(name = "recurrence_id") val recurrenceId: Long? = null,
    @ColumnInfo(name = "reminder_offset") val reminderOffset: Int? = null,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)
