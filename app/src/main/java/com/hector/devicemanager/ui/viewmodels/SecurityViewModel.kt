package com.hector.devicemanager.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.models.ApkInspectionResult
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.models.ScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SecurityViewModel(private val container: HectorContainer) : ViewModel() {

    val scanProgress: StateFlow<ScanProgress> = container.securityScannerEngine.progress
    val lastApkInspection: StateFlow<ApkInspectionResult?> = container.securityScannerEngine.lastApkInspection

    private val _selectedMode = MutableStateFlow(ScanMode.MEDIUM)
    val selectedMode: StateFlow<ScanMode> = _selectedMode.asStateFlow()

    private val _isInspectingApk = MutableStateFlow(false)
    val isInspectingApk: StateFlow<Boolean> = _isInspectingApk.asStateFlow()

    private val _apkError = MutableStateFlow<String?>(null)
    val apkError: StateFlow<String?> = _apkError.asStateFlow()

    init {
        viewModelScope.launch {
            val defaultMode = container.settingsDataStore.settingsFlow.first().defaultScanMode
            _selectedMode.value = defaultMode
        }
    }

    fun selectMode(mode: ScanMode) {
        _selectedMode.value = mode
    }

    fun startScan() {
        container.securityScannerEngine.startScan(_selectedMode.value)
    }

    fun togglePause() {
        container.securityScannerEngine.togglePause()
    }

    fun cancelScan() {
        container.securityScannerEngine.cancelScan()
    }

    fun rescan() {
        container.securityScannerEngine.startScan(_selectedMode.value)
    }

    fun inspectApk(uri: Uri) {
        viewModelScope.launch {
            _isInspectingApk.value = true
            _apkError.value = null
            try {
                container.securityScannerEngine.inspectSelectedApk(uri)
            } catch (e: Exception) {
                _apkError.value = e.message ?: "Unable to inspect selected APK."
            } finally {
                _isInspectingApk.value = false
            }
        }
    }

    fun buildPlainTextReport(): String {
        return container.securityScannerEngine.buildPlainTextReport(scanProgress.value)
    }

    class Factory(private val container: HectorContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SecurityViewModel(container) as T
        }
    }
}
