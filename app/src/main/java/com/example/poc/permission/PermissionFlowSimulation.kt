package com.example.poc.permission

/**
 * Debug-only in-memory simulation state for testing onboarding and permission recovery flows.
 *
 * Strictly isolated: NEVER persisted, NEVER applied unless AuthorAccessGuard allows debug testing.
 */
data class PermissionFlowSimulation(
    val active: Boolean = false,
    val dndRouteOverride: PermissionRouteKind? = null,
    val forceSettingsLaunchFailure: Boolean = false,
    val simulatedDndGranted: Boolean? = null,
    val simulatedDndPreviouslyGranted: Boolean? = null,
    val simulatedDndRetryCount: Int? = null,
    val simulatedDndRuleExists: Boolean? = null,
    val simulatedDndRuleUserDisabled: Boolean? = null,
    val simulatedDndFunctionalVerified: Boolean? = null,
    val simulatedDndFunctionalFailed: Boolean? = null,
    val simulateDelayedSync: Boolean = false,
    val simulateListenerDisconnected: Boolean = false,
    val simulateCallScreeningUnavailable: Boolean = false,
    val activeScenarioLabel: String = "",
) {
    /**
     * Applies simulation overrides onto real OS verification inputs ONLY when [debugTestingEnabled]
     * is true and [active] is true. Returns [realInputs] untouched in release builds.
     */
    fun applyTo(
        realInputs: PermissionVerificationInputs,
        debugTestingEnabled: Boolean,
    ): PermissionVerificationInputs {
        if (!debugTestingEnabled || !active) return realInputs
        return realInputs.copy(
            dndGranted = simulatedDndGranted ?: realInputs.dndGranted,
            dndPreviouslyGranted = simulatedDndPreviouslyGranted ?: realInputs.dndPreviouslyGranted,
            dndRuleExists = simulatedDndRuleExists ?: realInputs.dndRuleExists,
            dndRuleUserDisabled = simulatedDndRuleUserDisabled ?: realInputs.dndRuleUserDisabled,
            dndFunctionalVerified = simulatedDndFunctionalVerified ?: realInputs.dndFunctionalVerified,
            dndFunctionalFailed = simulatedDndFunctionalFailed ?: realInputs.dndFunctionalFailed,
            dndRetryCount = simulatedDndRetryCount ?: realInputs.dndRetryCount,
            dndIntentAvailable = if (forceSettingsLaunchFailure || dndRouteOverride == PermissionRouteKind.UNAVAILABLE) {
                false
            } else {
                realInputs.dndIntentAvailable
            },
            dndSettingsLaunchFailed = forceSettingsLaunchFailure || realInputs.dndSettingsLaunchFailed,
            dndSyncDelayed = simulateDelayedSync || realInputs.dndSyncDelayed,
            dndRouteKind = dndRouteOverride ?: realInputs.dndRouteKind,
            listenerGranted = if (simulateListenerDisconnected) true else realInputs.listenerGranted,
            listenerConnected = if (simulateListenerDisconnected) false else realInputs.listenerConnected,
            listenerRequiredByFeatures = if (simulateListenerDisconnected) true else realInputs.listenerRequiredByFeatures,
            callScreeningRoleAvailable = if (simulateCallScreeningUnavailable) false else realInputs.callScreeningRoleAvailable,
        )
    }

    /**
     * Applies simulation route overrides strictly when [debugTestingEnabled] and [active] are true.
     */
    fun overrideRoute(
        permission: ManagedPermission,
        realRoute: PermissionIntentRoute,
        debugTestingEnabled: Boolean,
    ): PermissionIntentRoute {
        if (!debugTestingEnabled || !active) return realRoute
        if (permission != ManagedPermission.DND_CORE) {
            if (permission == ManagedPermission.CALL_SCREENING && simulateCallScreeningUnavailable) {
                return PermissionIntentRoute(
                    intent = null,
                    destinationLabel = "Call Screening unavailable (simulated)",
                    isDirectAppDestination = false,
                    isAvailable = false,
                    fallbackUsed = false,
                    routeKind = PermissionRouteKind.UNAVAILABLE,
                )
            }
            return realRoute
        }
        if (forceSettingsLaunchFailure) {
            return realRoute.copy(
                intent = null,
                isAvailable = false,
                routeKind = PermissionRouteKind.UNAVAILABLE,
            )
        }
        val kind = dndRouteOverride ?: return realRoute
        return when (kind) {
            PermissionRouteKind.DIRECT_PERMISSION_TOGGLE -> realRoute.copy(
                isDirectAppDestination = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.DIRECT_PERMISSION_TOGGLE,
            )
            PermissionRouteKind.PERMISSION_APP_LIST -> realRoute.copy(
                isDirectAppDestination = false,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.PERMISSION_APP_LIST,
            )
            PermissionRouteKind.APP_INFO_FALLBACK -> realRoute.copy(
                isDirectAppDestination = false,
                fallbackUsed = true,
                routeKind = PermissionRouteKind.APP_INFO_FALLBACK,
            )
            PermissionRouteKind.UNAVAILABLE -> realRoute.copy(
                intent = null,
                isDirectAppDestination = false,
                isAvailable = false,
                routeKind = PermissionRouteKind.UNAVAILABLE,
            )
            PermissionRouteKind.NATIVE_DIALOG -> realRoute.copy(
                isDirectAppDestination = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.NATIVE_DIALOG,
            )
        }
    }

    companion object {
        val Inactive = PermissionFlowSimulation()

        fun directTogglePage() = PermissionFlowSimulation(
            active = true,
            dndRouteOverride = PermissionRouteKind.DIRECT_PERMISSION_TOGGLE,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = false,
            simulatedDndRetryCount = 0,
            activeScenarioLabel = "Direct Toggle Page",
        )

        fun appListOnly() = PermissionFlowSimulation(
            active = true,
            dndRouteOverride = PermissionRouteKind.PERMISSION_APP_LIST,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = false,
            simulatedDndRetryCount = 0,
            activeScenarioLabel = "App List Only",
        )

        fun settingsLaunchFailure() = PermissionFlowSimulation(
            active = true,
            forceSettingsLaunchFailure = true,
            dndRouteOverride = PermissionRouteKind.UNAVAILABLE,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = false,
            simulatedDndRetryCount = 1,
            activeScenarioLabel = "Settings Launch Failed",
        )

        fun firstDenial() = PermissionFlowSimulation(
            active = true,
            dndRouteOverride = PermissionRouteKind.PERMISSION_APP_LIST,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = false,
            simulatedDndRetryCount = 1,
            activeScenarioLabel = "First Denial",
        )

        fun repeatedFailures() = PermissionFlowSimulation(
            active = true,
            dndRouteOverride = PermissionRouteKind.PERMISSION_APP_LIST,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = false,
            simulatedDndRetryCount = 3,
            activeScenarioLabel = "Repeated Failures (3x)",
        )

        fun delayedOsSync() = PermissionFlowSimulation(
            active = true,
            simulateDelayedSync = true,
            simulatedDndGranted = true,
            simulatedDndRuleExists = false,
            simulatedDndFunctionalVerified = false,
            activeScenarioLabel = "Delayed OS Sync",
        )

        fun serviceDisconnected() = PermissionFlowSimulation(
            active = true,
            simulateListenerDisconnected = true,
            activeScenarioLabel = "Listener Disconnected",
        )

        fun permissionRevoked() = PermissionFlowSimulation(
            active = true,
            simulatedDndGranted = false,
            simulatedDndPreviouslyGranted = true,
            simulatedDndRuleExists = false,
            simulatedDndFunctionalVerified = false,
            activeScenarioLabel = "Permission Revoked",
        )

        fun noCallScreeningDevice() = PermissionFlowSimulation(
            active = true,
            simulateCallScreeningUnavailable = true,
            activeScenarioLabel = "No Call Screening",
        )
    }
}
