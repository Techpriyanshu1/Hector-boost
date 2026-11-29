package com.hector.devicemanager.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import com.hector.devicemanager.models.FileCategory
import com.hector.devicemanager.models.FolderInspectionState
import com.hector.devicemanager.models.InspectedFileItem
import com.hector.devicemanager.models.StorageOverview
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StorageManagerRepository(private val context: Context) {

    fun getInternalStorageOverview(): StorageOverview {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.blockSizeLong * stat.blockCountLong
            val free = stat.blockSizeLong * stat.availableBlocksLong
            val used = (total - free).coerceAtLeast(0L)
            val pct = if (total > 0L) ((used * 100L) / total).toInt().coerceIn(0, 100) else 0
            StorageOverview(
                totalBytes = total,
                usedBytes = used,
                freeBytes = free,
                usedPercent = pct
            )
        } catch (_: Exception) {
            StorageOverview()
        }
    }

    suspend fun inspectSafFolder(treeUri: Uri, largeFileThresholdBytes: Long = 10L * 1024L * 1024L): FolderInspectionState =
        withContext(Dispatchers.IO) {
            try {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }

                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val folderLabel = rootDocId.substringAfter(':', rootDocId).ifBlank { "Selected Folder" }
                val collected = mutableListOf<InspectedFileItem>()

                traverseTree(
                    treeUri = treeUri,
                    parentDocId = rootDocId,
                    largeThreshold = largeFileThresholdBytes,
                    out = collected,
                    depth = 0
                )

                val sorted = collected.sortedByDescending { it.sizeBytes }
                val breakdown = FileCategory.entries.associateWith { cat ->
                    sorted.filter { it.category == cat }.sumOf { it.sizeBytes }
                }.filterValues { it > 0L }

                HectorEventBus.log(
                    "STORAGE",
                    TerminalLevel.OK,
                    "Inspected SAF folder '$folderLabel': ${sorted.size} files found."
                )

                FolderInspectionState(
                    selectedTreeUri = treeUri,
                    folderLabel = folderLabel,
                    isScanning = false,
                    files = sorted,
                    categoryBreakdown = breakdown,
                    largeFileThresholdBytes = largeFileThresholdBytes
                )
            } catch (e: Exception) {
                HectorEventBus.log("STORAGE", TerminalLevel.ERROR, "SAF folder inspection failed: ${e.message}")
                FolderInspectionState(
                    selectedTreeUri = treeUri,
                    folderLabel = "Inspection failed",
                    isScanning = false,
                    errorMessage = e.message ?: "Unable to read selected folder."
                )
            }
        }

    suspend fun deleteSafFile(fileUri: Uri, displayName: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val deleted = DocumentsContract.deleteDocument(context.contentResolver, fileUri)
            if (deleted) {
                HectorEventBus.log("STORAGE", TerminalLevel.WARN, "User deleted file: $displayName")
            } else {
                HectorEventBus.log("STORAGE", TerminalLevel.ERROR, "OS refused deletion for: $displayName")
            }
            deleted
        } catch (e: Exception) {
            HectorEventBus.log("STORAGE", TerminalLevel.ERROR, "Delete error for $displayName: ${e.message}")
            false
        }
    }

    private fun traverseTree(
        treeUri: Uri,
        parentDocId: String,
        largeThreshold: Long,
        out: MutableList<InspectedFileItem>,
        depth: Int
    ) {
        if (depth > 4 || out.size >= 500) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
            val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

            while (cursor.moveToNext() && out.size < 500) {
                val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                val name = if (nameCol >= 0) cursor.getString(nameCol) ?: docId else docId
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "application/octet-stream" else "application/octet-stream"
                val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                val modified = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    traverseTree(treeUri, docId, largeThreshold, out, depth + 1)
                } else {
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    out += InspectedFileItem(
                        uri = docUri,
                        displayName = name,
                        mimeType = mime,
                        sizeBytes = size,
                        lastModifiedMillis = modified,
                        category = classifyFile(name, mime),
                        isLargeFile = size >= largeThreshold
                    )
                }
            }
        }
    }

    private fun classifyFile(name: String, mime: String): FileCategory {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext == "apk" || mime == "application/vnd.android.package-archive" -> FileCategory.APK
            mime.startsWith("image/") || mime.startsWith("video/") || mime.startsWith("audio/") ||
                ext in setOf("jpg", "jpeg", "png", "webp", "mp4", "mkv", "mp3", "wav", "flac") -> FileCategory.MEDIA
            ext in setOf("zip", "rar", "7z", "tar", "gz", "xz") -> FileCategory.ARCHIVE
            ext in setOf("pdf", "doc", "docx", "txt", "md", "csv", "xls", "xlsx", "ppt", "pptx") ||
                mime.startsWith("text/") -> FileCategory.DOCUMENT
            ext in setOf("log", "json", "xml", "kt", "java", "py", "sh") -> FileCategory.LOG_CODE
            else -> FileCategory.OTHER
        }
    }
}
