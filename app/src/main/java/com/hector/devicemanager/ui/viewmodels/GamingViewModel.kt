package com.hector.devicemanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.models.GamingSessionState
import com.hector.devicemanager.models.InterruptionRules
import kotlinx.coroutines.flow.StateFlow

class GamingViewModel(private val container: HectorContainer) : ViewModel() {

    val state: StateFlow<GamingSessionState> = container.gamingModeManager.state

    fun refreshDndStatus() = container.gamingModeManager.refreshDndStatus()

    fun toggleGamingMode() {
        if (state.value.isActive) {
            container.gamingModeManager.stopSession()
        } else {
            container.gamingModeManager.startSession()
        }
    }

    fun stopSession() = container.gamingModeManager.stopSession()

    fun updateRules(rules: InterruptionRules) = container.gamingModeManager.updateRules(rules)

    fun toggleProtectedApp(packageName: String, protected: Boolean) =
        container.gamingModeManager.toggleProtectedApp(packageName, protected)

    fun openDndAccessSettings() = container.permissionManager.openNotificationPolicySettings()

    fun openSoundAndDndSettings() = container.permissionManager.openSoundAndDndSettings()

    fun openBatterySaverSettings() = container.permissionManager.openBatterySaverSettings()

    fun openWhatsAppNotificationSettings() =
        container.permissionManager.openAppNotificationSettings("com.whatsapp")

    class Factory(private val container: HectorContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GamingViewModel(container) as T
        }
    }
}
