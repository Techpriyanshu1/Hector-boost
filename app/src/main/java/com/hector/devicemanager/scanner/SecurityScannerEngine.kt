package com.hector.devicemanager.scanner

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.hector.devicemanager.data.ScanHistoryEntity
import com.hector.devicemanager.models.ApkInspectionResult
import com.hector.devicemanager.models.AppEntry
import com.hector.devicemanager.models.AppFinding
import com.hector.devicemanager.models.FindingSeverity
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.models.ScanLifecycle
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.models.ScanProgress
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.repository.HistoryRepository
import com.hector.devicemanager.security.PermissionCatalog
import com.hector.devicemanager.utilities.FormatUtils
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SecurityScannerEngine(
    private val context: Context,
    private val inventoryRepository: AppInventoryRepository,
    private val historyRepository: HistoryRepository,
    private val appScope: CoroutineScope
) {
    private val _progress = MutableStateFlow(ScanProgress())
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    private val _lastApkInspection = MutableStateFlow<ApkInspectionResult?>(null)
    val lastApkInspection: StateFlow<ApkInspectionResult?> = _lastApkInspection.asStateFlow()

    private val isPausedFlow = MutableStateFlow(false)
    private var activeScanJob: Job? = null

    fun startScan(mode: ScanMode) {
        activeScanJob?.cancel()
        isPausedFlow.value = false
        val startedAt = System.currentTimeMillis()
        HectorEventBus.log("SECURITY", TerminalLevel.SEC, "Starting ${mode.title}...")
        _progress.value = ScanProgress(
            lifecycle = ScanLifecycle.RUNNING,
            mode = mode,
            startedAtMillis = startedAt,
            threatIntelAvailable = false
        )

        activeScanJob = appScope.launch(Dispatchers.IO) {
            try {
                val includeCerts = mode == ScanMode.HIGH || mode == ScanMode.ULTRA
                val apps = inventoryRepository.loadInstalledApps(includeCertificates = includeCerts)
                if (apps.isEmpty()) {
                    val finishedAt = System.currentTimeMillis()
                    _progress.value = _progress.value.copy(
                        lifecycle = ScanLifecycle.COMPLETED,
                        totalPackages = 0,
                        inspectedCount = 0,
                        progressFraction = 1f,
                        completedAtMillis = finishedAt
                    )
                    HectorEventBus.log("SECURITY", TerminalLevel.WARN, "No visible packages returned by PackageManager.")
                    return@launch
                }

                val findings = mutableListOf<AppFinding>()
                val total = apps.size

                for ((index, app) in apps.withIndex()) {
                    // Pause gate
                    if (isPausedFlow.value) {
                        _progress.value = _progress.value.copy(lifecycle = ScanLifecycle.PAUSED)
                        isPausedFlow.first { !it }
                        _progress.value = _progress.value.copy(lifecycle = ScanLifecycle.RUNNING)
                    }

                    val finding = inspectInstalledApp(app, mode)
                    if (finding != null) {
                        findings += finding
                    }

                    val inspected = index + 1
                    if (inspected % 4 == 0 || inspected == total) {
                        _progress.value = _progress.value.copy(
                            lifecycle = ScanLifecycle.RUNNING,
                            totalPackages = total,
                            inspectedCount = inspected,
                            findingsCount = findings.size,
                            currentPackage = app.packageName,
                            progressFraction = inspected.toFloat() / total.toFloat(),
                            findings = findings.sortedByDescending { it.riskScore }
                        )
                    }
                    // Yield slightly on older hardware to keep UI responsive
                    if (inspected % 12 == 0) delay(5)
                }

                val completedAt = System.currentTimeMillis()
                val sortedFindings = findings.sortedByDescending { it.riskScore }
                val finalState = _progress.value.copy(
                    lifecycle = ScanLifecycle.COMPLETED,
                    totalPackages = total,
                    inspectedCount = total,
                    findingsCount = sortedFindings.size,
                    currentPackage = "",
                    progressFraction = 1f,
                    completedAtMillis = completedAt,
                    findings = sortedFindings
                )
                _progress.value = finalState

                val reportText = buildPlainTextReport(finalState)
                val riskyCount = sortedFindings.count {
                    it.outcome != InspectionOutcome.NO_SUSPICIOUS_INDICATORS
                }
                historyRepository.recordScan(
                    ScanHistoryEntity(
                        timestampMillis = completedAt,
                        scanMode = mode.name,
                        totalInspected = total,
                        findingsCount = sortedFindings.size,
                        riskyCount = riskyCount,
                        durationMillis = (completedAt - startedAt).coerceAtLeast(1L),
                        status = "COMPLETED",
                        threatIntelAvailable = false,
                        reportText = reportText
                    )
                )
                HectorEventBus.log(
                    "SECURITY",
                    if (riskyCount > 0) TerminalLevel.WARN else TerminalLevel.OK,
                    "${mode.shortCode} scan completed: $total apps inspected, $riskyCount flagged for review."
                )
            } catch (_: CancellationException) {
                _progress.value = _progress.value.copy(
                    lifecycle = ScanLifecycle.CANCELLED,
                    completedAtMillis = System.currentTimeMillis()
                )
                HectorEventBus.log("SECURITY", TerminalLevel.WARN, "Security scan cancelled by user.")
            } catch (e: Exception) {
                _progress.value = _progress.value.copy(
                    lifecycle = ScanLifecycle.ERROR,
                    errorMessage = e.message ?: "Inspection failed",
                    completedAtMillis = System.currentTimeMillis()
                )
                HectorEventBus.log("SECURITY", TerminalLevel.ERROR, "Scan error: ${e.message}")
            }
        }
    }

    fun togglePause() {
        val current = _progress.value.lifecycle
        if (current == ScanLifecycle.RUNNING) {
            isPausedFlow.value = true
            _progress.value = _progress.value.copy(lifecycle = ScanLifecycle.PAUSED)
            HectorEventBus.log("SECURITY", TerminalLevel.INFO, "Security scan paused.")
        } else if (current == ScanLifecycle.PAUSED) {
            isPausedFlow.value = false
            _progress.value = _progress.value.copy(lifecycle = ScanLifecycle.RUNNING)
            HectorEventBus.log("SECURITY", TerminalLevel.INFO, "Security scan resumed.")
        }
    }

    fun cancelScan() {
        isPausedFlow.value = false
        activeScanJob?.cancel()
        activeScanJob = null
        if (_progress.value.lifecycle == ScanLifecycle.RUNNING || _progress.value.lifecycle == ScanLifecycle.PAUSED) {
            _progress.value = _progress.value.copy(
                lifecycle = ScanLifecycle.CANCELLED,
                completedAtMillis = System.currentTimeMillis()
            )
            HectorEventBus.log("SECURITY", TerminalLevel.WARN, "Security scan cancelled.")
        }
    }

    suspend fun inspectSelectedApk(uri: Uri): ApkInspectionResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "selected.apk"
        var fileSize = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) displayName = c.getString(nameIdx) ?: displayName
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) fileSize = c.getLong(sizeIdx)
            }
        }

        val tempFile = File.createTempFile("hector_apk_inspect_", ".apk", context.cacheDir)
        try {
            resolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Unable to open selected file stream.")

            if (fileSize <= 0L) fileSize = tempFile.length()
            val sha256 = FormatUtils.sha256File(tempFile.absolutePath) ?: "Unavailable"

            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }

            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(tempFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(tempFile.absolutePath, flags)
            }

            val result = if (archiveInfo == null) {
                ApkInspectionResult(
                    displayName = displayName,
                    fileSizeBytes = fileSize,
                    sha256 = sha256,
                    packageName = null,
                    appLabel = null,
                    versionName = null,
                    versionCode = null,
                    minSdk = null,
                    targetSdk = null,
                    requestedPermissions = emptyList(),
                    dangerousPermissions = emptyList(),
                    certSha256 = null,
                    outcome = InspectionOutcome.UNABLE_TO_INSPECT,
                    indicators = listOf(
                        "File could not be parsed as a valid Android APK archive.",
                        "Offline threat intelligence unavailable – results are limited."
                    ),
                    inspectedAtMillis = System.currentTimeMillis()
                )
            } else {
                val appInfo = archiveInfo.applicationInfo?.apply {
                    sourceDir = tempFile.absolutePath
                    publicSourceDir = tempFile.absolutePath
                }
                val label = appInfo?.loadLabel(pm)?.toString()
                val reqPerms = archiveInfo.requestedPermissions?.toList().orEmpty()
                val dangerousPerms = reqPerms.filter { PermissionCatalog.isDangerousOrSensitive(it) }
                val certSha = inventoryRepository.extractCertSha256(archiveInfo)
                val indicators = mutableListOf<String>()
                if (certSha == null) {
                    indicators += "APK signing certificate could not be verified locally."
                }
                if (dangerousPerms.isNotEmpty()) {
                    indicators += "Declares ${dangerousPerms.size} sensitive permission(s)."
                }
                indicators += "User-provided APK is external to Play/OPPO store verification."
                indicators += "Offline threat intelligence unavailable – results are limited."

                val outcome = when {
                    dangerousPerms.size >= 4 -> InspectionOutcome.POTENTIALLY_RISKY_PERMISSIONS
                    else -> InspectionOutcome.UNKNOWN_OR_UNVERIFIED_APK
                }

                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    archiveInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    archiveInfo.versionCode.toLong()
                }

                ApkInspectionResult(
                    displayName = displayName,
                    fileSizeBytes = fileSize,
                    sha256 = sha256,
                    packageName = archiveInfo.packageName,
                    appLabel = label,
                    versionName = archiveInfo.versionName,
                    versionCode = versionCode,
                    minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) appInfo?.minSdkVersion else null,
                    targetSdk = appInfo?.targetSdkVersion,
                    requestedPermissions = reqPerms,
                    dangerousPermissions = dangerousPerms,
                    certSha256 = certSha,
                    outcome = outcome,
                    indicators = indicators,
                    inspectedAtMillis = System.currentTimeMillis()
                )
            }
            _lastApkInspection.value = result
            HectorEventBus.log("APK", TerminalLevel.SEC, "Inspected APK $displayName (${result.outcome.displayText})")
            result
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun inspectInstalledApp(app: AppEntry, mode: ScanMode): AppFinding? {
        val indicators = app.riskReasons.toMutableList()
        var sha256: String? = null

        if (mode == ScanMode.ULTRA && !app.sourceDir.isNullOrBlank()) {
            sha256 = FormatUtils.sha256File(app.sourceDir)
            if (sha256 == null) {
                indicators += "APK binary unreadable under Android sandbox restrictions"
            }
        }

        if (mode == ScanMode.HIGH || mode == ScanMode.ULTRA) {
            if (app.certSha256 == null && !app.isSystemApp) {
                indicators += "Signing certificate metadata inaccessible"
            }
        }

        val includeInFindings = when (mode) {
            ScanMode.LOW -> app.riskScore >= 25
            ScanMode.MEDIUM -> app.riskScore >= 15 || app.riskOutcome != InspectionOutcome.NO_SUSPICIOUS_INDICATORS
            ScanMode.HIGH -> app.riskScore >= 10 || !app.isSystemApp && app.dangerousPermissionCount >= 3
            ScanMode.ULTRA -> app.riskScore > 0 || !app.isSystemApp
        }

        if (!includeInFindings) return null

        val severity = when {
            app.riskScore >= 50 -> FindingSeverity.HIGH
            app.riskScore >= 25 -> FindingSeverity.MEDIUM
            app.riskScore >= 10 -> FindingSeverity.LOW
            else -> FindingSeverity.INFO
        }

        val summary = when (app.riskOutcome) {
            InspectionOutcome.POTENTIALLY_RISKY_PERMISSIONS ->
                "${app.dangerousPermissionCount} sensitive permissions • ${app.installerLabel}"
            InspectionOutcome.UNKNOWN_OR_UNVERIFIED_APK ->
                "Unknown installer provenance (${app.installerLabel})"
            InspectionOutcome.UNABLE_TO_INSPECT ->
                "Limited metadata accessible via PackageManager"
            InspectionOutcome.KNOWN_SIGNATURE_MATCH ->
                "Verified local signature match"
            InspectionOutcome.NO_SUSPICIOUS_INDICATORS ->
                "No suspicious indicators detected (${app.permissions.size} permissions)"
        }

        return AppFinding(
            packageName = app.packageName,
            appName = app.appName,
            isSystemApp = app.isSystemApp,
            severity = severity,
            outcome = app.riskOutcome,
            riskScore = app.riskScore,
            summary = summary,
            indicators = if (indicators.isEmpty()) listOf("Standard local metadata checks passed") else indicators,
            installerSource = app.installerLabel,
            sha256 = sha256,
            certSha256 = app.certSha256
        )
    }

    fun buildPlainTextReport(scan: ScanProgress): String {
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("HECTOR SECURITY ENGINE – SCAN REPORT")
        sb.appendLine("========================================")
        sb.appendLine("Scan Mode      : ${scan.mode.title}")
        sb.appendLine("Status         : ${scan.lifecycle.name}")
        sb.appendLine("Started        : ${FormatUtils.formatTimestamp(scan.startedAtMillis)}")
        sb.appendLine("Completed      : ${FormatUtils.formatTimestamp(scan.completedAtMillis ?: System.currentTimeMillis())}")
        sb.appendLine("Apps Inspected : ${scan.inspectedCount} / ${scan.totalPackages}")
        sb.appendLine("Findings Listed: ${scan.findings.size}")
        sb.appendLine("Threat Intel   : ${scan.threatIntelNotice}")
        sb.appendLine("Note           : Local metadata, permissions, and certificate inspection cannot guarantee an app is 100% safe.")
        sb.appendLine()
        if (scan.findings.isEmpty()) {
            sb.appendLine("No suspicious indicators detected during this pass.")
        } else {
            scan.findings.forEachIndexed { idx, f ->
                sb.appendLine("${idx + 1}. ${f.appName} (${f.packageName})")
                sb.appendLine("   Outcome   : ${f.outcome.displayText} [${f.severity.label}, score=${f.riskScore}]")
                sb.appendLine("   Installer : ${f.installerSource}")
                f.certSha256?.let { sb.appendLine("   Cert SHA256: $it") }
                f.sha256?.let { sb.appendLine("   APK SHA256 : $it") }
                f.indicators.forEach { ind -> sb.appendLine("   - $ind") }
                sb.appendLine()
            }
        }
        return sb.toString()
    }
}
