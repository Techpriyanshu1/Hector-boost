package com.hector.devicemanager.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.HectorSettings
import com.hector.devicemanager.models.PerformanceProfile
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.navigation.HectorRoutes
import com.hector.devicemanager.performance.ProfileCapabilitiesReport
import com.hector.devicemanager.permissions.PermissionStatusSummary
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors

@Composable
fun SettingsScreen(
    settings: HectorSettings,
    profileReport: ProfileCapabilitiesReport,
    permissionSummary: PermissionStatusSummary,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetMonospaced: (Boolean) -> Unit,
    onSetCompactDensity: (Boolean) -> Unit,
    onSetRefreshInterval: (Int) -> Unit,
    onSetPerformanceProfile: (PerformanceProfile) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetSecurityNotifications: (Boolean) -> Unit,
    onSetDefaultScanMode: (ScanMode) -> Unit,
    onOpenHectorAppSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val hectorColors = LocalHectorColors.current
    var notificationDeniedNotice by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationDeniedNotice = false
            onSetSecurityNotifications(true)
        } else {
            notificationDeniedNotice = true
            onSetSecurityNotifications(false)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "HECTOR SETTINGS",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = "Developer interface, telemetry polling, security defaults & privacy disclosures",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Interface & Theme
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "INTERFACE & THEME")
                SettingSwitchRow(
                    title = "Dark Developer Theme",
                    subtitle = "High-contrast #080D12 command center palette",
                    checked = settings.darkTheme,
                    onCheckedChange = onSetDarkTheme,
                    testTag = "setting_dark_theme"
                )
                SettingSwitchRow(
                    title = "Monospaced Telemetry Readouts",
                    subtitle = "Use JetBrains Mono for technical values",
                    checked = settings.monospacedMetrics,
                    onCheckedChange = onSetMonospaced,
                    testTag = "setting_mono_metrics"
                )
                SettingSwitchRow(
                    title = "Compact Layout Density",
                    subtitle = "Tighter vertical padding for smaller OPPO screens",
                    checked = settings.compactDensity,
                    onCheckedChange = onSetCompactDensity,
                    testTag = "setting_compact_density"
                )
                SettingSwitchRow(
                    title = "Haptic Feedback",
                    subtitle = "Tactile confirmation on command actions",
                    checked = settings.hapticFeedback,
                    onCheckedChange = onSetHapticFeedback,
                    testTag = "setting_haptics"
                )
            }
        }

        // Performance Profile & Refresh Interval
        item {
            GlassCommandCard {
                HectorSectionHeader(
                    title = "PERFORMANCE & REFRESH",
                    subtitle = "Distinguishes HECTOR optimizations from OS-managed hardware"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PerformanceProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = settings.performanceProfile == profile,
                            onClick = { onSetPerformanceProfile(profile) },
                            label = { Text(profile.shortLabel, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                profileReport.hEctorOptimizations.forEach { line ->
                    Text("✓ $line", style = MaterialTheme.typography.bodySmall, color = hectorColors.accentGreen)
                }
                Spacer(modifier = Modifier.height(4.dp))
                profileReport.osManagedControls.forEach { line ->
                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Dashboard Refresh Interval: ${settings.refreshIntervalSec}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(2, 5, 10, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = settings.refreshIntervalSec == sec,
                            onClick = { onSetRefreshInterval(sec) },
                            label = { Text("${sec}s", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Security Defaults & Notifications
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "SECURITY & NOTIFICATIONS")
                Text(
                    text = "Default Scan Mode",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ScanMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.defaultScanMode == mode,
                            onClick = { onSetDefaultScanMode(mode) },
                            label = { Text(mode.shortCode, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                SettingSwitchRow(
                    title = "Security & Focus Notifications",
                    subtitle = "Requests POST_NOTIFICATIONS on Android 13+ when enabled",
                    checked = settings.securityNotifications,
                    onCheckedChange = { enable ->
                        if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !permissionSummary.hasPostNotifications
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            notificationDeniedNotice = false
                            onSetSecurityNotifications(enable)
                        }
                    },
                    testTag = "setting_notifications"
                )
                if (notificationDeniedNotice) {
                    Text(
                        text = "Notification permission was denied. HECTOR continues operating normally without notifications.",
                        style = MaterialTheme.typography.bodySmall,
                        color = hectorColors.warningOrange
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { onNavigate(HectorRoutes.GAMING) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Text("Configure Important Apps List (${settings.importantPackages.size} entries)")
                }
            }
        }

        // App Permissions & Privacy Information
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "PERMISSIONS & PRIVACY")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DND Notification Policy", style = MaterialTheme.typography.bodySmall)
                    StatusPill(
                        text = if (permissionSummary.hasNotificationPolicyAccess) "GRANTED" else "NOT GRANTED",
                        color = if (permissionSummary.hasNotificationPolicyAccess) hectorColors.accentGreen else hectorColors.warningOrange
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Post Notifications", style = MaterialTheme.typography.bodySmall)
                    StatusPill(
                        text = if (permissionSummary.hasPostNotifications) "GRANTED" else "DENIED/OFF",
                        color = if (permissionSummary.hasPostNotifications) hectorColors.accentGreen else hectorColors.textMuted
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.package_visibility_disclosure),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenHectorAppSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("HECTOR App Info")
                    }
                    OutlinedButton(
                        onClick = onOpenDndSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("DND Access")
                    }
                }
            }
        }

        // About HECTOR
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "ABOUT HECTOR")
                MonoKeyValueRow("Application", "HECTOR – Ultimate Phone Manager")
                MonoKeyValueRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                MonoKeyValueRow("Package ID", BuildConfig.APPLICATION_ID)
                MonoKeyValueRow("Architecture", "Offline-first • Room + DataStore • No telemetry upload")
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
