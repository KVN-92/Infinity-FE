package com.infinityfe.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlatformEntity::class,
        GameEntity::class,
        CollectionEntity::class,
        GameCollectionCrossRef::class,
        CustomEmulatorEntity::class,
        AppPreferenceEntity::class,
        DownloadItemEntity::class,
        PlannedAchievementEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class InfinityDatabase : RoomDatabase() {
    abstract fun platformDao(): PlatformDao
    abstract fun gameDao(): GameDao
    abstract fun collectionDao(): CollectionDao
    abstract fun customEmulatorDao(): CustomEmulatorDao
    abstract fun appPreferenceDao(): AppPreferenceDao
    abstract fun downloadDao(): DownloadDao
    abstract fun plannedAchievementDao(): PlannedAchievementDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `download_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `rommRomId` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `platformId` TEXT NOT NULL,
                        `platformName` TEXT NOT NULL,
                        `rommPlatformSlug` TEXT NOT NULL,
                        `downloadUrl` TEXT NOT NULL,
                        `coverUrl` TEXT,
                        `destinationPath` TEXT NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `downloadedBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        `localGameId` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_download_items_status` ON `download_items` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_download_items_rommRomId` ON `download_items` (`rommRomId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `planned_achievements` (
                        `achievementId` INTEGER NOT NULL,
                        `gameId` INTEGER NOT NULL,
                        `gameTitle` TEXT NOT NULL,
                        `consoleName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `points` INTEGER NOT NULL,
                        `trueRatio` INTEGER NOT NULL,
                        `achievementType` TEXT,
                        `badgeName` TEXT NOT NULL,
                        `unlockRatePercent` REAL NOT NULL,
                        `priority` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        PRIMARY KEY(`achievementId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_achievements_gameId` ON `planned_achievements` (`gameId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_planned_achievements_priority` ON `planned_achievements` (`priority`)")
            }
        }

        fun build(context: Context): InfinityDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                InfinityDatabase::class.java,
                "infinity_fe.db"
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
