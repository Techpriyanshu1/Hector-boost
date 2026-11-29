package com.hector.devicemanager.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.data.DeviceStatusEntity
import com.hector.devicemanager.data.GamingSessionEntity
import com.hector.devicemanager.data.ScanHistoryEntity
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

private enum class HistoryTab(val label: String) {
    SCANS("Scans"),
    GAMING("Gaming"),
    TELEMETRY("Device Status")
}

@Composable
fun HistoryReportsScreen(
    scanHistory: List<ScanHistoryEntity>,
    gamingSessions: List<GamingSessionEntity>,
    deviceStatusHistory: List<DeviceStatusEntity>,
    onClearAllHistory: () -> Unit
) {
    val context = LocalContext.current
    val hectorColors = LocalHectorColors.current
    var activeTab by remember { mutableStateOf(HistoryTab.SCANS) }
    var selectedScanReport by remember { mutableStateOf<ScanHistoryEntity?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("history_reports_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HISTORY & REPORTS",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Local Room database • Zero cloud upload",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_history_button")
            ) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Clear all history",
                    tint = hectorColors.dangerRed
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (activeTab) {
                HistoryTab.SCANS -> {
                    if (scanHistory.isEmpty()) {
                        item { EmptyHistoryCard("No security scans recorded yet.") }
                    } else {
                        items(scanHistory, key = { it.id }) { scan ->
                            GlassCommandCard(onClick = { selectedScanReport = scan }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${scan.scanMode} SCAN",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    StatusPill(
                                        text = if (scan.riskyCount == 0) "NOMINAL" else "${scan.riskyCount} FLAGGED",
                                        color = if (scan.riskyCount == 0) hectorColors.accentGreen else hectorColors.warningOrange
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                MonoKeyValueRow("Timestamp", FormatUtils.formatTimestamp(scan.timestampMillis))
                                MonoKeyValueRow("Inspected", "${scan.totalInspected} apps in ${scan.durationMillis} ms")
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "HECTOR ${scan.scanMode} Report")
                                            putExtra(Intent.EXTRA_TEXT, scan.reportText)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Scan Report"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export Plain-Text Report")
                                }
                            }
                        }
                    }
                }

                HistoryTab.GAMING -> {
                    if (gamingSessions.isEmpty()) {
                        item { EmptyHistoryCard("No gaming focus sessions recorded yet.") }
                    } else {
                        items(gamingSessions, key = { it.id }) { session ->
                            GlassCommandCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "GAMING SESSION",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                    StatusPill(
                                        text = FormatUtils.formatDuration(session.durationSeconds),
                                        color = hectorColors.accentCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                MonoKeyValueRow("Started", FormatUtils.formatTimestamp(session.startedAtMillis))
                                MonoKeyValueRow("DND Active", if (session.dndActivated) "Yes" else "No")
                                MonoKeyValueRow("Protected Apps", "${session.protectedAppsCount}")
                                MonoKeyValueRow("Thermal State", session.peakThermalLabel)
                            }
                        }
                    }
                }

                HistoryTab.TELEMETRY -> {
                    if (deviceStatusHistory.isEmpty()) {
                        item { EmptyHistoryCard("No telemetry snapshots recorded yet.") }
                    } else {
                        items(deviceStatusHistory, key = { it.id }) { item ->
                            GlassCommandCard {
                                MonoKeyValueRow("Time", FormatUtils.formatTimestamp(item.timestampMillis))
                                MonoKeyValueRow("Health Score", "${item.healthScore}%")
                                MonoKeyValueRow("RAM / Storage", "${item.ramUsagePercent}% / ${item.storageUsagePercent}%")
                                MonoKeyValueRow("Battery / Thermal", "${item.batteryPercent}% • ${item.thermalLabel}")
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedScanReport != null) {
        val report = selectedScanReport!!
        AlertDialog(
            onDismissRequest = { selectedScanReport = null },
            title = { Text("${report.scanMode} Scan Details") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    item {
                        Text(
                            text = report.reportText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedScanReport = null }) { Text("Close") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Local History?") },
            text = { Text("Remove all stored scan reports, gaming session logs, and device status history from Room?") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = hectorColors.dangerRed)
                ) { Text("Clear All") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyHistoryCard(message: String) {
    GlassCommandCard {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
