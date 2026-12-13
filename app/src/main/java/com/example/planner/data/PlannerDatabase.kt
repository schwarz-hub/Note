package com.example.planner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Hlavná Room databáza aplikácie Dark Planner (verzia 2 s farbami a upozorneniami).
 */
@Database(
    entities = [NoteEntity::class, TaskEntity::class, CalendarEventEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class PlannerDatabase : RoomDatabase() {

    abstract fun plannerDao(): PlannerDao

    companion object {
        @Volatile
        private var INSTANCE: PlannerDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'AMBER'")
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderTimeMillis INTEGER")
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderSoundId TEXT NOT NULL DEFAULT 'scifi_01'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'DEFAULT'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calendar_events` (
                        `id` TEXT NOT NULL,
                        `calendarId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER NOT NULL,
                        `isAllDay` INTEGER NOT NULL,
                        `year` INTEGER NOT NULL,
                        `month` INTEGER NOT NULL,
                        `dayOfMonth` INTEGER NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `accountEmail` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PlannerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlannerDatabase::class.java,
                    "dark_planner.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
