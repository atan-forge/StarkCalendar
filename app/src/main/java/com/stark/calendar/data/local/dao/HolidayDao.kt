package com.stark.calendar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.data.local.entity.HolidayDatasetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {
    @Query("SELECT * FROM holidays")
    fun getAllHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays WHERE date BETWEEN :startDate AND :endDate ORDER BY date")
    fun getHolidaysForRange(startDate: String, endDate: String): Flow<List<HolidayEntity>>

    @Query("SELECT year FROM holiday_datasets ORDER BY year")
    fun getAuthoritativeYears(): Flow<List<Int>>

    @Query("SELECT EXISTS(SELECT 1 FROM holiday_datasets WHERE year = :year)")
    suspend fun isYearAuthoritative(year: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(holidays: List<HolidayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidayDataset(dataset: HolidayDatasetEntity)

    @Query("DELETE FROM holidays WHERE date BETWEEN :startDate AND :endDate")
    suspend fun deleteHolidaysForRange(startDate: String, endDate: String)
}
