package com.hector.devicemanager.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hector.devicemanager.models.HectorSettings
import com.hector.devicemanager.models.InterruptionRules
import com.hector.devicemanager.models.PerformanceProfile
import com.hector.devicemanager.models.ScanMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hectorDataStore: DataStore<Preferences> by preferencesDataStore(name = "hector_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val MONOSPACED_METRICS = booleanPreferencesKey("monospaced_metrics")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val REFRESH_INTERVAL_SEC = intPreferencesKey("refresh_interval_sec")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SECURITY_NOTIFICATIONS = booleanPreferencesKey("security_notifications")
        val DEFAULT_SCAN_MODE = stringPreferencesKey("default_scan_mode")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
        val IMPORTANT_PACKAGES = stringSetPreferencesKey("important_packages")

        val RULE_IMPORTANT_CONTACTS = booleanPreferencesKey("rule_important_contacts")
        val RULE_REPEATED_CALLERS = booleanPreferencesKey("rule_repeated_callers")
        val RULE_ALARMS = booleanPreferencesKey("rule_alarms")
        val RULE_IMPORTANT_NOTIFICATIONS = booleanPreferencesKey("rule_important_notifications")
        val RULE_WHATSAPP_EXCEPTIONS = booleanPreferencesKey("rule_whatsapp_exceptions")
    }

    val settingsFlow: Flow<HectorSettings> = context.hectorDataStore.data.map { prefs ->
        val profile = prefs[Keys.PERFORMANCE_PROFILE]?.let { name ->
            runCatching { PerformanceProfile.valueOf(name) }.getOrNull()
        } ?: PerformanceProfile.BALANCED

        val scanMode = prefs[Keys.DEFAULT_SCAN_MODE]?.let { name ->
            runCatching { ScanMode.valueOf(name) }.getOrNull()
        } ?: ScanMode.MEDIUM

        HectorSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            monospacedMetrics = prefs[Keys.MONOSPACED_METRICS] ?: true,
            compactDensity = prefs[Keys.COMPACT_DENSITY] ?: false,
            refreshIntervalSec = prefs[Keys.REFRESH_INTERVAL_SEC] ?: profile.defaultRefreshSec,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            securityNotifications = prefs[Keys.SECURITY_NOTIFICATIONS] ?: true,
            defaultScanMode = scanMode,
            performanceProfile = profile,
            importantPackages = prefs[Keys.IMPORTANT_PACKAGES] ?: HectorSettings.DEFAULT_IMPORTANT_PACKAGES
        )
    }

    val interruptionRulesFlow: Flow<InterruptionRules> = context.hectorDataStore.data.map { prefs ->
        InterruptionRules(
            allowImportantContactsCalls = prefs[Keys.RULE_IMPORTANT_CONTACTS] ?: true,
            allowRepeatedCallers = prefs[Keys.RULE_REPEATED_CALLERS] ?: true,
            allowAlarms = prefs[Keys.RULE_ALARMS] ?: true,
            allowImportantNotifications = prefs[Keys.RULE_IMPORTANT_NOTIFICATIONS] ?: true,
            allowWhatsAppExceptions = prefs[Keys.RULE_WHATSAPP_EXCEPTIONS] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.hectorDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setMonospacedMetrics(enabled: Boolean) {
        context.hectorDataStore.edit { it[Keys.MONOSPACED_METRICS] = enabled }
    }

    suspend fun setCompactDensity(enabled: Boolean) {
        context.hectorDataStore.edit { it[Keys.COMPACT_DENSITY] = enabled }
    }

    suspend fun setRefreshIntervalSec(seconds: Int) {
        context.hectorDataStore.edit { it[Keys.REFRESH_INTERVAL_SEC] = seconds.coerceIn(2, 60) }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.hectorDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setSecurityNotifications(enabled: Boolean) {
        context.hectorDataStore.edit { it[Keys.SECURITY_NOTIFICATIONS] = enabled }
    }

    suspend fun setDefaultScanMode(mode: ScanMode) {
        context.hectorDataStore.edit { it[Keys.DEFAULT_SCAN_MODE] = mode.name }
    }

    suspend fun setPerformanceProfile(profile: PerformanceProfile) {
        context.hectorDataStore.edit {
            it[Keys.PERFORMANCE_PROFILE] = profile.name
            it[Keys.REFRESH_INTERVAL_SEC] = profile.defaultRefreshSec
        }
    }

    suspend fun toggleImportantPackage(packageName: String, protected: Boolean) {
        context.hectorDataStore.edit { prefs ->
            val current = (prefs[Keys.IMPORTANT_PACKAGES] ?: HectorSettings.DEFAULT_IMPORTANT_PACKAGES).toMutableSet()
            if (protected) current.add(packageName) else current.remove(packageName)
            prefs[Keys.IMPORTANT_PACKAGES] = current
        }
    }

    suspend fun updateInterruptionRules(rules: InterruptionRules) {
        context.hectorDataStore.edit {
            it[Keys.RULE_IMPORTANT_CONTACTS] = rules.allowImportantContactsCalls
            it[Keys.RULE_REPEATED_CALLERS] = rules.allowRepeatedCallers
            it[Keys.RULE_ALARMS] = rules.allowAlarms
            it[Keys.RULE_IMPORTANT_NOTIFICATIONS] = rules.allowImportantNotifications
            it[Keys.RULE_WHATSAPP_EXCEPTIONS] = rules.allowWhatsAppExceptions
        }
    }
}
