package com.hector.devicemanager.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.HectorSectionHeader
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.GamingSessionState
import com.hector.devicemanager.models.InterruptionRules
import com.hector.devicemanager.models.SystemSnapshot
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.utilities.FormatUtils

@Composable
fun GamingScreen(
    gamingState: GamingSessionState,
    snapshot: SystemSnapshot,
    onRefreshDnd: () -> Unit,
    onToggleGaming: () -> Unit,
    onStopSession: () -> Unit,
    onUpdateRules: (InterruptionRules) -> Unit,
    onToggleProtectedApp: (String, Boolean) -> Unit,
    onOpenDndAccessSettings: () -> Unit,
    onOpenSoundDndSettings: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit,
    onOpenWhatsAppNotifications: () -> Unit
) {
    val hectorColors = LocalHectorColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshDnd()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("gaming_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Main Toggle Card
        item {
            GlassCommandCard(
                accentColor = if (gamingState.isActive) hectorColors.accentGreen else hectorColors.accentCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = "HECTOR Gaming Mode",
                            tint = if (gamingState.isActive) hectorColors.accentGreen else hectorColors.accentCyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "HECTOR GAMING MODE",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            StatusPill(
                                text = if (gamingState.isActive) "ACTIVE" else "OFF",
                                color = if (gamingState.isActive) hectorColors.accentGreen else hectorColors.textMuted
                            )
                        }
                    }
                    Switch(
                        checked = gamingState.isActive,
                        onCheckedChange = { onToggleGaming() },
                        modifier = Modifier.testTag("gaming_mode_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = gamingState.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (gamingState.isActive) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "SESSION TIMER",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = hectorColors.textMuted
                            )
                            Text(
                                text = FormatUtils.formatDuration(gamingState.elapsedSeconds),
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = hectorColors.accentGreen
                            )
                        }
                        Button(
                            onClick = onStopSession,
                            colors = ButtonDefaults.buttonColors(containerColor = hectorColors.dangerRed),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stop_gaming_session_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("STOP SESSION")
                        }
                    }
                }
            }
        }

        // Thermal Warning Banner (if Android reports thermal restrictions)
        if (snapshot.thermalLevel.isWarning) {
            item {
                GlassCommandCard(accentColor = hectorColors.dangerRed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Thermal warning",
                            tint = hectorColors.dangerRed
                        )
                        Column {
                            Text(
                                text = "THERMAL RESTRICTION REPORTED: ${snapshot.thermalLevel.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = hectorColors.dangerRed
                            )
                            Text(
                                text = "Android reports elevated device heat. Consider pausing your session to avoid hardware throttling.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        // Live Gaming Telemetry (RAM, Thermal, Battery)
        item {
            GlassCommandCard {
                HectorSectionHeader(title = "SESSION TELEMETRY")
                MonoKeyValueRow(
                    label = "RAM Available",
                    value = "${FormatUtils.formatBytes(snapshot.availRamBytes)} / ${FormatUtils.formatBytes(snapshot.totalRamBytes)} (${100 - snapshot.ramUsagePercent}% free)"
                )
                MonoKeyValueRow(
                    label = "Thermal Status",
                    value = snapshot.thermalLevel.label,
                    valueColor = if (snapshot.thermalLevel.isWarning) hectorColors.warningOrange else hectorColors.accentGreen
                )
                MonoKeyValueRow(
                    label = "Battery",
                    value = buildString {
                        append(if (snapshot.batteryPercent >= 0) "${snapshot.batteryPercent}%" else "N/A")
                        append(" • ${snapshot.batteryStatusLabel}")
                        snapshot.batteryTempCelsius?.let { append(" • ${"%.1f".format(it)}°C") }
                    }
                )
                MonoKeyValueRow(
                    label = "DND Filter",
                    value = gamingState.currentInterruptionFilterLabel
                )
            }
        }

        // DND Policy Access & Shortcuts
        item {
            GlassCommandCard(
                accentColor = if (gamingState.hasDndPermission) hectorColors.accentGreen else hectorColors.warningOrange
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NOTIFICATION POLICY ACCESS",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(
                        text = if (gamingState.hasDndPermission) "GRANTED" else "NOT GRANTED",
                        color = if (gamingState.hasDndPermission) hectorColors.accentGreen else hectorColors.warningOrange
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (gamingState.hasDndPermission) {
                        "HECTOR can safely toggle Priority Do Not Disturb during gaming sessions and restore your previous state on STOP SESSION."
                    } else {
                        "Required to activate Android Do Not Disturb automatically during sessions. Grant access in Android Settings."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDndAccessSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dnd_policy_access_button")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("DND Access")
                    }
                    OutlinedButton(
                        onClick = onOpenSoundDndSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_dnd_settings_button")
                    ) {
                        Text("DND Settings")
                    }
                    OutlinedButton(
                        onClick = onOpenBatterySaverSettings,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("open_battery_settings_button")
                    ) {
                        Icon(Icons.Filled.BatterySaver, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Battery")
                    }
                }
            }
        }

        // Configurable Interruption Rules
        item {
            val rules = gamingState.interruptionRules
            GlassCommandCard {
                HectorSectionHeader(
                    title = "INTERRUPTION CONTROLS",
                    subtitle = "Safe Android Priority Focus exceptions"
                )
                RuleToggleRow(
                    title = "Calls from Important Contacts",
                    checked = rules.allowImportantContactsCalls,
                    onCheckedChange = { onUpdateRules(rules.copy(allowImportantContactsCalls = it)) },
                    testTag = "rule_important_contacts"
                )
                RuleToggleRow(
                    title = "Repeated Callers (within 15 min)",
                    checked = rules.allowRepeatedCallers,
                    onCheckedChange = { onUpdateRules(rules.copy(allowRepeatedCallers = it)) },
                    testTag = "rule_repeated_callers"
                )
                RuleToggleRow(
                    title = "Alarms & Clock Alerts",
                    checked = rules.allowAlarms,
                    onCheckedChange = { onUpdateRules(rules.copy(allowAlarms = it)) },
                    testTag = "rule_alarms"
                )
                RuleToggleRow(
                    title = "Important Notifications & Reminders",
                    checked = rules.allowImportantNotifications,
                    onCheckedChange = { onUpdateRules(rules.copy(allowImportantNotifications = it)) },
                    testTag = "rule_important_notifications"
                )
                RuleToggleRow(
                    title = "WhatsApp Notification Exceptions",
                    checked = rules.allowWhatsAppExceptions,
                    onCheckedChange = { onUpdateRules(rules.copy(allowWhatsAppExceptions = it)) },
                    testTag = "rule_whatsapp_exceptions"
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.whatsapp_oppo_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenWhatsAppNotifications,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("whatsapp_notification_settings_button")
                ) {
                    Text("Open WhatsApp Notification Settings")
                }
            }
        }

        // Important-App Protection List
        item {
            HectorSectionHeader(
                title = "IMPORTANT-APP PROTECTION LIST",
                subtitle = "Essential apps remain uninterrupted. HECTOR never disables, suspends, or force-stops other apps."
            )
        }

        items(gamingState.protectedApps, key = { it.packageName }) { item ->
            GlassCommandCard(modifier = Modifier.testTag("protected_app_${item.packageName}")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (item.isProtected) hectorColors.accentGreen else hectorColors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.category} • ${if (item.isInstalled) "Installed" else "System/Not Installed"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (item.isEssentialSystem) {
                        StatusPill(text = "ALWAYS PROTECTED", color = hectorColors.accentGreen)
                    } else {
                        Switch(
                            checked = item.isProtected,
                            onCheckedChange = { onToggleProtectedApp(item.packageName, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleToggleRow(
    title: String,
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
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
