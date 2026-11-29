package com.hector.devicemanager.gaming

import android.app.NotificationManager
import android.content.Context
import com.hector.devicemanager.data.GamingSessionEntity
import com.hector.devicemanager.data.SettingsDataStore
import com.hector.devicemanager.models.GamingSessionState
import com.hector.devicemanager.models.InterruptionRules
import com.hector.devicemanager.models.ProtectedAppItem
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.permissions.PermissionManager
import com.hector.devicemanager.repository.HistoryRepository
import com.hector.devicemanager.scanner.AppInventoryRepository
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class GamingModeManager(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val permissionManager: PermissionManager,
    private val appInventoryRepository: AppInventoryRepository,
    private val historyRepository: HistoryRepository,
    private val appScope: CoroutineScope
) {
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val _state = MutableStateFlow(GamingSessionState())
    val state: StateFlow<GamingSessionState> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var previousNotificationPolicy: NotificationManager.Policy? = null
    private var lastObservedThermalLabel: String = "Nominal"

    init {
        appScope.launch(Dispatchers.IO) {
            combine(
                settingsDataStore.settingsFlow,
                settingsDataStore.interruptionRulesFlow
            ) { settings, rules -> settings.importantPackages to rules }
                .collect { (importantPkgs, rules) ->
                    val list = buildProtectedAppsList(importantPkgs)
                    val hasDnd = permissionManager.isNotificationPolicyAccessGranted()
                    _state.update { current ->
                        current.copy(
                            hasDndPermission = hasDnd,
                            interruptionRules = rules,
                            protectedApps = list,
                            currentInterruptionFilterLabel = filterToLabel(getCurrentFilter())
                        )
                    }
                }
        }
    }

    fun refreshDndStatus() {
        val hasDnd = permissionManager.isNotificationPolicyAccessGranted()
        _state.update {
            it.copy(
                hasDndPermission = hasDnd,
                currentInterruptionFilterLabel = filterToLabel(getCurrentFilter())
            )
        }
    }

    fun updateThermalLabel(label: String) {
        lastObservedThermalLabel = label
    }

    fun startSession() {
        if (_state.value.isActive) return
        val startedAt = System.currentTimeMillis()
        val hasDnd = permissionManager.isNotificationPolicyAccessGranted()
        var dndActivated = false
        var prevFilter: Int? = null

        if (hasDnd && notificationManager != null) {
            try {
                prevFilter = notificationManager.currentInterruptionFilter
                previousNotificationPolicy = notificationManager.notificationPolicy
                applyInterruptionPolicy(_state.value.interruptionRules)
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                dndActivated = true
                HectorEventBus.log("GAMING", TerminalLevel.OK, "DND Priority Focus activated with important-app rules.")
            } catch (e: Exception) {
                HectorEventBus.log("GAMING", TerminalLevel.WARN, "Could not apply DND filter: ${e.message}")
            }
        } else {
            HectorEventBus.log(
                "GAMING",
                TerminalLevel.INFO,
                "Gaming session started without DND control (Notification Policy access not granted)."
            )
        }

        _state.update {
            it.copy(
                isActive = true,
                startedAtMillis = startedAt,
                elapsedSeconds = 0L,
                hasDndPermission = hasDnd,
                dndActivatedByHector = dndActivated,
                previousInterruptionFilter = prevFilter,
                currentInterruptionFilterLabel = filterToLabel(getCurrentFilter()),
                statusNote = if (dndActivated) {
                    "HECTOR Gaming Focus active • DND Priority enabled"
                } else {
                    "HECTOR Gaming Focus active • Grant DND access for system interruption control"
                }
            )
        }

        timerJob?.cancel()
        timerJob = appScope.launch {
            while (isActive && _state.value.isActive) {
                delay(1000L)
                val elapsed = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
                _state.update { it.copy(elapsedSeconds = elapsed) }
            }
        }
    }

    fun stopSession() {
        val current = _state.value
        if (!current.isActive) return
        timerJob?.cancel()
        timerJob = null

        if (current.dndActivatedByHector && permissionManager.isNotificationPolicyAccessGranted() && notificationManager != null) {
            try {
                previousNotificationPolicy?.let { notificationManager.notificationPolicy = it }
                val restoreFilter = current.previousInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                notificationManager.setInterruptionFilter(restoreFilter)
                HectorEventBus.log("GAMING", TerminalLevel.OK, "Restored previous Android DND configuration.")
            } catch (e: Exception) {
                HectorEventBus.log("GAMING", TerminalLevel.WARN, "Failed to restore DND policy: ${e.message}")
            }
        }

        val endedAt = System.currentTimeMillis()
        val durationSec = ((endedAt - current.startedAtMillis) / 1000L).coerceAtLeast(0L)
        val protectedCount = current.protectedApps.count { it.isProtected && it.isInstalled }

        appScope.launch(Dispatchers.IO) {
            historyRepository.recordGamingSession(
                GamingSessionEntity(
                    startedAtMillis = current.startedAtMillis,
                    endedAtMillis = endedAt,
                    durationSeconds = durationSec,
                    dndActivated = current.dndActivatedByHector,
                    protectedAppsCount = protectedCount,
                    peakThermalLabel = lastObservedThermalLabel
                )
            )
        }

        HectorEventBus.log("GAMING", TerminalLevel.INFO, "Gaming session stopped (${durationSec}s recorded).")

        _state.update {
            it.copy(
                isActive = false,
                dndActivatedByHector = false,
                previousInterruptionFilter = null,
                currentInterruptionFilterLabel = filterToLabel(getCurrentFilter()),
                statusNote = "Session ended • Previous HECTOR & DND state restored"
            )
        }
    }

    fun updateRules(rules: InterruptionRules) {
        appScope.launch(Dispatchers.IO) {
            settingsDataStore.updateInterruptionRules(rules)
            if (_state.value.isActive && _state.value.dndActivatedByHector && permissionManager.isNotificationPolicyAccessGranted()) {
                applyInterruptionPolicy(rules)
                HectorEventBus.log("GAMING", TerminalLevel.INFO, "Updated active DND interruption rules.")
            }
        }
    }

    fun toggleProtectedApp(packageName: String, protected: Boolean) {
        appScope.launch(Dispatchers.IO) {
            settingsDataStore.toggleImportantPackage(packageName, protected)
        }
    }

    private fun applyInterruptionPolicy(rules: InterruptionRules) {
        val nm = notificationManager ?: return
        var categories = 0
        if (rules.allowImportantContactsCalls) categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_CALLS
        if (rules.allowRepeatedCallers) categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
        if (rules.allowAlarms) categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS
        if (rules.allowImportantNotifications || rules.allowWhatsAppExceptions) {
            categories = categories or NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES or
                NotificationManager.Policy.PRIORITY_CATEGORY_REMINDERS or
                NotificationManager.Policy.PRIORITY_CATEGORY_EVENTS
        }

        val callSenders = if (rules.allowImportantContactsCalls) {
            NotificationManager.Policy.PRIORITY_SENDERS_STARRED
        } else {
            NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS
        }
        val msgSenders = if (rules.allowImportantNotifications || rules.allowWhatsAppExceptions) {
            NotificationManager.Policy.PRIORITY_SENDERS_ANY
        } else {
            NotificationManager.Policy.PRIORITY_SENDERS_STARRED
        }

        nm.notificationPolicy = NotificationManager.Policy(categories, callSenders, msgSenders)
    }

    private fun getCurrentFilter(): Int {
        return try {
            notificationManager?.currentInterruptionFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
        } catch (_: Exception) {
            NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        }
    }

    private fun filterToLabel(filter: Int): String = when (filter) {
        NotificationManager.INTERRUPTION_FILTER_ALL -> "All Notifications (Normal)"
        NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority Only (Focus)"
        NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms Only"
        NotificationManager.INTERRUPTION_FILTER_NONE -> "Total Silence"
        else -> "Unknown"
    }

    private suspend fun buildProtectedAppsList(importantPackages: Set<String>): List<ProtectedAppItem> {
        val installed = appInventoryRepository.loadInstalledApps(includeCertificates = false)
            .associateBy { it.packageName }
        val defaultLauncher = appInventoryRepository.getDefaultLauncherPackage()

        val coreDefinitions = listOf(
            Quad("com.android.dialer", "Phone / Dialer", "Telephony", true),
            Quad("com.google.android.dialer", "Google Phone", "Telephony", true),
            Quad("com.android.phone", "System Telephony", "Telephony", true),
            Quad("com.android.server.telecom", "Telecom Service", "Telephony", true),
            Quad("com.android.emergency", "Emergency Information", "Emergency", true),
            Quad("com.android.systemui", "Android System UI", "System Core", true),
            Quad("com.android.settings", "Android Settings", "System Core", true),
            Quad("com.google.android.gms", "Google Play Services", "Core Services", true),
            Quad("com.whatsapp", "WhatsApp", "Messaging", false)
        ).toMutableList()

        if (!defaultLauncher.isNullOrBlank() && coreDefinitions.none { it.pkg == defaultLauncher }) {
            coreDefinitions.add(Quad(defaultLauncher, "Default Launcher", "Launcher", true))
        }

        val items = mutableListOf<ProtectedAppItem>()
        val seen = mutableSetOf<String>()

        for (def in coreDefinitions) {
            val app = installed[def.pkg]
            // Always show core system/telephony/emergency items and WhatsApp (if installed, or as entry)
            if (app != null || def.essential || def.pkg == "com.whatsapp") {
                seen += def.pkg
                items += ProtectedAppItem(
                    packageName = def.pkg,
                    displayName = app?.appName ?: def.name,
                    category = def.category,
                    isEssentialSystem = def.essential,
                    isInstalled = app != null,
                    isProtected = def.essential || def.pkg in importantPackages
                )
            }
        }

        // Include user-added packages from importantPackages and popular communication apps
        installed.values
            .filter { !it.isSystemApp && it.packageName !in seen && it.hasLaunchIntent }
            .sortedBy { it.appName.lowercase() }
            .forEach { app ->
                items += ProtectedAppItem(
                    packageName = app.packageName,
                    displayName = app.appName,
                    category = "User App",
                    isEssentialSystem = false,
                    isInstalled = true,
                    isProtected = app.packageName in importantPackages
                )
            }

        return items
    }

    private data class Quad(val pkg: String, val name: String, val category: String, val essential: Boolean)
}
