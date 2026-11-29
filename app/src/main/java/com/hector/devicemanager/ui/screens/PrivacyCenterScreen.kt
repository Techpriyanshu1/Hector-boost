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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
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
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.AppEntry
import com.hector.devicemanager.security.PrivacyGroup
import com.hector.devicemanager.theme.LocalHectorColors

@Composable
fun PrivacyCenterScreen(
    privacyGroups: Map<PrivacyGroup, List<AppEntry>>,
    onOpenPrivacySettings: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onOpenSpecialAppAccess: () -> Unit,
    onOpenManageApps: () -> Unit,
    onOpenAppDetails: (String) -> Unit
) {
    val hectorColors = LocalHectorColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("privacy_center_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCommandCard(accentColor = hectorColors.accentGreen) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = hectorColors.accentGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PRIVACY & PERMISSION CENTER",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Inspect which user-installed apps declare sensitive permissions. HECTOR runs locally, never monitors calls or messages, and never uploads app lists.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Direct Android Settings Shortcuts
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "ANDROID PRIVACY & SECURITY SHORTCUTS")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenPrivacySettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("shortcut_privacy_settings")
                    ) { Text("Privacy Settings") }
                    OutlinedButton(
                        onClick = onOpenSecuritySettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("shortcut_security_settings")
                    ) { Text("Security Settings") }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenSpecialAppAccess,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("shortcut_special_access")
                    ) { Text("Special Access") }
                    OutlinedButton(
                        onClick = onOpenManageApps,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("shortcut_manage_apps")
                    ) { Text("All App Permissions") }
                }
            }
        }

        // Sensitive Permission Groups
        items(PrivacyGroup.entries) { group ->
            val apps = privacyGroups[group].orEmpty()
            GlassCommandCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        text = "${apps.size} APPS",
                        color = if (apps.isEmpty()) hectorColors.accentGreen else hectorColors.warningOrange
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = group.plainExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (apps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    apps.take(6).forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${app.appName}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onOpenAppDetails(app.packageName) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Text("Permissions", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (apps.size > 6) {
                        Text(
                            text = "+ ${apps.size - 6} more apps in Application Manager",
                            style = MaterialTheme.typography.labelSmall,
                            color = hectorColors.textMuted
                        )
                    }
                }
            }
        }
    }
}
