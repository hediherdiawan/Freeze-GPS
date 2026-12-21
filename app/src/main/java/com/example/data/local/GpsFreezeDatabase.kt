package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteLocationEntity::class,
        TestSessionEntity::class,
        ConfigAuditLogEntity::class,
        LocationAccessLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GpsFreezeDatabase : RoomDatabase() {
    abstract fun dao(): GpsFreezeDao

    companion object {
        @Volatile
        private var INSTANCE: GpsFreezeDatabase? = null

        fun getInstance(context: Context): GpsFreezeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GpsFreezeDatabase::class.java,
                    "gps_freeze_pro.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
