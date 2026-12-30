package com.example.poc.permission

/**
 * Permission classification tiers per QUIETIE Permission Experience Optimisation V1.2 (Section 4).
 */
enum class PermissionTier(val label: String) {
    TIER_1_MANDATORY_CORE("Mandatory core"),
    TIER_2_FEATURE_DEPENDENT("Feature-dependent"),
    TIER_3_OPTIONAL("Optional"),
}

/**
 * Managed Android permissions and system accesses tracked by Quietie's Permission Verification Gate.
 */
enum class ManagedPermission(
    val tier: PermissionTier,
    val title: String,
    val shortLabel: String,
) {
    DND_CORE(
        tier = PermissionTier.TIER_1_MANDATORY_CORE,
        title = "Do Not Disturb access",
        shortLabel = "Do Not Disturb",
    ),
    NOTIFICATION_LISTENER(
        tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
        title = "Notification access",
        shortLabel = "Notification access",
    ),
    CALL_SCREENING(
        tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
        title = "Caller control (Call Screening)",
        shortLabel = "Call Screening",
    ),
    POST_NOTIFICATIONS(
        tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
        title = "Quietie notifications",
        shortLabel = "Notifications",
    ),
    USAGE_ACCESS(
        tier = PermissionTier.TIER_3_OPTIONAL,
        title = "Usage access",
        shortLabel = "Usage access",
    ),
}

/**
 * All 12 mandatory states required by the Permission Verification Gate (V1.2 Section 7).
 * Separates Android permission grant from service binding and functional readiness.
 */
enum class PermissionState(val displayLabel: String) {
    NOT_REQUIRED("Not required"),
    NOT_GRANTED("Not granted"),
    REQUESTING("Opening settings"),
    VERIFYING("Verifying"),
    GRANTED("Granted"),
    FUNCTION_CHECK_REQUIRED("Check required"),
    READY("Ready"),
    DENIED("Not granted"),
    REVOKED("Revoked"),
    RESTRICTED("Restricted"),
    UNAVAILABLE("Unavailable"),
    FUNCTIONAL_FAILURE("Check failed"),
}

/**
 * Honest user-facing readiness states (V1.2 Section 12).
 * Never displays READY solely because an OS checkbox is enabled.
 */
enum class FeatureReadiness(val badgeLabel: String) {
    READY("Ready"),
    SETUP_REQUIRED("Setup required"),
    LIMITED_FUNCTIONALITY("Limited functionality"),
    SYSTEM_RESTRICTION("System restriction"),
    CHECK_REQUIRED("Check required"),
}

enum class VerificationLayerStatus(val label: String) {
    PASSED("Passed"),
    PENDING("Pending"),
    FAILED("Failed"),
    NOT_APPLICABLE("Optional"),
    USER_ASSISTED("User test"),
}

/**
 * Three-layer verification breakdown (V1.2 Section 12):
 * Level A: OS permission granted
 * Level B: Service connected / owned AutomaticZenRule valid & not disabled by user
 * Level C: Functional verification (safe DND round-trip, listener test, audio/haptic, or user-assisted call test)
 */
data class LayeredVerificationSnapshot(
    val levelAPermission: VerificationLayerStatus,
    val levelBServiceOrRule: VerificationLayerStatus,
    val levelCFunctional: VerificationLayerStatus,
    val levelADetail: String,
    val levelBDetail: String,
    val levelCDetail: String,
)

enum class PermissionRouteKind {
    NATIVE_DIALOG,
    DIRECT_PERMISSION_TOGGLE,
    PERMISSION_APP_LIST,
    APP_INFO_FALLBACK,
    UNAVAILABLE,
}

enum class FailureCategory {
    NONE,
    PERMISSION_NOT_GRANTED,
    PERMISSION_REVOKED,
    SERVICE_DISCONNECTED,
    USER_DISABLED_DND_RULE,
    MANUFACTURER_RESTRICTION,
    UNSUPPORTED_DESTINATION,
    FUNCTIONAL_EXECUTION_FAILURE,
    SETTINGS_LAUNCH_FAILED,
    SYNC_DELAYED,
}

