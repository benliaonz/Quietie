package com.example.poc.platform

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.poc.data.OwnedSettingChangeEntity
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietieLiveState
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.data.QuietieStateStore
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.ManualOverrideSpec
import com.example.poc.domain.OwnedSettingSnapshot
import com.example.poc.domain.OwnedSettingType
import com.example.poc.domain.RestoreDecision
import com.example.poc.domain.RestorePlanItem
import com.example.poc.domain.RestoreSafetyEngine
import com.example.poc.domain.ScheduleEvaluationEngine
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.FunctionalVerificationEngine
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionIntentRouter
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import java.util.Calendar

data class ToggleExecutionResult(
    val liveState: QuietieLiveState,
    val debounced: Boolean = false,
    val requiresHealthCheck: Boolean = false,
    val userDisabledRule: Boolean = false,
)

data class RestoreExecutionSummary(
    val removedZenRules: Int,
    val revertedContacts: Int,
    val skippedExternalEdits: Int,
    val note: String,
)

internal data class PreQuietAudioSnapshot(
    val ringerModeLabel: String,
    val volumePercent: Int,
    val verifiedOutsideDnd: Boolean,
    val observedNormalVolumePercent: Int? = null,
)

internal const val COLOROS_DND_AUDIO_RESTORE_WINDOW_MS = 5_000L

/**
 * Resolves a safe pre-Quiet audio snapshot across Android 15+ OEMs.
 *
 * On OPPO ColorOS / Xiaomi HyperOS, active system DND forces AudioManager to report
 * `ringerMode = Silent`, `notif = 0%`, `ring = 0%` — and AudioService can take a few
 * seconds after disabling DND to restore `Normal`. Probing hardware while system DND
 * is already active (or immediately after disabling Quiet) would poison `preQuiet` with
 * `Silent/0%` and cause explicit per-app/per-contact `RING` rules to be skipped.
 */
internal fun resolvePreQuietAudioSnapshot(
    current: QuietieLiveState,
    hw: AudioHapticHardwareInfo,
    systemDndAlreadyActive: Boolean,
    nowMillis: Long,
): PreQuietAudioSnapshot {
    val liveVol = maxOf(hw.ringVolumePercent, hw.notificationVolumePercent)
    val fallbackNormalVol = (current.lastKnownNormalVolumePercent?.takeIf { it > 0 } ?: 75).coerceAtLeast(60)
    val observedNormalVol = if (!systemDndAlreadyActive && hw.ringerModeLabel == "Normal" && liveVol > 0) {
        liveVol
    } else {
        current.lastKnownNormalVolumePercent
    }

    // Preserve a previously captured valid snapshot when re-entering/switching within Quiet
    if (current.effectiveMode == EffectiveModeState.QUIET && !current.preQuietRingerModeLabel.isNullOrBlank()) {
        val savedLabel = current.preQuietRingerModeLabel
        val savedVol = current.preQuietRingVolumePercent
        val validNormal = savedLabel == "Normal" && savedVol != null && savedVol > 0
        val validVibrate = savedLabel == "Vibrate"
        val validVerifiedSilent = savedLabel == "Silent" && current.preQuietVerifiedOutsideDnd
        if (validNormal || validVibrate || validVerifiedSilent) {
            return PreQuietAudioSnapshot(
                ringerModeLabel = savedLabel,
                volumePercent = savedVol ?: if (savedLabel == "Normal") fallbackNormalVol else 0,
                verifiedOutsideDnd = current.preQuietVerifiedOutsideDnd || validNormal || validVibrate,
                observedNormalVolumePercent = observedNormalVol,
            )
        }
    }

    return when (hw.ringerModeLabel) {
        "Normal" -> PreQuietAudioSnapshot(
            ringerModeLabel = "Normal",
            volumePercent = if (liveVol > 0) liveVol else fallbackNormalVol,
            verifiedOutsideDnd = !systemDndAlreadyActive,
            observedNormalVolumePercent = if (liveVol > 0) liveVol else observedNormalVol,
        )
        "Vibrate" -> PreQuietAudioSnapshot(
            ringerModeLabel = "Vibrate",
            volumePercent = liveVol,
            verifiedOutsideDnd = true,
            observedNormalVolumePercent = observedNormalVol,
        )
        "Silent" -> {
            val withinRestoreLag = current.lastQuietDisabledEpochMillis > 0L &&
                (nowMillis - current.lastQuietDisabledEpochMillis) in 0L..COLOROS_DND_AUDIO_RESTORE_WINDOW_MS
            if (systemDndAlreadyActive || (liveVol <= 0 && withinRestoreLag)) {
                // DND-induced (or post-disable restore-lag) Silent/0% on ColorOS -> do NOT poison preQuiet
                PreQuietAudioSnapshot(
                    ringerModeLabel = "Normal",
                    volumePercent = fallbackNormalVol,
                    verifiedOutsideDnd = false,
                    observedNormalVolumePercent = observedNormalVol,
                )
            } else {
                // Genuine user hardware Silent mode observed cleanly while system DND is OFF
                PreQuietAudioSnapshot(
                    ringerModeLabel = "Silent",
                    volumePercent = liveVol,
                    verifiedOutsideDnd = true,
                    observedNormalVolumePercent = observedNormalVol,
                )
            }
        }
        else -> PreQuietAudioSnapshot(
            ringerModeLabel = hw.ringerModeLabel,
            volumePercent = if (liveVol > 0) liveVol else fallbackNormalVol,
            verifiedOutsideDnd = !systemDndAlreadyActive,
            observedNormalVolumePercent = observedNormalVol,
        )
    }
}

