package com.habitflow.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.habitflow.app.data.local.dao.FitnessDao
import com.habitflow.app.data.local.dao.HabitDao
import com.habitflow.app.data.local.dao.JournalDao
import com.habitflow.app.data.local.dao.ReminderDao
import com.habitflow.app.data.local.dao.SalahDao
import com.habitflow.app.data.local.dao.StudyDao
import com.habitflow.app.data.local.dao.UserSettingsDao
import com.habitflow.app.data.local.entity.DailyFitnessSummaryEntity
import com.habitflow.app.data.local.entity.ETCBookEntity
import com.habitflow.app.data.local.entity.ETCReadingLogEntity
import com.habitflow.app.data.local.entity.FitnessActivityEntity
import com.habitflow.app.data.local.entity.FitnessSyncStateEntity
import com.habitflow.app.data.local.entity.HabitEntity
import com.habitflow.app.data.local.entity.HabitLogEntity
import com.habitflow.app.data.local.entity.HadithRecordEntity
import com.habitflow.app.data.local.entity.JournalEntity
import com.habitflow.app.data.local.entity.QuranRecordEntity
import com.habitflow.app.data.local.entity.ReminderEntity
import com.habitflow.app.data.local.entity.SLYBookEntity
import com.habitflow.app.data.local.entity.SLYReadingLogEntity
import com.habitflow.app.data.local.entity.SalahLogEntity
import com.habitflow.app.data.local.entity.TESRecordEntity
import com.habitflow.app.data.local.entity.UserSettingsEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        TESRecordEntity::class,
        SLYBookEntity::class,
        SLYReadingLogEntity::class,
        ETCBookEntity::class,
        ETCReadingLogEntity::class,
        QuranRecordEntity::class,
        HadithRecordEntity::class,
        SalahLogEntity::class,
        JournalEntity::class,
        ReminderEntity::class,
        UserSettingsEntity::class,
        FitnessActivityEntity::class,
        DailyFitnessSummaryEntity::class,
        FitnessSyncStateEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class HabitFlowDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun studyDao(): StudyDao
    abstract fun salahDao(): SalahDao
    abstract fun journalDao(): JournalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun fitnessDao(): FitnessDao

    companion object {
        private const val DB_NAME = "habitflow_database.db"

        @Volatile
        private var INSTANCE: HabitFlowDatabase? = null

        /**
         * Preserves all existing v1 user data while introducing Fitness & Health Connect tables.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `fitness_activities` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `healthConnectId` TEXT NOT NULL,
                        `activityType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `startTimeMillis` INTEGER NOT NULL,
                        `endTimeMillis` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `distanceMeters` REAL,
                        `caloriesKcal` REAL,
                        `avgHeartRateBpm` REAL,
                        `avgSpeedMps` REAL,
                        `sourcePackage` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `deviceName` TEXT,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_fitness_activities_healthConnectId` ON `fitness_activities` (`healthConnectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fitness_activities_date` ON `fitness_activities` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fitness_activities_activityType` ON `fitness_activities` (`activityType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fitness_activities_startTimeMillis` ON `fitness_activities` (`startTimeMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_fitness_summaries` (
                        `date` TEXT NOT NULL,
                        `totalSteps` INTEGER NOT NULL,
                        `walkingDistanceMeters` REAL NOT NULL,
                        `cyclingDistanceMeters` REAL NOT NULL,
                        `runningDistanceMeters` REAL NOT NULL,
                        `totalDistanceMeters` REAL NOT NULL,
                        `totalExerciseDurationMinutes` INTEGER NOT NULL,
                        `activeCaloriesKcal` REAL,
                        `totalCaloriesKcal` REAL,
                        `avgHeartRateBpm` REAL,
                        `minHeartRateBpm` INTEGER,
                        `maxHeartRateBpm` INTEGER,
                        `heartPoints` REAL,
                        `heartPointsSource` TEXT,
                        `primarySourceName` TEXT NOT NULL,
                        `sourcePackagesCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `fitness_sync_state` (
                        `id` INTEGER NOT NULL,
                        `isConnected` INTEGER NOT NULL,
                        `changesToken` TEXT,
                        `lastSyncTimeMillis` INTEGER,
                        `lastSyncStatus` TEXT NOT NULL,
                        `lastErrorMessage` TEXT,
                        `grantedPermissionsCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun getInstance(context: Context): HabitFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HabitFlowDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            db.execSQL("PRAGMA foreign_keys=ON;")
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