data class PermissionGateRecord(
    val permission: ManagedPermission,
    val tier: PermissionTier,
    val state: PermissionState,
    val readiness: FeatureReadiness,
    val layers: LayeredVerificationSnapshot,
    val summary: String,
    val failureCategory: FailureCategory = FailureCategory.NONE,
    val retryCount: Int = 0,
    val lastCheckedMillis: Long = 0L,
    val routeKind: PermissionRouteKind? = null,
)

data class PermissionGateReport(
    val records: Map<ManagedPermission, PermissionGateRecord>,
    val coreReadiness: FeatureReadiness,
    val externalDndActive: Boolean,
    val dndRuleConflictNote: String?,
    val dndUserDisabledDetected: Boolean,
    val listenerGrantedButDisconnected: Boolean,
    val hasRevokedMandatoryPermission: Boolean,
    val checkedAtMillis: Long,
) {
    fun record(permission: ManagedPermission): PermissionGateRecord =
        records[permission] ?: PermissionGateRecord(
            permission = permission,
            tier = permission.tier,
            state = PermissionState.NOT_REQUIRED,
            readiness = FeatureReadiness.READY,
            layers = LayeredVerificationSnapshot(
                levelAPermission = VerificationLayerStatus.NOT_APPLICABLE,
                levelBServiceOrRule = VerificationLayerStatus.NOT_APPLICABLE,
                levelCFunctional = VerificationLayerStatus.NOT_APPLICABLE,
                levelADetail = "Not checked",
                levelBDetail = "Not checked",
                levelCDetail = "Not checked",
            ),
            summary = "Not checked yet.",
        )

    val isCoreQuietReady: Boolean
        get() = record(ManagedPermission.DND_CORE).state == PermissionState.READY
}

/**
 * 7-Stage First-Time Onboarding stages (including mandatory 1-tap Call Control step).
 */
enum class OnboardingStage(val stageNumber: Int, val title: String) {
    WELCOME(1, "Welcome"),
    ENABLE_CORE_DND(2, "Enable Quiet"),
    MY_APPS(3, "My Apps"),
    MY_PEOPLE(4, "My People"),
    ENABLE_CALL_CONTROL(5, "Call control"),
    VERIFY_AND_FINISH(6, "Verify & finish"),
    ADD_QUIET_BUTTON(7, "Add Quiet button"),
    COMPLETED(7, "Completed");

    fun nextStage(): OnboardingStage = when (this) {
        WELCOME -> ENABLE_CORE_DND
        ENABLE_CORE_DND -> MY_APPS
        MY_APPS -> MY_PEOPLE
        MY_PEOPLE -> ENABLE_CALL_CONTROL
        ENABLE_CALL_CONTROL -> VERIFY_AND_FINISH
        VERIFY_AND_FINISH -> ADD_QUIET_BUTTON
        ADD_QUIET_BUTTON -> COMPLETED
        COMPLETED -> COMPLETED
    }

    fun previousStage(): OnboardingStage = when (this) {
        WELCOME -> WELCOME
        ENABLE_CORE_DND -> WELCOME
        MY_APPS -> ENABLE_CORE_DND
        MY_PEOPLE -> MY_APPS
        ENABLE_CALL_CONTROL -> MY_PEOPLE
        VERIFY_AND_FINISH -> ENABLE_CALL_CONTROL
        ADD_QUIET_BUTTON -> VERIFY_AND_FINISH
        COMPLETED -> ADD_QUIET_BUTTON
    }
}

/**
 * Pure input snapshot for deterministic JVM evaluation of the Permission Verification Gate.
 */
