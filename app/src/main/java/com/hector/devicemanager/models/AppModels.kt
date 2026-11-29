package com.hector.devicemanager.models

enum class AppCategoryFilter(val label: String) {
    ALL("All"),
    USER("User Apps"),
    SYSTEM("System Apps"),
    RISKY("Risk Indicators")
}

enum class AppSortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    RISK_DESC("Risk Score"),
    SIZE_DESC("APK Size"),
    UPDATED_DESC("Recently Updated")
}

data class PermissionDetail(
    val name: String,
    val shortName: String,
    val isDangerous: Boolean,
    val isGranted: Boolean,
    val explanation: String
)

data class AppEntry(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val installerPackage: String?,
    val installerLabel: String,
    val targetSdk: Int,
    val minSdk: Int,
    val firstInstallTime: Long,
    val lastUpdateTime: Long,
    val apkSizeBytes: Long,
    val sourceDir: String?,
    val permissions: List<PermissionDetail>,
    val dangerousPermissionCount: Int,
    val riskScore: Int,
    val riskOutcome: InspectionOutcome,
    val riskReasons: List<String>,
    val certSha256: String? = null,
    val hasLaunchIntent: Boolean = false
)