/**
 * Central Android 15+ coordinator syncing Home UI, 1x1 / 2x1 / 4x2 Widgets,
 * Quick Settings Tile, owned AutomaticZenRule, Permission Verification Gate (PVG),
 * local Room snapshots/logs, and schedule/override reconciliation.
 */
class QuietiePocCoordinator(private val context: Context) {

    private val appContext = context.applicationContext
    val stateStore = QuietieStateStore(appContext)
    val db: QuietiePocDatabase by lazy { QuietiePocDatabase.getInstance(appContext) }
    val dndAdapter = DndZenRuleAdapter(appContext)
    val audioHapticAdapter = AudioHapticPocAdapter(appContext)
    val appsContactsAdapter = InstalledAppsAndContactsAdapter(appContext)
    val intentRouter = PermissionIntentRouter(appContext)
    val verificationEngine = FunctionalVerificationEngine(appContext, dndAdapter)
    val capabilityProbe = PocCapabilityProbe(appContext, dndAdapter, audioHapticAdapter, appsContactsAdapter)

    /**
     * Evaluates the authoritative 12-state Permission Verification Gate report using live
     * Android OS state (never relying solely on cached flags).
     */
    suspend fun evaluatePermissionGate(
        requestingPermission: ManagedPermission? = null,
        verifyingPermission: ManagedPermission? = null,
        dndFunctionalFailed: Boolean = false,
        listenerSelfTestVerified: Boolean = QuietieNotificationListenerService.lastSelfTestObservedAtMillis.value > 0L,
        postNotificationsNeeded: Boolean = false,
        dndSettingsLaunchFailed: Boolean = false,
        dndSyncDelayed: Boolean = false,
        callScreeningRetryCount: Int = 0,
        callScreeningLaunchFailed: Boolean = false,
        debugSimulation: com.example.poc.permission.PermissionFlowSimulation = com.example.poc.permission.PermissionFlowSimulation.Inactive,
        debugTestingEnabled: Boolean = false,
    ): PermissionGateReport {
        val currentState = stateStore.readSnapshot()
        val prefs = stateStore.readPreferences()

        val dndGranted = dndAdapter.isPolicyAccessGranted()
        val zenInspection = dndAdapter.inspectOwnedRuleState(currentState.ownedZenRuleId)
        val listenerGranted = QuietieNotificationListenerService.isEnabledInSettings(appContext)
        val listenerConnected = QuietieNotificationListenerService.isConnected.value
        val callScreeningHeld = appsContactsAdapter.isCallScreeningRoleHeld()
        val callScreeningRoute = intentRouter.resolveCallScreeningRoleRoute()
        val dndRoute = intentRouter.resolveDndAccessRoute()
        val listenerRoute = intentRouter.resolveNotificationListenerRoute()
        val usageRoute = intentRouter.resolveUsageAccessRoute()
        val usageGranted = appsContactsAdapter.isUsageAccessGranted()
        val postGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED && runCatching {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }.getOrDefault(true)

        // Persist "previously granted" markers so post-onboarding revocations are accurately detected
        val shouldMarkDndPrev = dndGranted && !prefs.dndPreviouslyGranted
        val shouldMarkListenerPrev = listenerGranted && !prefs.listenerPreviouslyGranted
        val shouldClearRetry = dndGranted && prefs.dndRetryCount > 0
        val shouldUpdateUserDisabled = zenInspection.userDisabledRule != prefs.dndUserDisabledRuleDetected
        val shouldSyncRuleId = zenInspection.ownedRuleId != null && zenInspection.ownedRuleId != currentState.ownedZenRuleId

        if (shouldMarkDndPrev || shouldMarkListenerPrev || shouldClearRetry || shouldUpdateUserDisabled) {
            stateStore.updatePreferences { p ->
                p.copy(
                    dndPreviouslyGranted = p.dndPreviouslyGranted || dndGranted,
                    listenerPreviouslyGranted = p.listenerPreviouslyGranted || listenerGranted,
                    dndRetryCount = if (dndGranted) 0 else p.dndRetryCount,
                    dndUserDisabledRuleDetected = zenInspection.userDisabledRule,
                    // If permission was revoked, functional verification must run again upon re-grant
                    dndFunctionalVerified = if (!dndGranted || zenInspection.userDisabledRule) false else p.dndFunctionalVerified,
                )
            }
        }
        if (shouldSyncRuleId) {
            stateStore.updateState { it.copy(ownedZenRuleId = zenInspection.ownedRuleId) }
        }

        // Guarded rebind recovery if Notification Listener is granted but disconnected
        if (listenerGranted && !listenerConnected) {
            QuietieNotificationListenerService.requestRebindIfNeeded(appContext)
        }

        val contacts = runCatching { db.managedContactDao().getAllOnce().filter { !it.pausedByFreeCap } }
            .getOrDefault(emptyList())
        val callScreeningRequired = contacts.any {
            it.behaviorName == "VIBRATE" || it.behaviorName == "SILENT"
        }
        val activeApps = runCatching { db.managedAppDao().getAllOnce().filter { !it.pausedByFreeCap } }
            .getOrDefault(emptyList())
        val listenerRequired = activeApps.any {
            it.behaviorName == "VIBRATE" || it.behaviorName == "RING"
        }

        val updatedPrefs = stateStore.readPreferences()
        val functionalVerified = updatedPrefs.dndFunctionalVerified || zenInspection.isLiveActive

        val realInputs = PermissionVerificationInputs(
            dndGranted = dndGranted,
            dndPreviouslyGranted = updatedPrefs.dndPreviouslyGranted,
            dndRuleExists = zenInspection.ruleExists,
            dndRuleUserDisabled = zenInspection.userDisabledRule,
            dndFunctionalVerified = functionalVerified,
            dndFunctionalFailed = dndFunctionalFailed,
            dndIntentAvailable = dndRoute.isAvailable,
            externalDndActive = zenInspection.externalDndActive,
            dndRetryCount = updatedPrefs.dndRetryCount,
            requestingPermission = requestingPermission,
            verifyingPermission = verifyingPermission,
            listenerRequiredByFeatures = listenerRequired,
            listenerGranted = listenerGranted,
            listenerPreviouslyGranted = updatedPrefs.listenerPreviouslyGranted,
            listenerConnected = listenerConnected,
            listenerIntentAvailable = listenerRoute.isAvailable,
            listenerSelfTestVerified = listenerSelfTestVerified,
            callScreeningRequiredByFeatures = callScreeningRequired,
            callScreeningRoleAvailable = callScreeningRoute.isAvailable,
            callScreeningRoleHeld = callScreeningHeld,
            postNotificationsGranted = postGranted,
            postNotificationsNeeded = postNotificationsNeeded || listenerRequired,
            usageAccessGranted = usageGranted,
            usageAccessIntentAvailable = usageRoute.isAvailable,
            dndSettingsLaunchFailed = dndSettingsLaunchFailed,
            dndSyncDelayed = dndSyncDelayed,
            dndRouteKind = dndRoute.routeKind,
            listenerRouteKind = listenerRoute.routeKind,
            callScreeningRetryCount = callScreeningRetryCount,
            callScreeningLaunchFailed = callScreeningLaunchFailed,
            callScreeningRouteKind = callScreeningRoute.routeKind,
            usageRouteKind = usageRoute.routeKind,
        )
        return PermissionVerificationGate.evaluate(
            debugSimulation.applyTo(realInputs, debugTestingEnabled = debugTestingEnabled),
        )
    }

