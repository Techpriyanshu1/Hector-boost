package com.hector.devicemanager.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val scanMode: String,
    val totalInspected: Int,
    val findingsCount: Int,
    val riskyCount: Int,
    val durationMillis: Long,
    val status: String,
    val threatIntelAvailable: Boolean,
    val reportText: String
)

@Entity(tableName = "gaming_sessions")
data class GamingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val durationSeconds: Long,
    val dndActivated: Boolean,
    val protectedAppsCount: Int,
    val peakThermalLabel: String
)

@Entity(tableName = "device_status_history")
data class DeviceStatusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val ramUsagePercent: Int,
    val storageUsagePercent: Int,
    val batteryPercent: Int,
    val thermalLabel: String,
    val healthScore: Int
)
