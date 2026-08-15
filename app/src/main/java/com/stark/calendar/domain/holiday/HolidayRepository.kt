package com.stark.calendar.domain.holiday

import android.content.Context
import com.stark.calendar.data.local.dao.HolidayDao
import com.stark.calendar.data.local.entity.HolidayEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HolidayRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val holidayDao: HolidayDao
) {
    private val json = Json { ignoreUnknownKeys = false }
    private val builtInHolidays by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        loadBuiltInHolidays()
    }

    fun getHolidays(): Flow<List<HolidayEntity>> {
        val builtIn = flow {
            emit(builtInHolidays)
        }
        val importedHolidays = holidayDao.getAllHolidays()

        return combine(builtIn, importedHolidays, holidayDao.getAuthoritativeYears()) {
                builtInHolidays, imported, authoritativeYears ->
            mergeHolidays(builtInHolidays, imported, authoritativeYears.toSet())
        }
    }

    fun getHolidaysForRange(startDate: String, endDate: String): Flow<List<HolidayEntity>> {
        val builtIn = flow {
            emit(builtInHolidays.filter { it.date in startDate..endDate })
        }
        return combine(
            builtIn,
            holidayDao.getHolidaysForRange(startDate, endDate),
            holidayDao.getAuthoritativeYears()
        ) { builtInHolidays, imported, authoritativeYears ->
            mergeHolidays(builtInHolidays, imported, authoritativeYears.toSet())
        }
    }

    private fun mergeHolidays(
        builtIn: List<HolidayEntity>,
        imported: List<HolidayEntity>,
        authoritativeYears: Set<Int>
    ): List<HolidayEntity> {
        val applicableBuiltIns = builtIn.filterNot { holiday ->
            holiday.date.take(4).toIntOrNull() in authoritativeYears
        }
        return (applicableBuiltIns + imported).groupBy { it.date }.values.map { sameDate ->
            HolidayEntity(
                date = sameDate.first().date,
                name = sameDate.map { it.name }.distinct().joinToString(" / "),
                isNational = sameDate.any { it.isNational }
            )
        }.sortedBy { it.date }
    }

    private fun loadBuiltInHolidays(): List<HolidayEntity> {
        return try {
            context.assets.open("holidays/id_2026.json").use { input ->
                HolidayFileValidator.validate(HolidayFileValidator.readUtf8(input), json)
                    .getOrThrow()
                    .holidays
            }
        } catch (exception: Exception) {
            Log.e("HolidayRepository", "Built-in holiday data is unavailable: ${exception::class.java.simpleName}")
            emptyList()
        }
    }

}
