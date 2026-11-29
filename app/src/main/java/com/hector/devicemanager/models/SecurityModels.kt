package com.hector.devicemanager.models

enum class ScanMode(
    val title: String,
    val shortCode: String,
    val description: String
) {
    LOW(
        title = "Low Security Scan",
        shortCode = "LOW",
        description = "Quick metadata pass inspecting package visibility, basic permission counts, and install flags."
    ),
    MEDIUM(
        title = "Medium Security Scan",
        shortCode = "MEDIUM",
        description = "Inspects dangerous permissions, unusual permission combinations, and installer provenance."
    ),
    HIGH(
        title = "High Security Scan",
        shortCode = "HIGH",
        description = "Deep metadata inspection: permission combinations, APK signing certificate SHA-256, and package flags."
    ),
    ULTRA(
        title = "Ultra Security Scan",
        shortCode = "ULTRA",
        description = "Maximum local inspection: SHA-256 APK hashing, certificate parsing, permission heuristics, and local rule matching."
    )
}

enum class FindingSeverity(val label: String, val weight: Int) {
    INFO("INFO", 0),
    LOW("LOW", 10),
    MEDIUM("MEDIUM", 25),
    HIGH("HIGH", 45),
    CRITICAL("CRITICAL", 70)
}

enum class InspectionOutcome(val displayText: String) {
    NO_SUSPICIOUS_INDICATORS("No suspicious indicators detected"),
    POTENTIALLY_RISKY_PERMISSIONS("Potentially risky permissions"),
    UNKNOWN_OR_UNVERIFIED_APK("Unknown or unverified APK"),
    KNOWN_SIGNATURE_MATCH("Known signature match"),
    UNABLE_TO_INSPECT("Unable to inspect")
}

data class AppFinding(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val severity: FindingSeverity,
    val outcome: InspectionOutcome,
    val riskScore: Int,
    val summary: String,
    val indicators: List<String>,
    val installerSource: String,
    val sha256: String? = null,
    val certSha256: String? = null
)

enum class ScanLifecycle {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED,
    ERROR
}

data class ScanProgress(
    val lifecycle: ScanLifecycle = ScanLifecycle.IDLE,
    val mode: ScanMode = ScanMode.MEDIUM,
    val totalPackages: Int = 0,
    val inspectedCount: Int = 0,
    val findingsCount: Int = 0,
    val currentPackage: String = "",
    val progressFraction: Float = 0f,
    val startedAtMillis: Long = 0L,
    val completedAtMillis: Long? = null,
    val threatIntelAvailable: Boolean = false,
    val threatIntelNotice: String = "Offline threat intelligence unavailable – results are limited.",
    val findings: List<AppFinding> = emptyList(),
    val errorMessage: String? = null
) {
    val progressPercent: Int get() = (progressFraction * 100f).toInt().coerceIn(0, 100)
}

data class ApkInspectionResult(
    val displayName: String,
    val fileSizeBytes: Long,
    val sha256: String,
    val packageName: String?,
    val appLabel: String?,
    val versionName: String?,
    val versionCode: Long?,
    val minSdk: Int?,
    val targetSdk: Int?,
    val requestedPermissions: List<String>,
    val dangerousPermissions: List<String>,
    val certSha256: String?,
    val outcome: InspectionOutcome,
    val indicators: List<String>,
    val inspectedAtMillis: Long
)
