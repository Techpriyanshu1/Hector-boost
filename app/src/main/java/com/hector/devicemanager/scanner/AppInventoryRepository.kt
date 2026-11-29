package com.hector.devicemanager.scanner

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.hector.devicemanager.models.AppEntry
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.models.PermissionDetail
import com.hector.devicemanager.security.PermissionCatalog
import com.hector.devicemanager.utilities.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AppInventoryRepository(private val context: Context) {

    suspend fun loadInstalledApps(includeCertificates: Boolean = false): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val flags = buildPackageFlags(includeCertificates)
        val packages = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(flags)
            }
        } catch (_: Exception) {
            emptyList()
        }

        packages.mapNotNull { pkg ->
            runCatching { mapPackageToAppEntry(pm, pkg, includeCertificates) }.getOrNull()
        }.sortedBy { it.appName.lowercase() }
    }

    suspend fun loadSingleApp(packageName: String, includeCertificates: Boolean = true): AppEntry? =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val flags = buildPackageFlags(includeCertificates)
            try {
                val pkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, flags)
                }
                mapPackageToAppEntry(pm, pkg, includeCertificates)
            } catch (_: Exception) {
                null
            }
        }

    fun getDefaultLauncherPackage(): String? {
        return try {
            val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_HOME)
            }
            val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolveInfo?.activityInfo?.packageName
        } catch (_: Exception) {
            null
        }
    }

    private fun buildPackageFlags(includeCertificates: Boolean): Int {
        var flags = PackageManager.GET_PERMISSIONS
        if (includeCertificates) {
            flags = flags or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
        }
        return flags
    }

    private fun mapPackageToAppEntry(
        pm: PackageManager,
        pkg: PackageInfo,
        includeCertificates: Boolean
    ): AppEntry {
        val appInfo = pkg.applicationInfo
        val isSystem = appInfo != null && (
            (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            )

        val label = appInfo?.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() }
            ?: pkg.packageName

        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkg.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode.toLong()
        }

        val sourceDir = appInfo?.sourceDir
        val apkSize = if (!sourceDir.isNullOrBlank()) {
            runCatching { File(sourceDir).length() }.getOrDefault(0L)
        } else {
            0L
        }

        val installerPkg = resolveInstallerPackage(pm, pkg.packageName)
        val installerLabel = formatInstallerLabel(installerPkg, isSystem)

        val reqPerms = pkg.requestedPermissions?.toList().orEmpty()
        val reqFlags = pkg.requestedPermissionsFlags
        val permissionDetails = reqPerms.mapIndexed { index, perm ->
            val granted = reqFlags != null && index < reqFlags.size &&
                (reqFlags[index] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
            PermissionDetail(
                name = perm,
                shortName = perm.substringAfterLast('.'),
                isDangerous = PermissionCatalog.isDangerousOrSensitive(perm),
                isGranted = granted,
                explanation = PermissionCatalog.explainPermission(perm)
            )
        }

        val dangerousCount = permissionDetails.count { it.isDangerous }
        val certSha = if (includeCertificates) extractCertSha256(pkg) else null
        val (riskScore, riskOutcome, riskReasons) = evaluateRiskIndicators(
            isSystem = isSystem,
            installerPkg = installerPkg,
            permissions = permissionDetails,
            targetSdk = appInfo?.targetSdkVersion ?: 0,
            isDebuggable = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        )

        val hasLaunch = runCatching { pm.getLaunchIntentForPackage(pkg.packageName) != null }.getOrDefault(false)

        return AppEntry(
            packageName = pkg.packageName,
            appName = label,
            versionName = pkg.versionName ?: "N/A",
            versionCode = versionCode,
            isSystemApp = isSystem,
            isEnabled = appInfo?.enabled ?: true,
            installerPackage = installerPkg,
            installerLabel = installerLabel,
            targetSdk = appInfo?.targetSdkVersion ?: 0,
            minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion ?: 0 else 0,
            firstInstallTime = pkg.firstInstallTime,
            lastUpdateTime = pkg.lastUpdateTime,
            apkSizeBytes = apkSize,
            sourceDir = sourceDir,
            permissions = permissionDetails,
            dangerousPermissionCount = dangerousCount,
            riskScore = riskScore,
            riskOutcome = riskOutcome,
            riskReasons = riskReasons,
            certSha256 = certSha,
            hasLaunchIntent = hasLaunch
        )
    }

    private fun resolveInstallerPackage(pm: PackageManager, packageName: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(packageName)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatInstallerLabel(installerPkg: String?, isSystem: Boolean): String {
        return when (installerPkg) {
            "com.android.vending" -> "Google Play Store"
            "com.heytap.market", "com.oppo.market" -> "OPPO App Market"
            "com.google.android.packageinstaller", "com.android.packageinstaller" -> "Package Installer (Sideloaded)"
            "com.android.shell" -> "ADB Shell"
            null -> if (isSystem) "Pre-installed / System Image" else "Unknown Installer"
            else -> installerPkg
        }
    }

    fun extractCertSha256(pkg: PackageInfo): String? {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkg.signingInfo
                when {
                    signingInfo == null -> null
                    signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners
                    else -> signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pkg.signatures
            }
            val firstCert = signatures?.firstOrNull() ?: return null
            FormatUtils.sha256Hex(firstCert.toByteArray())
        } catch (_: Exception) {
            null
        }
    }

    fun evaluateRiskIndicators(
        isSystem: Boolean,
        installerPkg: String?,
        permissions: List<PermissionDetail>,
        targetSdk: Int,
        isDebuggable: Boolean
    ): Triple<Int, InspectionOutcome, List<String>> {
        val reasons = mutableListOf<String>()
        var score = 0

        val permNames = permissions.map { it.name }.toSet()
        val highSensitivityHeld = permissions.filter { it.name in PermissionCatalog.highSensitivityPermissions }

        if (!isSystem && (installerPkg == null || installerPkg.contains("packageinstaller") || installerPkg == "com.android.shell")) {
            score += 20
            reasons += "Installed outside standard store (${formatInstallerLabel(installerPkg, false)})"
        }

        if (isDebuggable && !isSystem) {
            score += 25
            reasons += "APK is marked debuggable (FLAG_DEBUGGABLE)"
        }

        if (targetSdk in 1..28 && !isSystem) {
            score += 15
            reasons += "Targets older Android API level ($targetSdk)"
        }

        val hasOverlay = "android.permission.SYSTEM_ALERT_WINDOW" in permNames
        val hasInstallPkg = "android.permission.REQUEST_INSTALL_PACKAGES" in permNames
        val hasSms = "android.permission.READ_SMS" in permNames || "android.permission.RECEIVE_SMS" in permNames
        val hasMicOrCam = "android.permission.RECORD_AUDIO" in permNames || "android.permission.CAMERA" in permNames
        val hasBgLocation = "android.permission.ACCESS_BACKGROUND_LOCATION" in permNames

        if (hasOverlay && hasInstallPkg && !isSystem) {
            score += 25
            reasons += "Combines screen overlay with package install request"
        }
        if (hasSms && ("android.permission.INTERNET" in permNames) && !isSystem) {
            score += 20
            reasons += "Combines SMS access with network communication"
        }
        if (hasBgLocation && hasMicOrCam && !isSystem) {
            score += 15
            reasons += "Combines background location with camera/microphone access"
        }
        if (highSensitivityHeld.size >= 5 && !isSystem) {
            score += 15
            reasons += "Requests ${highSensitivityHeld.size} high-sensitivity permissions"
        } else if (highSensitivityHeld.isNotEmpty() && !isSystem && reasons.isEmpty()) {
            score += 8
            reasons += "Holds ${highSensitivityHeld.size} sensitive permission(s)"
        }

        val bounded = score.coerceIn(0, 100)
        val outcome = when {
            bounded >= 30 || (highSensitivityHeld.isNotEmpty() && !isSystem) ->
                InspectionOutcome.POTENTIALLY_RISKY_PERMISSIONS
            !isSystem && installerPkg == null ->
                InspectionOutcome.UNKNOWN_OR_UNVERIFIED_APK
            else ->
                InspectionOutcome.NO_SUSPICIOUS_INDICATORS
        }
        return Triple(bounded, outcome, reasons)
    }
}
