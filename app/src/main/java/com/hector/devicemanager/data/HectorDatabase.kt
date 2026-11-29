package com.hector.devicemanager.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ScanHistoryEntity::class,
        GamingSessionEntity::class,
        DeviceStatusEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HectorDatabase : RoomDatabase() {
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun gamingSessionDao(): GamingSessionDao
    abstract fun deviceStatusDao(): DeviceStatusDao

    companion object {
        @Volatile
        private var INSTANCE: HectorDatabase? = null

        fun getInstance(context: Context): HectorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HectorDatabase::class.java,
                    "hector_command_center.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
