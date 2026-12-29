package com.example.poc

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.poc.data.QuietieLiveState
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.FeatureReadiness
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionIntentRouter
import com.example.poc.permission.PermissionState
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import com.example.poc.permission.VerificationLayerStatus
import com.example.poc.platform.AppRulePackageMatcher
import com.example.poc.platform.AudioHapticHardwareInfo
import com.example.poc.platform.AudioHapticPocAdapter
import com.example.poc.platform.DndZenRuleAdapter
import com.example.poc.platform.QuietieMiniWidgetProvider
import com.example.poc.platform.QuietieNotificationListenerService
import com.example.poc.platform.QuietiePocCoordinator
import com.example.poc.platform.QuietieSoundSynthesizer
import com.example.poc.ui.DndReturnHandoffCodec
import com.example.poc.ui.PendingDndAction
import com.example.stagea.PreviewProfile
import com.example.stagea.QuietieLanguage
import com.example.stagea.stringsFor
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietiePermissionVerificationGateTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun pvgCoversAllTwelveRequiredPermissionStates() {
        // 1. NOT_REQUIRED (optional listener/usage when not needed)
        val notRequired = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                listenerRequiredByFeatures = false,
                listenerGranted = false,
            ),
        )
        assertEquals(PermissionState.NOT_REQUIRED, notRequired.record(ManagedPermission.NOTIFICATION_LISTENER).state)
        assertEquals(PermissionState.NOT_REQUIRED, notRequired.record(ManagedPermission.USAGE_ACCESS).state)
        // 2. NOT_GRANTED (mandatory DND on first run)
        assertEquals(PermissionState.NOT_GRANTED, notRequired.record(ManagedPermission.DND_CORE).state)
        assertFalse(notRequired.isCoreQuietReady)

        // 3. REQUESTING
        val requesting = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                requestingPermission = ManagedPermission.DND_CORE,
            ),
        )
        assertEquals(PermissionState.REQUESTING, requesting.record(ManagedPermission.DND_CORE).state)

        // 4. VERIFYING
        val verifying = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                verifyingPermission = ManagedPermission.DND_CORE,
            ),
        )
        assertEquals(PermissionState.VERIFYING, verifying.record(ManagedPermission.DND_CORE).state)

        // 5. GRANTED (listener granted in Android Settings, but service disconnected -> NOT READY)
        val listenerDisconnected = PermissionVerificationGate.evaluate(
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
        )
        val listenerRec = listenerDisconnected.record(ManagedPermission.NOTIFICATION_LISTENER)
        assertEquals(PermissionState.GRANTED, listenerRec.state)
        assertEquals(FeatureReadiness.CHECK_REQUIRED, listenerRec.readiness)
        assertEquals(FailureCategory.SERVICE_DISCONNECTED, listenerRec.failureCategory)
        assertTrue(listenerDisconnected.listenerGrantedButDisconnected)

        // 6. FUNCTION_CHECK_REQUIRED (DND granted, Level C not yet confirmed -> NEVER READY)
        val checkRequired = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
            ),
        )
        assertEquals(PermissionState.FUNCTION_CHECK_REQUIRED, checkRequired.record(ManagedPermission.DND_CORE).state)
        assertFalse(checkRequired.isCoreQuietReady)

        // 7. READY (Level A + B + C passed)
        val ready = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = true,
                dndFunctionalFailed = false,
                listenerGranted = true,
                listenerConnected = true,
                listenerSelfTestVerified = true,
                externalDndActive = true,
            ),
        )
        val dndReady = ready.record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.READY, dndReady.state)
        assertEquals(VerificationLayerStatus.PASSED, dndReady.layers.levelAPermission)
        assertEquals(VerificationLayerStatus.PASSED, dndReady.layers.levelBServiceOrRule)
        assertEquals(VerificationLayerStatus.PASSED, dndReady.layers.levelCFunctional)
        assertTrue(ready.isCoreQuietReady)
        assertNotNull(ready.dndRuleConflictNote)
        assertEquals(PermissionState.READY, ready.record(ManagedPermission.NOTIFICATION_LISTENER).state)

        // 8. DENIED (returned from settings without granting)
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
        )
        assertEquals(PermissionState.DENIED, denied.record(ManagedPermission.DND_CORE).state)

        // 9. REVOKED (was previously granted, now revoked externally)
        val revoked = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = true,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
            ),
        )
        assertEquals(PermissionState.REVOKED, revoked.record(ManagedPermission.DND_CORE).state)
        assertTrue(revoked.hasRevokedMandatoryPermission)

        // 10. RESTRICTED (user manually disabled Quietie's Android 15+ DND rule)
        val restricted = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = true,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
            ),
        )
        val restrictedRec = restricted.record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.RESTRICTED, restrictedRec.state)
        assertEquals(FeatureReadiness.SYSTEM_RESTRICTION, restrictedRec.readiness)
        assertEquals(FailureCategory.USER_DISABLED_DND_RULE, restrictedRec.failureCategory)
        assertTrue(restricted.dndUserDisabledDetected)

        // 11. UNAVAILABLE (no Activity resolves settings intent / role unavailable)
        val unavailable = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                dndIntentAvailable = false,
                callScreeningRoleAvailable = false,
            ),
        )
        assertEquals(PermissionState.UNAVAILABLE, unavailable.record(ManagedPermission.DND_CORE).state)
        assertEquals(PermissionState.UNAVAILABLE, unavailable.record(ManagedPermission.CALL_SCREENING).state)

        // 12. FUNCTIONAL_FAILURE (permission granted, but safe Level C rule check failed)
        val functionalFailure = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = true,
                dndPreviouslyGranted = true,
                dndRuleExists = true,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = true,
            ),
        )
        val failRec = functionalFailure.record(ManagedPermission.DND_CORE)
        assertEquals(PermissionState.FUNCTIONAL_FAILURE, failRec.state)
        assertEquals(FeatureReadiness.LIMITED_FUNCTIONALITY, failRec.readiness)
        assertEquals(FailureCategory.FUNCTIONAL_EXECUTION_FAILURE, failRec.failureCategory)
        assertFalse(functionalFailure.isCoreQuietReady)
    }

    @Test
    fun intentRouterPrefersDirectNotificationListenerDetailAndFallsBackCleanly() {
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val router = PermissionIntentRouter(context)

        // Register direct ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS handler
        val directInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "com.android.settings.NotificationListenerDetailActivity"
            }
        }
        shadowPm.addResolveInfoForIntent(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS),
            directInfo,
        )

        val directRoute = router.resolveNotificationListenerRoute()
        assertTrue(directRoute.isAvailable)
        assertTrue(directRoute.isDirectAppDestination)
        assertFalse(directRoute.fallbackUsed)
        assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS, directRoute.intent?.action)
        val componentExtra = directRoute.intent?.getStringExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME)
        assertNotNull(componentExtra)
        assertTrue(componentExtra!!.contains(QuietieNotificationListenerService::class.java.simpleName))

        // Remove direct detail handler and verify graceful fallback to general listener settings
        shadowPm.removeResolveInfosForIntent(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS),
            "com.android.settings",
        )
        val listInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "com.android.settings.NotificationAccessSettings"
            }
        }
        shadowPm.addResolveInfoForIntent(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            listInfo,
        )

        val fallbackRoute = router.resolveNotificationListenerRoute()
        assertTrue(fallbackRoute.isAvailable)
        assertFalse(fallbackRoute.isDirectAppDestination)
        assertTrue(fallbackRoute.fallbackUsed)
        assertEquals(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS, fallbackRoute.intent?.action)
    }

    @Test
    fun oemAdvisorDetectsAllTargetFamiliesAndKeepsBackgroundTipConditional() {
        assertEquals(DeviceOemFamily.OPPO_COLOROS, DeviceCompatibilityAdvisor.detectOemFamily("OPPO", "OPPO"))
        assertEquals(DeviceOemFamily.ONEPLUS_OXYGENOS, DeviceCompatibilityAdvisor.detectOemFamily("OnePlus", "OnePlus"))
        assertEquals(DeviceOemFamily.GOOGLE_PIXEL, DeviceCompatibilityAdvisor.detectOemFamily("Google", "google"))
        assertEquals(DeviceOemFamily.SAMSUNG_ONE_UI, DeviceCompatibilityAdvisor.detectOemFamily("samsung", "samsung"))
        assertEquals(DeviceOemFamily.XIAOMI_HYPEROS, DeviceCompatibilityAdvisor.detectOemFamily("Xiaomi", "Redmi"))
        assertEquals(DeviceOemFamily.GENERIC_ANDROID_15, DeviceCompatibilityAdvisor.detectOemFamily("Fairphone", "FP5"))

        val colorOsDnd = DeviceCompatibilityAdvisor.guidanceFor(
            ManagedPermission.DND_CORE,
            DeviceOemFamily.OPPO_COLOROS,
            sdkInt = 35,
        )
        assertTrue(colorOsDnd.badgeText.contains("OPPO ColorOS"))
        assertTrue(colorOsDnd.steps.isNotEmpty())

        // Background tip is hidden during normal setup, shown only when service disconnection occurs
        val listenerNormal = DeviceCompatibilityAdvisor.guidanceFor(
            ManagedPermission.NOTIFICATION_LISTENER,
            DeviceOemFamily.OPPO_COLOROS,
            showBackgroundTip = false,
        )
        assertNull(listenerNormal.backgroundStabilityTip)

        val listenerDisconnected = DeviceCompatibilityAdvisor.guidanceFor(
            ManagedPermission.NOTIFICATION_LISTENER,
            DeviceOemFamily.OPPO_COLOROS,
            showBackgroundTip = true,
        )
        assertNotNull(listenerDisconnected.backgroundStabilityTip)
    }

    @Test
    fun onboardingStagesTraverseCleanlyAcrossAllSixStages() {
        var stage = OnboardingStage.WELCOME
        val visited = mutableListOf(stage)
        repeat(7) {
            stage = stage.nextStage()
            visited += stage
        }
        assertEquals(
            listOf(
                OnboardingStage.WELCOME,
                OnboardingStage.ENABLE_CORE_DND,
                OnboardingStage.MY_APPS,
                OnboardingStage.MY_PEOPLE,
                OnboardingStage.ENABLE_CALL_CONTROL,
                OnboardingStage.VERIFY_AND_FINISH,
                OnboardingStage.ADD_QUIET_BUTTON,
                OnboardingStage.COMPLETED,
            ),
            visited,
        )
        assertEquals(OnboardingStage.VERIFY_AND_FINISH, OnboardingStage.ADD_QUIET_BUTTON.previousStage())
        assertEquals(OnboardingStage.MY_PEOPLE, OnboardingStage.ENABLE_CALL_CONTROL.previousStage())
    }

    @Test
    fun authoritativeSurfaceStateDowngradesStaleQuietToCheckWhenDndRevoked() = runTest {
        val coordinator = QuietiePocCoordinator(context)
        coordinator.stateStore.updateState {
            QuietieLiveState(
                effectiveMode = EffectiveModeState.QUIET,
                activeProfileId = "quiet",
                activeProfileName = "Quiet",
            )
        }
        val resolved = coordinator.resolveAuthoritativeSurfaceState()
        assertEquals(EffectiveModeState.CHECK, resolved.effectiveMode)

        // DndZenRuleAdapter inspectOwnedRuleState reports missing permission honestly
        val adapter = DndZenRuleAdapter(context)
        assertFalse(adapter.isPolicyAccessGranted())
        val inspection = adapter.inspectOwnedRuleState(trackedRuleId = null)
        assertFalse(inspection.ruleExists)
        assertFalse(inspection.isLiveActive)

        // Mini widget builds CHECK views safely
        val checkViews = QuietieMiniWidgetProvider.buildRemoteViews(context, resolved)
        assertNotNull(checkViews)
    }

    @Test
    fun dndReturnHandoffCodecRoundTripsActionsAndEnforcesTtl() {
        val toggleEncoded = DndReturnHandoffCodec.encode(PendingDndAction.ToggleQuiet)
        assertEquals(PendingDndAction.ToggleQuiet, DndReturnHandoffCodec.decode(toggleEncoded))

        val quickEncoded = DndReturnHandoffCodec.encode(PendingDndAction.StartQuickQuiet("1 hour"))
        assertEquals(PendingDndAction.StartQuickQuiet("1 hour"), DndReturnHandoffCodec.decode(quickEncoded))

        val profile = PreviewProfile(id = "work", name = "Work", subtitle = "Focus", isReadOnly = false, isBuiltIn = false)
        val profileEncoded = DndReturnHandoffCodec.encode(PendingDndAction.ActivateProfile(profile))
        val decodedProfile = DndReturnHandoffCodec.decode(profileEncoded) as? PendingDndAction.ActivateProfile
        assertNotNull(decodedProfile)
        assertEquals("work", decodedProfile?.profile?.id)
        assertEquals("Work", decodedProfile?.profile?.name)

        // TTL checks (5 minute window)
        assertTrue(DndReturnHandoffCodec.isWithinTtl(sinceMillis = 1_000L, nowMillis = 61_000L))
        assertFalse(DndReturnHandoffCodec.isWithinTtl(sinceMillis = 1_000L, nowMillis = 400_000L))
        assertFalse(DndReturnHandoffCodec.isWithinTtl(sinceMillis = 0L, nowMillis = 10_000L))
    }

    @Test
    fun dndReturnPollingHandlesDelayedOemGrantPropagation() = runTest {
        var attempts = 0
        val granted = DndReturnHandoffCodec.pollUntilGranted(
            maxAttempts = 5,
            retryDelayMs = 1L,
        ) {
            attempts += 1
            attempts >= 3 // Simulates OPPO ColorOS reporting granted on 3rd check
        }
        assertTrue(granted)
        assertEquals(3, attempts)

        var failedAttempts = 0
        val neverGranted = DndReturnHandoffCodec.pollUntilGranted(
            maxAttempts = 4,
            retryDelayMs = 1L,
        ) {
            failedAttempts += 1
            false
        }
        assertFalse(neverGranted)
        assertEquals(4, failedAttempts)
    }

    @Test
    fun persistedPermissionHandoffSurvivesProcessRecreationInStateStore() = runTest {
        val coordinator = QuietiePocCoordinator(context)
        val timestamp = 1_700_000_000_000L
        coordinator.stateStore.updatePreferences {
            it.copy(
                awaitingPermissionName = ManagedPermission.DND_CORE.name,
                awaitingPermissionSinceMillis = timestamp,
                pendingDndActionEncoded = DndReturnHandoffCodec.encode(PendingDndAction.ToggleQuiet),
            )
        }

        val reloaded = coordinator.stateStore.readPreferences()
        assertEquals(ManagedPermission.DND_CORE.name, reloaded.awaitingPermissionName)
        assertEquals(timestamp, reloaded.awaitingPermissionSinceMillis)
        assertEquals(PendingDndAction.ToggleQuiet, DndReturnHandoffCodec.decode(reloaded.pendingDndActionEncoded))

        // Clearing resets all persisted handoff keys
        coordinator.stateStore.updatePreferences {
            it.copy(
                awaitingPermissionName = null,
                awaitingPermissionSinceMillis = 0L,
                pendingDndActionEncoded = null,
            )
        }
        val cleared = coordinator.stateStore.readPreferences()
        assertNull(cleared.awaitingPermissionName)
        assertEquals(0L, cleared.awaitingPermissionSinceMillis)
        assertNull(cleared.pendingDndActionEncoded)
    }

    @Test
    fun zenRuleRouteDoesNotLoopBackToDndAccessListWhenOemOmitsPerRuleSettings() {
        val router = PermissionIntentRouter(context)
        // Without ACTION_AUTOMATIC_ZEN_RULE_SETTINGS registered (e.g., OPPO ColorOS),
        // router reports direct per-rule settings unavailable rather than bouncing to DND Access list.
        assertFalse(router.supportsDirectZenRuleSettings("quietie_rule_1"))
        val route = router.resolveQuietieZenRuleRoute("quietie_rule_1")
        assertFalse(route.isAvailable)
        assertNull(route.intent)

        // When a device DOES expose ACTION_AUTOMATIC_ZEN_RULE_SETTINGS (e.g., Pixel Android 15 Modes),
        // router resolves directly to that per-rule page.
        val shadowPm = Shadows.shadowOf(context.packageManager)
        val ruleInfo = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.android.settings"
                name = "com.android.settings.ZenRuleSettingsActivity"
            }
        }
        shadowPm.addResolveInfoForIntent(
            Intent(Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS),
            ruleInfo,
        )
        assertTrue(router.supportsDirectZenRuleSettings("quietie_rule_1"))
        val direct = router.resolveQuietieZenRuleRoute("quietie_rule_1")
        assertTrue(direct.isAvailable)
        assertTrue(direct.isDirectAppDestination)
        assertEquals(Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS, direct.intent?.action)
    }

    @Test
    fun homeAndPermissionWarningsAreLocalizedForSimplifiedAndTraditionalChinese() {
        val zhCn = stringsFor(QuietieLanguage.ZH_CN)
        assertTrue(zhCn.checkAccessBeforeActivating.contains("检查权限"))
        assertTrue(zhCn.dndRulePausedTitle.contains("暂停"))
        assertTrue(zhCn.reEnableQuietRuleButton.contains("重新启用"))
        assertEquals("一键修复", zhCn.repairAction)

        val zhTw = stringsFor(QuietieLanguage.ZH_TW)
        assertTrue(zhTw.checkAccessBeforeActivating.contains("檢查權限"))
        assertTrue(zhTw.dndRulePausedTitle.contains("暫停"))
        assertTrue(zhTw.reEnableQuietRuleButton.contains("重新啟用"))
        assertEquals("一鍵修復", zhTw.repairAction)

        // Quiet subtitle should never display preview-mode wording in production
        assertFalse(zhCn.quietActiveSub.contains("预览态"))
        assertFalse(zhTw.quietActiveSub.contains("預覽態"))
        assertTrue(zhCn.enableNotificationAccessHint.contains("通知使用权"))
        assertTrue(zhTw.enableNotificationAccessHint.contains("通知使用權"))
    }

    @Test
    fun appRulePackageMatcherMatchesSeededAliasesAndRealPackages() {
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.tencent.mm", rulePackageOrAlias = "wechat"))
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.whatsapp", rulePackageOrAlias = "whatsapp"))
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.whatsapp.w4b", rulePackageOrAlias = "whatsapp"))
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.google.android.gm", rulePackageOrAlias = "gmail"))
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.coloros.calendar", rulePackageOrAlias = "calendar"))
        assertTrue(AppRulePackageMatcher.matches(incomingPackage = "com.tencent.mm", rulePackageOrAlias = "com.tencent.mm"))
        assertFalse(AppRulePackageMatcher.matches(incomingPackage = "com.whatsapp", rulePackageOrAlias = "wechat"))
        assertFalse(AppRulePackageMatcher.matches(incomingPackage = "com.tencent.mm", rulePackageOrAlias = "slack"))
    }

    @Test
    fun quietRuleAlertWaveformBoostsSubtlePulsesForPocketPerceptibility() {
        val adapter = AudioHapticPocAdapter(context)
        val (timings, amplitudes) = adapter.buildAlertStrengthWaveform(HapticPatternSpec.DOUBLE_TAP)
        assertEquals(4, timings.size)
        assertEquals(4, amplitudes.size)
        // Odd indices are active vibration pulses; even indices are pauses
        assertTrue(timings[1] >= 140L)
        assertTrue(timings[3] >= 140L)
        assertEquals(0, amplitudes[0])
        assertTrue(amplitudes[1] >= 225)
        assertEquals(0, amplitudes[2])
        assertTrue(amplitudes[3] >= 225)
    }

    @Test
    fun quietRuleToneRoutingPlaysViaAlarmUsageWhenMediaMutedAndRespectsSilentMode() {
        val adapter = AudioHapticPocAdapter(context)

        // Media muted (0%) + Normal ringer + Notification 60% + Alarm 80% -> plays via USAGE_ALARM scaled to 0.75
        val mediaMuted = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Normal",
                notificationVolumePercent = 60,
                ringVolumePercent = 60,
                mediaVolumePercent = 0,
                alarmVolumePercent = 80,
            ),
        )
        assertTrue(mediaMuted.shouldPlay)
        assertTrue(mediaMuted.useAlarmUsage)
        assertEquals(0.75f, mediaMuted.gain, 0.01f)

        // Real OPPO ColorOS DND case: preQuiet was Normal, DND flipped ringerMode=Silent while notif=68%, ring=87%
        val colorOsDndSilentRinger = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 68,
                ringVolumePercent = 87,
                mediaVolumePercent = 100,
                alarmVolumePercent = 75,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Normal",
        )
        assertTrue(colorOsDndSilentRinger.shouldPlay)
        assertTrue(colorOsDndSilentRinger.useAlarmUsage)

        // Pixel / Samsung manual mute BEFORE entering Quiet: preQuiet was Silent (even with non-zero cached ring vol)
        val pixelManualSilentBeforeQuiet = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 70,
                ringVolumePercent = 70,
                mediaVolumePercent = 80,
                alarmVolumePercent = 80,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Silent",
        )
        assertFalse(pixelManualSilentBeforeQuiet.shouldPlay)

        // Real OPPO ColorOS DND app notification case (WeChat/WhatsApp): DND flips ringerMode=Silent
        // AND zeroes notif=0%, ring=0% while preQuiet=Normal and alarm=75%, media=0% -> plays via USAGE_ALARM!
        val colorOsAppNotifZeroVol = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 0,
                alarmVolumePercent = 75,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Normal",
            preQuietVolumePercent = 75,
            isIncomingCall = false,
        )
        assertTrue(colorOsAppNotifZeroVol.shouldPlay)
        assertTrue(colorOsAppNotifZeroVol.useAlarmUsage)

        // True hardware Silent mode (outside Quiet DND, or user muted BEFORE Quiet) -> never plays sound
        val trueSilentZeroVol = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 80,
                alarmVolumePercent = 80,
            ),
            quietDndActive = false,
            preQuietRingerModeLabel = "Normal",
        )
        assertFalse(trueSilentZeroVol.shouldPlay)

        val preQuietSilentZeroVol = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 80,
                alarmVolumePercent = 80,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Silent",
        )
        assertFalse(preQuietSilentZeroVol.shouldPlay)

        val vibrateMode = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Vibrate",
                notificationVolumePercent = 80,
                ringVolumePercent = 80,
                mediaVolumePercent = 80,
                alarmVolumePercent = 80,
            ),
            quietDndActive = true,
        )
        assertFalse(vibrateMode.shouldPlay)

        // Alarm volume 0% -> gracefully falls back to USAGE_MEDIA when Media > 0%
        val fallbackMedia = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Normal",
                notificationVolumePercent = 50,
                ringVolumePercent = 50,
                mediaVolumePercent = 60,
                alarmVolumePercent = 0,
            ),
        )
        assertTrue(fallbackMedia.shouldPlay)
        assertFalse(fallbackMedia.useAlarmUsage)

        // Real OPPO ColorOS incoming-call DND case: DND zeroes notif=0%, ring=0%, ringer=Silent
        // while preQuiet was Normal and alarm=75% -> incoming call RING plays via USAGE_ALARM!
        val colorOsIncomingCallZeroVol = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 80,
                alarmVolumePercent = 75,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Normal",
            preQuietVolumePercent = 85,
            isIncomingCall = true,
            forceOverrideSound = false,
        )
        assertTrue(colorOsIncomingCallZeroVol.shouldPlay)
        assertTrue(colorOsIncomingCallZeroVol.useAlarmUsage)

        // Contact with overrideSoundSettings = true plays even when phone was in Vibrate mode
        val overrideSoundContact = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Vibrate",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 0,
                alarmVolumePercent = 75,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Vibrate",
            preQuietVolumePercent = 0,
            isIncomingCall = true,
            forceOverrideSound = true,
        )
        assertTrue(overrideSoundContact.shouldPlay)
        assertTrue(overrideSoundContact.useAlarmUsage)

        // Legacy/poisoned unverified preQuiet=Silent/0% (e.g. captured while ColorOS DND was already active)
        // must self-heal and still play explicit app RING rules (e.g. WeChat Ring · Glass) via USAGE_ALARM.
        val unverifiedPoisonedSilent = adapter.resolveQuietRuleToneRouting(
            AudioHapticHardwareInfo(
                hasVibrator = true,
                hasAmplitudeControl = true,
                ringerModeLabel = "Silent",
                notificationVolumePercent = 0,
                ringVolumePercent = 0,
                mediaVolumePercent = 0,
                alarmVolumePercent = 75,
            ),
            quietDndActive = true,
            preQuietRingerModeLabel = "Silent",
            preQuietVolumePercent = 0,
            isIncomingCall = false,
            preQuietVerifiedOutsideDnd = false,
        )
        assertTrue(unverifiedPoisonedSilent.shouldPlay)
        assertTrue(unverifiedPoisonedSilent.useAlarmUsage)
    }

    @Test
    fun preQuietAudioSnapshotPreventsColorOsDndAndRestoreLagPoisoning() {
        val colorOsZeroHw = AudioHapticHardwareInfo(
            hasVibrator = true,
            hasAmplitudeControl = true,
            ringerModeLabel = "Silent",
            notificationVolumePercent = 0,
            ringVolumePercent = 0,
            mediaVolumePercent = 0,
            alarmVolumePercent = 75,
        )

        // 1. System DND already active when Quiet starts -> must NOT poison preQuiet with Silent/0%
        val alreadyInDnd = com.example.poc.platform.resolvePreQuietAudioSnapshot(
            current = com.example.poc.data.QuietieLiveState(
                effectiveMode = EffectiveModeState.NORMAL,
                lastKnownNormalVolumePercent = 80,
            ),
            hw = colorOsZeroHw,
            systemDndAlreadyActive = true,
            nowMillis = 100_000L,
        )
        assertEquals("Normal", alreadyInDnd.ringerModeLabel)
        assertEquals(80, alreadyInDnd.volumePercent)
        assertFalse(alreadyInDnd.verifiedOutsideDnd)

        // 2. Rapid Quiet OFF -> Quiet ON within 5s while ColorOS AudioService still reports Silent/0%
        val withinRestoreLag = com.example.poc.platform.resolvePreQuietAudioSnapshot(
            current = com.example.poc.data.QuietieLiveState(
                effectiveMode = EffectiveModeState.NORMAL,
                lastKnownNormalVolumePercent = 70,
                lastQuietDisabledEpochMillis = 98_500L,
            ),
            hw = colorOsZeroHw,
            systemDndAlreadyActive = false,
            nowMillis = 100_000L,
        )
        assertEquals("Normal", withinRestoreLag.ringerModeLabel)
        assertEquals(70, withinRestoreLag.volumePercent)
        assertFalse(withinRestoreLag.verifiedOutsideDnd)

        // 3. Genuine hardware Silent outside DND and outside restore-lag window -> verified Silent
        val genuineHardwareSilent = com.example.poc.platform.resolvePreQuietAudioSnapshot(
            current = com.example.poc.data.QuietieLiveState(
                effectiveMode = EffectiveModeState.NORMAL,
                lastKnownNormalVolumePercent = 70,
                lastQuietDisabledEpochMillis = 10_000L,
            ),
            hw = colorOsZeroHw,
            systemDndAlreadyActive = false,
            nowMillis = 100_000L,
        )
        assertEquals("Silent", genuineHardwareSilent.ringerModeLabel)
        assertTrue(genuineHardwareSilent.verifiedOutsideDnd)

        // 4. Existing poisoned unverified Silent/0% in Quiet mode is NOT blindly sticky-preserved
        val healsStickyPoison = com.example.poc.platform.resolvePreQuietAudioSnapshot(
            current = com.example.poc.data.QuietieLiveState(
                effectiveMode = EffectiveModeState.QUIET,
                preQuietRingerModeLabel = "Silent",
                preQuietRingVolumePercent = 0,
                preQuietVerifiedOutsideDnd = false,
                lastKnownNormalVolumePercent = 85,
            ),
            hw = colorOsZeroHw,
            systemDndAlreadyActive = true,
            nowMillis = 100_000L,
        )
        assertEquals("Normal", healsStickyPoison.ringerModeLabel)
        assertEquals(85, healsStickyPoison.volumePercent)
    }

    @Test
    fun alertWavSynthesizerProducesValidRiffWaveWithWakeLeadIn() {
        val dew = QuietieSoundSynthesizer.findSpec("Dew", isRingtone = false)
        assertNotNull(dew)
        val wav = QuietieSoundSynthesizer.synthesizeAlertWavBytes(dew!!)
        assertTrue(wav.size > 44 + 44_100) // > 0.5s 16-bit mono PCM
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
    }

    @Test
    fun incomingCallContactMatcherMatchesDialerPackagesNamesAndNormalizedNumbers() {
        assertTrue(com.example.poc.platform.IncomingCallContactMatcher.isDialerPackage("com.google.android.dialer"))
        assertTrue(com.example.poc.platform.IncomingCallContactMatcher.isDialerPackage("com.oplus.incallui"))
        assertTrue(com.example.poc.platform.IncomingCallContactMatcher.isDialerPackage("com.samsung.android.incallui"))
        assertFalse(com.example.poc.platform.IncomingCallContactMatcher.isDialerPackage("com.tencent.mm"))

        val contacts = listOf(
            com.example.poc.data.ManagedContactEntity(
                contactId = "c_ben",
                displayName = "BEN SURFACE Duo1",
                initial = "B",
                behaviorName = "SILENT",
                isVip = false,
                ringtoneName = "Sunrise",
                hapticLabel = "Soft pulse",
                pausedByFreeCap = false,
                revision = 1,
                sortOrder = 0,
                phoneNumber = "+64276669988",
            ),
            com.example.poc.data.ManagedContactEntity(
                contactId = "c_emma",
                displayName = "Emma",
                initial = "E",
                behaviorName = "VIBRATE",
                isVip = false,
                ringtoneName = "Dew",
                hapticLabel = "Double tap",
                pausedByFreeCap = false,
                revision = 1,
                sortOrder = 1,
                phoneNumber = "+64 21 555 0199",
            ),
        )

        // Exact display name match from CallStyle / EXTRA_TITLE
        val byName = com.example.poc.platform.IncomingCallContactMatcher.findMatch(
            candidates = listOf("BEN SURFACE Duo1", "Incoming call"),
            contacts = contacts,
        )
        assertEquals("c_ben", byName?.contactId)

        // Formatted local phone number match against saved E.164 number
        val byNumber = com.example.poc.platform.IncomingCallContactMatcher.findMatch(
            candidates = listOf("027 666 9988", "Mobile"),
            contacts = contacts,
        )
        assertEquals("c_ben", byNumber?.contactId)

        // Display name embedded in formatted header
        val byHeader = com.example.poc.platform.IncomingCallContactMatcher.findMatch(
            candidates = listOf("BEN SURFACE Duo1 · Mobile"),
            contacts = contacts,
        )
        assertEquals("c_ben", byHeader?.contactId)

        // Unmatched caller returns null
        val unknown = com.example.poc.platform.IncomingCallContactMatcher.findMatch(
            candidates = listOf("+64 29 999 8888", "Incoming call"),
            contacts = contacts,
        )
        assertNull(unknown)
    }

    @Test
    fun editedNicknamePreservesSystemNameAndMatchesSecondaryPhoneAndRepeatCaller() {
        val emilie = com.example.poc.data.ManagedContactEntity(
            contactId = "c_emilie",
            displayName = "Emilie",
            initial = "E",
            behaviorName = "SILENT",
            isVip = false,
            ringtoneName = "Sunrise",
            hapticLabel = "Double tap",
            pausedByFreeCap = false,
            revision = 2,
            sortOrder = 0,
            phoneNumber = "021-082-34561",
            systemContactName = "老婆Emilie",
            secondaryPhoneNumber = "+64 27 888 1234",
            relationshipTag = "Partner",
            personalNote = "Always pick up",
            repeatCallerBreakthrough = true,
        )

        // Matches by edited Quietie nickname
        assertEquals(
            "c_emilie",
            com.example.poc.platform.IncomingCallContactMatcher.findMatch(
                candidates = listOf("Emilie"),
                contacts = listOf(emilie),
            )?.contactId,
        )

        // Still matches by preserved Android system contact name after rename
        assertEquals(
            "c_emilie",
            com.example.poc.platform.IncomingCallContactMatcher.findMatch(
                candidates = listOf("老婆Emilie"),
                contacts = listOf(emilie),
            )?.contactId,
        )

        // Matches by secondary/backup phone number across local vs E.164 format
        assertEquals(
            "c_emilie",
            com.example.poc.platform.IncomingCallContactMatcher.findMatch(
                candidates = listOf("027 888 1234"),
                contacts = listOf(emilie),
            )?.contactId,
        )

        // 3-minute Repeat Caller breakthrough window
        com.example.poc.platform.RepeatCallerBreakthroughTracker.clearForTesting()
        assertFalse(
            com.example.poc.platform.RepeatCallerBreakthroughTracker.recordAndCheckBreakthrough(
                contactId = "c_emilie",
                nowMillis = 1_000_000L,
            ),
        )
        assertTrue(
            com.example.poc.platform.RepeatCallerBreakthroughTracker.peekIsRepeatWithinWindow(
                contactId = "c_emilie",
                nowMillis = 1_060_000L, // 60s later
            ),
        )
        assertTrue(
            com.example.poc.platform.RepeatCallerBreakthroughTracker.recordAndCheckBreakthrough(
                contactId = "c_emilie",
                nowMillis = 1_060_000L,
            ),
        )
        assertFalse(
            com.example.poc.platform.RepeatCallerBreakthroughTracker.recordAndCheckBreakthrough(
                contactId = "c_emilie",
                nowMillis = 1_300_000L, // 4 min later (> 3 min window)
            ),
        )
    }
}