data class PermissionVerificationInputs(
    val dndGranted: Boolean,
    val dndPreviouslyGranted: Boolean,
    val dndRuleExists: Boolean,
    val dndRuleUserDisabled: Boolean,
    val dndFunctionalVerified: Boolean,
    val dndFunctionalFailed: Boolean,
    val dndIntentAvailable: Boolean = true,
    val externalDndActive: Boolean = false,
    val dndRetryCount: Int = 0,
    val requestingPermission: ManagedPermission? = null,
    val verifyingPermission: ManagedPermission? = null,
    val listenerRequiredByFeatures: Boolean = false,
    val listenerGranted: Boolean = false,
    val listenerPreviouslyGranted: Boolean = false,
    val listenerConnected: Boolean = false,
    val listenerIntentAvailable: Boolean = true,
    val listenerSelfTestVerified: Boolean = false,
    val callScreeningRequiredByFeatures: Boolean = false,
    val callScreeningRoleAvailable: Boolean = true,
    val callScreeningRoleHeld: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val postNotificationsNeeded: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val usageAccessIntentAvailable: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val dndSettingsLaunchFailed: Boolean = false,
    val dndSyncDelayed: Boolean = false,
    val dndRouteKind: PermissionRouteKind? = null,
    val listenerRouteKind: PermissionRouteKind? = null,
    val callScreeningRetryCount: Int = 0,
    val callScreeningLaunchFailed: Boolean = false,
    val callScreeningRouteKind: PermissionRouteKind? = null,
    val usageRouteKind: PermissionRouteKind? = null,
)

/**
 * Centralised Permission Verification Gate (PVG) evaluator implementing all 12 required states
 * and layered Level A / B / C readiness rules (V1.2 Sections 7 & 12).
 */
object PermissionVerificationGate {

    fun evaluate(input: PermissionVerificationInputs): PermissionGateReport {
        val dndRecord = evaluateDndCore(input)
        val listenerRecord = evaluateNotificationListener(input)
        val callScreeningRecord = evaluateCallScreening(input)
        val postNotifRecord = evaluatePostNotifications(input)
        val usageRecord = evaluateUsageAccess(input)

        val records = mapOf(
            ManagedPermission.DND_CORE to dndRecord,
            ManagedPermission.NOTIFICATION_LISTENER to listenerRecord,
            ManagedPermission.CALL_SCREENING to callScreeningRecord,
            ManagedPermission.POST_NOTIFICATIONS to postNotifRecord,
            ManagedPermission.USAGE_ACCESS to usageRecord,
        )

        val conflictNote = when {
            input.dndRuleUserDisabled ->
                "Quietie's rule is disabled in Android Do Not Disturb settings. Re-enable it there when ready."
            input.externalDndActive && dndRecord.state == PermissionState.READY ->
                "Another Android Mode or Do Not Disturb rule is currently active. Quietie will not override it."
            else -> null
        }

        return PermissionGateReport(
            records = records,
            coreReadiness = dndRecord.readiness,
            externalDndActive = input.externalDndActive,
            dndRuleConflictNote = conflictNote,
            dndUserDisabledDetected = input.dndRuleUserDisabled,
            listenerGrantedButDisconnected = input.listenerGranted && !input.listenerConnected,
            hasRevokedMandatoryPermission = dndRecord.state == PermissionState.REVOKED,
            checkedAtMillis = input.nowMillis,
        )
    }

