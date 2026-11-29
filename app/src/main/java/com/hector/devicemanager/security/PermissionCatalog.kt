package com.hector.devicemanager.security

import android.Manifest

enum class PrivacyGroup(val title: String, val plainExplanation: String) {
    CAMERA(
        title = "Camera Access",
        plainExplanation = "Apps with Camera permission can capture photos or video when active."
    ),
    MICROPHONE(
        title = "Microphone Access",
        plainExplanation = "Apps with Microphone permission can record audio from your device."
    ),
    LOCATION(
        title = "Location Access",
        plainExplanation = "Apps with Location permission can read approximate or precise GPS coordinates."
    ),
    CONTACTS_COMMUNICATION(
        title = "Contacts, SMS & Call Logs",
        plainExplanation = "Allows reading address book entries, text messages, or call history."
    ),
    PHONE_IDENTITY(
        title = "Phone State & Calling",
        plainExplanation = "Allows reading telephony status, call state, or initiating phone calls."
    ),
    SPECIAL_ACCESS(
        title = "Elevated / Special Permissions",
        plainExplanation = "Permissions like System Overlay or Install Packages grant broad UI or package control."
    )
}

object PermissionCatalog {

    val dangerousPermissionExplanations: Map<String, String> = mapOf(
        Manifest.permission.CAMERA to "Capture photos and record video using the camera.",
        Manifest.permission.RECORD_AUDIO to "Record audio using the device microphone.",
        Manifest.permission.ACCESS_FINE_LOCATION to "Access precise GPS and network-based location.",
        Manifest.permission.ACCESS_COARSE_LOCATION to "Access approximate city/block-level location.",
        Manifest.permission.ACCESS_BACKGROUND_LOCATION to "Access device location even when the app is closed.",
        Manifest.permission.READ_CONTACTS to "Read contacts stored on your device.",
        Manifest.permission.WRITE_CONTACTS to "Modify or add contacts on your device.",
        Manifest.permission.READ_CALL_LOG to "Read your incoming and outgoing call history.",
        Manifest.permission.WRITE_CALL_LOG to "Modify your device call log.",
        Manifest.permission.READ_SMS to "Read SMS text messages.",
        Manifest.permission.SEND_SMS to "Send SMS messages (may incur carrier charges).",
        Manifest.permission.RECEIVE_SMS to "Intercept incoming SMS messages.",
        Manifest.permission.READ_PHONE_STATE to "Read cellular network state and ongoing call status.",
        Manifest.permission.CALL_PHONE to "Initiate phone calls without going through the dialer.",
        Manifest.permission.READ_CALENDAR to "Read calendar events and schedules.",
        Manifest.permission.WRITE_CALENDAR to "Create or edit calendar events.",
        Manifest.permission.BODY_SENSORS to "Access body sensor data such as heart rate monitors.",
        Manifest.permission.ACTIVITY_RECOGNITION to "Detect physical activity such as walking or driving.",
        Manifest.permission.POST_NOTIFICATIONS to "Display notifications in the status bar and shade.",
        Manifest.permission.READ_MEDIA_IMAGES to "Read photos and images from shared storage.",
        Manifest.permission.READ_MEDIA_VIDEO to "Read video files from shared storage.",
        Manifest.permission.READ_MEDIA_AUDIO to "Read audio files from shared storage.",
        "android.permission.READ_EXTERNAL_STORAGE" to "Legacy permission to read files on shared storage.",
        "android.permission.WRITE_EXTERNAL_STORAGE" to "Legacy permission to write files on shared storage.",
        "android.permission.SYSTEM_ALERT_WINDOW" to "Draw overlays on top of other applications.",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "Prompt the user to install APK packages.",
        "android.permission.QUERY_ALL_PACKAGES" to "Query metadata of installed applications on the device.",
        "android.permission.ACCESS_NOTIFICATION_POLICY" to "Read and modify Do Not Disturb notification policy."
    )

    val highSensitivityPermissions: Set<String> = setOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_BACKGROUND_LOCATION,
        Manifest.permission.READ_SMS,
        Manifest.permission.RECEIVE_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.REQUEST_INSTALL_PACKAGES"
    )

    fun explainPermission(permission: String): String {
        dangerousPermissionExplanations[permission]?.let { return it }
        val short = permission.substringAfterLast('.')
        return when {
            short.contains("INTERNET", true) -> "Open network sockets and access the internet."
            short.contains("NETWORK_STATE", true) -> "Check whether Wi-Fi or mobile data is connected."
            short.contains("BLUETOOTH", true) -> "Discover or communicate with nearby Bluetooth devices."
            short.contains("VIBRATE", true) -> "Trigger device haptic vibration."
            short.contains("WAKE_LOCK", true) -> "Prevent the processor from sleeping during background tasks."
            short.contains("FOREGROUND_SERVICE", true) -> "Run persistent foreground tasks with an active notification."
            else -> "Standard Android permission: $short."
        }
    }

    fun isDangerousOrSensitive(permission: String): Boolean {
        return permission in dangerousPermissionExplanations
    }

    fun groupForPermission(permission: String): PrivacyGroup? {
        return when (permission) {
            Manifest.permission.CAMERA -> PrivacyGroup.CAMERA
            Manifest.permission.RECORD_AUDIO -> PrivacyGroup.MICROPHONE
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION -> PrivacyGroup.LOCATION
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.READ_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.WRITE_CALL_LOG -> PrivacyGroup.CONTACTS_COMMUNICATION
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.CALL_PHONE -> PrivacyGroup.PHONE_IDENTITY
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.REQUEST_INSTALL_PACKAGES" -> PrivacyGroup.SPECIAL_ACCESS
            else -> null
        }
    }
}
