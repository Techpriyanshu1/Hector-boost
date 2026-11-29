package com.hector.devicemanager.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<ScanHistoryEntity>>

    @Query("SELECT * FROM scan_history ORDER BY timestampMillis DESC LIMIT 1")
    fun observeLatest(): Flow<ScanHistoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScanHistoryEntity): Long

    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}

@Dao
interface GamingSessionDao {
    @Query("SELECT * FROM gaming_sessions ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<GamingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GamingSessionEntity): Long

    @Query("DELETE FROM gaming_sessions")
    suspend fun clearAll()
}

@Dao
interface DeviceStatusDao {
    @Query("SELECT * FROM device_status_history ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecent(): Flow<List<DeviceStatusEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DeviceStatusEntity): Long

    @Query("DELETE FROM device_status_history WHERE id NOT IN (SELECT id FROM device_status_history ORDER BY timestampMillis DESC LIMIT 60)")
    suspend fun trimOldEntries()

    @Query("DELETE FROM device_status_history")
    suspend fun clearAll()
}
