package com.stark.calendar.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.stark.calendar.di.DatabaseModule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StarkDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        StarkDatabase::class.java
    )

    @Test
    fun migrateOneToTwoCreatesHolidays() {
        val name = "migration_1_2"
        helper.createDatabase(name, 1).apply {
            createEventsTable(this)
            close()
        }

        val database = helper.runMigrationsAndValidate(
            name,
            2,
            true,
            DatabaseModule.MIGRATION_1_2
        )
        assertTrue(database.hasTable("holidays"))
        database.close()
    }

    @Test
    fun migrateTwoToThreeDropsWidgetState() {
        val name = "migration_2_3"
        helper.createDatabase(name, 2).apply {
            createEventsTable(this)
            execSQL(
                "CREATE TABLE `holidays` (`date` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`isNational` INTEGER NOT NULL, PRIMARY KEY(`date`))"
            )
            execSQL("CREATE TABLE `widget_state` (`id` INTEGER PRIMARY KEY NOT NULL, `year` INTEGER NOT NULL, `month` INTEGER NOT NULL)")
            close()
        }

        val database = helper.runMigrationsAndValidate(
            name,
            3,
            true,
            DatabaseModule.MIGRATION_2_3
        )
        assertFalse(database.hasTable("widget_state"))
        database.close()
    }

    @Test
    fun migrateOneToThreeUsesBothMigrations() {
        val name = "migration_1_3"
        helper.createDatabase(name, 1).apply {
            createEventsTable(this)
            close()
        }

        val database = helper.runMigrationsAndValidate(
            name,
            3,
            true,
            DatabaseModule.MIGRATION_1_2,
            DatabaseModule.MIGRATION_2_3
        )
        assertTrue(database.hasTable("holidays"))
        assertFalse(database.hasTable("widget_state"))
        database.close()
    }

    @Test
    fun migrateThreeToFourCreatesEmptyHolidayDatasets() {
        val name = "migration_3_4"
        helper.createDatabase(name, 3).apply {
            createEventsTable(this)
            createHolidaysTable(this)
            execSQL(
                "INSERT INTO holidays(date, name, isNational) " +
                    "VALUES('2027-01-01', 'Legacy import', 1)"
            )
            close()
        }

        val database = helper.runMigrationsAndValidate(
            name,
            4,
            true,
            DatabaseModule.MIGRATION_3_4
        )
        assertTrue(database.hasTable("holiday_datasets"))
        database.query("SELECT COUNT(*) FROM holiday_datasets").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.getInt(0) == 0)
        }
        database.close()
    }

    @Test
    fun migrateOneToFourUsesCompletePath() {
        val name = "migration_1_4"
        helper.createDatabase(name, 1).apply {
            createEventsTable(this)
            close()
        }

        val database = helper.runMigrationsAndValidate(
            name,
            4,
            true,
            DatabaseModule.MIGRATION_1_2,
            DatabaseModule.MIGRATION_2_3,
            DatabaseModule.MIGRATION_3_4
        )
        assertTrue(database.hasTable("holidays"))
        assertTrue(database.hasTable("holiday_datasets"))
        assertFalse(database.hasTable("widget_state"))
        database.close()
    }

    private fun createEventsTable(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE `events` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`title` TEXT NOT NULL, " +
                "`is_all_day` INTEGER NOT NULL, " +
                "`start_datetime` TEXT NOT NULL, " +
                "`end_datetime` TEXT NOT NULL, " +
                "`color_label` TEXT NOT NULL, " +
                "`recurrence_rule` TEXT, " +
                "`recurrence_id` INTEGER, " +
                "`reminder_offset` INTEGER, " +
                "`is_deleted` INTEGER NOT NULL, " +
                "`created_at` TEXT NOT NULL, " +
                "`updated_at` TEXT NOT NULL, " +
                "FOREIGN KEY(`recurrence_id`) REFERENCES `events`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)"
        )
        database.execSQL("CREATE INDEX `index_events_recurrence_id` ON `events` (`recurrence_id`)")
    }

    private fun createHolidaysTable(database: SupportSQLiteDatabase) {
        database.execSQL(
            "CREATE TABLE `holidays` (`date` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                "`isNational` INTEGER NOT NULL, PRIMARY KEY(`date`))"
        )
    }

    private fun SupportSQLiteDatabase.hasTable(name: String): Boolean {
        query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = '$name'").use { cursor ->
            return cursor.moveToFirst()
        }
    }
}