    /**
     * Runs Level C Safe DND Rule Check and persists verified readiness cleanly.
     */
    suspend fun verifyDndFunctionally(
        keepQuietActive: Boolean = false,
        allowRepairDisabledRule: Boolean = false,
    ): FunctionalCheckResult {
        val nowMillis = System.currentTimeMillis()
        val current = stateStore.readSnapshot()
        val preQuietSnap = if (keepQuietActive) capturePreQuietAudioSnapshot(current, nowMillis) else null
        val result = verificationEngine.runSafeDndRoundTripCheck(
            existingOwnedRuleId = current.ownedZenRuleId,
            keepQuietActiveAfterCheck = keepQuietActive,
            allowRepairDisabledRule = allowRepairDisabledRule,
        )
        stateStore.updatePreferences { prefs ->
            prefs.copy(
                dndPreviouslyGranted = prefs.dndPreviouslyGranted || dndAdapter.isPolicyAccessGranted(),
                dndFunctionalVerified = result.passed,
                dndUserDisabledRuleDetected = result.userDisabledRule,
                dndRetryCount = if (result.passed) 0 else prefs.dndRetryCount,
            )
        }
        if (result.ownedRuleId != null || result.passed) {
            stateStore.updateState { st ->
                val activatingQuiet = result.passed && keepQuietActive
                st.copy(
                    ownedZenRuleId = result.ownedRuleId ?: st.ownedZenRuleId,
                    effectiveMode = when {
                        activatingQuiet -> EffectiveModeState.QUIET
                        result.passed && st.effectiveMode == EffectiveModeState.CHECK -> EffectiveModeState.NORMAL
                        result.userDisabledRule -> EffectiveModeState.CHECK
                        else -> st.effectiveMode
                    },
                    lastStatusNote = result.detail,
                    preQuietRingerModeLabel = if (activatingQuiet && preQuietSnap != null) preQuietSnap.ringerModeLabel else st.preQuietRingerModeLabel,
                    preQuietRingVolumePercent = if (activatingQuiet && preQuietSnap != null) preQuietSnap.volumePercent else st.preQuietRingVolumePercent,
                    preQuietVerifiedOutsideDnd = if (activatingQuiet && preQuietSnap != null) preQuietSnap.verifiedOutsideDnd else st.preQuietVerifiedOutsideDnd,
                    lastKnownNormalVolumePercent = preQuietSnap?.observedNormalVolumePercent ?: st.lastKnownNormalVolumePercent,
                )
            }
        }
        appendLog(
            category = if (allowRepairDisabledRule) "PVG_REPAIR" else "PVG_VERIFY",
            targetLabel = if (allowRepairDisabledRule) "DND Rule Repair" else "DND Functional Check",
            statusBadge = if (result.passed) "Verified" else "Check",
            summary = result.detail,
        )
        syncExternalSurfaces(stateStore.readSnapshot())
        return result
    }

