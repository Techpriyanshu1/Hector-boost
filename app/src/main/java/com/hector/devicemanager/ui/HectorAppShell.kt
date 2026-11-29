package com.hector.devicemanager.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.navigation.HectorRoutes
import com.hector.devicemanager.theme.HectorTheme
import com.hector.devicemanager.theme.JetBrainsMonoFontFamily
import com.hector.devicemanager.theme.LocalHectorColors
import com.hector.devicemanager.ui.screens.AppsScreen
import com.hector.devicemanager.ui.screens.DashboardScreen
import com.hector.devicemanager.ui.screens.GamingScreen
import com.hector.devicemanager.ui.screens.HistoryReportsScreen
import com.hector.devicemanager.ui.screens.PrivacyCenterScreen
import com.hector.devicemanager.ui.screens.SecurityScreen
import com.hector.devicemanager.ui.screens.SettingsScreen
import com.hector.devicemanager.ui.screens.StorageManagerScreen
import com.hector.devicemanager.ui.screens.SystemMonitorScreen
import com.hector.devicemanager.ui.screens.TerminalScreen
import com.hector.devicemanager.ui.viewmodels.AppsViewModel
import com.hector.devicemanager.ui.viewmodels.GamingViewModel
import com.hector.devicemanager.ui.viewmodels.MainViewModel
import com.hector.devicemanager.ui.viewmodels.SecurityViewModel
import com.hector.devicemanager.ui.viewmodels.StorageViewModel

