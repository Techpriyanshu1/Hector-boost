package com.hector.devicemanager.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.LightweightMetricBar
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.FileCategory
import com.hector.devicemanager.models.FolderInspectionState
import com.hector.devicemanager.models.InspectedFileItem
import com.hector.devicemanager.models.StorageOverview
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun StorageManagerScreen(
    overview: StorageOverview,
    folderState: FolderInspectionState,
    selectedCategory: FileCategory?,
    largeFilesOnly: Boolean,
    pendingDeleteFile: InspectedFileItem?,
    statusMessage: String?,
    onInspectFolder: (Uri) -> Unit,
    onSelectCategory: (FileCategory?) -> Unit,
    onToggleLargeOnly: (Boolean) -> Unit,
    onRequestDelete: (InspectedFileItem) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onClearStatus: () -> Unit
) {
    val hectorColors = LocalHectorColors.current
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onInspectFolder(uri)
    }

    val filteredFiles = folderState.files.filter { file ->
        (selectedCategory == null || file.category == selectedCategory) &&
            (!largeFilesOnly || file.isLargeFile)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("storage_manager_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "STORAGE MANAGER",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Internal capacity & Storage Access Framework (SAF) folder inspector",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Internal Storage Overview
        item {
            GlassCommandCard(accentColor = hectorColors.accentCyan) {
                HectorSectionHeader(title = "INTERNAL STORAGE OVERVIEW")
                MonoKeyValueRow("Used", "${FormatUtils.formatBytes(overview.usedBytes)} (${overview.usedPercent}%)")
                MonoKeyValueRow("Available", FormatUtils.formatBytes(overview.freeBytes))
                MonoKeyValueRow("Total", FormatUtils.formatBytes(overview.totalBytes))
                Spacer(modifier = Modifier.height(6.dp))
                LightweightMetricBar(
                    fraction = overview.usedPercent / 100f,
                    color = if (overview.usedPercent > 88) hectorColors.dangerRed else hectorColors.accentCyan
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Uses Android Storage Access Framework. HECTOR never requests broad storage access, never claims to clear other apps' private caches, and never deletes files automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Folder Picker Action
        item {
            Button(
                onClick = { folderPicker.launch(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("pick_saf_folder_button")
            ) {
                Icon(Icons.Filled.FolderOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (folderState.selectedTreeUri == null) {
                        "Select Folder to Inspect (SAF)"
                    } else {
                        "Inspect Another Folder (${folderState.folderLabel})"
                    }
                )
            }
        }

        if (statusMessage != null) {
            item {
                GlassCommandCard(accentColor = hectorColors.accentGreen) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = statusMessage, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearStatus) { Text("Dismiss") }
                    }
                }
            }
        }

        if (folderState.errorMessage != null) {
            item {
                GlassCommandCard(accentColor = hectorColors.dangerRed) {
                    Text(
                        text = folderState.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = hectorColors.dangerRed
                    )
                }
            }
        }

        if (folderState.isScanning) {
            item {
                GlassCommandCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Scanning selected folder via SAF...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Category Breakdown & Filters when folder has files
        if (folderState.files.isNotEmpty()) {
            item {
                GlassCommandCard {
                    HectorSectionHeader(
                        title = "FOLDER: ${folderState.folderLabel}",
                        subtitle = "${folderState.files.size} files • ${folderState.files.count { it.isLargeFile }} large files (≥10 MB)"
                    )
                    folderState.categoryBreakdown.forEach { (cat, bytes) ->
                        MonoKeyValueRow(cat.label, FormatUtils.formatBytes(bytes))
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = largeFilesOnly,
                            onClick = { onToggleLargeOnly(!largeFilesOnly) },
                            label = { Text("Large (≥10 MB)", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All Types", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    items(FileCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(if (selectedCategory == cat) null else cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            items(filteredFiles, key = { it.uri.toString() }) { file ->
                GlassCommandCard(modifier = Modifier.testTag("storage_file_${file.displayName}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.InsertDriveFile,
                            contentDescription = null,
                            tint = if (file.isLargeFile) hectorColors.warningOrange else hectorColors.accentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${FormatUtils.formatBytes(file.sizeBytes)} • ${file.category.label} • ${FormatUtils.formatTimestamp(file.lastModifiedMillis)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (file.isLargeFile) {
                            StatusPill(text = "LARGE", color = hectorColors.warningOrange)
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        IconButton(
                            onClick = { onRequestDelete(file) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_file_${file.displayName}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete ${file.displayName}",
                                tint = hectorColors.dangerRed
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteFile != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Confirm File Deletion") },
            text = {
                Text(
                    "Permanently delete '${pendingDeleteFile.displayName}' (${FormatUtils.formatBytes(pendingDeleteFile.sizeBytes)}) from the selected folder? This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = hectorColors.dangerRed),
                    modifier = Modifier.testTag("confirm_delete_file_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onDismissDelete) {
                    Text("Cancel")
                }
            }
        )
    }
}
