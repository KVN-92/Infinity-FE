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
        AppFolderEntity::class,
        AppFolderCrossRef::class,
        DownloadItemEntity::class,
        PlannedAchievementEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class InfinityDatabase : RoomDatabase() {
    abstract fun platformDao(): PlatformDao
    abstract fun gameDao(): GameDao
    abstract fun collectionDao(): CollectionDao
    abstract fun customEmulatorDao(): CustomEmulatorDao
    abstract fun appPreferenceDao(): AppPreferenceDao
    abstract fun appFolderDao(): AppFolderDao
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_folders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `accentHex` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_folder_cross_ref` (
                        `folderId` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`folderId`, `packageName`),
                        FOREIGN KEY(`folderId`) REFERENCES `app_folders`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_folder_cross_ref_packageName` ON `app_folder_cross_ref` (`packageName`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `games` ADD COLUMN `fileSizeBytes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `fileLastModifiedMs` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `platforms` ADD COLUMN `childAllowedMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `collections` ADD COLUMN `childAllowedMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `app_preferences` ADD COLUMN `childAllowedMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `app_preferences` ADD COLUMN `childFavoriteMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `completionStatus` TEXT NOT NULL DEFAULT 'UNPLAYED'")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `isMetadataCustomized` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `preferredDisplayTarget` TEXT NOT NULL DEFAULT 'AUTO'")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `retroArchConfigPath` TEXT")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `referenceImagePathsCsv` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `childAllowedMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `childFavoriteMask` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `games` ADD COLUMN `ageRating` TEXT")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `childManualAllowMask` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `games` ADD COLUMN `childManualBlockMask` INTEGER NOT NULL DEFAULT 0")
            }
        }

        const val CURRENT_SCHEMA_VERSION = 6

        fun allMigrations(): Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6
        )

        fun build(
            context: Context,
            allowDestructiveMigration: Boolean = com.infinityfe.app.BuildConfig.DEBUG
        ): InfinityDatabase {
            val builder = Room.databaseBuilder(
                context.applicationContext,
                InfinityDatabase::class.java,
                "infinity_fe.db"
            )
                .addMigrations(*allMigrations())
            if (allowDestructiveMigration) {
                builder.fallbackToDestructiveMigration()
            }
            return builder.build()
        }
    }
}
