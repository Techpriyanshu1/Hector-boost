package com.hector.devicemanager.models

data class HectorSettings(
    val darkTheme: Boolean = true,
    val monospacedMetrics: Boolean = true,
    val compactDensity: Boolean = false,
    val refreshIntervalSec: Int = 5,
    val hapticFeedback: Boolean = true,
    val securityNotifications: Boolean = true,
    val defaultScanMode: ScanMode = ScanMode.MEDIUM,
    val performanceProfile: PerformanceProfile = PerformanceProfile.BALANCED,
    val importantPackages: Set<String> = DEFAULT_IMPORTANT_PACKAGES
) {
    companion object {
        val DEFAULT_IMPORTANT_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.android.phone",
            "com.android.server.telecom",
            "com.android.emergency",
            "com.android.systemui",
            "com.android.settings",
            "com.google.android.gms",
            "com.whatsapp"
        )
    }
}