private data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(HectorRoutes.HOME, "HOME", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(HectorRoutes.SECURITY, "SECURITY", Icons.Filled.Security, Icons.Outlined.Security),
    BottomNavItem(HectorRoutes.APPS, "APPS", Icons.Filled.Apps, Icons.Outlined.Apps),
    BottomNavItem(HectorRoutes.GAMING, "GAMING", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports),
    BottomNavItem(HectorRoutes.SETTINGS, "SETTINGS", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HectorAppShell(container: HectorContainer) {
    val mainViewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(container))
    val appsViewModel: AppsViewModel = viewModel(factory = AppsViewModel.Factory(container))
    val securityViewModel: SecurityViewModel = viewModel(factory = SecurityViewModel.Factory(container))
    val storageViewModel: StorageViewModel = viewModel(factory = StorageViewModel.Factory(container))
    val gamingViewModel: GamingViewModel = viewModel(factory = GamingViewModel.Factory(container))

    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val snapshot by mainViewModel.snapshot.collectAsStateWithLifecycle()
    val latestScan by mainViewModel.latestScan.collectAsStateWithLifecycle()
    val scanHistory by mainViewModel.scanHistory.collectAsStateWithLifecycle()
    val gamingSessions by mainViewModel.gamingSessions.collectAsStateWithLifecycle()
    val deviceStatusHistory by mainViewModel.deviceStatusHistory.collectAsStateWithLifecycle()
    val gamingState by gamingViewModel.state.collectAsStateWithLifecycle()
    val terminalLogs by mainViewModel.terminalLogs.collectAsStateWithLifecycle()
    val profileReport by mainViewModel.profileReport.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mainViewModel.setForegroundActive(true)
                Lifecycle.Event.ON_STOP -> mainViewModel.setForegroundActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    HectorTheme(darkTheme = settings.darkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: HectorRoutes.HOME
        val isSecondaryRoute = currentRoute !in HectorRoutes.bottomNavRoutes
        val haptics = LocalHapticFeedback.current
        val hectorColors = LocalHectorColors.current

        fun navigateTopLevel(route: String) {
            if (settings.hapticFeedback) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (route in HectorRoutes.bottomNavRoutes) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(route) {
                    launchSingleTop = true
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    if (isSecondaryRoute) {
                        val title = when (currentRoute) {
                            HectorRoutes.SYSTEM_MONITOR -> "SYSTEM MONITOR"
                            HectorRoutes.STORAGE_MANAGER -> "STORAGE MANAGER"
                            HectorRoutes.PRIVACY_CENTER -> "PRIVACY CENTER"
                            HectorRoutes.TERMINAL -> "HECTOR TERMINAL"
                            HectorRoutes.HISTORY_REPORTS -> "HISTORY & REPORTS"
                            else -> "HECTOR"
                        }
                        TopAppBar(
                            title = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { navController.popBackStack() },
                                    modifier = Modifier.testTag("top_bar_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Navigate back"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && !isSecondaryRoute) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            bottomNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = hectorColors.accentGreen,
                                        selectedTextColor = hectorColors.accentGreen,
                                        indicatorColor = hectorColors.accentGreen.copy(alpha = 0.14f)
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && !isSecondaryRoute) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            bottomNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag("rail_${item.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HectorRoutes.HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(HectorRoutes.HOME) {
                            DashboardScreen(
                                snapshot = snapshot,
                                settings = settings,
                                latestScan = latestScan,
                                gamingState = gamingState,
                                onRefresh = { mainViewModel.refreshSnapshotNow(recordToHistory = true) },
                                onSelectProfile = { mainViewModel.setPerformanceProfile(it) },
                                onNavigate = { navigateTopLevel(it) }
                            )
                        }
                        composable(HectorRoutes.SECURITY) {
                            val scanProgress by securityViewModel.scanProgress.collectAsStateWithLifecycle()
                            val selectedMode by securityViewModel.selectedMode.collectAsStateWithLifecycle()
                            val lastApk by securityViewModel.lastApkInspection.collectAsStateWithLifecycle()
                            val isInspectingApk by securityViewModel.isInspectingApk.collectAsStateWithLifecycle()
                            val apkError by securityViewModel.apkError.collectAsStateWithLifecycle()
                            SecurityScreen(
                                scanProgress = scanProgress,
                                selectedMode = selectedMode,
                                lastApkInspection = lastApk,
                                isInspectingApk = isInspectingApk,
                                apkError = apkError,
                                onSelectMode = { securityViewModel.selectMode(it) },
                                onStartScan = { securityViewModel.startScan() },
                                onTogglePause = { securityViewModel.togglePause() },
                                onCancelScan = { securityViewModel.cancelScan() },
                                onRescan = { securityViewModel.rescan() },
                                onInspectApkUri = { securityViewModel.inspectApk(it) },
                                onBuildReportText = { securityViewModel.buildPlainTextReport() },
                                onNavigate = { navigateTopLevel(it) }
                            )
                        }
                        composable(HectorRoutes.APPS) {
                            val appsState by appsViewModel.uiState.collectAsStateWithLifecycle()
                            AppsScreen(
                                uiState = appsState,
                                onSearchChange = { appsViewModel.setSearchQuery(it) },
                                onCategoryChange = { appsViewModel.setCategoryFilter(it) },
                                onSortChange = { appsViewModel.setSortOption(it) },
                                onRefresh = { appsViewModel.refreshApps() },
                                onSelectApp = { appsViewModel.selectApp(it) },
                                onOpenApp = { appsViewModel.openApp(it) },
                                onOpenSettings = { appsViewModel.openAppSettings(it) },
                                onRequestUninstall = { appsViewModel.requestUninstall(it) }
                            )
                        }
                        composable(HectorRoutes.GAMING) {
                            GamingScreen(
                                gamingState = gamingState,
                                snapshot = snapshot,
                                onRefreshDnd = { gamingViewModel.refreshDndStatus() },
                                onToggleGaming = { gamingViewModel.toggleGamingMode() },
                                onStopSession = { gamingViewModel.stopSession() },
                                onUpdateRules = { gamingViewModel.updateRules(it) },
                                onToggleProtectedApp = { pkg, prot -> gamingViewModel.toggleProtectedApp(pkg, prot) },
                                onOpenDndAccessSettings = { gamingViewModel.openDndAccessSettings() },
                                onOpenSoundDndSettings = { gamingViewModel.openSoundAndDndSettings() },
                                onOpenBatterySaverSettings = { gamingViewModel.openBatterySaverSettings() },
                                onOpenWhatsAppNotifications = { gamingViewModel.openWhatsAppNotificationSettings() }
                            )
                        }
                        composable(HectorRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                profileReport = profileReport,
                                permissionSummary = container.permissionManager.getStatusSummary(),
                                onSetDarkTheme = { mainViewModel.setDarkTheme(it) },
                                onSetMonospaced = { mainViewModel.setMonospacedMetrics(it) },
                                onSetCompactDensity = { mainViewModel.setCompactDensity(it) },
                                onSetRefreshInterval = { mainViewModel.setRefreshIntervalSec(it) },
                                onSetPerformanceProfile = { mainViewModel.setPerformanceProfile(it) },
                                onSetHapticFeedback = { mainViewModel.setHapticFeedback(it) },
                                onSetSecurityNotifications = { mainViewModel.setSecurityNotifications(it) },
                                onSetDefaultScanMode = { mainViewModel.setDefaultScanMode(it) },
                                onOpenHectorAppSettings = { container.permissionManager.openAppDetailsSettings() },
                                onOpenDndSettings = { container.permissionManager.openNotificationPolicySettings() },
                                onNavigate = { navigateTopLevel(it) }
                            )
                        }
                        composable(HectorRoutes.SYSTEM_MONITOR) {
                            SystemMonitorScreen(
                                snapshot = snapshot,
                                history = deviceStatusHistory,
                                onRefresh = { mainViewModel.refreshSnapshotNow(recordToHistory = true) },
                                onOpenBatterySaverSettings = { container.permissionManager.openBatterySaverSettings() }
                            )
                        }
                        composable(HectorRoutes.STORAGE_MANAGER) {
                            val overview by storageViewModel.overview.collectAsStateWithLifecycle()
                            val folderState by storageViewModel.folderState.collectAsStateWithLifecycle()
                            val selectedCategory by storageViewModel.selectedCategory.collectAsStateWithLifecycle()
                            val largeOnly by storageViewModel.largeFilesOnly.collectAsStateWithLifecycle()
                            val pendingDelete by storageViewModel.pendingDeleteFile.collectAsStateWithLifecycle()
                            val statusMsg by storageViewModel.statusMessage.collectAsStateWithLifecycle()
                            StorageManagerScreen(
                                overview = overview,
                                folderState = folderState,
                                selectedCategory = selectedCategory,
                                largeFilesOnly = largeOnly,
                                pendingDeleteFile = pendingDelete,
                                statusMessage = statusMsg,
                                onInspectFolder = { storageViewModel.inspectFolder(it) },
                                onSelectCategory = { storageViewModel.setCategoryFilter(it) },
                                onToggleLargeOnly = { storageViewModel.setLargeFilesOnly(it) },
                                onRequestDelete = { storageViewModel.requestDeleteConfirmation(it) },
                                onConfirmDelete = { storageViewModel.confirmDeletePendingFile() },
                                onDismissDelete = { storageViewModel.dismissDeleteConfirmation() },
                                onClearStatus = { storageViewModel.clearStatusMessage() }
                            )
                        }
                        composable(HectorRoutes.PRIVACY_CENTER) {
                            val appsState by appsViewModel.uiState.collectAsStateWithLifecycle()
                            PrivacyCenterScreen(
                                privacyGroups = appsState.privacyGroupsSummary,
                                onOpenPrivacySettings = { container.permissionManager.openPrivacySettings() },
                                onOpenSecuritySettings = { container.permissionManager.openSecuritySettings() },
                                onOpenSpecialAppAccess = { container.permissionManager.openSpecialAppAccessSettings() },
                                onOpenManageApps = { container.permissionManager.openManageApplicationsSettings() },
                                onOpenAppDetails = { container.permissionManager.openAppDetailsSettings(it) }
                            )
                        }
                        composable(HectorRoutes.TERMINAL) {
                            TerminalScreen(
                                logs = terminalLogs,
                                onClearLogs = { mainViewModel.clearTerminalLogs() }
                            )
                        }
                        composable(HectorRoutes.HISTORY_REPORTS) {
                            HistoryReportsScreen(
                                scanHistory = scanHistory,
                                gamingSessions = gamingSessions,
                                deviceStatusHistory = deviceStatusHistory,
                                onClearAllHistory = { mainViewModel.clearAllHistory() }
                            )
                        }
                    }
                }
            }
        }
    }
}
