package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecentMediaEntity::class,
        FavoriteEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        BookmarkEntity::class,
        MountedRootEntity::class,
        StreamBookmarkEntity::class,
        DownloadEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class BexDatabase : RoomDatabase() {
    abstract fun bexDao(): BexDao

    companion object {
        @Volatile
        private var INSTANCE: BexDatabase? = null

        fun getInstance(context: Context): BexDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BexDatabase::class.java,
                    "bex_database"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
