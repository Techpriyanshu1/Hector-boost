package com.hector.devicemanager.monitoring

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import com.hector.devicemanager.models.HealthScoreBreakdown
import com.hector.devicemanager.models.SystemSnapshot
import com.hector.devicemanager.models.ThermalLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DeviceMonitorRepository(private val context: Context) {

    suspend fun collectSnapshot(lastScanRiskyCount: Int? = null): SystemSnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        // RAM
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { activityManager?.getMemoryInfo(memInfo) }
        val totalRam = memInfo.totalMem.coerceAtLeast(0L)
        val availRam = memInfo.availMem.coerceAtLeast(0L)
        val usedRam = (totalRam - availRam).coerceAtLeast(0L)
        val ramPct = if (totalRam > 0L) ((usedRam * 100L) / totalRam).toInt().coerceIn(0, 100) else 0

        // Internal Storage
        val (totalStorage, freeStorage) = readInternalStorage()
        val usedStorage = (totalStorage - freeStorage).coerceAtLeast(0L)
        val storagePct = if (totalStorage > 0L) ((usedStorage * 100L) / totalStorage).toInt().coerceIn(0, 100) else 0

        // Battery
        val batteryData = readBatteryState()

        // Thermal & Power Save
        val thermalLevel = readThermalLevel(powerManager)
        val isPowerSave = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false)

        // Installed Applications Count (public PackageManager API)
        val (totalApps, userApps, systemApps) = readInstalledAppCounts()

        // Display
        val (resolution, dpi, refreshHz) = readDisplayInfo(windowManager)

        // CPU public info
        val cpuName = readCpuModelName()
        val maxFreqKhz = readCpuMaxFreqKhz()

        val health = computeHealthScore(
            ramUsagePercent = ramPct,
            storageUsagePercent = storagePct,
            thermalLevel = thermalLevel,
            batteryPercent = batteryData.percent,
            lastScanRiskyCount = lastScanRiskyCount
        )

        SystemSnapshot(
            deviceModel = formatDeviceModel(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            securityPatch = Build.VERSION.SECURITY_PATCH ?: "Unavailable",
            board = Build.BOARD.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            supportedAbis = Build.SUPPORTED_ABIS?.toList() ?: emptyList(),
            processorCount = Runtime.getRuntime().availableProcessors(),
            cpuModelName = cpuName,
            cpuMaxFreqKhz = maxFreqKhz,
            totalRamBytes = totalRam,
            availRamBytes = availRam,
            usedRamBytes = usedRam,
            ramUsagePercent = ramPct,
            isLowMemory = memInfo.lowMemory,
            totalStorageBytes = totalStorage,
            freeStorageBytes = freeStorage,
            usedStorageBytes = usedStorage,
            storageUsagePercent = storagePct,
            batteryPercent = batteryData.percent,
            batteryStatusLabel = batteryData.statusLabel,
            isCharging = batteryData.isCharging,
            chargingSource = batteryData.sourceLabel,
            batteryTempCelsius = batteryData.tempCelsius,
            batteryVoltageMv = batteryData.voltageMv,
            thermalLevel = thermalLevel,
            isPowerSaveMode = isPowerSave,
            installedAppCount = totalApps,
            userAppCount = userApps,
            systemAppCount = systemApps,
            screenResolution = resolution,
            densityDpi = dpi,
            refreshRateHz = refreshHz,
            uptimeMillis = SystemClock.elapsedRealtime(),
            timestampMillis = now,
            healthBreakdown = health
        )
    }

    private fun formatDeviceModel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model".trim()
        }.ifBlank { "Android Device" }
    }

    private fun readInternalStorage(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.blockSizeLong * stat.blockCountLong
            val avail = stat.blockSizeLong * stat.availableBlocksLong
            total to avail
        } catch (_: Exception) {
            0L to 0L
        }
    }

    private data class BatteryReading(
        val percent: Int,
        val statusLabel: String,
        val isCharging: Boolean,
        val sourceLabel: String,
        val tempCelsius: Float?,
        val voltageMv: Int?
    )

    private fun readBatteryState(): BatteryReading {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent == null) {
                return BatteryReading(-1, "Unavailable", false, "None", null, null)
            }
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            val voltageRaw = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)

            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val statusLabel = when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
                BatteryManager.BATTERY_STATUS_FULL -> "Full"
                BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
                else -> "Unknown"
            }
            val sourceLabel = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> "Battery"
            }
            val tempC = if (tempRaw != Int.MIN_VALUE && tempRaw > -200 && tempRaw < 1500) tempRaw / 10f else null
            val voltage = if (voltageRaw > 0) voltageRaw else null
            BatteryReading(pct, statusLabel, isCharging, sourceLabel, tempC, voltage)
        } catch (_: Exception) {
            BatteryReading(-1, "Unavailable", false, "None", null, null)
        }
    }

    private fun readThermalLevel(powerManager: PowerManager?): ThermalLevel {
        if (powerManager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return ThermalLevel.UNAVAILABLE
        }
        return try {
            when (powerManager.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> ThermalLevel.NONE
                PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.LIGHT
                PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.MODERATE
                PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.SEVERE
                PowerManager.THERMAL_STATUS_CRITICAL -> ThermalLevel.CRITICAL
                PowerManager.THERMAL_STATUS_EMERGENCY,
                PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalLevel.EMERGENCY
                else -> ThermalLevel.UNAVAILABLE
            }
        } catch (_: Exception) {
            ThermalLevel.UNAVAILABLE
        }
    }

    private fun readInstalledAppCounts(): Triple<Int, Int, Int> {
        return try {
            val pm = context.packageManager
            val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
            var systemCount = 0
            var userCount = 0
            for (app in apps) {
                val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (isSystem) systemCount++ else userCount++
            }
            Triple(apps.size, userCount, systemCount)
        } catch (_: Exception) {
            Triple(0, 0, 0)
        }
    }

    private fun readDisplayInfo(windowManager: WindowManager?): Triple<String, Int, Float> {
        return try {
            val metrics: DisplayMetrics = context.resources.displayMetrics
            val dpi = metrics.densityDpi
            val (width, height) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && windowManager != null) {
                val bounds = windowManager.currentWindowMetrics.bounds
                bounds.width() to bounds.height()
            } else {
                metrics.widthPixels to metrics.heightPixels
            }
            val refreshRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { context.display?.refreshRate }.getOrNull() ?: 60f
            } else {
                @Suppress("DEPRECATION")
                runCatching { windowManager?.defaultDisplay?.refreshRate }.getOrNull() ?: 60f
            }
            Triple("${width}x${height}", dpi, refreshRate)
        } catch (_: Exception) {
            Triple("Unavailable", 0, 60f)
        }
    }

    private fun readCpuModelName(): String {
        return try {
            val cpuInfo = File("/proc/cpuinfo")
            if (!cpuInfo.exists() || !cpuInfo.canRead()) {
                return Build.HARDWARE.ifBlank { "Unavailable" }
            }
            val lines = cpuInfo.readLines()
            val hardwareLine = lines.firstOrNull {
                it.startsWith("Hardware", ignoreCase = true) ||
                    it.startsWith("model name", ignoreCase = true)
            }
            hardwareLine?.substringAfter(':')?.trim()?.ifBlank { null }
                ?: Build.HARDWARE.ifBlank { "Unavailable" }
        } catch (_: Exception) {
            Build.HARDWARE.ifBlank { "Unavailable" }
        }
    }

    private fun readCpuMaxFreqKhz(): Long? {
        return try {
            val file = File("/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_max_freq")
            if (file.exists() && file.canRead()) {
                file.readText().trim().toLongOrNull()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeHealthScore(
        ramUsagePercent: Int,
        storageUsagePercent: Int,
        thermalLevel: ThermalLevel,
        batteryPercent: Int,
        lastScanRiskyCount: Int?
    ): HealthScoreBreakdown {
        val ramScore = (100 - ((ramUsagePercent - 55).coerceAtLeast(0) * 2)).coerceIn(25, 100)
        val storageScore = (100 - ((storageUsagePercent - 65).coerceAtLeast(0) * 3)).coerceIn(20, 100)
        val thermalScore = when (thermalLevel) {
            ThermalLevel.NONE -> 100
            ThermalLevel.LIGHT -> 90
            ThermalLevel.MODERATE -> 72
            ThermalLevel.SEVERE -> 48
            ThermalLevel.CRITICAL -> 25
            ThermalLevel.EMERGENCY -> 10
            ThermalLevel.UNAVAILABLE -> 85
        }
        val securityScore = when {
            lastScanRiskyCount == null -> 75
            lastScanRiskyCount == 0 -> 100
            lastScanRiskyCount <= 2 -> 82
            lastScanRiskyCount <= 5 -> 65
            else -> 45
        }
        val batteryPenalty = if (batteryPercent in 0..14) 8 else 0
        val overall = ((ramScore * 0.25) + (storageScore * 0.25) + (thermalScore * 0.25) + (securityScore * 0.25) - batteryPenalty)
            .toInt()
            .coerceIn(0, 100)

        val statusLabel = when {
            overall >= 85 -> "OPTIMAL"
            overall >= 65 -> "NOMINAL"
            overall >= 45 -> "ELEVATED LOAD"
            else -> "ATTENTION"
        }

        return HealthScoreBreakdown(
            overallScore = overall,
            statusLabel = statusLabel,
            ramScore = ramScore,
            storageScore = storageScore,
            thermalScore = thermalScore,
            securityScore = securityScore
        )
    }
}
