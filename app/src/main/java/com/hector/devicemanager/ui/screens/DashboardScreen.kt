package com.hector.devicemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.CircularHealthGauge
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.LightweightMetricBar
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.data.ScanHistoryEntity
import com.hector.devicemanager.models.GamingSessionState
import com.hector.devicemanager.models.HectorSettings
import com.hector.devicemanager.models.PerformanceProfile
import com.hector.devicemanager.models.SystemSnapshot
import com.hector.devicemanager.navigation.HectorRoutes
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun DashboardScreen(
    snapshot: SystemSnapshot,
    settings: HectorSettings,
    latestScan: ScanHistoryEntity?,
    gamingState: GamingSessionState,
    onRefresh: () -> Unit,
    onSelectProfile: (PerformanceProfile) -> Unit,
    onNavigate: (String) -> Unit
) {
    val hectorColors = LocalHectorColors.current
    val reduceAnimations = settings.performanceProfile.animationsReduced || gamingState.isActive
    val securityStatusText = when {
        latestScan == null -> "SCAN PENDING"
        latestScan.riskyCount == 0 -> "NOMINAL"
        else -> "${latestScan.riskyCount} FLAGGED"
    }
    val securityColor = when {
        latestScan == null -> hectorColors.warningOrange
        latestScan.riskyCount == 0 -> hectorColors.accentGreen
        else -> hectorColors.warningOrange
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Command Header
        item {
            GlassCommandCard(accentColor = hectorColors.accentCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HECTOR",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "SYSTEM COMMAND CENTER",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = hectorColors.accentCyan
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh telemetry",
                            tint = hectorColors.accentCyan
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${snapshot.deviceModel} • Android ${snapshot.androidRelease} (API ${snapshot.sdkInt})",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FormatUtils.formatDateTimeHeader(
                        snapshot.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = hectorColors.textMuted
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(text = "SEC: $securityStatusText", color = securityColor)
                    StatusPill(
                        text = if (snapshot.batteryPercent >= 0) "BAT: ${snapshot.batteryPercent}%" else "BAT: N/A",
                        color = if (snapshot.batteryPercent in 0..15) hectorColors.dangerRed else hectorColors.accentGreen
                    )
                    StatusPill(
                        text = settings.performanceProfile.shortLabel,
                        color = hectorColors.accentCyan
                    )
                }
            }
        }

        // Circular System Health Gauge + Sub-scores
        item {
            GlassCommandCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularHealthGauge(
                        score = snapshot.healthBreakdown.overallScore,
                        statusLabel = snapshot.healthBreakdown.statusLabel,
                        reduceAnimations = reduceAnimations,
                        size = 138.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SYSTEM HEALTH INDEX",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        HealthSubBar("RAM Headroom", snapshot.healthBreakdown.ramScore, hectorColors.accentCyan)
                        HealthSubBar("Storage Free", snapshot.healthBreakdown.storageScore, hectorColors.accentGreen)
                        HealthSubBar("Thermal State", snapshot.healthBreakdown.thermalScore, hectorColors.warningOrange)
                        HealthSubBar("Local Security", snapshot.healthBreakdown.securityScore, securityColor)
                    }
                }
            }
        }

        // Performance Profile Quick Switcher
        item {
            HectorSectionHeader(
                title = "PERFORMANCE PROFILE",
                subtitle = settings.performanceProfile.summary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PerformanceProfile.entries.forEach { profile ->
                    val selected = settings.performanceProfile == profile
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectProfile(profile) },
                        label = {
                            Text(
                                text = profile.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = hectorColors.accentCyan.copy(alpha = 0.18f),
                            selectedLabelColor = hectorColors.accentCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_chip_${profile.name.lowercase()}")
                    )
                }
            }
        }

        // 8 Required System Overview Cards (2-column pairs)
        item {
            HectorSectionHeader(title = "LIVE TELEMETRY MATRIX")
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.DeveloperBoard,
                    title = "CPU & SYSTEM",
                    primaryValue = "${snapshot.processorCount} Cores",
                    secondaryValue = snapshot.supportedAbis.firstOrNull() ?: snapshot.hardware,
                    detailLine = snapshot.cpuMaxFreqKhz?.let { "${it / 1000} MHz max" } ?: snapshot.cpuModelName,
                    accent = hectorColors.accentCyan,
                    onClick = { onNavigate(HectorRoutes.SYSTEM_MONITOR) },
                    testTag = "card_cpu_system"
                )
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Memory,
                    title = "RAM USAGE",
                    primaryValue = "${snapshot.ramUsagePercent}%",
                    secondaryValue = "${FormatUtils.formatBytes(snapshot.availRamBytes)} free",
                    detailLine = "of ${FormatUtils.formatBytes(snapshot.totalRamBytes)}",
                    progress = snapshot.ramUsagePercent / 100f,
                    accent = if (snapshot.ramUsagePercent > 85) hectorColors.warningOrange else hectorColors.accentGreen,
                    onClick = { onNavigate(HectorRoutes.SYSTEM_MONITOR) },
                    testTag = "card_ram"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Storage,
                    title = "INTERNAL STORAGE",
                    primaryValue = "${snapshot.storageUsagePercent}%",
                    secondaryValue = "${FormatUtils.formatBytes(snapshot.freeStorageBytes)} free",
                    detailLine = "Used ${FormatUtils.formatBytes(snapshot.usedStorageBytes)}",
                    progress = snapshot.storageUsagePercent / 100f,
                    accent = if (snapshot.storageUsagePercent > 88) hectorColors.dangerRed else hectorColors.accentCyan,
                    onClick = { onNavigate(HectorRoutes.STORAGE_MANAGER) },
                    testTag = "card_storage"
                )
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = if (snapshot.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                    title = "BATTERY",
                    primaryValue = if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "N/A",
                    secondaryValue = snapshot.batteryStatusLabel,
                    detailLine = buildString {
                        append(snapshot.chargingSource)
                        snapshot.batteryTempCelsius?.let { append(" • ${"%.1f".format(it)}°C") }
                    },
                    progress = if (snapshot.batteryPercent >= 0) snapshot.batteryPercent / 100f else null,
                    accent = if (snapshot.batteryPercent in 0..15) hectorColors.dangerRed else hectorColors.accentGreen,
                    onClick = { onNavigate(HectorRoutes.SYSTEM_MONITOR) },
                    testTag = "card_battery"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Thermostat,
                    title = "THERMAL STATUS",
                    primaryValue = snapshot.thermalLevel.label,
                    secondaryValue = if (snapshot.isPowerSaveMode) "Battery Saver ON" else "Power Saver OFF",
                    detailLine = if (snapshot.thermalLevel.isWarning) "Thermal throttling reported" else "Android thermal API",
                    accent = if (snapshot.thermalLevel.isWarning) hectorColors.warningOrange else hectorColors.accentGreen,
                    onClick = { onNavigate(HectorRoutes.SYSTEM_MONITOR) },
                    testTag = "card_thermal"
                )
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Apps,
                    title = "INSTALLED APPS",
                    primaryValue = "${snapshot.installedAppCount}",
                    secondaryValue = "${snapshot.userAppCount} User • ${snapshot.systemAppCount} Sys",
                    detailLine = "Visible packages",
                    accent = hectorColors.accentCyan,
                    onClick = { onNavigate(HectorRoutes.APPS) },
                    testTag = "card_installed_apps"
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Security,
                    title = "LAST SECURITY SCAN",
                    primaryValue = latestScan?.scanMode ?: "NOT RUN",
                    secondaryValue = latestScan?.let { "${it.totalInspected} inspected" } ?: "Tap to start scan",
                    detailLine = latestScan?.let { FormatUtils.formatShortTime(it.timestampMillis) } ?: "Local scanner ready",
                    accent = securityColor,
                    onClick = { onNavigate(HectorRoutes.SECURITY) },
                    testTag = "card_last_scan"
                )
                TelemetryTile(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.SportsEsports,
                    title = "GAMING MODE",
                    primaryValue = if (gamingState.isActive) "ACTIVE" else "STANDBY",
                    secondaryValue = if (gamingState.isActive) {
                        FormatUtils.formatDuration(gamingState.elapsedSeconds)
                    } else {
                        gamingState.currentInterruptionFilterLabel
                    },
                    detailLine = "${gamingState.protectedApps.count { it.isProtected && it.isInstalled }} protected apps",
                    accent = if (gamingState.isActive) hectorColors.accentGreen else hectorColors.textMuted,
                    onClick = { onNavigate(HectorRoutes.GAMING) },
                    testTag = "card_gaming_mode"
                )
            }
        }

        // Secondary Command Modules Quick Access
        item {
            HectorSectionHeader(
                title = "COMMAND MODULES",
                subtitle = "Direct tools & diagnostic interfaces"
            )
            Spacer(modifier = Modifier.height(4.dp))
            val modules = listOf(
                Triple("System Monitor", Icons.Filled.MonitorHeart, HectorRoutes.SYSTEM_MONITOR),
                Triple("Storage Manager", Icons.Filled.FolderOpen, HectorRoutes.STORAGE_MANAGER),
                Triple("Privacy Center", Icons.Filled.PrivacyTip, HectorRoutes.PRIVACY_CENTER),
                Triple("HECTOR Terminal", Icons.Filled.Terminal, HectorRoutes.TERMINAL),
                Triple("History & Reports", Icons.Filled.History, HectorRoutes.HISTORY_REPORTS)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(modules) { (label, icon, route) ->
                    GlassCommandCard(
                        onClick = { onNavigate(route) },
                        modifier = Modifier
                            .width(140.dp)
                            .testTag("module_card_$route")
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = hectorColors.accentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthSubBar(label: String, score: Int, color: Color) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$score",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = color
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        LightweightMetricBar(fraction = score / 100f, color = color, height = 5.dp)
    }
}

@Composable
private fun TelemetryTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    primaryValue: String,
    secondaryValue: String,
    detailLine: String,
    accent: Color,
    progress: Float? = null,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCommandCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = primaryValue,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = secondaryValue,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (progress != null) {
            Spacer(modifier = Modifier.height(6.dp))
            LightweightMetricBar(fraction = progress, color = accent, height = 5.dp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = detailLine,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
