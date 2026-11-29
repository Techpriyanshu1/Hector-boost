package com.hector.devicemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.LightweightMetricBar
import com.hector.devicemanager.components.LightweightTrendChart
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.data.DeviceStatusEntity
import com.hector.devicemanager.models.SystemSnapshot
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun SystemMonitorScreen(
    snapshot: SystemSnapshot,
    history: List<DeviceStatusEntity>,
    onRefresh: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit
) {
    val hectorColors = LocalHectorColors.current
    val ramSamples = history.asReversed().map { it.ramUsagePercent.toFloat() }
    val healthSamples = history.asReversed().map { it.healthScore.toFloat() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("system_monitor_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SMART DEVICE MONITOR",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Public Android API hardware, memory, battery & thermal telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh device monitor")
                }
            }
        }

        // RAM + Trend Graph
        item {
            GlassCommandCard(accentColor = hectorColors.accentCyan) {
                HectorSectionHeader(title = "MEMORY (RAM)")
                MonoKeyValueRow("Usage", "${snapshot.ramUsagePercent}% (${FormatUtils.formatBytes(snapshot.usedRamBytes)})")
                MonoKeyValueRow("Available", FormatUtils.formatBytes(snapshot.availRamBytes))
                MonoKeyValueRow("Total RAM", FormatUtils.formatBytes(snapshot.totalRamBytes))
                MonoKeyValueRow("Low Memory State", if (snapshot.isLowMemory) "YES (Pressured)" else "Normal")
                Spacer(modifier = Modifier.height(6.dp))
                LightweightMetricBar(
                    fraction = snapshot.ramUsagePercent / 100f,
                    color = if (snapshot.ramUsagePercent > 85) hectorColors.warningOrange else hectorColors.accentCyan
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "RAM UTILIZATION HISTORY (%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = hectorColors.textMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                LightweightTrendChart(values = ramSamples, lineColor = hectorColors.accentCyan)
            }
        }

        // Storage
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "INTERNAL STORAGE")
                MonoKeyValueRow("Used", "${FormatUtils.formatBytes(snapshot.usedStorageBytes)} (${snapshot.storageUsagePercent}%)")
                MonoKeyValueRow("Available", FormatUtils.formatBytes(snapshot.freeStorageBytes))
                MonoKeyValueRow("Total Capacity", FormatUtils.formatBytes(snapshot.totalStorageBytes))
                Spacer(modifier = Modifier.height(6.dp))
                LightweightMetricBar(
                    fraction = snapshot.storageUsagePercent / 100f,
                    color = if (snapshot.storageUsagePercent > 88) hectorColors.dangerRed else hectorColors.accentGreen
                )
            }
        }

        // Battery & Thermal
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "BATTERY & THERMAL TELEMETRY")
                MonoKeyValueRow(
                    "Battery Level",
                    if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "Unavailable"
                )
                MonoKeyValueRow("Charging State", "${snapshot.batteryStatusLabel} (${snapshot.chargingSource})")
                MonoKeyValueRow(
                    "Battery Temp",
                    snapshot.batteryTempCelsius?.let { "${"%.1f".format(it)} °C" } ?: "Unavailable"
                )
                MonoKeyValueRow(
                    "Voltage",
                    snapshot.batteryVoltageMv?.let { "$it mV" } ?: "Unavailable"
                )
                MonoKeyValueRow(
                    "Thermal Status",
                    snapshot.thermalLevel.label,
                    valueColor = if (snapshot.thermalLevel.isWarning) hectorColors.warningOrange else hectorColors.accentGreen
                )
                MonoKeyValueRow(
                    "Power Saver",
                    if (snapshot.isPowerSaveMode) "ACTIVE" else "OFF"
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenBatterySaverSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.BatterySaver, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Android Battery Saver Settings")
                }
            }
        }

        // System, Display & Processor
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "HARDWARE & DISPLAY")
                MonoKeyValueRow("Device Model", snapshot.deviceModel)
                MonoKeyValueRow("Android Version", "${snapshot.androidRelease} (API ${snapshot.sdkInt})")
                MonoKeyValueRow("Security Patch", snapshot.securityPatch)
                MonoKeyValueRow("Hardware / Board", "${snapshot.hardware} / ${snapshot.board}")
                MonoKeyValueRow("CPU Cores", "${snapshot.processorCount} logical cores")
                MonoKeyValueRow("CPU Architecture", snapshot.supportedAbis.joinToString(", ").ifBlank { "Unavailable" })
                MonoKeyValueRow("CPU Hardware ID", snapshot.cpuModelName)
                MonoKeyValueRow(
                    "CPU Max Freq (sysfs)",
                    snapshot.cpuMaxFreqKhz?.let { "${it / 1000} MHz" } ?: "Restricted by Android"
                )
                MonoKeyValueRow("Screen Resolution", "${snapshot.screenResolution} @ ${snapshot.densityDpi} dpi")
                MonoKeyValueRow("Refresh Rate", "${snapshot.refreshRateHz.toInt()} Hz")
                MonoKeyValueRow("System Uptime", FormatUtils.formatDuration(snapshot.uptimeMillis / 1000L))
            }
        }

        // Health Trend
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "HEALTH SCORE TREND")
                LightweightTrendChart(values = healthSamples, lineColor = hectorColors.accentGreen)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Only public Android API telemetry is displayed. Per-core CPU usage and kernel scheduling are hidden by Android 14 security policies.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
