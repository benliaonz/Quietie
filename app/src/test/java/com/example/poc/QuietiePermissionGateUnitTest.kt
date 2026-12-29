package com.example.poc

import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.FeatureReadiness
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionState
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import com.example.poc.permission.VerificationLayerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for the Permission Verification Gate (all 12 states),
 * OEM Compatibility Advisor, and 6-Stage Onboarding State Machine.
 */
class QuietiePermissionGateUnitTest {

    @Test
    fun pvgCoversAllTwelveRequiredPermissionStates() {
        // 1. NOT_REQUIRED & 2. NOT_GRANTED
        val initial = PermissionVerificationGate.evaluate(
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
        assertEquals(PermissionState.NOT_REQUIRED, initial.record(ManagedPermission.NOTIFICATION_LISTENER).state)
        assertEquals(PermissionState.NOT_REQUIRED, initial.record(ManagedPermission.USAGE_ACCESS).state)
        assertEquals(PermissionState.NOT_GRANTED, initial.record(ManagedPermission.DND_CORE).state)
        assertFalse(initial.isCoreQuietReady)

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

        // 5. GRANTED (listener granted in OS Settings, service disconnected -> NOT READY)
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

        // 6. FUNCTION_CHECK_REQUIRED (DND granted, Level C unverified -> NEVER READY)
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

        // 8. DENIED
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

        // 9. REVOKED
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

        // 11. UNAVAILABLE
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

        // 12. FUNCTIONAL_FAILURE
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
}