    private fun evaluateDndCore(input: PermissionVerificationInputs): PermissionGateRecord {
        if (input.verifyingPermission == ManagedPermission.DND_CORE) {
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = PermissionState.VERIFYING,
                readiness = FeatureReadiness.CHECK_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = if (input.dndGranted) VerificationLayerStatus.PASSED else VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Checking Android Do Not Disturb permission...",
                    levelBDetail = "Checking Quietie AutomaticZenRule...",
                    levelCDetail = "Confirming safe rule state...",
                ),
                summary = if (input.dndSyncDelayed) {
                    "Android is still syncing Do Not Disturb status. Checking again..."
                } else {
                    "Verifying Do Not Disturb access and Quietie rule readiness..."
                },
                failureCategory = if (input.dndSyncDelayed) FailureCategory.SYNC_DELAYED else FailureCategory.NONE,
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.dndRouteKind,
            )
        }

        if (input.requestingPermission == ManagedPermission.DND_CORE) {
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = PermissionState.REQUESTING,
                readiness = FeatureReadiness.SETUP_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Waiting for return from Android Settings",
                    levelBDetail = "Will verify automatically on return",
                    levelCDetail = "Pending Level A & B",
                ),
                summary = "Turn on Quietie in Android Do Not Disturb settings, then return.",
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.dndRouteKind,
            )
        }

        if (!input.dndGranted) {
            val state = when {
                input.dndSettingsLaunchFailed || !input.dndIntentAvailable -> PermissionState.UNAVAILABLE
                input.dndPreviouslyGranted -> PermissionState.REVOKED
                input.dndRetryCount > 0 -> PermissionState.DENIED
                else -> PermissionState.NOT_GRANTED
            }
            val failure = when {
                input.dndSettingsLaunchFailed -> FailureCategory.SETTINGS_LAUNCH_FAILED
                state == PermissionState.UNAVAILABLE -> FailureCategory.UNSUPPORTED_DESTINATION
                state == PermissionState.REVOKED -> FailureCategory.PERMISSION_REVOKED
                else -> FailureCategory.PERMISSION_NOT_GRANTED
            }
            val summary = when {
                input.dndSettingsLaunchFailed ->
                    "Could not open Android's Do Not Disturb settings automatically. Follow the manual steps below."
                state == PermissionState.REVOKED ->
                    "Do Not Disturb access was turned off in Android Settings. Your apps and people are safely kept."
                state == PermissionState.DENIED ->
                    "Quietie still needs Do Not Disturb access before Quiet mode can work."
                state == PermissionState.UNAVAILABLE ->
                    "Could not open Android's Do Not Disturb settings automatically. Follow the manual guide."
                else ->
                    "Allow Do Not Disturb access so Quietie can manage its own Quiet rule."
            }
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = state,
                readiness = if (state == PermissionState.REVOKED) FeatureReadiness.CHECK_REQUIRED else FeatureReadiness.SETUP_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.FAILED,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Do Not Disturb access is not granted",
                    levelBDetail = "Requires Do Not Disturb access first",
                    levelCDetail = "Cannot verify until permission is granted",
                ),
                summary = summary,
                failureCategory = failure,
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.dndRouteKind,
            )
        }

        if (input.dndRuleUserDisabled) {
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = PermissionState.RESTRICTED,
                readiness = FeatureReadiness.SYSTEM_RESTRICTION,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PASSED,
                    levelBServiceOrRule = VerificationLayerStatus.FAILED,
                    levelCFunctional = VerificationLayerStatus.FAILED,
                    levelADetail = "Do Not Disturb access granted",
                    levelBDetail = "Quietie's Android rule is disabled in system settings",
                    levelCDetail = "Quietie will not override a user-disabled rule automatically",
                ),
                summary = "Quietie's rule is turned off in Android settings. Re-enable it to resume Quiet mode.",
                failureCategory = FailureCategory.USER_DISABLED_DND_RULE,
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
            )
        }

        if (input.dndFunctionalFailed) {
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = PermissionState.FUNCTIONAL_FAILURE,
                readiness = FeatureReadiness.LIMITED_FUNCTIONALITY,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PASSED,
                    levelBServiceOrRule = if (input.dndRuleExists) VerificationLayerStatus.PASSED else VerificationLayerStatus.FAILED,
                    levelCFunctional = VerificationLayerStatus.FAILED,
                    levelADetail = "Do Not Disturb access granted",
                    levelBDetail = if (input.dndRuleExists) "Quietie AutomaticZenRule registered" else "Rule creation rejected by system",
                    levelCDetail = "Safe DND rule state transition did not confirm",
                ),
                summary = "Permission is granted, but Android did not confirm Quietie's DND rule activation.",
                failureCategory = FailureCategory.FUNCTIONAL_EXECUTION_FAILURE,
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
            )
        }

        if (!input.dndRuleExists || !input.dndFunctionalVerified) {
            return PermissionGateRecord(
                permission = ManagedPermission.DND_CORE,
                tier = PermissionTier.TIER_1_MANDATORY_CORE,
                state = PermissionState.FUNCTION_CHECK_REQUIRED,
                readiness = FeatureReadiness.CHECK_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PASSED,
                    levelBServiceOrRule = if (input.dndRuleExists) VerificationLayerStatus.PASSED else VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Do Not Disturb access granted",
                    levelBDetail = if (input.dndRuleExists) "Quietie rule registered" else "Quietie rule not created yet",
                    levelCDetail = "Run safe DND rule check to confirm readiness",
                ),
                summary = "Permission granted. Confirm Quietie's DND rule to complete setup.",
                retryCount = input.dndRetryCount,
                lastCheckedMillis = input.nowMillis,
            )
        }

        return PermissionGateRecord(
            permission = ManagedPermission.DND_CORE,
            tier = PermissionTier.TIER_1_MANDATORY_CORE,
            state = PermissionState.READY,
            readiness = FeatureReadiness.READY,
            layers = LayeredVerificationSnapshot(
                levelAPermission = VerificationLayerStatus.PASSED,
                levelBServiceOrRule = VerificationLayerStatus.PASSED,
                levelCFunctional = VerificationLayerStatus.PASSED,
                levelADetail = "Do Not Disturb access granted",
                levelBDetail = "Quietie AutomaticZenRule active & verified",
                levelCDetail = "Safe state transition confirmed on device",
            ),
            summary = "Quietie's own Android 15+ DND rule is verified and ready.",
            retryCount = 0,
            lastCheckedMillis = input.nowMillis,
        )
    }

    private fun evaluateNotificationListener(input: PermissionVerificationInputs): PermissionGateRecord {
        if (input.verifyingPermission == ManagedPermission.NOTIFICATION_LISTENER) {
            return PermissionGateRecord(
                permission = ManagedPermission.NOTIFICATION_LISTENER,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.VERIFYING,
                readiness = FeatureReadiness.CHECK_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = if (input.listenerGranted) VerificationLayerStatus.PASSED else VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = if (input.listenerConnected) VerificationLayerStatus.PASSED else VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Checking NotificationManager listener grant...",
                    levelBDetail = "Checking live service connection...",
                    levelCDetail = "Optional local self-test available",
                ),
                summary = "Checking Notification Access and service connection...",
                lastCheckedMillis = input.nowMillis,
            )
        }

        if (input.requestingPermission == ManagedPermission.NOTIFICATION_LISTENER) {
            return PermissionGateRecord(
                permission = ManagedPermission.NOTIFICATION_LISTENER,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.REQUESTING,
                readiness = FeatureReadiness.SETUP_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.NOT_APPLICABLE,
                    levelADetail = "Waiting for return from Quietie Notification Access page",
                    levelBDetail = "Service binds automatically after grant",
                    levelCDetail = "Optional self-test available after bind",
                ),
                summary = "Enable Quietie on Android's Notification Access page, then return.",
                lastCheckedMillis = input.nowMillis,
            )
        }

        if (!input.listenerGranted) {
            val state = when {
                !input.listenerIntentAvailable -> PermissionState.UNAVAILABLE
                input.listenerPreviouslyGranted -> PermissionState.REVOKED
                !input.listenerRequiredByFeatures -> PermissionState.NOT_REQUIRED
                else -> PermissionState.NOT_GRANTED
            }
            val readiness = when (state) {
                PermissionState.NOT_REQUIRED -> FeatureReadiness.READY
                PermissionState.REVOKED -> FeatureReadiness.CHECK_REQUIRED
                else -> FeatureReadiness.SETUP_REQUIRED
            }
            return PermissionGateRecord(
                permission = ManagedPermission.NOTIFICATION_LISTENER,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = state,
                readiness = readiness,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = if (state == PermissionState.NOT_REQUIRED) VerificationLayerStatus.NOT_APPLICABLE else VerificationLayerStatus.FAILED,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.NOT_APPLICABLE,
                    levelADetail = if (state == PermissionState.REVOKED) "Notification access was revoked" else "Not enabled (only needed for app alert recognition)",
                    levelBDetail = "Listener service not bound",
                    levelCDetail = "Does not block core Quiet mode",
                ),
                summary = if (state == PermissionState.REVOKED) {
                    "Notification access was turned off. Re-enable for on-device app alert recognition."
                } else {
                    "Optional unless using app alert recognition. Zero message text is stored or uploaded."
                },
                failureCategory = if (state == PermissionState.REVOKED) FailureCategory.PERMISSION_REVOKED else FailureCategory.NONE,
                lastCheckedMillis = input.nowMillis,
            )
        }

        // Granted in Android Settings, but service disconnected -> GRANTED (NOT READY!)
        if (!input.listenerConnected) {
            return PermissionGateRecord(
                permission = ManagedPermission.NOTIFICATION_LISTENER,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.GRANTED,
                readiness = FeatureReadiness.CHECK_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PASSED,
                    levelBServiceOrRule = VerificationLayerStatus.FAILED,
                    levelCFunctional = VerificationLayerStatus.PENDING,
                    levelADetail = "Notification access granted in Android",
                    levelBDetail = "Service is currently disconnected (paused by OS)",
                    levelCDetail = "Reconnect service before running self-test",
                ),
                summary = "Permission is granted, but Android paused the listener service. Tap Reconnect.",
                failureCategory = FailureCategory.SERVICE_DISCONNECTED,
                lastCheckedMillis = input.nowMillis,
            )
        }

        return PermissionGateRecord(
            permission = ManagedPermission.NOTIFICATION_LISTENER,
            tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
            state = PermissionState.READY,
            readiness = FeatureReadiness.READY,
            layers = LayeredVerificationSnapshot(
                levelAPermission = VerificationLayerStatus.PASSED,
                levelBServiceOrRule = VerificationLayerStatus.PASSED,
                levelCFunctional = if (input.listenerSelfTestVerified) VerificationLayerStatus.PASSED else VerificationLayerStatus.USER_ASSISTED,
                levelADetail = "Notification access granted",
                levelBDetail = "Listener service connected live",
                levelCDetail = if (input.listenerSelfTestVerified) {
                    "Local self-test observed (note: cannot suppress 3P channel sound pre-playback)"
                } else {
                    "Metadata-only mode active; optional self-test available"
                },
            ),
            summary = "Connected on-device (package metadata only; zero message text stored).",
            lastCheckedMillis = input.nowMillis,
        )
    }

    private fun evaluateCallScreening(input: PermissionVerificationInputs): PermissionGateRecord {
        if (input.verifyingPermission == ManagedPermission.CALL_SCREENING) {
            return PermissionGateRecord(
                permission = ManagedPermission.CALL_SCREENING,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.VERIFYING,
                readiness = FeatureReadiness.CHECK_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = if (input.callScreeningRoleHeld) VerificationLayerStatus.PASSED else VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                    levelADetail = "Checking Android Call Screening role...",
                    levelBDetail = "Confirming QuietieCallScreeningService...",
                    levelCDetail = "Real cellular call test required",
                ),
                summary = "Confirming Caller Control role status...",
                retryCount = input.callScreeningRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.callScreeningRouteKind,
            )
        }

        if (input.requestingPermission == ManagedPermission.CALL_SCREENING) {
            return PermissionGateRecord(
                permission = ManagedPermission.CALL_SCREENING,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.REQUESTING,
                readiness = FeatureReadiness.SETUP_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PENDING,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                    levelADetail = "Waiting for Android Call Screening confirmation",
                    levelBDetail = "Will verify automatically on return",
                    levelCDetail = "Real cellular call test required",
                ),
                summary = "Confirm Quietie in the system Call Screening prompt.",
                retryCount = input.callScreeningRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.callScreeningRouteKind,
            )
        }

        if (!input.callScreeningRoleAvailable) {
            return PermissionGateRecord(
                permission = ManagedPermission.CALL_SCREENING,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.UNAVAILABLE,
                readiness = FeatureReadiness.LIMITED_FUNCTIONALITY,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.FAILED,
                    levelBServiceOrRule = VerificationLayerStatus.FAILED,
                    levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                    levelADetail = "Call Screening role unavailable on this device",
                    levelBDetail = "Fallback: Android DND starred callers policy",
                    levelCDetail = "Real cellular call test required",
                ),
                summary = "Call Screening role is not offered by this device. Starred-caller DND applies.",
                failureCategory = FailureCategory.UNSUPPORTED_DESTINATION,
                lastCheckedMillis = input.nowMillis,
                routeKind = PermissionRouteKind.UNAVAILABLE,
            )
        }

        if (input.callScreeningRoleHeld) {
            return PermissionGateRecord(
                permission = ManagedPermission.CALL_SCREENING,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.READY,
                readiness = FeatureReadiness.READY,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.PASSED,
                    levelBServiceOrRule = VerificationLayerStatus.PASSED,
                    levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                    levelADetail = "ROLE_CALL_SCREENING held (zero READ_CALL_LOG)",
                    levelBDetail = "QuietieCallScreeningService active",
                    levelCDetail = "Verify with a real incoming call when convenient",
                ),
                summary = "Active for per-contact Ring, Vibrate-only, and Silent incoming calls.",
                lastCheckedMillis = input.nowMillis,
                routeKind = input.callScreeningRouteKind ?: PermissionRouteKind.NATIVE_DIALOG,
            )
        }

        if (input.callScreeningLaunchFailed) {
            return PermissionGateRecord(
                permission = ManagedPermission.CALL_SCREENING,
                tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
                state = PermissionState.UNAVAILABLE,
                readiness = FeatureReadiness.SETUP_REQUIRED,
                layers = LayeredVerificationSnapshot(
                    levelAPermission = VerificationLayerStatus.FAILED,
                    levelBServiceOrRule = VerificationLayerStatus.PENDING,
                    levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                    levelADetail = "Could not launch the system Call Screening dialog",
                    levelBDetail = "Try again or check Default Apps in Android Settings",
                    levelCDetail = "Real cellular call test required",
                ),
                summary = "Could not open the system Call Screening prompt. You can retry or open Settings manually.",
                failureCategory = FailureCategory.SETTINGS_LAUNCH_FAILED,
                retryCount = input.callScreeningRetryCount,
                lastCheckedMillis = input.nowMillis,
                routeKind = input.callScreeningRouteKind ?: PermissionRouteKind.UNAVAILABLE,
            )
        }

        val state = when {
            input.callScreeningRetryCount > 0 -> PermissionState.DENIED
            input.callScreeningRequiredByFeatures -> PermissionState.NOT_GRANTED
            else -> PermissionState.NOT_REQUIRED
        }
        return PermissionGateRecord(
            permission = ManagedPermission.CALL_SCREENING,
            tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
            state = state,
            readiness = if (state == PermissionState.NOT_REQUIRED) FeatureReadiness.READY else FeatureReadiness.SETUP_REQUIRED,
            layers = LayeredVerificationSnapshot(
                levelAPermission = if (state == PermissionState.NOT_REQUIRED) VerificationLayerStatus.NOT_APPLICABLE else VerificationLayerStatus.FAILED,
                levelBServiceOrRule = VerificationLayerStatus.PENDING,
                levelCFunctional = VerificationLayerStatus.USER_ASSISTED,
                levelADetail = "Select Quietie and tap Set as default in Android's dialog",
                levelBDetail = "Required when setting contacts to Vibrate or Silent",
                levelCDetail = "Real cellular call test required",
            ),
            summary = when {
                state == PermissionState.DENIED ->
                    "Caller Control wasn't enabled yet. Tap below to confirm in Android's dialog."
                input.callScreeningRequiredByFeatures ->
                    "Enable Caller Control so Vibrate-only and Silent contact rules apply to incoming calls."
                else ->
                    "Only needed if you set contacts to Vibrate-only or Silent during Quiet."
            },
            failureCategory = if (state == PermissionState.DENIED) FailureCategory.PERMISSION_NOT_GRANTED else FailureCategory.NONE,
            retryCount = input.callScreeningRetryCount,
            lastCheckedMillis = input.nowMillis,
            routeKind = input.callScreeningRouteKind ?: PermissionRouteKind.NATIVE_DIALOG,
        )
    }

    private fun evaluatePostNotifications(input: PermissionVerificationInputs): PermissionGateRecord {
        val state = when {
            input.postNotificationsGranted -> PermissionState.READY
            input.postNotificationsNeeded -> PermissionState.NOT_GRANTED
            else -> PermissionState.NOT_REQUIRED
        }
        return PermissionGateRecord(
            permission = ManagedPermission.POST_NOTIFICATIONS,
            tier = PermissionTier.TIER_2_FEATURE_DEPENDENT,
            state = state,
            readiness = if (state == PermissionState.NOT_GRANTED) FeatureReadiness.SETUP_REQUIRED else FeatureReadiness.READY,
            layers = LayeredVerificationSnapshot(
                levelAPermission = if (input.postNotificationsGranted) VerificationLayerStatus.PASSED else VerificationLayerStatus.NOT_APPLICABLE,
                levelBServiceOrRule = VerificationLayerStatus.NOT_APPLICABLE,
                levelCFunctional = VerificationLayerStatus.NOT_APPLICABLE,
                levelADetail = if (input.postNotificationsGranted) "Allowed for local self-test" else "Only requested if you run the listener self-test",
                levelBDetail = "No persistent status notification required",
                levelCDetail = "Optional",
            ),
            summary = if (input.postNotificationsGranted) {
                "Allowed for local diagnostics self-tests."
            } else {
                "Not required for normal operation; requested only for optional listener self-test."
            },
            lastCheckedMillis = input.nowMillis,
        )
    }

    private fun evaluateUsageAccess(input: PermissionVerificationInputs): PermissionGateRecord {
        val state = when {
            input.usageAccessGranted -> PermissionState.READY
            !input.usageAccessIntentAvailable -> PermissionState.UNAVAILABLE
            else -> PermissionState.NOT_REQUIRED
        }
        return PermissionGateRecord(
            permission = ManagedPermission.USAGE_ACCESS,
            tier = PermissionTier.TIER_3_OPTIONAL,
            state = state,
            readiness = FeatureReadiness.READY,
            layers = LayeredVerificationSnapshot(
                levelAPermission = if (input.usageAccessGranted) VerificationLayerStatus.PASSED else VerificationLayerStatus.NOT_APPLICABLE,
                levelBServiceOrRule = VerificationLayerStatus.NOT_APPLICABLE,
                levelCFunctional = VerificationLayerStatus.NOT_APPLICABLE,
                levelADetail = if (input.usageAccessGranted) "Usage access granted" else "Optional · Launcher app list works without it",
                levelBDetail = "Never blocks onboarding or Quiet mode",
                levelCDetail = "Fallback active",
            ),
            summary = if (input.usageAccessGranted) {
                "Enabled on-device for recently used app suggestions."
            } else {
                "Optional. Skip anytime — Quietie already lists installed launcher apps locally."
            },
            lastCheckedMillis = input.nowMillis,
        )
    }
}
