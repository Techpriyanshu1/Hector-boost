package com.hector.devicemanager.models

import android.net.Uri

enum class FileCategory(val label: String) {
    MEDIA("Media"),
    DOCUMENT("Documents"),
    ARCHIVE("Archives"),
    APK("APK Packages"),
    LOG_CODE("Logs & Code"),
    OTHER("Other")
}

data class StorageOverview(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usedPercent: Int = 0
)

data class InspectedFileItem(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val category: FileCategory,
    val isLargeFile: Boolean
)

data class FolderInspectionState(
    val selectedTreeUri: Uri? = null,
    val folderLabel: String = "No folder selected",
    val isScanning: Boolean = false,
    val files: List<InspectedFileItem> = emptyList(),
    val categoryBreakdown: Map<FileCategory, Long> = emptyMap(),
    val largeFileThresholdBytes: Long = 10L * 1024L * 1024L,
    val errorMessage: String? = null
)
