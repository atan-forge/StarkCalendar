package com.stark.calendar.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.stark.calendar.data.local.entity.HolidayDatasetEntity
import com.stark.calendar.data.local.entity.HolidayEntity
import com.stark.calendar.domain.holiday.HolidayFileValidator
import com.stark.calendar.domain.holiday.HolidayRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HolidayDatasetTest {
    private lateinit var database: StarkDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            StarkDatabase::class.java
        ).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun correctedYearReplacementRemovesOldDatesAndKeepsAdjacentYears() = runBlocking {
        val dao = database.holidayDao()
        dao.insertHolidays(
            listOf(
                HolidayEntity("2027-01-01", "Old", true),
                HolidayEntity("2027-02-01", "Removed", true),
                HolidayEntity("2028-01-01", "Adjacent", true)
            )
        )

        database.withTransaction {
            dao.deleteHolidaysForRange("2027-01-01", "2027-12-31")
            dao.insertHolidays(listOf(HolidayEntity("2027-01-01", "Corrected", true)))
            dao.insertHolidayDataset(HolidayDatasetEntity(2027))
        }

        val holidays = dao.getAllHolidays().first()
        assertEquals(
            listOf("2027-01-01", "2028-01-01"),
            holidays.map { it.date }.sorted()
        )
        assertEquals("Corrected", holidays.first { it.date == "2027-01-01" }.name)
        assertEquals(listOf(2027), dao.getAuthoritativeYears().first())
    }

    @Test
    fun failedReplacementRollsBackEveryWrite() = runBlocking {
        val dao = database.holidayDao()
        dao.insertHolidays(listOf(HolidayEntity("2027-01-01", "Original", true)))

        runCatching {
            database.withTransaction {
                dao.deleteHolidaysForRange("2027-01-01", "2027-12-31")
                dao.insertHolidays(listOf(HolidayEntity("2027-02-01", "Replacement", true)))
                error("Force rollback")
            }
        }

        assertEquals(
            listOf(HolidayEntity("2027-01-01", "Original", true)),
            dao.getAllHolidays().first()
        )
        assertTrue(dao.getAuthoritativeYears().first().isEmpty())
    }

    @Test
    fun repeatedReplacementOfTheSameYearIsIdempotent() = runBlocking {
        val dao = database.holidayDao()
        repeat(2) {
            database.withTransaction {
                dao.deleteHolidaysForRange("2027-01-01", "2027-12-31")
                dao.insertHolidays(
                    listOf(
                        HolidayEntity("2027-01-01", "New year", true),
                        HolidayEntity("2027-02-16", "Cuti Bersama", false)
                    )
                )
                dao.insertHolidayDataset(HolidayDatasetEntity(2027))
            }
        }

        assertEquals(2, dao.getHolidaysForRange("2027-01-01", "2027-12-31").first().size)
        assertEquals(listOf(2027), dao.getAuthoritativeYears().first())
    }

    @Test
    fun authoritativeYearSuppressesBuiltInDataWhileLegacyImportRemainsAdditive() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = database.holidayDao()
        val repository = HolidayRepository(context, dao)
        dao.insertHolidays(listOf(HolidayEntity("2026-07-18", "Legacy", true)))

        val legacy = repository.getHolidaysForRange("2026-01-01", "2026-12-31").first()
        assertTrue(legacy.any { it.date == "2026-01-01" })
        assertTrue(legacy.any { it.date == "2026-07-18" })

        database.withTransaction {
            dao.deleteHolidaysForRange("2026-01-01", "2026-12-31")
            dao.insertHolidays(listOf(HolidayEntity("2026-07-18", "Authoritative", true)))
            dao.insertHolidayDataset(HolidayDatasetEntity(2026))
        }

        val authoritative = repository.getHolidaysForRange("2026-01-01", "2026-12-31").first()
        assertEquals(listOf("2026-07-18"), authoritative.map { it.date })
        assertEquals("Authoritative", authoritative.single().name)
        assertFalse(authoritative.any { it.date == "2026-01-01" })
    }

    @Test
    fun bundled2026DatasetMatchesTheOfficialPublishedContract() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dataset = context.assets.open("holidays/id_2026.json").use { input ->
            HolidayFileValidator.validate(
                HolidayFileValidator.readUtf8(input),
                Json { ignoreUnknownKeys = false }
            ).getOrThrow()
        }

        assertEquals(2026, dataset.year)
        assertEquals(25, dataset.holidays.size)
        assertEquals(17, dataset.holidays.count { it.isNational })
        assertEquals(8, dataset.holidays.count { !it.isNational })
        assertEquals(dataset.holidays.map { it.date }.sorted(), dataset.holidays.map { it.date })
        assertEquals(25, dataset.holidays.map { it.date }.toSet().size)
        assertTrue(dataset.holidays.any { it.date == "2026-01-16" && it.isNational })
        assertTrue(dataset.holidays.any { it.date == "2026-03-19" && it.isNational })
        assertTrue(dataset.holidays.any { it.date == "2026-04-03" && it.isNational })
        assertTrue(dataset.holidays.any { it.date == "2026-05-27" && it.isNational })
        assertTrue(dataset.holidays.any { it.date == "2026-06-16" && it.isNational })
        assertTrue(dataset.holidays.any { it.date == "2026-08-25" && it.isNational })
    }
}
