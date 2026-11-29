package com.hector.devicemanager.models

data class ProtectedAppItem(
    val packageName: String,
    val displayName: String,
    val category: String,
    val isEssentialSystem: Boolean,
    val isInstalled: Boolean,
    val isProtected: Boolean
)

data class InterruptionRules(
    val allowImportantContactsCalls: Boolean = true,
    val allowRepeatedCallers: Boolean = true,
    val allowAlarms: Boolean = true,
    val allowImportantNotifications: Boolean = true,
    val allowWhatsAppExceptions: Boolean = true
)

data class GamingSessionState(
    val isActive: Boolean = false,
    val startedAtMillis: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val hasDndPermission: Boolean = false,
    val dndActivatedByHector: Boolean = false,
    val previousInterruptionFilter: Int? = null,
    val currentInterruptionFilterLabel: String = "Normal",
    val interruptionRules: InterruptionRules = InterruptionRules(),
    val protectedApps: List<ProtectedAppItem> = emptyList(),
    val statusNote: String = "Standby"
)
