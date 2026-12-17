package com.ellellsee.ladybug.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ellellsee.ladybug.data.local.dao.CyclePhaseEventDao
import com.ellellsee.ladybug.data.local.dao.DailyLogDao
import com.ellellsee.ladybug.data.local.dao.MealEntryDao
import com.ellellsee.ladybug.data.local.entity.CyclePhaseEventEntity
import com.ellellsee.ladybug.data.local.entity.DailyLogEntity
import com.ellellsee.ladybug.data.local.entity.MealEntryEntity

@Database(
    entities = [DailyLogEntity::class, MealEntryEntity::class, CyclePhaseEventEntity::class],
    version = 5,
    exportSchema = false
)
abstract class LadybugDatabase : RoomDatabase() {
    abstract fun dailyLogDao(): DailyLogDao
    abstract fun mealEntryDao(): MealEntryDao
    abstract fun cyclePhaseEventDao(): CyclePhaseEventDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `epochDay` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `proteinGrams` INTEGER NOT NULL,
                        `carbsGrams` INTEGER NOT NULL,
                        `fatGrams` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_meal_entries_epochDay` ON `meal_entries` (`epochDay`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cycle_phase_events` (
                        `epochDay` INTEGER NOT NULL,
                        `phaseName` TEXT NOT NULL,
                        `changedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`epochDay`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `cycle_phase_events` (`epochDay`, `phaseName`, `changedAtMillis`)
                    SELECT `epochDay`, `activePhaseName`, CAST(strftime('%s','now') AS INTEGER) * 1000
                    FROM `daily_logs`
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `meal_entries` ADD COLUMN `externalId` TEXT")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_meal_entries_externalId` ON `meal_entries` (`externalId`)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `cycle_phase_events` ADD COLUMN `source` TEXT NOT NULL DEFAULT 'DEFAULT'"
                )
            }
        }
    }
}
