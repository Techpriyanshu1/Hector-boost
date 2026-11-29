package com.hector.devicemanager

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.models.PermissionDetail
import com.hector.devicemanager.models.ScanLifecycle
import com.hector.devicemanager.models.ScanMode
import com.hector.devicemanager.models.ScanProgress
import com.hector.devicemanager.monitoring.DeviceMonitorRepository
import com.hector.devicemanager.permissions.PermissionManager
import com.hector.devicemanager.scanner.AppInventoryRepository
import com.hector.devicemanager.ui.HectorAppShell
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HectorCoreTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `device monitor collects non-crashing snapshot`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = DeviceMonitorRepository(context)
        val snap = repo.collectSnapshot(lastScanRiskyCount = 0)
        assertTrue(snap.processorCount >= 1)
        assertTrue(snap.healthBreakdown.overallScore in 0..100)
    }

    @Test
    fun `risk evaluator flags suspicious combinations and sideloaded debuggable apps`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = AppInventoryRepository(context)

        val suspiciousPerms = listOf(
            PermissionDetail(
                name = "android.permission.SYSTEM_ALERT_WINDOW",
                shortName = "SYSTEM_ALERT_WINDOW",
                isDangerous = true,
                isGranted = true,
                explanation = "Overlay"
            ),
            PermissionDetail(
                name = "android.permission.REQUEST_INSTALL_PACKAGES",
                shortName = "REQUEST_INSTALL_PACKAGES",
                isDangerous = true,
                isGranted = true,
                explanation = "Install"
            ),
            PermissionDetail(
                name = Manifest.permission.READ_SMS,
                shortName = "READ_SMS",
                isDangerous = true,
                isGranted = true,
                explanation = "SMS"
            ),
            PermissionDetail(
                name = Manifest.permission.INTERNET,
                shortName = "INTERNET",
                isDangerous = false,
                isGranted = true,
                explanation = "Net"
            )
        )

        val (score, outcome, reasons) = repo.evaluateRiskIndicators(
            isSystem = false,
            installerPkg = null,
            permissions = suspiciousPerms,
            targetSdk = 27,
            isDebuggable = true
        )

        assertTrue(score >= 60)
        assertEquals(InspectionOutcome.POTENTIALLY_RISKY_PERMISSIONS, outcome)
        assertTrue(reasons.isNotEmpty())
    }

    @Test
    fun `permission manager handles denied DND access gracefully`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = PermissionManager(context)
        val summary = pm.getStatusSummary()
        assertFalse(summary.hasNotificationPolicyAccess)
    }

    @Test
    fun `scanner engine supports start, cancel, and plain text report notice`() {
        val app = ApplicationProvider.getApplicationContext<HectorApplication>()
        val engine = app.container.securityScannerEngine
        engine.startScan(ScanMode.LOW)
        engine.cancelScan()
        val state = engine.progress.value
        assertTrue(
            state.lifecycle == ScanLifecycle.CANCELLED ||
                state.lifecycle == ScanLifecycle.COMPLETED
        )
        val report = engine.buildPlainTextReport(
            ScanProgress(
                lifecycle = ScanLifecycle.COMPLETED,
                mode = ScanMode.ULTRA,
                totalPackages = 10,
                inspectedCount = 10
            )
        )
        assertTrue(report.contains("Offline threat intelligence unavailable"))
    }

    @Test
    fun `gaming mode starts and stops cleanly without DND policy access`() {
        val app = ApplicationProvider.getApplicationContext<HectorApplication>()
        val gaming = app.container.gamingModeManager
        gaming.startSession()
        assertTrue(gaming.state.value.isActive)
        assertFalse(gaming.state.value.dndActivatedByHector)
        gaming.stopSession()
        assertFalse(gaming.state.value.isActive)
    }

    @Test
    fun `compose navigation traverses primary tabs cleanly`() {
        val app = ApplicationProvider.getApplicationContext<HectorApplication>()
        composeTestRule.setContent {
            HectorAppShell(container = app.container)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_security").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("security_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_apps").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("apps_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_gaming").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("gaming_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()
    }
}
