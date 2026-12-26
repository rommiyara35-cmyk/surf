package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteSpotEntity::class,
        ForecastCacheEntity::class,
        AlertRuleEntity::class,
        ForecastSnapshotEntity::class,
        AlertLogEntity::class,
        CustomCamEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SurfDatabase : RoomDatabase() {
    abstract fun surfDao(): SurfDao

    companion object {
        @Volatile
        private var INSTANCE: SurfDatabase? = null

        fun getInstance(context: Context): SurfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SurfDatabase::class.java,
                    "gal_israel_surf.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
