package com.hector.devicemanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.hector.devicemanager.components.AppIconView
import com.hector.devicemanager.components.GlassCommandCard
import com.hector.devicemanager.components.MonoKeyValueRow
import com.hector.devicemanager.components.StatusPill
import com.hector.devicemanager.models.AppCategoryFilter
import com.hector.devicemanager.models.AppEntry
import com.hector.devicemanager.models.AppSortOption
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.ui.viewmodels.AppsUiState
import com.hector.devicemanager.utilities.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    uiState: AppsUiState,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (AppCategoryFilter) -> Unit,
    onSortChange: (AppSortOption) -> Unit,
    onRefresh: () -> Unit,
    onSelectApp: (AppEntry?) -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    onRequestUninstall: (String) -> Unit
) {
    val hectorColors = LocalHectorColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("apps_screen")
    ) {
        // Header + Search
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "APPLICATION MANAGER",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "${uiState.totalCount} visible (${uiState.userCount} User • ${uiState.systemCount} System)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = hectorColors.accentCyan
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("apps_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reload installed apps")
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search app name or package...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Category Filter Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AppCategoryFilter.entries) { filter ->
                FilterChip(
                    selected = uiState.categoryFilter == filter,
                    onClick = { onCategoryChange(filter) },
                    label = { Text(filter.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("apps_filter_${filter.name.lowercase()}")
                )
            }
        }

        // Sort Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AppSortOption.entries) { sort ->
                FilterChip(
                    selected = uiState.sortOption == sort,
                    onClick = { onSortChange(sort) },
                    label = { Text("Sort: ${sort.label}", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("apps_sort_${sort.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = hectorColors.accentCyan)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Indexing installed packages...", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else if (uiState.filteredApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassCommandCard {
                    Text("No matching applications", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Try clearing the search query or switching category filters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    GlassCommandCard(accentColor = hectorColors.accentCyan) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Android permission notice",
                                tint = hectorColors.accentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.android_uninstall_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(uiState.filteredApps, key = { it.packageName }) { app ->
                    AppListItemCard(
                        app = app,
                        onClick = { onSelectApp(app) }
                    )
                }
            }
        }
    }

    val selected = uiState.selectedApp
    if (selected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectApp(null) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            AppDetailsSheetContent(
                app = selected,
                onOpenApp = { onOpenApp(selected.packageName) },
                onOpenSettings = { onOpenSettings(selected.packageName) },
                onUninstall = { onRequestUninstall(selected.packageName) }
            )
        }
    }
}

@Composable
private fun AppListItemCard(
    app: AppEntry,
    onClick: () -> Unit
) {
    val hectorColors = LocalHectorColors.current
    val riskColor = when {
        app.riskScore >= 40 -> hectorColors.dangerRed
        app.riskScore >= 20 -> hectorColors.warningOrange
        app.riskOutcome != InspectionOutcome.NO_SUSPICIOUS_INDICATORS -> hectorColors.accentCyan
        else -> hectorColors.accentGreen
    }

    GlassCommandCard(
        onClick = onClick,
        modifier = Modifier.testTag("app_item_${app.packageName}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconView(
                packageName = app.packageName,
                contentDescription = "${app.appName} icon",
                size = 42.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isSystemApp) {
                        StatusPill(text = "SYS", color = hectorColors.textMuted)
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "v${app.versionName} • ${app.installerLabel} • ${FormatUtils.formatBytes(app.apkSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = hectorColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = if (app.riskScore > 0) "R:${app.riskScore}" else "OK",
                color = riskColor
            )
        }
    }
}

@Composable
private fun AppDetailsSheetContent(
    app: AppEntry,
    onOpenApp: () -> Unit,
    onOpenSettings: () -> Unit,
    onUninstall: () -> Unit
) {
    val hectorColors = LocalHectorColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconView(packageName = app.packageName, contentDescription = app.appName, size = 48.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.appName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = hectorColors.accentCyan
                    )
                }
            }
        }

        item {
            GlassCommandCard {
                MonoKeyValueRow("Version", "${app.versionName} (${app.versionCode})")
                MonoKeyValueRow("Category", if (app.isSystemApp) "System Application" else "User Application")
                MonoKeyValueRow("Installer", app.installerLabel)
                MonoKeyValueRow("APK Size", FormatUtils.formatBytes(app.apkSizeBytes))
                MonoKeyValueRow("Target / Min SDK", "API ${app.targetSdk} / ${app.minSdk}")
                MonoKeyValueRow("Updated", FormatUtils.formatTimestamp(app.lastUpdateTime))
                MonoKeyValueRow("Outcome", app.riskOutcome.displayText)
                app.certSha256?.let {
                    MonoKeyValueRow("Cert SHA-256", it.take(26) + "…")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (app.hasLaunchIntent) {
                    Button(
                        onClick = onOpenApp,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_open_app_button")
                    ) {
                        Icon(Icons.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open")
                    }
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sheet_app_settings_button")
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Settings")
                }
                if (!app.isSystemApp) {
                    OutlinedButton(
                        onClick = onUninstall,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = hectorColors.dangerRed),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_uninstall_app_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Uninstall")
                    }
                }
            }
        }

        if (app.riskReasons.isNotEmpty()) {
            item {
                GlassCommandCard(accentColor = hectorColors.warningOrange) {
                    Text(
                        text = "RISK INDICATORS",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = hectorColors.warningOrange
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    app.riskReasons.forEach { reason ->
                        Text("• $reason", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Text(
                text = "DECLARED PERMISSIONS (${app.permissions.size} total • ${app.dangerousPermissionCount} sensitive)",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = hectorColors.accentCyan
            )
        }

        if (app.permissions.isEmpty()) {
            item {
                Text(
                    text = "No permissions declared in manifest.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(app.permissions, key = { it.name }) { perm ->
                GlassCommandCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = perm.shortName,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (perm.isDangerous) hectorColors.warningOrange else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(
                            text = if (perm.isGranted) "GRANTED" else "DENIED",
                            color = if (perm.isGranted) hectorColors.accentGreen else hectorColors.textMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = perm.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
