package com.hector.devicemanager.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.models.FileCategory
import com.hector.devicemanager.models.FolderInspectionState
import com.hector.devicemanager.models.InspectedFileItem
import com.hector.devicemanager.models.StorageOverview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class StorageViewModel(private val container: HectorContainer) : ViewModel() {

    private val _overview = MutableStateFlow(container.storageManagerRepository.getInternalStorageOverview())
    val overview: StateFlow<StorageOverview> = _overview.asStateFlow()

    private val _folderState = MutableStateFlow(FolderInspectionState())
    val folderState: StateFlow<FolderInspectionState> = _folderState.asStateFlow()

    private val _selectedCategory = MutableStateFlow<FileCategory?>(null)
    val selectedCategory: StateFlow<FileCategory?> = _selectedCategory.asStateFlow()

    private val _largeFilesOnly = MutableStateFlow(false)
    val largeFilesOnly: StateFlow<Boolean> = _largeFilesOnly.asStateFlow()

    private val _pendingDeleteFile = MutableStateFlow<InspectedFileItem?>(null)
    val pendingDeleteFile: StateFlow<InspectedFileItem?> = _pendingDeleteFile.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun refreshOverview() {
        _overview.value = container.storageManagerRepository.getInternalStorageOverview()
    }

    fun inspectFolder(treeUri: Uri) {
        viewModelScope.launch {
            _folderState.update { it.copy(isScanning = true, errorMessage = null) }
            val result = container.storageManagerRepository.inspectSafFolder(treeUri)
            _folderState.value = result
            refreshOverview()
        }
    }

    fun setCategoryFilter(category: FileCategory?) {
        _selectedCategory.value = category
    }

    fun setLargeFilesOnly(enabled: Boolean) {
        _largeFilesOnly.value = enabled
    }

    fun requestDeleteConfirmation(item: InspectedFileItem) {
        _pendingDeleteFile.value = item
    }

    fun dismissDeleteConfirmation() {
        _pendingDeleteFile.value = null
    }

    fun confirmDeletePendingFile() {
        val target = _pendingDeleteFile.value ?: return
        _pendingDeleteFile.value = null
        viewModelScope.launch {
            val deleted = container.storageManagerRepository.deleteSafFile(target.uri, target.displayName)
            if (deleted) {
                _folderState.update { state ->
                    val remaining = state.files.filterNot { it.uri == target.uri }
                    val breakdown = FileCategory.entries.associateWith { cat ->
                        remaining.filter { it.category == cat }.sumOf { it.sizeBytes }
                    }.filterValues { it > 0L }
                    state.copy(files = remaining, categoryBreakdown = breakdown)
                }
                refreshOverview()
                _statusMessage.value = "Deleted ${target.displayName}"
            } else {
                _statusMessage.value = "Could not delete ${target.displayName}"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(private val container: HectorContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StorageViewModel(container) as T
        }
    }
}
