package com.stark.calendar.data.local.dao

import androidx.room.*
import com.stark.calendar.data.local.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {
    @Query("SELECT * FROM events")
    fun getAllEvents(): Flow<List<EventEntity>>

    @Query(
        """
        SELECT * FROM events
        WHERE (
            (end_datetime >= :rangeStart AND start_datetime <= :rangeEnd)
            OR (
                recurrence_rule IS NOT NULL
                AND recurrence_id IS NULL
                AND start_datetime <= :rangeEnd
            )
            OR (
                recurrence_id IS NOT NULL
                AND recurrence_id IN (
                    SELECT id FROM events
                    WHERE recurrence_rule IS NOT NULL
                        AND recurrence_id IS NULL
                        AND start_datetime <= :rangeEnd
                )
            )
        )
        """
    )
    fun getEventsForRange(rangeStart: String, rangeEnd: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: Long): EventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: EventEntity): Long

    @Update
    suspend fun updateEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :id OR recurrence_id = :id")
    suspend fun deleteEventAndRecurrences(id: Long)

    @Query("SELECT * FROM events WHERE recurrence_id = :parentId")
    suspend fun getRecurrenceOverrides(parentId: Long): List<EventEntity>
}
