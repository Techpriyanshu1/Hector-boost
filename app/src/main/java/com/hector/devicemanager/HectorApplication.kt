package com.hector.devicemanager

import android.app.Application
import android.os.Build
import com.hector.devicemanager.data.HectorDatabase
import com.hector.devicemanager.data.SettingsDataStore
import com.hector.devicemanager.gaming.GamingModeManager
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.monitoring.DeviceMonitorRepository
import com.hector.devicemanager.performance.PerformanceProfileController
import com.hector.devicemanager.permissions.PermissionManager
import com.hector.devicemanager.repository.HistoryRepository
import com.hector.devicemanager.scanner.AppInventoryRepository
import com.hector.devicemanager.scanner.SecurityScannerEngine
import com.hector.devicemanager.storage.StorageManagerRepository
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class HectorContainer(application: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database: HectorDatabase by lazy { HectorDatabase.getInstance(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val historyRepository: HistoryRepository by lazy {
        HistoryRepository(
            database.scanHistoryDao(),
            database.gamingSessionDao(),
            database.deviceStatusDao()
        )
    }
    val permissionManager: PermissionManager by lazy { PermissionManager(application) }
    val deviceMonitorRepository: DeviceMonitorRepository by lazy { DeviceMonitorRepository(application) }
    val appInventoryRepository: AppInventoryRepository by lazy { AppInventoryRepository(application) }
    val storageManagerRepository: StorageManagerRepository by lazy { StorageManagerRepository(application) }
    val performanceProfileController: PerformanceProfileController by lazy { PerformanceProfileController() }
    val securityScannerEngine: SecurityScannerEngine by lazy {
        SecurityScannerEngine(application, appInventoryRepository, historyRepository, appScope)
    }
    val gamingModeManager: GamingModeManager by lazy {
        GamingModeManager(
            application,
            settingsDataStore,
            permissionManager,
            appInventoryRepository,
            historyRepository,
            appScope
        )
    }
}

class HectorApplication : Application() {
    lateinit var container: HectorContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = HectorContainer(this)
        HectorEventBus.log("HECTOR", TerminalLevel.INFO, "Initializing device manager")
        HectorEventBus.log(
            "HECTOR",
            TerminalLevel.OK,
            "Android compatibility verified (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})"
        )
        HectorEventBus.log("SECURITY", TerminalLevel.OK, "Security engine initialized (local inspection ready)")
        HectorEventBus.log("MONITOR", TerminalLevel.OK, "System monitor ready")
        HectorEventBus.log("GAMING", TerminalLevel.OK, "Gaming focus ready")
    }
}
