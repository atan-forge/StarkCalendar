package com.stark.calendar.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.stark.calendar.data.local.StarkDatabase
import com.stark.calendar.data.local.dao.EventDao
import com.stark.calendar.data.local.dao.HolidayDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `holidays` " +
                    "(`date` TEXT NOT NULL, `name` TEXT NOT NULL, " +
                    "`isNational` INTEGER NOT NULL, PRIMARY KEY(`date`))"
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP TABLE IF EXISTS `widget_state`")
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `holiday_datasets` " +
                    "(`year` INTEGER NOT NULL, PRIMARY KEY(`year`))"
            )
        }
    }

    @Provides
    @Singleton
    fun provideStarkDatabase(
        @ApplicationContext context: Context
    ): StarkDatabase {
        return Room.databaseBuilder(
            context,
            StarkDatabase::class.java,
            StarkDatabase.DATABASE_NAME
        )
        .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
        .build()
    }

    @Provides
    @Singleton
    fun provideEventDao(db: StarkDatabase): EventDao = db.eventDao()

    @Provides
    @Singleton
    fun provideHolidayDao(db: StarkDatabase): HolidayDao = db.holidayDao()
}
