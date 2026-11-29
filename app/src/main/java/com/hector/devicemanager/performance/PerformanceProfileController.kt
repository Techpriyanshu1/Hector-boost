package com.hector.devicemanager.performance

import com.hector.devicemanager.models.PerformanceProfile

data class ProfileCapabilitiesReport(
    val activeProfile: PerformanceProfile,
    val hEctorOptimizations: List<String>,
    val osManagedControls: List<String>
)

class PerformanceProfileController {

    fun describeProfile(profile: PerformanceProfile, isBatterySaverActive: Boolean): ProfileCapabilitiesReport {
        val hectorEffects = when (profile) {
            PerformanceProfile.LOW_POWER -> listOf(
                "HECTOR UI animations minimized to reduce GPU/CPU frame work",
                "Telemetry refresh interval throttled to 15 seconds",
                "Continuous thermal observer disabled to preserve battery"
            )
            PerformanceProfile.BALANCED -> listOf(
                "Standard 5-second foreground dashboard telemetry refresh",
                "Lightweight Compose spring transitions enabled",
                "Thermal status sampled during foreground refresh"
            )
            PerformanceProfile.HIGH_PERFORMANCE -> listOf(
                "Responsive 2-second foreground telemetry refresh while HECTOR is open",
                "Fast UI state transitions with zero artificial delays",
                "Active thermal throttling & battery heat alerts enabled"
            )
        }

        val osControls = listOf(
            "CPU/GPU clock scaling and RAM allocation are controlled exclusively by Android OS & OPPO ColorOS kernel governors.",
            "HECTOR does not overclock hardware, alter kernel frequencies, or fake RAM clearing.",
            if (isBatterySaverActive) {
                "Android Battery Saver is currently ACTIVE at the OS level."
            } else {
                "Android Battery Saver is currently OFF (toggleable via Android Battery Saver settings)."
            }
        )

        return ProfileCapabilitiesReport(
            activeProfile = profile,
            hEctorOptimizations = hectorEffects,
            osManagedControls = osControls
        )
    }
}
