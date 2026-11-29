package com.hector.devicemanager.models

enum class PerformanceProfile(
    val title: String,
    val shortLabel: String,
    val defaultRefreshSec: Int,
    val animationsReduced: Boolean,
    val thermalMonitorActive: Boolean,
    val summary: String
) {
    LOW_POWER(
        title = "Low Power Mode",
        shortLabel = "LOW POWER",
        defaultRefreshSec = 15,
        animationsReduced = true,
        thermalMonitorActive = false,
        summary = "Minimizes HECTOR animations, reduces telemetry polling to 15s, and defers non-essential checks."
    ),
    BALANCED(
        title = "Balanced Mode",
        shortLabel = "BALANCED",
        defaultRefreshSec = 5,
        animationsReduced = false,
        thermalMonitorActive = true,
        summary = "Default command profile with 5s telemetry refresh, moderate transitions, and normal alerts."
    ),
    HIGH_PERFORMANCE(
        title = "High Performance Mode",
        shortLabel = "HIGH PERF",
        defaultRefreshSec = 2,
        animationsReduced = false,
        thermalMonitorActive = true,
        summary = "Fast 2s foreground telemetry refresh and active thermal monitoring while HECTOR is open."
    )
}

enum class ThermalLevel(val label: String, val isWarning: Boolean) {
    NONE("Nominal", false),
    LIGHT("Light Warmth", false),
    MODERATE("Moderate Thermal Load", true),
    SEVERE("Severe Thermal Throttling", true),
    CRITICAL("Critical Thermal State", true),
    EMERGENCY("Emergency Thermal Shutdown Risk", true),
    UNAVAILABLE("Unavailable on this API/Device", false)
}

data class HealthScoreBreakdown(
    val overallScore: Int = 0,
    val statusLabel: String = "INITIALIZING",
    val ramScore: Int = 0,
    val storageScore: Int = 0,
    val thermalScore: Int = 0,
    val securityScore: Int = 0
)

data class SystemSnapshot(
    val deviceModel: String = "",
    val manufacturer: String = "",
    val brand: String = "",
    val androidRelease: String = "",
    val sdkInt: Int = 0,
    val securityPatch: String = "",
    val board: String = "",
    val hardware: String = "",
    val supportedAbis: List<String> = emptyList(),
    val processorCount: Int = 0,
    val cpuModelName: String = "Unavailable",
    val cpuMaxFreqKhz: Long? = null,
    val totalRamBytes: Long = 0L,
    val availRamBytes: Long = 0L,
    val usedRamBytes: Long = 0L,
    val ramUsagePercent: Int = 0,
    val isLowMemory: Boolean = false,
    val totalStorageBytes: Long = 0L,
    val freeStorageBytes: Long = 0L,
    val usedStorageBytes: Long = 0L,
    val storageUsagePercent: Int = 0,
    val batteryPercent: Int = -1,
    val batteryStatusLabel: String = "Unknown",
    val isCharging: Boolean = false,
    val chargingSource: String = "None",
    val batteryTempCelsius: Float? = null,
    val batteryVoltageMv: Int? = null,
    val thermalLevel: ThermalLevel = ThermalLevel.UNAVAILABLE,
    val isPowerSaveMode: Boolean = false,
    val installedAppCount: Int = 0,
    val userAppCount: Int = 0,
    val systemAppCount: Int = 0,
    val screenResolution: String = "",
    val densityDpi: Int = 0,
    val refreshRateHz: Float = 60f,
    val uptimeMillis: Long = 0L,
    val timestampMillis: Long = 0L,
    val healthBreakdown: HealthScoreBreakdown = HealthScoreBreakdown()
)
