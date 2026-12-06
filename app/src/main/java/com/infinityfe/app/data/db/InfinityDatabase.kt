package com.infinityfe.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlatformEntity::class,
        GameEntity::class,
        CollectionEntity::class,
        GameCollectionCrossRef::class,
        CustomEmulatorEntity::class,
        AppPreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class InfinityDatabase : RoomDatabase() {
    abstract fun platformDao(): PlatformDao
    abstract fun gameDao(): GameDao
    abstract fun collectionDao(): CollectionDao
    abstract fun customEmulatorDao(): CustomEmulatorDao
    abstract fun appPreferenceDao(): AppPreferenceDao

    companion object {
        fun build(context: Context): InfinityDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                InfinityDatabase::class.java,
                "infinity_fe.db"
            ).build()
        }
    }
}
