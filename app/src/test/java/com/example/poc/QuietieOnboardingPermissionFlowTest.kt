package com.example.poc

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.poc.domain.AuthorAccessGuard
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.PermissionFlowSimulation
import com.example.poc.permission.PermissionIntentRoute
import com.example.poc.permission.PermissionIntentRouter
import com.example.poc.permission.PermissionRouteKind
import com.example.poc.permission.PermissionState
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import com.example.poc.ui.DndReturnHandoffCodec
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietieLocalization
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietieOnboardingPermissionFlowTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun appInfoFallbackIsNeverMisclassifiedAsDirectPermissionPage() {
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val router = PermissionIntentRouter(context)

        // Register ONLY generic App Info settings (no DND access settings activity)
        val appInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "com.android.settings.applications.InstalledAppDetails"
            }
        }
        shadowPm.addResolveInfoForIntent(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:${context.packageName}")
            },
            appInfo,
        )

        val dndFallback = router.resolveDndAccessRoute()
        assertTrue(dndFallback.isAvailable)
        assertTrue(dndFallback.fallbackUsed)
        assertFalse("Generic App Info must NOT be marked as direct permission toggle", dndFallback.isDirectAppDestination)
        assertEquals(PermissionRouteKind.APP_INFO_FALLBACK, dndFallback.routeKind)
    }

    @Test
    fun dndAccessSettingsClassifiesAsPermissionAppList() {
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val router = PermissionIntentRouter(context)
        val dndListInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "com.android.settings.ZenAccessSettings"
            }
        }
        shadowPm.addResolveInfoForIntent(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
            dndListInfo,
        )

        val route = router.resolveDndAccessRoute()
        assertTrue(route.isAvailable)
        assertFalse(route.isDirectAppDestination)
        assertFalse(route.fallbackUsed)
        assertEquals(PermissionRouteKind.PERMISSION_APP_LIST, route.routeKind)
    }

    @Test
    fun allSevenFailureCategoriesAreDistinctAndAccuratelyReported() {
        // 1. User denied
        val denied = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                dndRetryCount = 1,
            ),
        ).record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.DENIED, denied.state)
        assertEquals(FailureCategory.PERMISSION_NOT_GRANTED, denied.failureCategory)
        assertEquals(1, denied.retryCount)

        // 2. Granted / verifying with delayed OS sync
        val syncDelayed = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                verifyingPermission = ManagedPermission.DND_CORE,
                dndSyncDelayed = true,
            ),
        ).record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.VERIFYING, syncDelayed.state)
        assertEquals(FailureCategory.SYNC_DELAYED, syncDelayed.failureCategory)

        // 3. Granted but listener service disconnected
        val disconnected = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                listenerRequiredByFeatures = true,
                listenerGranted = true,
                listenerConnected = false,
            ),
        ).record(ManagedPermission.NOTIFICATION_LISTENER)
        assertEquals(PermissionState.GRANTED, disconnected.state)
        assertEquals(FailureCategory.SERVICE_DISCONNECTED, disconnected.failureCategory)

        // 4. Settings page failed to open
        val launchFailed = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                dndSettingsLaunchFailed = true,
                dndRetryCount = 2,
            ),
        ).record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.UNAVAILABLE, launchFailed.state)
        assertEquals(FailureCategory.SETTINGS_LAUNCH_FAILED, launchFailed.failureCategory)
        assertEquals(2, launchFailed.retryCount)

        // 5. System / user disabled DND rule restriction
        val restricted = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = true,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
            ),
        ).record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.RESTRICTED, restricted.state)
        assertEquals(FailureCategory.USER_DISABLED_DND_RULE, restricted.failureCategory)

        // 6. Feature unsupported on device (no Call Screening)
        val unsupported = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                callScreeningRoleAvailable = false,
            ),
        ).record(ManagedPermission.CALL_SCREENING)
        assertEquals(PermissionState.UNAVAILABLE, unsupported.state)
        assertEquals(FailureCategory.UNSUPPORTED_DESTINATION, unsupported.failureCategory)
        assertEquals(PermissionRouteKind.UNAVAILABLE, unsupported.routeKind)

        // 7. Externally revoked permission
        val revoked = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = true,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
            ),
        ).record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.REVOKED, revoked.state)
        assertEquals(FailureCategory.PERMISSION_REVOKED, revoked.failureCategory)
    }

    @Test
    fun callScreeningTracksVerifyingDenialAndLaunchFailure() {
        val verifying = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                verifyingPermission = ManagedPermission.CALL_SCREENING,
            ),
        ).record(ManagedPermission.CALL_SCREENING)
        assertEquals(PermissionState.VERIFYING, verifying.state)

        val denied = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                callScreeningRetryCount = 2,
            ),
        ).record(ManagedPermission.CALL_SCREENING)
        assertEquals(PermissionState.DENIED, denied.state)
        assertEquals(FailureCategory.PERMISSION_NOT_GRANTED, denied.failureCategory)
        assertEquals(2, denied.retryCount)

        val failedLaunch = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                callScreeningLaunchFailed = true,
            ),
        ).record(ManagedPermission.CALL_SCREENING)
        assertEquals(PermissionState.UNAVAILABLE, failedLaunch.state)
        assertEquals(FailureCategory.SETTINGS_LAUNCH_FAILED, failedLaunch.failureCategory)
    }

    @Test
    fun debugSimulationNeverOverridesRealStateWhenDisabledInRelease() {
        assertFalse(AuthorAccessGuard.isAuthorTestingEnabled(false))

        val realInputs = PermissionVerificationInputs(
            dndGranted = false,
            dndPreviouslyGranted = false,
            dndRuleExists = false,
            dndRuleUserDisabled = false,
            dndFunctionalVerified = false,
            dndFunctionalFailed = false,
            callScreeningRoleAvailable = true,
            dndRouteKind = PermissionRouteKind.PERMISSION_APP_LIST,
        )

        val sim = PermissionFlowSimulation.repeatedFailures().copy(simulateCallScreeningUnavailable = true)
        val releaseInputs = sim.applyTo(realInputs, debugTestingEnabled = false)
        assertEquals(realInputs, releaseInputs)

        val debugInputs = sim.applyTo(realInputs, debugTestingEnabled = true)
        assertEquals(3, debugInputs.dndRetryCount)
        assertFalse(debugInputs.callScreeningRoleAvailable)

        val realRoute = PermissionIntentRoute(
            intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
            destinationLabel = "Android Do Not Disturb access",
            isDirectAppDestination = false,
            isAvailable = true,
            fallbackUsed = false,
            routeKind = PermissionRouteKind.PERMISSION_APP_LIST,
        )
        val releaseRoute = PermissionFlowSimulation.directTogglePage().overrideRoute(
            ManagedPermission.DND_CORE,
            realRoute,
            debugTestingEnabled = false,
        )
        assertEquals(PermissionRouteKind.PERMISSION_APP_LIST, releaseRoute.routeKind)

        val debugRoute = PermissionFlowSimulation.directTogglePage().overrideRoute(
            ManagedPermission.DND_CORE,
            realRoute,
            debugTestingEnabled = true,
        )
        assertEquals(PermissionRouteKind.DIRECT_PERMISSION_TOGGLE, debugRoute.routeKind)
    }

    @Test
    fun delayedSyncAndLaunchFailureCopyLocalizedAcrossAllThreeLanguages() {
        val syncRecord = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                verifyingPermission = ManagedPermission.DND_CORE,
                dndSyncDelayed = true,
            ),
        ).record(ManagedPermission.DND_CORE)

        val launchFailRecord = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                dndSettingsLaunchFailed = true,
            ),
        ).record(ManagedPermission.DND_CORE)

        assertTrue(QuietieLocalization.permissionRecord(syncRecord, QuietieLanguage.EN).summary.contains("syncing"))
        assertTrue(QuietieLocalization.permissionRecord(syncRecord, QuietieLanguage.ZH_CN).summary.contains("同步"))
        assertTrue(QuietieLocalization.permissionRecord(syncRecord, QuietieLanguage.ZH_TW).summary.contains("同步"))

        assertTrue(QuietieLocalization.permissionRecord(launchFailRecord, QuietieLanguage.EN).summary.contains("Could not open"))
        assertTrue(QuietieLocalization.permissionRecord(launchFailRecord, QuietieLanguage.ZH_CN).summary.contains("拦截"))
        assertTrue(QuietieLocalization.permissionRecord(launchFailRecord, QuietieLanguage.ZH_TW).summary.contains("攔截"))
    }

    @Test
    fun boundedDelayedSyncPollingStopsEarlyOnSuccessAndCapsOnFailure() = runTest {
        var successAttempts = 0
        assertTrue(
            DndReturnHandoffCodec.pollUntilGranted(maxAttempts = 5, retryDelayMs = 1L) {
                successAttempts += 1
                successAttempts >= 4
            },
        )
        assertEquals(4, successAttempts)

        var failAttempts = 0
        assertFalse(
            DndReturnHandoffCodec.pollUntilGranted(maxAttempts = 5, retryDelayMs = 1L) {
                failAttempts += 1
                false
            },
        )
        assertEquals(5, failAttempts)
    }
}
