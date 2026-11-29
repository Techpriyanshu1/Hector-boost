package com.hector.devicemanager.navigation

object HectorRoutes {
    // Bottom Navigation Top-Level Destinations
    const val HOME = "home"
    const val SECURITY = "security"
    const val APPS = "apps"
    const val GAMING = "gaming"
    const val SETTINGS = "settings"

    // Secondary Command Center Modules
    const val SYSTEM_MONITOR = "system_monitor"
    const val STORAGE_MANAGER = "storage_manager"
    const val PRIVACY_CENTER = "privacy_center"
    const val TERMINAL = "terminal"
    const val HISTORY_REPORTS = "history_reports"

    val bottomNavRoutes = setOf(HOME, SECURITY, APPS, GAMING, SETTINGS)
}