    /**
     * Explicitly repairs a paused/stale Quietie-owned AutomaticZenRule in-app and verifies it live.
     */
    suspend fun repairAndVerifyDndRule(keepQuietActive: Boolean = false): FunctionalCheckResult =
        verifyDndFunctionally(keepQuietActive = keepQuietActive, allowRepairDisabledRule = true)

    /**
     * Authoritative surface state reader used by Widgets, Quick Settings Tile, and Boot Receiver.
     * Guarantees revoked or user-disabled DND NEVER renders stale `Quiet` on any home surface.
     */
    suspend fun resolveAuthoritativeSurfaceState(): QuietieLiveState {
        val current = stateStore.readSnapshot()
        val dndGranted = dndAdapter.isPolicyAccessGranted()
        if (!dndGranted) {
            if (current.effectiveMode == EffectiveModeState.QUIET ||
                current.effectiveMode == EffectiveModeState.LIMITED
            ) {
                val revokedState = stateStore.updateState {
                    it.copy(
                        effectiveMode = EffectiveModeState.CHECK,
                        manualOverrideExpiresAtMillis = null,
                        manualOverrideDurationLabel = null,
                        lastStatusNote = "Do Not Disturb access was turned off. Tap to review.",
                    )
                }
                appendLog("REVOKED", "System DND", "Check", "Detected revoked DND access; prevented false Quiet status.")
                syncExternalSurfaces(revokedState)
                return revokedState
            }
            return current
        }

        val inspection = dndAdapter.inspectOwnedRuleState(current.ownedZenRuleId)
        if (inspection.userDisabledRule && current.effectiveMode == EffectiveModeState.QUIET) {
            val pausedState = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    lastStatusNote = "Quietie's rule was disabled in Android settings.",
                )
            }
            syncExternalSurfaces(pausedState)
            return pausedState
        }
        return current
    }

    suspend fun toggleMode(
        source: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if ((nowMillis - current.lastToggleEpochMillis) in 0 until QuietieStateStore.DEBOUNCE_WINDOW_MS) {
            return ToggleExecutionResult(liveState = current, debounced = true)
        }

        // Turning Quiet OFF -> Normal (deactivates ONLY Quietie's own AutomaticZenRule)
        if (current.effectiveMode == EffectiveModeState.QUIET) {
            val outcome = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = outcome.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                    preQuietRingerModeLabel = null,
                    preQuietRingVolumePercent = null,
                    preQuietVerifiedOutsideDnd = false,
                    lastQuietDisabledEpochMillis = nowMillis,
                )
            }
            cancelScheduledReconcile()
            appendLog("MODE", source, "Normal", outcome.statusNote, nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated)
        }

        // Turning Quiet ON -> verify DND policy access strictly (NO false Quiet preview)
        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "Do Not Disturb access required before activating Quiet mode.",
                )
            }
            appendLog("DND", source, "Check", "Activation paused: Do Not Disturb access not granted.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val preQuietSnap = capturePreQuietAudioSnapshot(current, nowMillis)
        val outcome = enableQuietRuleWithCurrentPolicy(current.ownedZenRuleId)
        if (outcome.userDisabledRule) {
            stateStore.updatePreferences { it.copy(dndUserDisabledRuleDetected = true, dndFunctionalVerified = false) }
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    ownedZenRuleId = outcome.ownedRuleId,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                )
            }
            appendLog("DND", source, "Restricted", outcome.statusNote, nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(
                liveState = updated,
                requiresHealthCheck = true,
                userDisabledRule = true,
            )
        }

        val nextMode = when {
            outcome.applied && outcome.verifiedActive -> EffectiveModeState.QUIET
            outcome.applied -> EffectiveModeState.LIMITED
            else -> EffectiveModeState.CHECK
        }
        if (nextMode == EffectiveModeState.QUIET) {
            stateStore.updatePreferences {
                it.copy(
                    dndPreviouslyGranted = true,
                    dndFunctionalVerified = true,
                    dndUserDisabledRuleDetected = false,
                    dndRetryCount = 0,
                )
            }
        }
        val isQuietLike = nextMode == EffectiveModeState.QUIET || nextMode == EffectiveModeState.LIMITED
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = if (isQuietLike) "quiet" else it.activeProfileId,
                activeProfileName = if (isQuietLike) "Quiet" else it.activeProfileName,
                ownedZenRuleId = outcome.ownedRuleId,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = outcome.statusNote,
                preQuietRingerModeLabel = if (isQuietLike) preQuietSnap.ringerModeLabel else null,
                preQuietRingVolumePercent = if (isQuietLike) preQuietSnap.volumePercent else null,
                preQuietVerifiedOutsideDnd = if (isQuietLike) preQuietSnap.verifiedOutsideDnd else false,
                lastKnownNormalVolumePercent = preQuietSnap.observedNormalVolumePercent ?: it.lastKnownNormalVolumePercent,
            )
        }

        recordOwnedZenSnapshot(outcome.ownedRuleId, nowMillis)
        appendLog("MODE", source, nextMode.label, outcome.statusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(
            liveState = updated,
            requiresHealthCheck = nextMode == EffectiveModeState.CHECK,
        )
    }

    /**
     * Activates a specific profile (Normal, Quiet, or custom profile) atomically from UI or 4x2 widget.
     */
    suspend fun activateProfile(
        profileId: String,
        profileName: String,
        source: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if (profileId == "normal") {
            val outcome = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = outcome.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                    preQuietRingerModeLabel = null,
                    preQuietRingVolumePercent = null,
                    preQuietVerifiedOutsideDnd = false,
                    lastQuietDisabledEpochMillis = nowMillis,
                )
            }
            cancelScheduledReconcile()
            appendLog("PROFILE", source, "Normal", outcome.statusNote, nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated)
        }

        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    activeProfileId = profileId,
                    activeProfileName = profileName,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "Do Not Disturb access required before activating $profileName.",
                )
            }
            appendLog("PROFILE", source, "Check", "Blocked: DND policy access missing.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val preQuietSnap = capturePreQuietAudioSnapshot(current, nowMillis)
        val outcome = enableQuietRuleWithCurrentPolicy(current.ownedZenRuleId)
        if (outcome.userDisabledRule) {
            stateStore.updatePreferences { it.copy(dndUserDisabledRuleDetected = true, dndFunctionalVerified = false) }
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    ownedZenRuleId = outcome.ownedRuleId,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                )
            }
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true, userDisabledRule = true)
        }

        val nextMode = when {
            outcome.applied && outcome.verifiedActive -> EffectiveModeState.QUIET
            outcome.applied -> EffectiveModeState.LIMITED
            else -> EffectiveModeState.CHECK
        }
        if (nextMode == EffectiveModeState.QUIET) {
            stateStore.updatePreferences {
                it.copy(dndPreviouslyGranted = true, dndFunctionalVerified = true, dndUserDisabledRuleDetected = false)
            }
        }
        val isQuietLike = nextMode == EffectiveModeState.QUIET || nextMode == EffectiveModeState.LIMITED
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = profileId,
                activeProfileName = profileName,
                ownedZenRuleId = outcome.ownedRuleId,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "$profileName · ${outcome.statusNote}",
                preQuietRingerModeLabel = if (isQuietLike) preQuietSnap.ringerModeLabel else null,
                preQuietRingVolumePercent = if (isQuietLike) preQuietSnap.volumePercent else null,
                preQuietVerifiedOutsideDnd = if (isQuietLike) preQuietSnap.verifiedOutsideDnd else false,
                lastKnownNormalVolumePercent = preQuietSnap.observedNormalVolumePercent ?: it.lastKnownNormalVolumePercent,
            )
        }
        recordOwnedZenSnapshot(outcome.ownedRuleId, nowMillis)
        appendLog("PROFILE", "$source ($profileName)", nextMode.label, outcome.statusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(liveState = updated, requiresHealthCheck = nextMode == EffectiveModeState.CHECK)
    }

    fun openAppNotificationSettingsIntent(packageName: String): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun startQuickQuiet(
        durationLabel: String,
        durationMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "Do Not Disturb access required before starting Quick Quiet.",
                )
            }
            appendLog("QUICK_QUIET", durationLabel, "Check", "DND access not granted.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val preQuietSnap = capturePreQuietAudioSnapshot(current, nowMillis)
        val outcome = enableQuietRuleWithCurrentPolicy(current.ownedZenRuleId)
        if (outcome.userDisabledRule) {
            stateStore.updatePreferences { it.copy(dndUserDisabledRuleDetected = true, dndFunctionalVerified = false) }
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    ownedZenRuleId = outcome.ownedRuleId,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                )
            }
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true, userDisabledRule = true)
        }

        val expiresAt = durationMillis?.let { nowMillis + it }
        val nextMode = when {
            outcome.applied && outcome.verifiedActive -> EffectiveModeState.QUIET
            outcome.applied -> EffectiveModeState.LIMITED
            else -> EffectiveModeState.CHECK
        }
        if (nextMode == EffectiveModeState.QUIET) {
            stateStore.updatePreferences {
                it.copy(dndPreviouslyGranted = true, dndFunctionalVerified = true, dndUserDisabledRuleDetected = false)
            }
        }
        val isQuietLike = nextMode == EffectiveModeState.QUIET || nextMode == EffectiveModeState.LIMITED
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = "quiet",
                activeProfileName = "Quiet",
                ownedZenRuleId = outcome.ownedRuleId,
                manualOverrideExpiresAtMillis = expiresAt,
                manualOverrideDurationLabel = durationLabel,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "Quick Quiet ($durationLabel) · ${outcome.statusNote}",
                preQuietRingerModeLabel = if (isQuietLike) preQuietSnap.ringerModeLabel else null,
                preQuietRingVolumePercent = if (isQuietLike) preQuietSnap.volumePercent else null,
                preQuietVerifiedOutsideDnd = if (isQuietLike) preQuietSnap.verifiedOutsideDnd else false,
                lastKnownNormalVolumePercent = preQuietSnap.observedNormalVolumePercent ?: it.lastKnownNormalVolumePercent,
            )
        }
        if (expiresAt != null && nextMode == EffectiveModeState.QUIET) {
            scheduleInexactReconcile(expiresAt)
        } else {
            cancelScheduledReconcile()
        }
        recordOwnedZenSnapshot(outcome.ownedRuleId, nowMillis)
        appendLog("QUICK_QUIET", durationLabel, nextMode.label, updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(liveState = updated, requiresHealthCheck = nextMode == EffectiveModeState.CHECK)
    }

    suspend fun reconcileSchedulesAndOverride(
        nowMillis: Long = System.currentTimeMillis(),
    ): QuietieLiveState {
        // First reconcile revoked/disabled permissions so stale Quiet never persists across reboots
        val current = resolveAuthoritativeSurfaceState()
        val schedules = db.scheduleDao().getAllOnce().map { it.toDomain() }
        val manualSpec = if (current.effectiveMode == EffectiveModeState.QUIET) {
            ManualOverrideSpec(
                profileId = current.activeProfileId,
                targetState = current.effectiveMode,
                expiresAtEpochMillis = current.manualOverrideExpiresAtMillis,
            )
        } else {
            null
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val decision = ScheduleEvaluationEngine.resolveEffectiveMode(
            schedules = schedules,
            manualOverride = manualSpec,
            nowDayOfWeek = dayOfWeek,
            nowMinuteOfDay = minuteOfDay,
            nowEpochMillis = nowMillis,
        )

        val updated = if (decision.state == EffectiveModeState.QUIET && current.effectiveMode != EffectiveModeState.QUIET) {
            if (dndAdapter.isPolicyAccessGranted()) {
                val preQuietSnap = capturePreQuietAudioSnapshot(current, nowMillis)
                val out = enableQuietRuleWithCurrentPolicy(current.ownedZenRuleId)
                stateStore.updateState {
                    it.copy(
                        effectiveMode = when {
                            out.userDisabledRule -> EffectiveModeState.CHECK
                            out.applied && out.verifiedActive -> EffectiveModeState.QUIET
                            out.applied -> EffectiveModeState.LIMITED
                            else -> EffectiveModeState.CHECK
                        },
                        activeProfileId = decision.activeProfileId,
                        activeProfileName = "Quiet",
                        ownedZenRuleId = out.ownedRuleId,
                        manualOverrideExpiresAtMillis = if (decision.manualOverrideExpired) null else it.manualOverrideExpiresAtMillis,
                        manualOverrideDurationLabel = if (decision.manualOverrideExpired) null else it.manualOverrideDurationLabel,
                        lastStatusNote = "Reconciled (${decision.source}): ${out.statusNote}",
                        preQuietRingerModeLabel = if (out.applied) preQuietSnap.ringerModeLabel else null,
                        preQuietRingVolumePercent = if (out.applied) preQuietSnap.volumePercent else null,
                        preQuietVerifiedOutsideDnd = if (out.applied) preQuietSnap.verifiedOutsideDnd else false,
                        lastKnownNormalVolumePercent = preQuietSnap.observedNormalVolumePercent ?: it.lastKnownNormalVolumePercent,
                    )
                }
            } else {
                stateStore.updateState {
                    it.copy(
                        effectiveMode = EffectiveModeState.CHECK,
                        lastStatusNote = "Scheduled Quiet paused: Do Not Disturb access missing.",
                    )
                }
            }
        } else if (decision.state == EffectiveModeState.NORMAL && current.effectiveMode == EffectiveModeState.QUIET) {
            val out = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = out.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastStatusNote = if (decision.manualOverrideExpired) {
                        "Quick Quiet ended; returned to Normal."
                    } else {
                        "Schedule ended; returned to Normal."
                    },
                    preQuietRingerModeLabel = null,
                    preQuietRingVolumePercent = null,
                    preQuietVerifiedOutsideDnd = false,
                    lastQuietDisabledEpochMillis = nowMillis,
                )
            }
        } else {
            current
        }

        appendLog("RECONCILE", decision.source, updated.effectiveMode.label, updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return updated
    }

    /**
     * Synchronizes Quietie's UI, widgets, and Quick Settings Tile with live Android 15+ DND status
     * without falsely claiming Quiet when DND access is missing or Quietie's own rule was disabled.
     */
    suspend fun syncWithSystemDndState(nowMillis: Long = System.currentTimeMillis()): QuietieLiveState {
        val current = resolveAuthoritativeSurfaceState()
        val dndGranted = dndAdapter.isPolicyAccessGranted()
        if (!dndGranted) {
            return current
        }

        val inspection = dndAdapter.inspectOwnedRuleState(current.ownedZenRuleId)
        val systemDndActive = dndAdapter.isSystemDndActive()
        val filterLabel = dndAdapter.currentInterruptionFilterLabel()

        // Keep lastKnownNormalVolumePercent fresh whenever system DND is OFF
        if (!systemDndActive) {
            val hw = audioHapticAdapter.probeHardware()
            val liveNormalVol = maxOf(hw.ringVolumePercent, hw.notificationVolumePercent)
            if (hw.ringerModeLabel == "Normal" && liveNormalVol > 0 && liveNormalVol != current.lastKnownNormalVolumePercent) {
                stateStore.updateState { it.copy(lastKnownNormalVolumePercent = liveNormalVol) }
            }
        }

        // Case 1: Quietie's own rule was turned ON (e.g., via Android Modes) -> sync to QUIET
        if (inspection.isLiveActive && current.effectiveMode != EffectiveModeState.QUIET) {
            val preQuietSnap = capturePreQuietAudioSnapshot(current, nowMillis)
            val targetProfileId = if (current.activeProfileId == "normal") "quiet" else current.activeProfileId
            val targetProfileName = if (current.activeProfileName == "Normal") "Quiet" else current.activeProfileName
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.QUIET,
                    activeProfileId = targetProfileId,
                    activeProfileName = targetProfileName,
                    ownedZenRuleId = inspection.ownedRuleId,
                    lastStatusNote = "Synced with Quietie Android rule ($filterLabel).",
                    preQuietRingerModeLabel = preQuietSnap.ringerModeLabel,
                    preQuietRingVolumePercent = preQuietSnap.volumePercent,
                    preQuietVerifiedOutsideDnd = preQuietSnap.verifiedOutsideDnd,
                    lastKnownNormalVolumePercent = preQuietSnap.observedNormalVolumePercent ?: it.lastKnownNormalVolumePercent,
                )
            }
            appendLog("DND_SYNC", "Quietie Rule", "Quiet", "Quietie Android rule active ($filterLabel).", nowMillis)
            syncExternalSurfaces(updated)
            return updated
        }

        // Case 2: System DND turned OFF externally while Quietie thought Quiet was active
        if (!systemDndActive && current.effectiveMode == EffectiveModeState.QUIET) {
            dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastStatusNote = "Synced · Android Do Not Disturb turned off.",
                    preQuietRingerModeLabel = null,
                    preQuietRingVolumePercent = null,
                    preQuietVerifiedOutsideDnd = false,
                    lastQuietDisabledEpochMillis = nowMillis,
                )
            }
            cancelScheduledReconcile()
            appendLog("DND_SYNC", "System DND", "Normal", "Detected Android DND turned off externally.", nowMillis)
            syncExternalSurfaces(updated)
            return updated
        }

        // Case 3: Self-heal legacy or DND-poisoned unverified Silent/0% snapshot while Quiet is active
        if (current.effectiveMode == EffectiveModeState.QUIET &&
            (current.preQuietRingerModeLabel == null || (current.preQuietRingerModeLabel == "Silent" && !current.preQuietVerifiedOutsideDnd))
        ) {
            val healedVol = (current.lastKnownNormalVolumePercent?.takeIf { it > 0 } ?: 75).coerceAtLeast(60)
            val healed = stateStore.updateState {
                it.copy(
                    preQuietRingerModeLabel = "Normal",
                    preQuietRingVolumePercent = healedVol,
                    preQuietVerifiedOutsideDnd = false,
                )
            }
            appendLog(
                "AUDIO_HEAL",
                "Quiet Audio",
                "Restored",
                "Recovered pre-Quiet audio baseline from DND-zeroed snapshot (Normal/$healedVol%).",
                nowMillis,
            )
            return healed
        }

        return current
    }

    private fun capturePreQuietAudioSnapshot(
        current: QuietieLiveState,
        nowMillis: Long = System.currentTimeMillis(),
    ): PreQuietAudioSnapshot {
        val hw = audioHapticAdapter.probeHardware()
        return resolvePreQuietAudioSnapshot(
            current = current,
            hw = hw,
            systemDndAlreadyActive = dndAdapter.isSystemDndActive(),
            nowMillis = nowMillis,
        )
    }

    suspend fun refreshActiveDndPolicyIfQuiet() {
        val current = stateStore.readSnapshot()
        if (current.effectiveMode == EffectiveModeState.QUIET && dndAdapter.isPolicyAccessGranted()) {
            enableQuietRuleWithCurrentPolicy(current.ownedZenRuleId)
        }
    }

    private suspend fun enableQuietRuleWithCurrentPolicy(existingOwnedRuleId: String?): DndApplyOutcome {
        val quietProfile = runCatching { db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" } }.getOrNull()
        val contacts = runCatching { db.managedContactDao().getAllOnce().filter { !it.pausedByFreeCap } }.getOrDefault(emptyList())
        val allowAllCallers = quietProfile?.otherCallersPolicy == "SYSTEM_DEFAULT"
        val listenerEnabled = QuietieNotificationListenerService.isEnabledInSettings(appContext)
        // Android Telecom skips third-party CallScreeningService for saved contacts, so setting
        // allowAllCallers=true when CallScreeningRole is held caused saved contacts set to
        // Silent/Vibrate to ring with full system ringtone. Keep DND strict (PEOPLE_TYPE_NONE)
        // whenever Notification Listener is enabled so Quietie enforces per-contact
        // Ring/Vibrate/Silent cleanly without system ringtone leakage.
        val allowStarred = !listenerEnabled && contacts.any { it.behaviorName == "RING" }
        return dndAdapter.enableQuietRule(
            existingOwnedRuleId = existingOwnedRuleId,
            allowStarredCallers = allowStarred,
            allowAllCallers = allowAllCallers,
            respectUserDisabledRule = true,
        )
    }

    private suspend fun recordOwnedZenSnapshot(ruleId: String?, nowMillis: Long) {
        if (ruleId == null) return
        db.ownedSettingChangeDao().upsert(
            OwnedSettingChangeEntity.fromDomain(
                OwnedSettingSnapshot(
                    id = "zen_$ruleId",
                    settingType = OwnedSettingType.ZEN_RULE,
                    targetKey = ruleId,
                    displayLabel = "Quietie AutomaticZenRule",
                    originalValue = null,
                    lastQuietieWrittenValue = "ENABLED",
                    active = true,
                    updatedAtMillis = nowMillis,
                ),
            ),
        )
    }

    suspend fun buildRestorePlan(): List<RestorePlanItem> {
        val activeSnapshots = db.ownedSettingChangeDao().getActiveOnce().map { it.toDomain() }
        val currentMap = mutableMapOf<String, String?>()
        activeSnapshots.forEach { snap ->
            currentMap[snap.targetKey] = when (snap.settingType) {
                OwnedSettingType.ZEN_RULE ->
                    if (dndAdapter.hasOwnedRuleRegistered(snap.targetKey)) "ENABLED" else null
                OwnedSettingType.CONTACT_RINGTONE ->
                    appsContactsAdapter.readContactCustomRingtone(snap.targetKey)
            }
        }
        return RestoreSafetyEngine.buildPlan(activeSnapshots, currentMap)
    }

    suspend fun executeRestoreOriginalSettings(
        nowMillis: Long = System.currentTimeMillis(),
    ): RestoreExecutionSummary {
        val current = stateStore.readSnapshot()
        val plan = buildRestorePlan()
        var removedZen = 0
        var revertedContacts = 0
        var skippedExternal = 0

        plan.forEach { item ->
            when (item.decision) {
                RestoreDecision.REMOVE_OWNED_RULE -> {
                    val out = dndAdapter.removeOwnedRule(item.snapshot.targetKey)
                    if (out.applied) removedZen++
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.REVERT_TO_ORIGINAL -> {
                    if (appsContactsAdapter.revertContactCustomRingtone(item.snapshot.targetKey, item.snapshot.originalValue)) {
                        revertedContacts++
                    }
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.ALREADY_ORIGINAL -> {
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.SKIP_EXTERNAL_EDIT -> {
                    skippedExternal++
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
            }
        }

        if (!current.ownedZenRuleId.isNullOrBlank() && plan.none { it.snapshot.targetKey == current.ownedZenRuleId }) {
            val out = dndAdapter.removeOwnedRule(current.ownedZenRuleId)
            if (out.applied) removedZen++
        }

        cancelScheduledReconcile()
        stateStore.updatePreferences {
            it.copy(dndFunctionalVerified = false, dndUserDisabledRuleDetected = false)
        }
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = EffectiveModeState.NORMAL,
                activeProfileId = "normal",
                activeProfileName = "Normal",
                ownedZenRuleId = null,
                manualOverrideExpiresAtMillis = null,
                manualOverrideDurationLabel = null,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "Restored to Normal (Zen removed: $removedZen, contacts reverted: $revertedContacts, external preserved: $skippedExternal).",
                preQuietRingerModeLabel = null,
                preQuietRingVolumePercent = null,
                preQuietVerifiedOutsideDnd = false,
                lastQuietDisabledEpochMillis = nowMillis,
            )
        }
        appendLog("RESTORE", "Restore Settings", "Normal", updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return RestoreExecutionSummary(
            removedZenRules = removedZen,
            revertedContacts = revertedContacts,
            skippedExternalEdits = skippedExternal,
            note = updated.lastStatusNote,
        )
    }

    suspend fun appendLog(
        category: String,
        targetLabel: String,
        statusBadge: String,
        summary: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        runCatching {
            val dao = db.activityLogDao()
            dao.insert(
                PocActivityLogEntity(
                    timestampMillis = timestampMillis,
                    category = category,
                    targetLabel = targetLabel,
                    statusBadge = statusBadge,
                    summary = summary,
                ),
            )
            dao.trimToRetentionLimit()
        }
    }

    suspend fun clearActivityLog() {
        runCatching { db.activityLogDao().clearAll() }
    }

    fun syncExternalSurfaces(
        state: QuietieLiveState,
        customProfileId: String? = null,
        customProfileName: String? = null,
    ) {
        QuietieMiniWidgetProvider.refreshAll(appContext, state)
        QuietieClassicWidgetProvider.refreshAll(appContext, state)
        QuietieProfilesWidgetProvider.refreshAll(appContext, state, customProfileId, customProfileName)
        QuietieQuickSettingsTileService.requestSync(appContext)
    }

    private fun scheduleInexactReconcile(triggerAtMillis: Long) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pi = reconcilePendingIntent()
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        }
    }

    private fun cancelScheduledReconcile() {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        runCatching { alarmManager.cancel(reconcilePendingIntent()) }
    }

    private fun reconcilePendingIntent(): PendingIntent {
        val intent = Intent(appContext, QuietieBootAndScheduleReceiver::class.java).apply {
            action = QuietieBootAndScheduleReceiver.ACTION_SCHEDULE_RECONCILE
        }
        return PendingIntent.getBroadcast(
            appContext,
            9021,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
