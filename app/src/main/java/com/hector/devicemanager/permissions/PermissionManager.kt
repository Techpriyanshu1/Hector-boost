package com.hector.devicemanager.permissions

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.utilities.HectorEventBus

data class PermissionStatusSummary(
    val hasNotificationPolicyAccess: Boolean,
    val hasPostNotifications: Boolean,
    val queryAllPackagesDeclared: Boolean,
    val requestDeletePackagesDeclared: Boolean
)

class PermissionManager(private val context: Context) {

    fun isNotificationPolicyAccessGranted(): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.isNotificationPolicyAccessGranted == true
        } catch (_: Exception) {
            false
        }
    }

    fun hasPostNotificationsPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getStatusSummary(): PermissionStatusSummary {
        return PermissionStatusSummary(
            hasNotificationPolicyAccess = isNotificationPolicyAccessGranted(),
            hasPostNotifications = hasPostNotificationsPermission(),
            queryAllPackagesDeclared = true,
            requestDeletePackagesDeclared = true
        )
    }

    fun openNotificationPolicySettings(): Boolean {
        return startSettingsIntent(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
            "Do Not Disturb access settings"
        )
    }

    fun openAppDetailsSettings(packageName: String = context.packageName): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        return startSettingsIntent(intent, "App details for $packageName")
    }

    fun openAppNotificationSettings(packageName: String = context.packageName): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        return startSettingsIntent(intent, "Notification settings for $packageName") ||
            openAppDetailsSettings(packageName)
    }

    fun openBatterySaverSettings(): Boolean {
        return startSettingsIntent(
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
            "Battery Saver settings"
        ) || startSettingsIntent(Intent(Settings.ACTION_SETTINGS), "System settings")
    }

    fun openSecuritySettings(): Boolean {
        return startSettingsIntent(
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            "Android Security settings"
        ) || startSettingsIntent(Intent(Settings.ACTION_SETTINGS), "System settings")
    }

    fun openPrivacySettings(): Boolean {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.ACTION_PRIVACY_SETTINGS
        } else {
            Settings.ACTION_SECURITY_SETTINGS
        }
        return startSettingsIntent(Intent(action), "Privacy settings") ||
            startSettingsIntent(Intent(Settings.ACTION_SETTINGS), "System settings")
    }

    fun openManageApplicationsSettings(): Boolean {
        return startSettingsIntent(
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            "Installed applications settings"
        )
    }

    fun openSpecialAppAccessSettings(): Boolean {
        val primary = Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS)
        return startSettingsIntent(primary, "Special app access / applications") ||
            openManageApplicationsSettings()
    }

    fun openSoundAndDndSettings(): Boolean {
        return startSettingsIntent(
            Intent(Settings.ACTION_SOUND_SETTINGS),
            "Sound & DND settings"
        ) || openNotificationPolicySettings()
    }

    fun launchUninstallConfirmation(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startSettingsIntent(intent, "Uninstall confirmation for $packageName")
    }

    fun launchApplication(packageName: String): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                HectorEventBus.log("APPS", TerminalLevel.INFO, "Launched $packageName")
                true
            } else {
                HectorEventBus.log("APPS", TerminalLevel.WARN, "No launcher activity for $packageName")
                false
            }
        } catch (e: Exception) {
            HectorEventBus.log("APPS", TerminalLevel.ERROR, "Unable to launch $packageName: ${e.message}")
            false
        }
    }

    private fun startSettingsIntent(intent: Intent, label: String): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            HectorEventBus.log("SYSTEM", TerminalLevel.INFO, "Opened $label")
            true
        } catch (_: ActivityNotFoundException) {
            HectorEventBus.log("SYSTEM", TerminalLevel.WARN, "Settings screen unavailable: $label")
            false
        } catch (e: Exception) {
            HectorEventBus.log("SYSTEM", TerminalLevel.ERROR, "Failed to open $label: ${e.message}")
            false
        }
    }
}
