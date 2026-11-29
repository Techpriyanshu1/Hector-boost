package com.hector.devicemanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.data.DeviceStatusEntity
import com.hector.devicemanager.data.GamingSessionEntity
import com.hector.devicemanager.data.ScanHistoryEntity
import com.hector.devicemanager.models.GamingSessionState
import com.hector.devicemanager.models.HectorSettings
import com.hector.devicemanager.models.PerformanceProfile
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.models.SystemSnapshot
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.models.TerminalLogEntry
import com.hector.devicemanager.performance.ProfileCapabilitiesReport
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(private val container: HectorContainer) : ViewModel() {

    val settings: StateFlow<HectorSettings> = container.settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HectorSettings())

    val latestScan: StateFlow<ScanHistoryEntity?> = container.historyRepository.latestScan
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val scanHistory: StateFlow<List<ScanHistoryEntity>> = container.historyRepository.scanHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gamingSessions: StateFlow<List<GamingSessionEntity>> = container.historyRepository.gamingSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deviceStatusHistory: StateFlow<List<DeviceStatusEntity>> = container.historyRepository.deviceStatusHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gamingState: StateFlow<GamingSessionState> = container.gamingModeManager.state

    val terminalLogs: StateFlow<List<TerminalLogEntry>> = HectorEventBus.logs

    private val _snapshot = MutableStateFlow(SystemSnapshot())
    val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

    private val _isForegroundActive = MutableStateFlow(true)
    private var pollingJob: Job? = null
    private var lastDbRecordMillis: Long = 0L

    val profileReport: StateFlow<ProfileCapabilitiesReport> = combine(
        settings,
        _snapshot
    ) { s, snap ->
        container.performanceProfileController.describeProfile(s.performanceProfile, snap.isPowerSaveMode)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        container.performanceProfileController.describeProfile(PerformanceProfile.BALANCED, false)
    )

    init {
        refreshSnapshotNow(recordToHistory = true)
        startForegroundPolling()
    }

    fun setForegroundActive(active: Boolean) {
        _isForegroundActive.value = active
        if (active) {
            refreshSnapshotNow(recordToHistory = false)
            startForegroundPolling()
        } else {
            pollingJob?.cancel()
            pollingJob = null
        }
    }

    fun refreshSnapshotNow(recordToHistory: Boolean = false) {
        viewModelScope.launch {
            val riskyCount = latestScan.value?.riskyCount
            val snap = container.deviceMonitorRepository.collectSnapshot(lastScanRiskyCount = riskyCount)
            _snapshot.value = snap
            container.gamingModeManager.updateThermalLabel(snap.thermalLevel.label)

            val now = System.currentTimeMillis()
            if (recordToHistory || (now - lastDbRecordMillis >= 30_000L && snap.totalRamBytes > 0L)) {
                lastDbRecordMillis = now
                container.historyRepository.recordDeviceStatus(
                    DeviceStatusEntity(
                        timestampMillis = snap.timestampMillis,
                        ramUsagePercent = snap.ramUsagePercent,
                        storageUsagePercent = snap.storageUsagePercent,
                        batteryPercent = snap.batteryPercent.coerceAtLeast(0),
                        thermalLabel = snap.thermalLevel.label,
                        healthScore = snap.healthBreakdown.overallScore
                    )
                )
            }
        }
    }

    private fun startForegroundPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive && _isForegroundActive.value) {
                val intervalSec = if (gamingState.value.isActive) {
                    settings.value.refreshIntervalSec.coerceAtLeast(8)
                } else {
                    settings.value.refreshIntervalSec.coerceIn(2, 60)
                }
                delay(intervalSec * 1000L)
                if (_isForegroundActive.value) {
                    refreshSnapshotNow(recordToHistory = false)
                }
            }
        }
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        viewModelScope.launch {
            container.settingsDataStore.setPerformanceProfile(profile)
            HectorEventBus.log("PROFILE", TerminalLevel.INFO, "Switched HECTOR profile to ${profile.title}")
            startForegroundPolling()
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.setDarkTheme(enabled) }
    }

    fun setMonospacedMetrics(enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.setMonospacedMetrics(enabled) }
    }

    fun setCompactDensity(enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.setCompactDensity(enabled) }
    }

    fun setRefreshIntervalSec(sec: Int) {
        viewModelScope.launch {
            container.settingsDataStore.setRefreshIntervalSec(sec)
            startForegroundPolling()
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.setHapticFeedback(enabled) }
    }

    fun setSecurityNotifications(enabled: Boolean) {
        viewModelScope.launch { container.settingsDataStore.setSecurityNotifications(enabled) }
    }

    fun setDefaultScanMode(mode: ScanMode) {
        viewModelScope.launch { container.settingsDataStore.setDefaultScanMode(mode) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.historyRepository.clearAllHistory()
            HectorEventBus.log("HISTORY", TerminalLevel.WARN, "Cleared local scan, gaming, and telemetry history.")
        }
    }

    fun clearTerminalLogs() {
        HectorEventBus.clear()
    }

    class Factory(private val container: HectorContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
