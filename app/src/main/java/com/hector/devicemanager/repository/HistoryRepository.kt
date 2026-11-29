package com.hector.devicemanager.repository

import com.hector.devicemanager.data.DeviceStatusDao
import com.hector.devicemanager.data.DeviceStatusEntity
import com.hector.devicemanager.data.GamingSessionDao
import com.hector.devicemanager.data.GamingSessionEntity
import com.hector.devicemanager.data.ScanHistoryDao
import com.hector.devicemanager.data.ScanHistoryEntity
import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val scanHistoryDao: ScanHistoryDao,
    private val gamingSessionDao: GamingSessionDao,
    private val deviceStatusDao: DeviceStatusDao
) {
    val scanHistory: Flow<List<ScanHistoryEntity>> = scanHistoryDao.observeAll()
    val latestScan: Flow<ScanHistoryEntity?> = scanHistoryDao.observeLatest()
    val gamingSessions: Flow<List<GamingSessionEntity>> = gamingSessionDao.observeAll()
    val deviceStatusHistory: Flow<List<DeviceStatusEntity>> = deviceStatusDao.observeRecent()

    suspend fun recordScan(entry: ScanHistoryEntity): Long = scanHistoryDao.insert(entry)

    suspend fun recordGamingSession(entry: GamingSessionEntity): Long = gamingSessionDao.insert(entry)

    suspend fun recordDeviceStatus(entry: DeviceStatusEntity) {
        deviceStatusDao.insert(entry)
        deviceStatusDao.trimOldEntries()
    }

    suspend fun clearScanHistory() = scanHistoryDao.clearAll()

    suspend fun clearGamingHistory() = gamingSessionDao.clearAll()

    suspend fun clearDeviceStatusHistory() = deviceStatusDao.clearAll()

    suspend fun clearAllHistory() {
        scanHistoryDao.clearAll()
        gamingSessionDao.clearAll()
        deviceStatusDao.clearAll()
    }
}
