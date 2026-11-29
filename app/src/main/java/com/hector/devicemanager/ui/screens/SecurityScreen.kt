package com.hector.devicemanager.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.LightweightMetricBar
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.ApkInspectionResult
import com.hector.devicemanager.models.AppFinding
import com.hector.devicemanager.models.FindingSeverity
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.models.ScanLifecycle
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.models.ScanProgress
import com.hector.devicemanager.navigation.HectorRoutes
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun SecurityScreen(
    scanProgress: ScanProgress,
    selectedMode: ScanMode,
    lastApkInspection: ApkInspectionResult?,
    isInspectingApk: Boolean,
    apkError: String?,
    onSelectMode: (ScanMode) -> Unit,
    onStartScan: () -> Unit,
    onTogglePause: () -> Unit,
    onCancelScan: () -> Unit,
    onRescan: () -> Unit,
    onInspectApkUri: (android.net.Uri) -> Unit,
    onBuildReportText: () -> String,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val hectorColors = LocalHectorColors.current
    val isActive = scanProgress.lifecycle == ScanLifecycle.RUNNING ||
        scanProgress.lifecycle == ScanLifecycle.PAUSED

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onInspectApkUri(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("security_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Honest Threat Intelligence Notice
        item {
            GlassCommandCard(accentColor = hectorColors.warningOrange) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "HECTOR Security Engine",
                        tint = hectorColors.accentCyan
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "HECTOR SECURITY ENGINE",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Local PackageManager, permission, certificate & SHA-256 inspector",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = "Threat intelligence limitation",
                        tint = hectorColors.warningOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = scanProgress.threatIntelNotice,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = hectorColors.warningOrange
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Permissions and metadata analysis cannot guarantee an application is 100% safe or replace cloud malware intelligence.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Security Modes A / B / C / D
        item {
            HectorSectionHeader(
                title = "SCAN PROFILE",
                subtitle = selectedMode.description
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScanMode.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedMode == mode,
                        onClick = { if (!isActive) onSelectMode(mode) },
                        enabled = !isActive,
                        label = {
                            Text(
                                text = mode.shortCode,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        // Scanner Action Bar & Live Progress
        item {
            GlassCommandCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "STATUS: ${scanProgress.lifecycle.name}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = when (scanProgress.lifecycle) {
                            ScanLifecycle.RUNNING -> hectorColors.accentCyan
                            ScanLifecycle.PAUSED -> hectorColors.warningOrange
                            ScanLifecycle.COMPLETED -> hectorColors.accentGreen
                            ScanLifecycle.CANCELLED, ScanLifecycle.ERROR -> hectorColors.dangerRed
                            ScanLifecycle.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = "${scanProgress.progressPercent}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = hectorColors.accentCyan
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                LightweightMetricBar(
                    fraction = scanProgress.progressFraction,
                    color = when (scanProgress.lifecycle) {
                        ScanLifecycle.PAUSED -> hectorColors.warningOrange
                        ScanLifecycle.COMPLETED -> hectorColors.accentGreen
                        else -> hectorColors.accentCyan
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))

                MonoKeyValueRow(
                    label = "Apps Inspected",
                    value = "${scanProgress.inspectedCount} / ${scanProgress.totalPackages}"
                )
                MonoKeyValueRow(
                    label = "Findings Flagged",
                    value = "${scanProgress.findingsCount}"
                )
                if (scanProgress.currentPackage.isNotBlank()) {
                    MonoKeyValueRow(
                        label = "Inspecting",
                        value = scanProgress.currentPackage,
                        valueColor = hectorColors.accentCyan
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isActive) {
                        Button(
                            onClick = if (scanProgress.lifecycle == ScanLifecycle.COMPLETED) onRescan else onStartScan,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("scan_start_button")
                        ) {
                            Icon(
                                imageVector = if (scanProgress.lifecycle == ScanLifecycle.COMPLETED) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (scanProgress.lifecycle == ScanLifecycle.COMPLETED) "Rescan" else "Start Scan")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("scan_pause_button")
                        ) {
                            Icon(
                                imageVector = if (scanProgress.lifecycle == ScanLifecycle.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (scanProgress.lifecycle == ScanLifecycle.PAUSED) "Resume" else "Pause")
                        }
                        Button(
                            onClick = onCancelScan,
                            colors = ButtonDefaults.buttonColors(containerColor = hectorColors.dangerRed),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("scan_cancel_button")
                        ) {
                            Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            apkPickerLauncher.launch(
                                arrayOf("application/vnd.android.package-archive", "application/octet-stream")
                            )
                        },
                        enabled = !isInspectingApk,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("inspect_apk_saf_button")
                    ) {
                        Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isInspectingApk) "Inspecting..." else "Inspect APK")
                    }
                    OutlinedButton(
                        onClick = {
                            val report = onBuildReportText()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "HECTOR Security Scan Report")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Export Scan Report"))
                        },
                        enabled = scanProgress.inspectedCount > 0,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("export_report_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export TXT")
                    }
                }
            }
        }

        // Quick Links to Privacy Center & History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigate(HectorRoutes.PRIVACY_CENTER) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_privacy_center_button")
                ) {
                    Icon(Icons.Filled.PrivacyTip, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Privacy Center")
                }
                OutlinedButton(
                    onClick = { onNavigate(HectorRoutes.HISTORY_REPORTS) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("open_scan_history_button")
                ) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan History")
                }
            }
        }

        // SAF APK Inspection Result
        if (apkError != null) {
            item {
                GlassCommandCard(accentColor = hectorColors.dangerRed) {
                    Text(
                        text = "APK INSPECTION ERROR",
                        style = MaterialTheme.typography.labelMedium,
                        color = hectorColors.dangerRed
                    )
                    Text(text = apkError, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (lastApkInspection != null) {
            item {
                ApkInspectionCard(lastApkInspection)
            }
        }

        // Detailed Findings Header
        item {
            HectorSectionHeader(
                title = "INSPECTION FINDINGS (${scanProgress.findings.size})",
                subtitle = if (scanProgress.lifecycle == ScanLifecycle.IDLE) {
                    "Run a scan above to inspect installed package metadata and permissions."
                } else {
                    "Sorted by heuristic indicator score"
                }
            )
        }

        if (scanProgress.findings.isEmpty() && scanProgress.lifecycle == ScanLifecycle.COMPLETED) {
            item {
                GlassCommandCard(accentColor = hectorColors.accentGreen) {
                    Text(
                        text = InspectionOutcome.NO_SUSPICIOUS_INDICATORS.displayText,
                        style = MaterialTheme.typography.titleSmall,
                        color = hectorColors.accentGreen
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "All ${scanProgress.inspectedCount} visible packages passed local ${scanProgress.mode.shortCode} checks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(scanProgress.findings, key = { it.packageName }) { finding ->
                FindingItemCard(finding)
            }
        }
    }
}

@Composable
private fun ApkInspectionCard(apk: ApkInspectionResult) {
    val hectorColors = LocalHectorColors.current
    val color = when (apk.outcome) {
        InspectionOutcome.POTENTIALLY_RISKY_PERMISSIONS -> hectorColors.warningOrange
        InspectionOutcome.UNABLE_TO_INSPECT -> hectorColors.dangerRed
        else -> hectorColors.accentCyan
    }
    GlassCommandCard(accentColor = color) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAF APK INSPECTION",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = color
            )
            StatusPill(text = apk.outcome.displayText, color = color)
        }
        Spacer(modifier = Modifier.height(6.dp))
        MonoKeyValueRow("File", "${apk.displayName} (${FormatUtils.formatBytes(apk.fileSizeBytes)})")
        MonoKeyValueRow("Package", apk.packageName ?: "Unavailable")
        MonoKeyValueRow("App Label", apk.appLabel ?: "Unavailable")
        MonoKeyValueRow("Version", "${apk.versionName ?: "N/A"} (${apk.versionCode ?: 0})")
        MonoKeyValueRow("APK SHA-256", apk.sha256.take(24) + "…")
        MonoKeyValueRow("Cert SHA-256", apk.certSha256?.let { it.take(24) + "…" } ?: "Unverified")
        MonoKeyValueRow("Permissions", "${apk.requestedPermissions.size} total / ${apk.dangerousPermissions.size} sensitive")
        Spacer(modifier = Modifier.height(4.dp))
        apk.indicators.forEach { ind ->
            Text(
                text = "• $ind",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FindingItemCard(finding: AppFinding) {
    val hectorColors = LocalHectorColors.current
    var expanded by remember { mutableStateOf(false) }
    val severityColor = when (finding.severity) {
        FindingSeverity.CRITICAL, FindingSeverity.HIGH -> hectorColors.dangerRed
        FindingSeverity.MEDIUM -> hectorColors.warningOrange
        FindingSeverity.LOW -> hectorColors.accentCyan
        FindingSeverity.INFO -> hectorColors.accentGreen
    }

    GlassCommandCard(
        onClick = { expanded = !expanded },
        modifier = Modifier.testTag("finding_card_${finding.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = finding.appName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = finding.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(text = "${finding.severity.label} • ${finding.riskScore}", color = severityColor)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = finding.outcome.displayText,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
            color = severityColor
        )
        Text(
            text = finding.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            finding.indicators.forEach { indicator ->
                Text(
                    text = "▸ $indicator",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            finding.certSha256?.let { cert ->
                Spacer(modifier = Modifier.height(4.dp))
                MonoKeyValueRow("Cert SHA-256", cert.take(28) + "…")
            }
            finding.sha256?.let { hash ->
                MonoKeyValueRow("APK SHA-256", hash.take(28) + "…")
            }
        }
    }
}
