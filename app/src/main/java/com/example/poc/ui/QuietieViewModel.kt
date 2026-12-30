package com.example.poc.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.poc.data.ConflictDecisionEntity
import com.example.poc.data.CustomAudioAssetEntity
import com.example.poc.data.ManagedAppEntity
import com.example.poc.data.ManagedContactEntity
import com.example.poc.data.PocScheduleEntity
import com.example.poc.data.ProfileEntity
import com.example.poc.data.QuietieLiveState
import com.example.poc.data.QuietieStateStore
import com.example.poc.data.QuietieUserPreferences
import com.example.BuildConfig
import com.example.poc.domain.AuthorAccessGuard
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.EntitlementEvaluation
import com.example.poc.domain.EntitlementStatus
import com.example.poc.domain.FreeTierCapEngine
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.domain.PocCapabilityItem
import com.example.poc.domain.ProfileCrudValidator
import com.example.poc.domain.ProfileValidationResult
import com.example.poc.domain.QuietieEntitlementEngine
import com.example.poc.domain.RestorePlanItem
import com.example.poc.domain.ScheduleEvaluationEngine
import com.example.poc.domain.ScheduleSpec
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionFlowSimulation
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionIntentRoute
import com.example.poc.permission.PermissionRouteKind
import com.example.poc.permission.PermissionState
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import com.example.poc.platform.AudioHapticPocAdapter
import com.example.poc.platform.DeviceEnvironmentSnapshot
import com.example.poc.platform.PlaybackPreviewResult
import com.example.poc.platform.QuietieNotificationListenerService
import com.example.poc.platform.QuietiePocCoordinator
import com.example.poc.platform.QuietieWidgetLocale
import com.example.stagea.AlertBehavior
import com.example.stagea.EntitlementPreviewMode
import com.example.stagea.InstalledAppIconCache
import com.example.stagea.OtherRulePolicy
import com.example.stagea.PreviewActivityRecord
import com.example.stagea.PreviewAppRule
import com.example.stagea.PreviewEffectiveState
import com.example.stagea.PreviewPersonRule
import com.example.stagea.PreviewProfile
import com.example.stagea.PreviewSchedule
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietiePreviewFixtures
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.ZenPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Production Stage C AndroidViewModel unifying Room v2 persistence, DataStore preferences,
 * Entitlement & 14-day Trial evaluation, Original DSP Audio + SAF Import, DND/Widget/Tile sync.
 */
class QuietieViewModel(application: Application) : AndroidViewModel(application) {

    val coordinator = QuietiePocCoordinator(application.applicationContext)
    private val db = coordinator.db

    val liveState: StateFlow<QuietieLiveState> = coordinator.stateStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuietieLiveState())

    val userPrefs: StateFlow<QuietieUserPreferences> = coordinator.stateStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuietieUserPreferences())

    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    private val _pendingRemovedAppIds = MutableStateFlow<Set<String>>(emptySet())
    private val _pendingRemovedPersonIds = MutableStateFlow<Set<String>>(emptySet())

    val apps: StateFlow<List<PreviewAppRule>> = combine(
        db.managedAppDao().observeAll().onEach { rows ->
            val currentIds = rows.asSequence().map { it.packageName }.toSet()
            _pendingRemovedAppIds.update { pending ->
                if (pending.isEmpty()) pending else pending.intersect(currentIds)
            }
        },
        _pendingRemovedAppIds,
    ) { rows, removedIds ->
        rows.asSequence()
            .filterNot { it.packageName in removedIds }
            .map { it.toUiModel() }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val people: StateFlow<List<PreviewPersonRule>> = combine(
        db.managedContactDao().observeAll().onEach { rows ->
            val currentIds = rows.asSequence().map { it.contactId }.toSet()
            _pendingRemovedPersonIds.update { pending ->
                if (pending.isEmpty()) pending else pending.intersect(currentIds)
            }
        },
        _pendingRemovedPersonIds,
    ) { rows, removedIds ->
        rows.asSequence()
            .filterNot { it.contactId in removedIds }
            .map { it.toUiModel() }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val profiles: StateFlow<List<PreviewProfile>> = db.profileDao().observeAll()
        .map { rows -> rows.map { it.toUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuietiePreviewFixtures.initialProfiles)

    val schedules: StateFlow<List<PreviewSchedule>> = db.scheduleDao().observeAll()
        .map { rows -> rows.map { it.toUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val customAudioAssets: StateFlow<List<CustomAudioAssetEntity>> = db.customAudioAssetDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentActivity: StateFlow<List<PreviewActivityRecord>> = db.activityLogDao().observeRecent()
        .map { rows ->
            val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
            rows.map { row ->
                PreviewActivityRecord(
                    id = row.id.toString(),
                    time = "${fmt.format(Date(row.timestampMillis))} · ${row.category}",
                    summary = "${row.targetLabel}: ${row.summary}",
                    status = row.statusBadge,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _envSnapshot = MutableStateFlow(coordinator.capabilityProbe.snapshotEnvironment())
    val envSnapshot: StateFlow<DeviceEnvironmentSnapshot> = _envSnapshot.asStateFlow()

    private val _capabilities = MutableStateFlow(coordinator.capabilityProbe.buildCapabilityReport(_envSnapshot.value))
    val capabilities: StateFlow<List<PocCapabilityItem>> = _capabilities.asStateFlow()

    private val _discoveredLauncherApps = MutableStateFlow<List<PreviewAppRule>>(emptyList())
    val discoveredLauncherApps: StateFlow<List<PreviewAppRule>> = _discoveredLauncherApps.asStateFlow()

    private val _restorePlan = MutableStateFlow<List<RestorePlanItem>>(emptyList())
    val restorePlan: StateFlow<List<RestorePlanItem>> = _restorePlan.asStateFlow()

    private val _restoreResultNote = MutableStateFlow<String?>(null)
    val restoreResultNote: StateFlow<String?> = _restoreResultNote.asStateFlow()

    private val _otherAppsPolicy = MutableStateFlow(OtherRulePolicy.SYSTEM_DEFAULT)
    val otherAppsPolicy: StateFlow<OtherRulePolicy> = _otherAppsPolicy.asStateFlow()

    private val _otherCallersPolicy = MutableStateFlow(OtherRulePolicy.SILENT)
    val otherCallersPolicy: StateFlow<OtherRulePolicy> = _otherCallersPolicy.asStateFlow()

    private val _pendingDndAction = MutableStateFlow<PendingDndAction?>(null)
    val pendingDndAction: StateFlow<PendingDndAction?> = _pendingDndAction.asStateFlow()

    val oemFamily: DeviceOemFamily = DeviceCompatibilityAdvisor.detectOemFamily()

    private val _requestingPermission = MutableStateFlow<ManagedPermission?>(null)
    val requestingPermission: StateFlow<ManagedPermission?> = _requestingPermission.asStateFlow()

    private val _verifyingPermission = MutableStateFlow<ManagedPermission?>(null)
    val verifyingPermission: StateFlow<ManagedPermission?> = _verifyingPermission.asStateFlow()

    private val _permissionGateReport = MutableStateFlow(
        PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = _envSnapshot.value.dndGranted,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                listenerGranted = _envSnapshot.value.listenerEnabledInSettings,
                listenerConnected = _envSnapshot.value.listenerBoundLive,
                callScreeningRoleHeld = _envSnapshot.value.callScreeningRoleHeld,
                usageAccessGranted = _envSnapshot.value.usageAccessGranted,
            ),
        ),
    )
    val permissionGateReport: StateFlow<PermissionGateReport> = _permissionGateReport.asStateFlow()

    private val _functionalCheckResult = MutableStateFlow<FunctionalCheckResult?>(null)
    val functionalCheckResult: StateFlow<FunctionalCheckResult?> = _functionalCheckResult.asStateFlow()

    private val _dndRecoveryNeeded = MutableStateFlow(false)
    val dndRecoveryNeeded: StateFlow<Boolean> = _dndRecoveryNeeded.asStateFlow()

    private val _revokedAlertPending = MutableStateFlow(false)
    val revokedAlertPending: StateFlow<Boolean> = _revokedAlertPending.asStateFlow()

    private val _permissionSimulation = MutableStateFlow(PermissionFlowSimulation.Inactive)
    val permissionSimulation: StateFlow<PermissionFlowSimulation> = _permissionSimulation.asStateFlow()

    private val _resolvedRoutes = MutableStateFlow<Map<ManagedPermission, PermissionIntentRoute>>(emptyMap())
    val resolvedRoutes: StateFlow<Map<ManagedPermission, PermissionIntentRoute>> = _resolvedRoutes.asStateFlow()

    private val _dndSettingsLaunchFailed = MutableStateFlow(false)
    private val _dndSyncDelayed = MutableStateFlow(false)
    private val _callScreeningRetryCount = MutableStateFlow(0)
    private val _callScreeningLaunchFailed = MutableStateFlow(false)

    private var revokedNoticeAlreadyShown = false
    private var resumeVerificationJob: Job? = null
    private var externalDndSyncJob: Job? = null
    private var autoHealAttemptedThisSession = false

    init {
        viewModelScope.launch(Dispatchers.IO) {
            seedBuiltInDataIfFirstLaunch()
            val initPrefs = coordinator.stateStore.readPreferences()
            QuietieWidgetLocale.saveLanguageCode(getApplication(), initPrefs.languageCode)
            QuietieWidgetLocale.saveThemeModeName(getApplication(), initPrefs.themeModeName)
            _prefsLoaded.value = true
            restorePersistedPermissionHandoff()
            loadLauncherApps()
            coordinator.reconcileSchedulesAndOverride()
            coordinator.syncWithSystemDndState()
            coordinator.refreshActiveDndPolicyIfQuiet()
            coordinator.syncExternalSurfaces(coordinator.stateStore.readSnapshot())
            refreshProbesInternal()
            coordinator.audioHapticAdapter.warmUpUiCues()
            autoHealStaleRuleOnUnsupportedOemIfNeeded()
        }
        viewModelScope.launch(Dispatchers.IO) {
            QuietieNotificationListenerService.isConnected.collect {
                refreshProbesInternal()
            }
        }
    }

    /**
     * On OEMs without Android 15's per-rule Zen settings screen (e.g. OPPO ColorOS),
     * a stale disabled rule left from an earlier build or OS pause cannot be toggled in Settings.
     * When DND access is already granted, silently repair and verify Quietie's own rule once so
     * Home settles cleanly into Normal without a false warning ring.
     */
    private suspend fun autoHealStaleRuleOnUnsupportedOemIfNeeded(): Boolean {
        if (autoHealAttemptedThisSession) return false
        val dndGranted = coordinator.dndAdapter.isPolicyAccessGranted()
        val report = _permissionGateReport.value
        if (!dndGranted || !report.dndUserDisabledDetected) return false
        val currentRuleId = coordinator.stateStore.readSnapshot().ownedZenRuleId
        if (coordinator.intentRouter.supportsDirectZenRuleSettings(currentRuleId)) return false

        autoHealAttemptedThisSession = true
        val keepQuiet = liveState.value.effectiveMode == EffectiveModeState.QUIET
        val repaired = coordinator.repairAndVerifyDndRule(keepQuietActive = keepQuiet)
        _functionalCheckResult.value = repaired
        refreshProbesInternal(dndFunctionalFailed = !repaired.passed && !repaired.userDisabledRule)
        return repaired.passed
    }

    fun supportsDirectZenRuleSettings(): Boolean {
        val currentRuleId = liveState.value.ownedZenRuleId
        return coordinator.intentRouter.supportsDirectZenRuleSettings(currentRuleId)
    }

    /**
     * Explicit 1-tap in-app repair for a paused/stale Quietie AutomaticZenRule.
     * Never loops the user back to an already-granted DND Access list.
     */
    fun repairAndVerifyDndRule(
        activateQuietAfterRepair: Boolean = false,
        onCompleted: (Boolean, String) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            _verifyingPermission.value = ManagedPermission.DND_CORE
            _dndRecoveryNeeded.value = false
            withContext(Dispatchers.IO) { refreshProbesInternal() }
            delay(260L)
            val result = withContext(Dispatchers.IO) {
                coordinator.repairAndVerifyDndRule(keepQuietActive = activateQuietAfterRepair)
            }
            _functionalCheckResult.value = result
            _verifyingPermission.value = null
            if (result.passed) {
                revokedNoticeAlreadyShown = false
                _revokedAlertPending.value = false
                _dndRecoveryNeeded.value = false
            }
            withContext(Dispatchers.IO) {
                refreshProbesInternal(dndFunctionalFailed = !result.passed && !result.userDisabledRule)
            }
            onCompleted(result.passed, result.detail)
        }
    }

    private suspend fun restorePersistedPermissionHandoff() {
        val prefs = coordinator.stateStore.readPreferences()
        val now = System.currentTimeMillis()
        if (prefs.awaitingPermissionName != null &&
            DndReturnHandoffCodec.isWithinTtl(prefs.awaitingPermissionSinceMillis, now)
        ) {
            val restored = runCatching { ManagedPermission.valueOf(prefs.awaitingPermissionName) }.getOrNull()
            if (restored != null && _requestingPermission.value == null) {
                _requestingPermission.value = restored
            }
        } else if (prefs.awaitingPermissionName != null) {
            coordinator.stateStore.updatePreferences {
                it.copy(awaitingPermissionName = null, awaitingPermissionSinceMillis = 0L)
            }
        }

        val restoredAction = DndReturnHandoffCodec.decode(prefs.pendingDndActionEncoded)
        if (restoredAction != null && _pendingDndAction.value == null) {
            if (DndReturnHandoffCodec.isWithinTtl(prefs.awaitingPermissionSinceMillis, now) ||
                prefs.awaitingPermissionSinceMillis == 0L
            ) {
                _pendingDndAction.value = restoredAction
            } else {
                coordinator.stateStore.updatePreferences { it.copy(pendingDndActionEncoded = null) }
            }
        }
    }

    private suspend fun seedBuiltInDataIfFirstLaunch() {
        // Strictly seed ONLY Normal (read-only) and Quiet — zero pre-seeded Work/Sleep/Focus!
        if (db.profileDao().getAllOnce().isEmpty()) {
            db.profileDao().upsertAll(
                listOf(
                    ProfileEntity(
                        id = "normal",
                        name = "Normal",
                        isBuiltIn = true,
                        isReadOnly = true,
                        subtitle = "Phone defaults · Never altered",
                        otherAppsPolicy = OtherRulePolicy.SYSTEM_DEFAULT.name,
                        otherCallersPolicy = OtherRulePolicy.SYSTEM_DEFAULT.name,
                        revision = 1,
                        sortOrder = 0,
                    ),
                    ProfileEntity(
                        id = "quiet",
                        name = "Quiet",
                        isBuiltIn = true,
                        isReadOnly = false,
                        subtitle = "Keep what matters",
                        otherAppsPolicy = OtherRulePolicy.SYSTEM_DEFAULT.name,
                        otherCallersPolicy = OtherRulePolicy.SILENT.name,
                        revision = 1,
                        sortOrder = 1,
                    ),
                ),
            )
        }

        val currentPrefs = coordinator.stateStore.readPreferences()
        if (!currentPrefs.initialSeedDone) {
            if (db.managedAppDao().getAllOnce().isEmpty()) {
                db.managedAppDao().upsertAll(
                    QuietiePreviewFixtures.initialApps.mapIndexed { idx, app ->
                        app.toEntity(sortOrder = idx)
                    },
                )
            }
            coordinator.stateStore.updatePreferences { it.copy(initialSeedDone = true) }
        }

        // Clean up any legacy pre-seeded dummy contacts so only real user-picked contacts appear
        val legacyDummyContactIds = setOf("emma", "liam", "sophia", "noah", "mum", "peter", "dad", "alex", "sarah")
        val existingContacts = db.managedContactDao().getAllOnce()
        existingContacts
            .filter { it.contactId in legacyDummyContactIds }
            .forEach { dummy -> db.managedContactDao().deleteById(dummy.contactId) }

        db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" }?.let { quiet ->
            _otherAppsPolicy.value = runCatching { OtherRulePolicy.valueOf(quiet.otherAppsPolicy) }
                .getOrDefault(OtherRulePolicy.SYSTEM_DEFAULT)
            _otherCallersPolicy.value = runCatching { OtherRulePolicy.valueOf(quiet.otherCallersPolicy) }
                .getOrDefault(OtherRulePolicy.SILENT)
        }
    }

    private fun loadLauncherApps() {
        val installed = coordinator.appsContactsAdapter.queryLauncherApps()
        val iconPairs = installed.map { it.packageName to it.resolveInfo }
        InstalledAppIconCache.registerLauncherApps(iconPairs)
        _discoveredLauncherApps.value = installed.take(60).map { app ->
            PreviewAppRule(
                id = app.packageName,
                name = app.label,
                monogram = app.label.firstOrNull()?.uppercase() ?: "A",
                tint = ZenPrimary,
                behavior = AlertBehavior.DEFAULT,
                soundName = "System Default",
                hapticName = "Double Tap",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            InstalledAppIconCache.preload(getApplication(), iconPairs)
        }
    }

    fun refreshProbes() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshProbesInternal()
        }
    }

    private fun setPendingDndAction(action: PendingDndAction?) {
        _pendingDndAction.value = action
        val encoded = DndReturnHandoffCodec.encode(action)
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(pendingDndActionEncoded = encoded)
            }
        }
    }

    fun clearPendingDndAction() {
        _pendingDndAction.value = null
        _requestingPermission.value = null
        _dndRecoveryNeeded.value = false
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    awaitingPermissionName = null,
                    awaitingPermissionSinceMillis = 0L,
                    pendingDndActionEncoded = null,
                )
            }
        }
    }

    fun dismissRevokedAlert() {
        revokedNoticeAlreadyShown = true
        _revokedAlertPending.value = false
    }

    fun clearFunctionalCheckResult() {
        _functionalCheckResult.value = null
    }

    fun cancelPendingPermissionVerification() {
        resumeVerificationJob?.cancel()
        _requestingPermission.value = null
        _verifyingPermission.value = null
        _dndRecoveryNeeded.value = false
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(awaitingPermissionName = null, awaitingPermissionSinceMillis = 0L)
            }
            refreshProbesInternal()
        }
    }

    /**
     * Marks a permission as REQUESTING (persisted across ColorOS/Android process death)
     * and resolves the shortest supported Android 15+ route.
     */
    fun preparePermissionRoute(permission: ManagedPermission): PermissionIntentRoute {
        _requestingPermission.value = permission
        _dndRecoveryNeeded.value = false
        if (permission == ManagedPermission.DND_CORE) {
            _dndSettingsLaunchFailed.value = false
            _dndSyncDelayed.value = false
        } else if (permission == ManagedPermission.CALL_SCREENING) {
            _callScreeningLaunchFailed.value = false
        }
        val now = System.currentTimeMillis()
        val realRoute = when (permission) {
            ManagedPermission.DND_CORE -> coordinator.intentRouter.resolveDndAccessRoute()
            ManagedPermission.NOTIFICATION_LISTENER -> coordinator.intentRouter.resolveNotificationListenerRoute()
            ManagedPermission.CALL_SCREENING -> coordinator.intentRouter.resolveCallScreeningRoleRoute()
            ManagedPermission.USAGE_ACCESS -> coordinator.intentRouter.resolveUsageAccessRoute()
            ManagedPermission.POST_NOTIFICATIONS -> PermissionIntentRoute(
                intent = null,
                destinationLabel = "Runtime prompt",
                isDirectAppDestination = true,
                isAvailable = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.NATIVE_DIALOG,
            )
        }
        val route = _permissionSimulation.value.overrideRoute(
            permission = permission,
            realRoute = realRoute,
            debugTestingEnabled = isAuthorTestingAvailable(),
        )
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    awaitingPermissionName = permission.name,
                    awaitingPermissionSinceMillis = now,
                )
            }
            refreshProbesInternal()
        }
        return route
    }

    /**
     * Records a Settings/Role intent launch failure so the UI transitions cleanly into manual recovery
     * instead of staying stuck in REQUESTING.
     */
    fun markPermissionLaunchFailed(permission: ManagedPermission) {
        resumeVerificationJob?.cancel()
        _requestingPermission.value = null
        _verifyingPermission.value = null
        if (permission == ManagedPermission.DND_CORE) {
            _dndSettingsLaunchFailed.value = true
            _dndRecoveryNeeded.value = true
        } else if (permission == ManagedPermission.CALL_SCREENING) {
            _callScreeningLaunchFailed.value = true
            _callScreeningRetryCount.value += 1
        }
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { prefs ->
                prefs.copy(
                    awaitingPermissionName = null,
                    awaitingPermissionSinceMillis = 0L,
                    dndRetryCount = if (permission == ManagedPermission.DND_CORE) prefs.dndRetryCount + 1 else prefs.dndRetryCount,
                )
            }
            refreshProbesInternal()
        }
    }

    /**
     * Handles return from the native Android ROLE_CALL_SCREENING dialog with bounded propagation polling.
     */
    fun onCallScreeningActivityResult() {
        resumeVerificationJob?.cancel()
        resumeVerificationJob = viewModelScope.launch {
            _requestingPermission.value = null
            _verifyingPermission.value = ManagedPermission.CALL_SCREENING
            withContext(Dispatchers.IO) {
                coordinator.stateStore.updatePreferences {
                    it.copy(awaitingPermissionName = null, awaitingPermissionSinceMillis = 0L)
                }
                refreshProbesInternal()
            }
            val held = withContext(Dispatchers.IO) {
                DndReturnHandoffCodec.pollUntilGranted(
                    maxAttempts = 4,
                    retryDelayMs = 220L,
                ) {
                    coordinator.appsContactsAdapter.isCallScreeningRoleHeld()
                }
            }
            _verifyingPermission.value = null
            if (held) {
                _callScreeningRetryCount.value = 0
                _callScreeningLaunchFailed.value = false
            } else {
                _callScreeningRetryCount.value += 1
            }
            withContext(Dispatchers.IO) {
                refreshProbesInternal()
            }
        }
    }

    /**
     * Debug-only: applies an isolated in-memory permission scenario for QA testing.
     * Strictly no-op in release builds.
     */
    fun applyPermissionSimulation(simulation: PermissionFlowSimulation) {
        if (!isAuthorTestingAvailable()) return
        _permissionSimulation.value = simulation
        if (simulation.simulateDelayedSync) {
            _verifyingPermission.value = ManagedPermission.DND_CORE
            _dndSyncDelayed.value = true
        } else {
            _verifyingPermission.value = null
            _dndSyncDelayed.value = false
        }
        _dndSettingsLaunchFailed.value = simulation.forceSettingsLaunchFailure
        viewModelScope.launch(Dispatchers.IO) { refreshProbesInternal() }
    }

    fun resetPermissionSimulation() {
        _permissionSimulation.value = PermissionFlowSimulation.Inactive
        _verifyingPermission.value = null
        _dndSyncDelayed.value = false
        _dndSettingsLaunchFailed.value = false
        _callScreeningLaunchFailed.value = false
        viewModelScope.launch(Dispatchers.IO) { refreshProbesInternal() }
    }

    fun simulateExitAndResumeOnboarding(targetStage: OnboardingStage) {
        if (!isAuthorTestingAvailable()) return
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingLanguageChosen = true,
                    onboardingCompleted = false,
                    onboardingPaused = false,
                    onboardingStageName = targetStage.name,
                )
            }
            refreshProbesInternal()
        }
    }

    fun resolveQuietieRuleSettingsRoute(): PermissionIntentRoute {
        _requestingPermission.value = ManagedPermission.DND_CORE
        val now = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    awaitingPermissionName = ManagedPermission.DND_CORE.name,
                    awaitingPermissionSinceMillis = now,
                )
            }
            refreshProbesInternal()
        }
        return coordinator.intentRouter.resolveQuietieZenRuleRoute(liveState.value.ownedZenRuleId)
    }

    fun setOnboardingLanguageChosen(chosen: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(onboardingLanguageChosen = chosen)
            }
        }
    }

    /**
     * Persisted OnboardingStateMachine transitions (survives process death & reboot).
     */
    fun setOnboardingStage(stage: OnboardingStage) {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingStageName = stage.name,
                    onboardingCompleted = stage == OnboardingStage.COMPLETED,
                    onboardingPaused = false,
                )
            }
        }
    }

    fun pauseOnboardingToLimitedHome() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingCompleted = false,
                    onboardingPaused = true,
                )
            }
        }
    }

    fun resumeOnboardingFromFirstIncomplete() {
        viewModelScope.launch(Dispatchers.IO) {
            val report = coordinator.evaluatePermissionGate()
            _permissionGateReport.value = report
            val savedStage = runCatching {
                OnboardingStage.valueOf(coordinator.stateStore.readPreferences().onboardingStageName)
            }.getOrDefault(OnboardingStage.WELCOME)
            val resumeTarget = if (!report.isCoreQuietReady && savedStage.stageNumber >= OnboardingStage.ENABLE_CORE_DND.stageNumber) {
                OnboardingStage.ENABLE_CORE_DND
            } else if (savedStage == OnboardingStage.COMPLETED) {
                OnboardingStage.ENABLE_CORE_DND
            } else {
                savedStage
            }
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingCompleted = false,
                    onboardingPaused = false,
                    onboardingStageName = resumeTarget.name,
                )
            }
        }
    }

    fun completeOnboardingKeepNormal() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingLanguageChosen = true,
                    onboardingCompleted = true,
                    onboardingStageName = OnboardingStage.COMPLETED.name,
                    onboardingPaused = false,
                )
            }
            // V1.2 Section 11: Keep initial operating state as Normal until user explicitly activates Quiet
            val current = coordinator.stateStore.readSnapshot()
            if (current.effectiveMode != EffectiveModeState.QUIET) {
                val updated = coordinator.stateStore.updateState {
                    it.copy(
                        effectiveMode = EffectiveModeState.NORMAL,
                        activeProfileId = "normal",
                        activeProfileName = "Normal",
                        lastStatusNote = if (coordinator.dndAdapter.isPolicyAccessGranted()) {
                            "Ready in Normal. Tap Quiet whenever you need focus."
                        } else {
                            "Setup paused · Allow Do Not Disturb when ready."
                        },
                    )
                }
                coordinator.syncExternalSurfaces(updated)
            }
            refreshProbesInternal()
        }
    }

    fun restartOnboardingFlow() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    onboardingLanguageChosen = false,
                    onboardingCompleted = false,
                    onboardingPaused = false,
                    onboardingStageName = OnboardingStage.WELCOME.name,
                )
            }
            refreshProbesInternal()
        }
    }

    fun runSafeDndCheck() {
        viewModelScope.launch {
            _verifyingPermission.value = ManagedPermission.DND_CORE
            withContext(Dispatchers.IO) { refreshProbesInternal() }
            delay(320L)
            val keepQuiet = liveState.value.effectiveMode == EffectiveModeState.QUIET
            val result = withContext(Dispatchers.IO) {
                coordinator.verifyDndFunctionally(keepQuietActive = keepQuiet)
            }
            _functionalCheckResult.value = result
            _verifyingPermission.value = null
            withContext(Dispatchers.IO) {
                refreshProbesInternal(dndFunctionalFailed = !result.passed && !result.userDisabledRule)
            }
        }
    }

    fun runLocalListenerSelfTest() {
        viewModelScope.launch {
            _verifyingPermission.value = ManagedPermission.NOTIFICATION_LISTENER
            withContext(Dispatchers.IO) { refreshProbesInternal() }
            val result = withContext(Dispatchers.IO) {
                coordinator.verificationEngine.runLocalListenerSelfTest()
            }
            _functionalCheckResult.value = result
            _verifyingPermission.value = null
            withContext(Dispatchers.IO) { refreshProbesInternal() }
        }
    }

    fun reconnectNotificationListener() {
        viewModelScope.launch(Dispatchers.IO) {
            QuietieNotificationListenerService.requestRebindManually(getApplication())
            delay(350L)
            refreshProbesInternal()
        }
    }

    /**
     * Automatically verifies authoritative Android OS permission and functional readiness
     * whenever the user returns from Android Settings (V1.2 Section 8).
     * Persists handoff across OEM process recreation, polls briefly for ColorOS propagation delay,
     * and never leaves a stale permission prompt open after DND is granted.
     */
    fun onAppResumed(
        onDndGrantCompleted: () -> Unit = {},
        onDndRecoveryNeeded: () -> Unit = {},
    ) {
        resumeVerificationJob?.cancel()
        resumeVerificationJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val persistedPrefs = withContext(Dispatchers.IO) { coordinator.stateStore.readPreferences() }
            val persistedReturn = if (persistedPrefs.awaitingPermissionName != null &&
                DndReturnHandoffCodec.isWithinTtl(persistedPrefs.awaitingPermissionSinceMillis, now)
            ) {
                runCatching { ManagedPermission.valueOf(persistedPrefs.awaitingPermissionName) }.getOrNull()
            } else {
                null
            }
            val returnedFrom = _requestingPermission.value ?: persistedReturn
            val restoredPending = _pendingDndAction.value
                ?: DndReturnHandoffCodec.decode(persistedPrefs.pendingDndActionEncoded)
            if (restoredPending != null && _pendingDndAction.value == null) {
                _pendingDndAction.value = restoredPending
            }

            if (returnedFrom != null) {
                _requestingPermission.value = null
                _verifyingPermission.value = returnedFrom
                withContext(Dispatchers.IO) {
                    coordinator.stateStore.updatePreferences {
                        it.copy(awaitingPermissionName = null, awaitingPermissionSinceMillis = 0L)
                    }
                    refreshProbesInternal()
                }
            }

            if (returnedFrom == ManagedPermission.DND_CORE) {
                // Bounded OEM-resilient retry poll (~1.25s max) for slow OS state propagation.
                var pollAttempt = 0
                val dndGranted = withContext(Dispatchers.IO) {
                    DndReturnHandoffCodec.pollUntilGranted(
                        maxAttempts = 5,
                        retryDelayMs = 250L,
                    ) {
                        pollAttempt += 1
                        if (pollAttempt >= 2 && !_dndSyncDelayed.value) {
                            _dndSyncDelayed.value = true
                            refreshProbesInternal()
                        }
                        coordinator.syncWithSystemDndState()
                        coordinator.dndAdapter.isPolicyAccessGranted()
                    }
                }
                _dndSyncDelayed.value = false

                if (!dndGranted) {
                    _verifyingPermission.value = null
                    _dndRecoveryNeeded.value = true
                    withContext(Dispatchers.IO) {
                        coordinator.stateStore.updatePreferences {
                            it.copy(dndRetryCount = it.dndRetryCount + 1)
                        }
                        refreshProbesInternal()
                    }
                    onDndRecoveryNeeded()
                    return@launch
                }

                completeDndVerificationAndPendingAction(
                    pending = _pendingDndAction.value,
                    onDndGrantCompleted = onDndGrantCompleted,
                    onDndRecoveryNeeded = onDndRecoveryNeeded,
                )
                return@launch
            }

            if (returnedFrom == ManagedPermission.NOTIFICATION_LISTENER) {
                // Wait briefly for Android to bind the NotificationListenerService after grant.
                withContext(Dispatchers.IO) {
                    DndReturnHandoffCodec.pollUntilGranted(
                        maxAttempts = 4,
                        retryDelayMs = 250L,
                    ) {
                        val granted = QuietieNotificationListenerService.isEnabledInSettings(getApplication())
                        if (granted) {
                            QuietieNotificationListenerService.requestRebindIfNeeded(getApplication())
                        }
                        granted && QuietieNotificationListenerService.isConnected.value
                    }
                }
            } else if (returnedFrom != null) {
                delay(320L)
            }
            val dndGranted = withContext(Dispatchers.IO) {
                coordinator.syncWithSystemDndState()
                coordinator.dndAdapter.isPolicyAccessGranted()
            }
            _verifyingPermission.value = null
            val report = withContext(Dispatchers.IO) {
                refreshProbesInternal()
                _permissionGateReport.value
            }

            if (report.hasRevokedMandatoryPermission && !revokedNoticeAlreadyShown && userPrefs.value.onboardingCompleted) {
                _revokedAlertPending.value = true
            } else if (dndGranted) {
                if (report.dndUserDisabledDetected) {
                    val healed = withContext(Dispatchers.IO) { autoHealStaleRuleOnUnsupportedOemIfNeeded() }
                    if (!healed) return@launch
                }

                revokedNoticeAlreadyShown = false
                _revokedAlertPending.value = false
                _dndRecoveryNeeded.value = false

                // If the user granted DND directly in Settings (even while Home is in Normal),
                // automatically complete Level B+C verification and pending actions so the sheet never gets stuck.
                val latestReport = _permissionGateReport.value
                val dndState = latestReport.record(ManagedPermission.DND_CORE).state
                if ((dndState != PermissionState.READY && !latestReport.dndUserDisabledDetected) || _pendingDndAction.value != null) {
                    _verifyingPermission.value = ManagedPermission.DND_CORE
                    withContext(Dispatchers.IO) { refreshProbesInternal() }
                    completeDndVerificationAndPendingAction(
                        pending = _pendingDndAction.value,
                        onDndGrantCompleted = onDndGrantCompleted,
                        onDndRecoveryNeeded = onDndRecoveryNeeded,
                    )
                    return@launch
                }

                if (liveState.value.effectiveMode == EffectiveModeState.CHECK && !latestReport.dndUserDisabledDetected) {
                    withContext(Dispatchers.IO) {
                        val updated = coordinator.stateStore.updateState {
                            it.copy(
                                effectiveMode = EffectiveModeState.NORMAL,
                                lastStatusNote = "Do Not Disturb access granted. Ready for Quiet.",
                            )
                        }
                        coordinator.syncExternalSurfaces(updated)
                        refreshProbesInternal()
                    }
                }
                if (!latestReport.dndUserDisabledDetected) {
                    onDndGrantCompleted()
                }
            }
        }
    }

    /**
     * Reactive helper invoked when the DND permission sheet is open and Android reports DND access
     * became granted externally (e.g., via BroadcastReceiver or Settings return without ON_RESUME handoff).
     */
    fun verifyDndIfNeededWhileSheetOpen() {
        if (_verifyingPermission.value == ManagedPermission.DND_CORE) return
        viewModelScope.launch {
            val granted = withContext(Dispatchers.IO) { coordinator.dndAdapter.isPolicyAccessGranted() }
            if (!granted) return@launch
            val currentState = _permissionGateReport.value.record(ManagedPermission.DND_CORE).state
            if (currentState == PermissionState.READY || currentState == PermissionState.RESTRICTED) return@launch
            _verifyingPermission.value = ManagedPermission.DND_CORE
            withContext(Dispatchers.IO) { refreshProbesInternal() }
            completeDndVerificationAndPendingAction(
                pending = _pendingDndAction.value,
                onDndGrantCompleted = {},
                onDndRecoveryNeeded = {},
            )
        }
    }

    private suspend fun completeDndVerificationAndPendingAction(
        pending: PendingDndAction?,
        onDndGrantCompleted: () -> Unit,
        onDndRecoveryNeeded: () -> Unit,
    ) {
        val keepQuiet = liveState.value.effectiveMode == EffectiveModeState.QUIET
        val allowRepair = !supportsDirectZenRuleSettings() || pending != null
        val check = withContext(Dispatchers.IO) {
            coordinator.verifyDndFunctionally(
                keepQuietActive = keepQuiet,
                allowRepairDisabledRule = allowRepair,
            )
        }
        _functionalCheckResult.value = check
        _verifyingPermission.value = null

        if (!check.passed) {
            withContext(Dispatchers.IO) {
                refreshProbesInternal(dndFunctionalFailed = !check.userDisabledRule)
            }
            _dndRecoveryNeeded.value = true
            onDndRecoveryNeeded()
            return
        }

        _dndRecoveryNeeded.value = false
        revokedNoticeAlreadyShown = false
        _revokedAlertPending.value = false

        if (pending != null) {
            setPendingDndAction(null)
            withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis() + 500L
                when (pending) {
                    PendingDndAction.ToggleQuiet ->
                        coordinator.toggleMode(source = "Home Switch", nowMillis = now)
                    is PendingDndAction.ActivateProfile ->
                        coordinator.activateProfile(
                            profileId = pending.profile.id,
                            profileName = pending.profile.name,
                            source = "Profiles Tab",
                            nowMillis = now,
                        )
                    is PendingDndAction.StartQuickQuiet ->
                        coordinator.startQuickQuiet(
                            durationLabel = pending.durationLabel,
                            durationMillis = parseDurationLabelToMillis(pending.durationLabel),
                            nowMillis = now,
                        )
                }
                refreshProbesInternal()
            }
        } else {
            if (liveState.value.effectiveMode == EffectiveModeState.CHECK) {
                withContext(Dispatchers.IO) {
                    val updated = coordinator.stateStore.updateState {
                        it.copy(
                            effectiveMode = EffectiveModeState.NORMAL,
                            lastStatusNote = "Do Not Disturb access granted. Ready for Quiet.",
                        )
                    }
                    coordinator.syncExternalSurfaces(updated)
                }
            }
            withContext(Dispatchers.IO) { refreshProbesInternal() }
        }
        onDndGrantCompleted()
    }

    /**
     * Called immediately by the foreground BroadcastReceiver whenever Android's system DND
     * interruption filter or DND policy access changes externally.
     */
    fun onSystemDndChangedExternally() {
        externalDndSyncJob?.cancel()
        externalDndSyncJob = viewModelScope.launch(Dispatchers.IO) {
            delay(180L)
            coordinator.syncWithSystemDndState()
            refreshProbesInternal()
            val report = _permissionGateReport.value
            val dndGranted = coordinator.dndAdapter.isPolicyAccessGranted()
            if (report.hasRevokedMandatoryPermission && !revokedNoticeAlreadyShown && userPrefs.value.onboardingCompleted) {
                _revokedAlertPending.value = true
            } else if (dndGranted) {
                revokedNoticeAlreadyShown = false
                _revokedAlertPending.value = false
                _dndRecoveryNeeded.value = false
            }
        }
    }

    private suspend fun refreshProbesInternal(dndFunctionalFailed: Boolean = false) {
        val snap = coordinator.capabilityProbe.snapshotEnvironment()
        _envSnapshot.value = snap
        _capabilities.value = coordinator.capabilityProbe.buildCapabilityReport(snap)
        val debugEnabled = isAuthorTestingAvailable()
        val sim = _permissionSimulation.value
        _resolvedRoutes.value = mapOf(
            ManagedPermission.DND_CORE to sim.overrideRoute(
                ManagedPermission.DND_CORE,
                coordinator.intentRouter.resolveDndAccessRoute(),
                debugEnabled,
            ),
            ManagedPermission.NOTIFICATION_LISTENER to sim.overrideRoute(
                ManagedPermission.NOTIFICATION_LISTENER,
                coordinator.intentRouter.resolveNotificationListenerRoute(),
                debugEnabled,
            ),
            ManagedPermission.CALL_SCREENING to sim.overrideRoute(
                ManagedPermission.CALL_SCREENING,
                coordinator.intentRouter.resolveCallScreeningRoleRoute(),
                debugEnabled,
            ),
            ManagedPermission.USAGE_ACCESS to sim.overrideRoute(
                ManagedPermission.USAGE_ACCESS,
                coordinator.intentRouter.resolveUsageAccessRoute(),
                debugEnabled,
            ),
        )
        _permissionGateReport.value = coordinator.evaluatePermissionGate(
            requestingPermission = _requestingPermission.value,
            verifyingPermission = _verifyingPermission.value,
            dndFunctionalFailed = dndFunctionalFailed,
            dndSettingsLaunchFailed = _dndSettingsLaunchFailed.value,
            dndSyncDelayed = _dndSyncDelayed.value,
            callScreeningRetryCount = _callScreeningRetryCount.value,
            callScreeningLaunchFailed = _callScreeningLaunchFailed.value,
            debugSimulation = sim,
            debugTestingEnabled = debugEnabled,
        )
    }

    fun evaluateEntitlement(nowMillis: Long = System.currentTimeMillis()): EntitlementEvaluation {
        val prefs = userPrefs.value
        val stored = runCatching { EntitlementStatus.valueOf(prefs.entitlementModeName) }
            .getOrDefault(EntitlementStatus.FREE)
        return QuietieEntitlementEngine.evaluate(
            storedStatus = stored,
            trialStartedAtMillis = prefs.trialStartedAtMillis,
            reminderDismissed = prefs.trialReminderDismissed,
            nowMillis = nowMillis,
            activeAppsCount = apps.value.count { !it.pausedByFreeCap },
            activePeopleCount = people.value.count { !it.pausedByFreeCap },
        )
    }

    fun setThemeMode(mode: QuietieThemeMode) {
        QuietieWidgetLocale.saveThemeModeName(getApplication(), mode.name)
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences {
                it.copy(
                    themeModeName = mode.name,
                    followSystemDark = false,
                )
            }
            coordinator.syncExternalSurfaces(coordinator.stateStore.readSnapshot())
        }
    }

    fun syncWidgetTheme(effectiveMode: QuietieThemeMode) {
        val prev = QuietieWidgetLocale.resolveThemeMode(getApplication())
        if (prev == effectiveMode) return
        QuietieWidgetLocale.saveThemeModeName(getApplication(), effectiveMode.name)
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.syncExternalSurfaces(coordinator.stateStore.readSnapshot())
        }
    }

    fun setFollowSystemDark(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(followSystemDark = enabled) }
            coordinator.syncExternalSurfaces(coordinator.stateStore.readSnapshot())
        }
    }

    fun setLanguage(lang: QuietieLanguage) {
        QuietieWidgetLocale.saveLanguageCode(getApplication(), lang.name)
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(languageCode = lang.name) }
            coordinator.syncExternalSurfaces(coordinator.stateStore.readSnapshot())
        }
    }

    fun markSoundGuidanceShown() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(soundGuidanceShown = true) }
        }
    }

    fun startFreeTrial() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            coordinator.stateStore.updatePreferences {
                it.copy(
                    entitlementModeName = EntitlementStatus.TRIAL_ACTIVE.name,
                    trialStartedAtMillis = now,
                    trialReminderDismissed = false,
                )
            }
            unpauseAllRules()
            coordinator.appendLog("ENTITLEMENT", "14-Day Trial", "Active", "User started 14-day full Pro trial (no card, no auto-charge).")
        }
    }

    fun unlockProLifetimeDemo() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            coordinator.stateStore.updatePreferences {
                it.copy(
                    entitlementModeName = EntitlementStatus.PRO_OWNED.name,
                    proAcknowledgedAtMillis = now,
                )
            }
            unpauseAllRules()
            coordinator.appendLog("ENTITLEMENT", QuietieEntitlementEngine.PRO_PRODUCT_ID, "Pro", "Pro lifetime unlocked via Author Testing mode.")
        }
    }

    fun isAuthorTestingAvailable(): Boolean = AuthorAccessGuard.isAuthorTestingEnabled(BuildConfig.DEBUG)

    fun verifyAndUnlockAuthorMode(rawCode: String): Boolean {
        if (!isAuthorTestingAvailable()) return false
        if (!AuthorAccessGuard.verifyCode(rawCode)) return false
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(authorModeUnlocked = true) }
            coordinator.appendLog("AUTHOR", "Author Access", "Unlocked", "Author Paid/Free testing panel unlocked.")
        }
        return true
    }

    fun lockAuthorMode() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(authorModeUnlocked = false) }
            coordinator.appendLog("AUTHOR", "Author Access", "Locked", "Exited Author testing mode.")
        }
    }

    fun authorSwitchToFree() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentApps = db.managedAppDao().getAllOnce()
            val cappedApps = FreeTierCapEngine.applyCap(
                items = currentApps,
                isPro = false,
                maxFree = FreeTierCapEngine.FREE_MAX_APPS,
                idSelector = { it.packageName },
                preferredActiveIds = currentApps.take(FreeTierCapEngine.FREE_MAX_APPS).map { it.packageName }.toSet(),
                markPaused = { e, paused -> e.copy(pausedByFreeCap = paused) },
            )
            db.managedAppDao().upsertAll(cappedApps)

            val currentPeople = db.managedContactDao().getAllOnce()
            val cappedPeople = FreeTierCapEngine.applyCap(
                items = currentPeople,
                isPro = false,
                maxFree = FreeTierCapEngine.FREE_MAX_PEOPLE,
                idSelector = { it.contactId },
                preferredActiveIds = currentPeople.take(FreeTierCapEngine.FREE_MAX_PEOPLE).map { it.contactId }.toSet(),
                markPaused = { e, paused -> e.copy(pausedByFreeCap = paused) },
            )
            db.managedContactDao().upsertAll(cappedPeople)

            coordinator.stateStore.updatePreferences {
                it.copy(
                    entitlementModeName = EntitlementStatus.FREE.name,
                    trialStartedAtMillis = 0L,
                    themeModeName = if (it.themeModeName == QuietieThemeMode.SOFT_UI.name || it.themeModeName == QuietieThemeMode.MIDNIGHT.name) {
                        QuietieThemeMode.ZEN.name
                    } else {
                        it.themeModeName
                    },
                )
            }
            coordinator.appendLog("AUTHOR", "Entitlement", "Free", "Author switched to Free tier (3+3 cap active).")
        }
    }

    fun authorSimulateTrialExpired() {
        viewModelScope.launch(Dispatchers.IO) {
            val expiredStart = System.currentTimeMillis() - (15L * 24L * 60L * 60L * 1000L)
            coordinator.stateStore.updatePreferences {
                it.copy(
                    entitlementModeName = EntitlementStatus.TRIAL_ACTIVE.name,
                    trialStartedAtMillis = expiredStart,
                    trialReminderDismissed = false,
                )
            }
            coordinator.appendLog("AUTHOR", "Entitlement", "Trial Expired", "Author simulated 14-day trial expiry.")
        }
    }

    fun applyTrialExpiryFreeSelection(keptApps: Set<String>, keptPeople: Set<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val currentApps = db.managedAppDao().getAllOnce()
            val cappedApps = FreeTierCapEngine.applyCap(
                items = currentApps,
                isPro = false,
                maxFree = FreeTierCapEngine.FREE_MAX_APPS,
                idSelector = { it.packageName },
                preferredActiveIds = keptApps,
                markPaused = { e, paused -> e.copy(pausedByFreeCap = paused) },
            )
            db.managedAppDao().upsertAll(cappedApps)

            val currentPeople = db.managedContactDao().getAllOnce()
            val cappedPeople = FreeTierCapEngine.applyCap(
                items = currentPeople,
                isPro = false,
                maxFree = FreeTierCapEngine.FREE_MAX_PEOPLE,
                idSelector = { it.contactId },
                preferredActiveIds = keptPeople,
                markPaused = { e, paused -> e.copy(pausedByFreeCap = paused) },
            )
            db.managedContactDao().upsertAll(cappedPeople)

            coordinator.stateStore.updatePreferences {
                it.copy(entitlementModeName = EntitlementStatus.FREE.name)
            }
            coordinator.appendLog("ENTITLEMENT", "Free Cap", "Saved, paused", "Kept 3+3 active rules; extras retained as Saved, paused.")
        }
    }

    private suspend fun unpauseAllRules() {
        val allApps = db.managedAppDao().getAllOnce().map { it.copy(pausedByFreeCap = false) }
        db.managedAppDao().upsertAll(allApps)
        val allPeople = db.managedContactDao().getAllOnce().map { it.copy(pausedByFreeCap = false) }
        db.managedContactDao().upsertAll(allPeople)
    }

    fun playUiCue(cue: AudioHapticPocAdapter.UiTactileCue) {
        coordinator.audioHapticAdapter.playUiCue(cue)
    }

    /**
     * Enforces V1.2 Core Principle: Quietie NEVER claims Quiet mode is operational unless
     * Do Not Disturb access and Quietie's own AutomaticZenRule are verified.
     */
    fun toggleMainSwitch(onRequireDndAccess: () -> Unit = {}) {
        val goingToNormal = liveState.value.effectiveMode == EffectiveModeState.QUIET
        coordinator.audioHapticAdapter.playUiCue(
            if (goingToNormal) {
                AudioHapticPocAdapter.UiTactileCue.SWITCH_TO_NORMAL
            } else {
                AudioHapticPocAdapter.UiTactileCue.SWITCH_TO_QUIET
            },
        )
        viewModelScope.launch {
            if (goingToNormal) {
                withContext(Dispatchers.IO) {
                    coordinator.toggleMode(source = "Home Switch")
                    refreshProbesInternal()
                }
                return@launch
            }

            val dndGranted = withContext(Dispatchers.IO) {
                coordinator.dndAdapter.isPolicyAccessGranted()
            }
            if (!dndGranted) {
                withContext(Dispatchers.IO) {
                    val updated = coordinator.stateStore.updateState { current ->
                        current.copy(
                            effectiveMode = EffectiveModeState.CHECK,
                            lastToggleEpochMillis = System.currentTimeMillis(),
                            lastStatusNote = "Allow Do Not Disturb access before activating Quiet mode.",
                        )
                    }
                    coordinator.appendLog(
                        category = "PVG",
                        targetLabel = "Home Switch",
                        statusBadge = "Setup required",
                        summary = "Blocked false Quiet activation: Do Not Disturb access not yet granted.",
                    )
                    coordinator.syncExternalSurfaces(updated)
                    refreshProbesInternal()
                }
                setPendingDndAction(PendingDndAction.ToggleQuiet)
                onRequireDndAccess()
                return@launch
            }

            val res = withContext(Dispatchers.IO) {
                val out = coordinator.toggleMode(source = "Home Switch")
                refreshProbesInternal()
                out
            }
            if (res.userDisabledRule) {
                // User explicitly tapped the Quiet switch while DND access is granted -> repair rule in-app
                val repaired = withContext(Dispatchers.IO) {
                    val repair = coordinator.repairAndVerifyDndRule(keepQuietActive = true)
                    refreshProbesInternal(dndFunctionalFailed = !repair.passed && !repair.userDisabledRule)
                    repair
                }
                _functionalCheckResult.value = repaired
                if (!repaired.passed) {
                    setPendingDndAction(PendingDndAction.ToggleQuiet)
                    onRequireDndAccess()
                }
            } else if (res.requiresHealthCheck) {
                setPendingDndAction(PendingDndAction.ToggleQuiet)
                onRequireDndAccess()
            }
        }
    }

    fun activateProfile(profile: PreviewProfile, onRequireDndAccess: () -> Unit) {
        viewModelScope.launch {
            val needsDnd = withContext(Dispatchers.IO) {
                profile.id != "normal" && !coordinator.dndAdapter.isPolicyAccessGranted()
            }
            if (needsDnd) {
                setPendingDndAction(PendingDndAction.ActivateProfile(profile))
                onRequireDndAccess()
                return@launch
            }
            val res = withContext(Dispatchers.IO) {
                coordinator.activateProfile(
                    profileId = profile.id,
                    profileName = profile.name,
                    source = "Profiles Tab",
                )
            }
            refreshProbes()
            if (res.userDisabledRule) {
                val repaired = withContext(Dispatchers.IO) {
                    val repair = coordinator.repairAndVerifyDndRule(keepQuietActive = false)
                    if (repair.passed) {
                        coordinator.activateProfile(
                            profileId = profile.id,
                            profileName = profile.name,
                            source = "Profiles Tab",
                            nowMillis = System.currentTimeMillis() + 500L,
                        )
                    }
                    refreshProbesInternal(dndFunctionalFailed = !repair.passed && !repair.userDisabledRule)
                    repair
                }
                _functionalCheckResult.value = repaired
                if (!repaired.passed) {
                    setPendingDndAction(PendingDndAction.ActivateProfile(profile))
                    onRequireDndAccess()
                }
            } else if (res.requiresHealthCheck) {
                setPendingDndAction(PendingDndAction.ActivateProfile(profile))
                onRequireDndAccess()
            }
        }
    }

    fun startQuickQuiet(durationLabel: String, onRequireDndAccess: () -> Unit) {
        val durationMs = parseDurationLabelToMillis(durationLabel)
        viewModelScope.launch {
            val needsDnd = withContext(Dispatchers.IO) {
                !coordinator.dndAdapter.isPolicyAccessGranted()
            }
            if (needsDnd) {
                setPendingDndAction(PendingDndAction.StartQuickQuiet(durationLabel))
                onRequireDndAccess()
                return@launch
            }
            val res = withContext(Dispatchers.IO) {
                coordinator.startQuickQuiet(durationLabel = durationLabel, durationMillis = durationMs)
            }
            refreshProbes()
            if (res.userDisabledRule) {
                val repaired = withContext(Dispatchers.IO) {
                    val repair = coordinator.repairAndVerifyDndRule(keepQuietActive = false)
                    if (repair.passed) {
                        coordinator.startQuickQuiet(
                            durationLabel = durationLabel,
                            durationMillis = durationMs,
                            nowMillis = System.currentTimeMillis() + 500L,
                        )
                    }
                    refreshProbesInternal(dndFunctionalFailed = !repair.passed && !repair.userDisabledRule)
                    repair
                }
                _functionalCheckResult.value = repaired
                if (!repaired.passed) {
                    setPendingDndAction(PendingDndAction.StartQuickQuiet(durationLabel))
                    onRequireDndAccess()
                }
            } else if (res.requiresHealthCheck) {
                setPendingDndAction(PendingDndAction.StartQuickQuiet(durationLabel))
                onRequireDndAccess()
            }
        }
    }

    // --- App CRUD (Persisted in Room) ---

    fun addApps(newApps: List<PreviewAppRule>) {
        val addedIds = newApps.map { it.id }.toSet()
        _pendingRemovedAppIds.update { it - addedIds }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce()
            val startOrder = existing.size
            val isPro = evaluateEntitlement().hasProAccess
            val activeCount = existing.count { !it.pausedByFreeCap }
            val toInsert = newApps.mapIndexed { idx, app ->
                val pause = !isPro && (activeCount + idx >= FreeTierCapEngine.FREE_MAX_APPS)
                app.copy(pausedByFreeCap = pause).toEntity(sortOrder = startOrder + idx)
            }
            db.managedAppDao().upsertAll(toInsert)
        }
    }

    fun updateAppBehavior(appId: String, behavior: AlertBehavior) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce().firstOrNull { it.packageName == appId } ?: return@launch
            db.managedAppDao().upsert(existing.copy(behaviorName = behavior.name, revision = existing.revision + 1))
        }
    }

    fun updateAppSound(appId: String, soundName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce().firstOrNull { it.packageName == appId } ?: return@launch
            db.managedAppDao().upsert(existing.copy(soundName = soundName))
        }
    }

    fun updateAppHaptic(appId: String, hapticName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce().firstOrNull { it.packageName == appId } ?: return@launch
            db.managedAppDao().upsert(existing.copy(hapticName = hapticName))
        }
    }

    fun toggleAppPin(appId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce().firstOrNull { it.packageName == appId } ?: return@launch
            db.managedAppDao().upsert(existing.copy(pinned = !existing.pinned))
        }
    }

    fun removeApp(appId: String) {
        _pendingRemovedAppIds.update { it + appId }
        viewModelScope.launch(Dispatchers.IO) {
            db.managedAppDao().deleteByPackage(appId)
        }
    }

    fun restoreRemovedApp(app: PreviewAppRule) {
        _pendingRemovedAppIds.update { it - app.id }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedAppDao().getAllOnce()
            db.managedAppDao().upsert(app.toEntity(sortOrder = existing.size))
        }
    }

    // --- People / Contact CRUD (Persisted in Room) ---

    fun addPeople(newPeople: List<PreviewPersonRule>) {
        val addedIds = newPeople.map { it.id }.toSet()
        _pendingRemovedPersonIds.update { it - addedIds }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce()
            val startOrder = existing.size
            val isPro = evaluateEntitlement().hasProAccess
            val activeCount = existing.count { !it.pausedByFreeCap }
            val toInsert = newPeople.mapIndexed { idx, p ->
                val pause = !isPro && (activeCount + idx >= FreeTierCapEngine.FREE_MAX_PEOPLE)
                p.copy(pausedByFreeCap = pause).toEntity(sortOrder = startOrder + idx)
            }
            db.managedContactDao().upsertAll(toInsert)
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    fun importPickedContactUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val picked = coordinator.appsContactsAdapter.resolvePickedContact(uri) ?: return@launch
            _pendingRemovedPersonIds.update { it - picked.lookupUriString }
            val existing = db.managedContactDao().getAllOnce()
            val duplicate = existing.firstOrNull { it.contactId == picked.lookupUriString }
            if (duplicate != null) {
                if (duplicate.avatarPath.isNullOrBlank() && !picked.avatarPath.isNullOrBlank()) {
                    db.managedContactDao().upsert(
                        duplicate.copy(
                            avatarPath = picked.avatarPath,
                            revision = duplicate.revision + 1,
                        ),
                    )
                }
                return@launch
            }
            val isPro = evaluateEntitlement().hasProAccess
            val pause = !isPro && existing.count { !it.pausedByFreeCap } >= FreeTierCapEngine.FREE_MAX_PEOPLE
            db.managedContactDao().upsert(
                ManagedContactEntity(
                    contactId = picked.lookupUriString,
                    displayName = picked.displayName,
                    initial = picked.displayName.firstOrNull()?.uppercase() ?: "?",
                    behaviorName = AlertBehavior.RING.name,
                    isVip = picked.isStarred,
                    ringtoneName = if (picked.currentCustomRingtone != null) "Custom" else "Sunrise",
                    hapticLabel = "Device support required",
                    pausedByFreeCap = pause,
                    revision = 1,
                    sortOrder = existing.size,
                    phoneNumber = picked.phoneNumber,
                    overrideSoundSettings = false,
                    priorityLevel = 0.42f,
                    hasActiveIndicator = true,
                    avatarPath = picked.avatarPath,
                    systemContactName = picked.displayName,
                ),
            )
            coordinator.refreshActiveDndPolicyIfQuiet()
            coordinator.appendLog(
                category = "CONTACTS",
                targetLabel = picked.displayName,
                statusBadge = if (picked.avatarPath != null) "Picked + Photo" else if (picked.phoneNumber.isNotBlank()) "Picked + Number" else "Picked (0 perm)",
                summary = "Added contact via zero-permission Android picker (hasPhone=${picked.phoneNumber.isNotBlank()}, hasPhoto=${picked.avatarPath != null}, Starred=${picked.isStarred}).",
            )
        }
    }

    fun updatePersonAvatarFromPhotoUri(
        personId: String,
        photoUri: Uri,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId }
            if (existing == null) {
                withContext(Dispatchers.Main) { onComplete(false) }
                return@launch
            }
            val savedPath = coordinator.appsContactsAdapter.avatarStore.saveFromContentUri(
                uri = photoUri,
                contactId = personId,
                oldAvatarPath = existing.avatarPath,
            )
            if (savedPath != null) {
                db.managedContactDao().upsert(
                    existing.copy(
                        avatarPath = savedPath,
                        revision = existing.revision + 1,
                    ),
                )
                coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
            }
            withContext(Dispatchers.Main) { onComplete(savedPath != null) }
        }
    }

    fun isReadContactsGranted(): Boolean = coordinator.appsContactsAdapter.isReadContactsGranted()

    fun trySilentSyncPersonAvatar(
        personId: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId }
            if (existing == null) {
                withContext(Dispatchers.Main) { onResult(false) }
                return@launch
            }
            val savedPath = coordinator.appsContactsAdapter.trySilentSyncContactPhoto(
                contactId = existing.contactId,
                phoneNumber = existing.phoneNumber,
                displayName = existing.systemContactName.ifBlank { existing.displayName },
                oldAvatarPath = existing.avatarPath,
            )
            if (savedPath != null) {
                db.managedContactDao().upsert(
                    existing.copy(
                        avatarPath = savedPath,
                        revision = existing.revision + 1,
                    ),
                )
                coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
            }
            withContext(Dispatchers.Main) { onResult(savedPath != null) }
        }
    }

    fun backfillMissingContactAvatars() {
        if (!coordinator.appsContactsAdapter.isReadContactsGranted()) return
        viewModelScope.launch(Dispatchers.IO) {
            val all = db.managedContactDao().getAllOnce()
            all.filter { it.avatarPath.isNullOrBlank() && it.avatarTintKey == null }.forEach { contact ->
                val syncedPath = coordinator.appsContactsAdapter.trySilentSyncContactPhoto(
                    contactId = contact.contactId,
                    phoneNumber = contact.phoneNumber,
                    displayName = contact.systemContactName.ifBlank { contact.displayName },
                    oldAvatarPath = null,
                )
                if (syncedPath != null) {
                    db.managedContactDao().upsert(
                        contact.copy(
                            avatarPath = syncedPath,
                            revision = contact.revision + 1,
                        ),
                    )
                }
            }
        }
    }

    fun syncPersonAvatarFromPickedContactUri(
        personId: String,
        pickedContactUri: Uri,
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId }
            if (existing == null) {
                withContext(Dispatchers.Main) { onResult(false) }
                return@launch
            }
            val savedPath = coordinator.appsContactsAdapter.extractPhotoFromPickedContactUri(
                pickedContactUri = pickedContactUri,
                targetContactId = existing.contactId,
                oldAvatarPath = existing.avatarPath,
            )
            if (savedPath != null) {
                db.managedContactDao().upsert(
                    existing.copy(
                        avatarPath = savedPath,
                        revision = existing.revision + 1,
                    ),
                )
                coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
            }
            withContext(Dispatchers.Main) { onResult(savedPath != null) }
        }
    }

    fun removePersonAvatar(personId: String) {
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            coordinator.appsContactsAdapter.avatarStore.deleteAvatarFile(existing.avatarPath)
            db.managedContactDao().upsert(
                existing.copy(
                    avatarPath = null,
                    revision = existing.revision + 1,
                ),
            )
        }
    }

    fun updatePersonMonogramTone(personId: String, tintKey: String) {
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            if (!existing.avatarPath.isNullOrBlank()) {
                coordinator.appsContactsAdapter.avatarStore.deleteAvatarFile(existing.avatarPath)
            }
            db.managedContactDao().upsert(
                existing.copy(
                    avatarPath = null,
                    avatarTintKey = tintKey,
                    revision = existing.revision + 1,
                ),
            )
        }
    }

    fun updatePersonBehavior(personId: String, behavior: AlertBehavior) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            val clearOverride = behavior == AlertBehavior.SILENT || behavior == AlertBehavior.VIBRATE
            db.managedContactDao().upsert(
                existing.copy(
                    behaviorName = behavior.name,
                    isVip = if (clearOverride) false else existing.isVip,
                    overrideSoundSettings = if (clearOverride) false else existing.overrideSoundSettings,
                    revision = existing.revision + 1,
                ),
            )
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    fun togglePersonVip(personId: String) {
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            val nextVip = !existing.isVip
            db.managedContactDao().upsert(
                existing.copy(
                    isVip = nextVip,
                    behaviorName = if (nextVip && existing.behaviorName == AlertBehavior.SILENT.name) {
                        AlertBehavior.RING.name
                    } else {
                        existing.behaviorName
                    },
                    revision = existing.revision + 1,
                ),
            )
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    fun togglePersonOverrideSound(personId: String) {
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            val nextOverride = !existing.overrideSoundSettings
            db.managedContactDao().upsert(
                existing.copy(
                    overrideSoundSettings = nextOverride,
                    behaviorName = if (nextOverride && existing.behaviorName == AlertBehavior.SILENT.name) {
                        AlertBehavior.RING.name
                    } else {
                        existing.behaviorName
                    },
                    revision = existing.revision + 1,
                ),
            )
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    fun updatePersonPriorityLevel(personId: String, level: Float) {
        val clamped = level.coerceIn(0f, 1f)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(
                existing.copy(
                    priorityLevel = clamped,
                    overrideSoundSettings = existing.overrideSoundSettings || clamped >= 0.6f,
                    revision = existing.revision + 1,
                ),
            )
        }
    }

    fun updatePersonRingtone(personId: String, ringtoneName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(existing.copy(ringtoneName = ringtoneName, revision = existing.revision + 1))
        }
    }

    fun updatePersonProfile(
        personId: String,
        displayName: String,
        phoneNumber: String,
        secondaryPhoneNumber: String,
        relationshipTag: String,
        personalNote: String,
    ) {
        val cleanName = displayName.trim()
        val cleanPhone = phoneNumber.trim()
        val cleanSecondary = secondaryPhoneNumber.trim()
        val cleanTag = relationshipTag.trim()
        val cleanNote = personalNote.trim()
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            val finalName = cleanName.ifEmpty { existing.displayName }
            val preservedSystemName = existing.systemContactName.ifBlank { existing.displayName }
            db.managedContactDao().upsert(
                existing.copy(
                    displayName = finalName,
                    initial = finalName.firstOrNull()?.uppercase() ?: existing.initial,
                    phoneNumber = cleanPhone,
                    systemContactName = preservedSystemName,
                    secondaryPhoneNumber = cleanSecondary,
                    relationshipTag = cleanTag,
                    personalNote = cleanNote,
                    revision = existing.revision + 1,
                ),
            )
            coordinator.appendLog(
                category = "CONTACTS",
                targetLabel = finalName,
                statusBadge = "Profile Updated",
                summary = "Updated local contact profile (tag=${cleanTag.ifEmpty { "none" }}, hasBackupPhone=${cleanSecondary.isNotEmpty()}).",
            )
        }
    }

    fun togglePersonRepeatCaller(personId: String) {
        coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(
                existing.copy(
                    repeatCallerBreakthrough = !existing.repeatCallerBreakthrough,
                    revision = existing.revision + 1,
                ),
            )
        }
    }

    fun previewPersonAlert(
        person: PreviewPersonRule,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val shouldRing = person.behavior == AlertBehavior.RING ||
            (person.behavior == AlertBehavior.DEFAULT && person.isVip)
        when {
            shouldRing -> {
                previewSoundAsync(
                    name = person.ringtoneName,
                    isRingtone = true,
                    onResult = { res -> onComplete(res.started) },
                )
            }
            person.behavior == AlertBehavior.VIBRATE -> {
                previewHapticAsync(
                    pattern = HapticPatternSpec.fromDisplayName(person.hapticLabel),
                    onResult = { res -> onComplete(res.started) },
                )
            }
            else -> {
                stopAudioHaptics()
                coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                onComplete(false)
            }
        }
    }

    fun removePerson(personId: String) {
        _pendingRemovedPersonIds.update { it + personId }
        viewModelScope.launch(Dispatchers.IO) {
            db.managedContactDao().deleteById(personId)
            coordinator.audioHapticAdapter.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    fun restoreRemovedPerson(person: PreviewPersonRule) {
        _pendingRemovedPersonIds.update { it - person.id }
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce()
            db.managedContactDao().upsert(person.toEntity(sortOrder = existing.size))
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    // --- Profile CRUD & Other Rules ---

    fun createCustomProfile(rawName: String, startFrom: String): String? {
        val currentNames = profiles.value.map { it.name }
        return when (val check = ProfileCrudValidator.validateNewName(rawName, currentNames)) {
            is ProfileValidationResult.Rejected -> check.reason
            is ProfileValidationResult.Valid -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val existing = db.profileDao().getAllOnce()
                    val newEntity = ProfileEntity(
                        id = "custom_${System.currentTimeMillis()}",
                        name = check.normalizedName,
                        isBuiltIn = false,
                        isReadOnly = false,
                        subtitle = "Based on $startFrom",
                        otherAppsPolicy = _otherAppsPolicy.value.name,
                        otherCallersPolicy = _otherCallersPolicy.value.name,
                        revision = 1,
                        sortOrder = existing.size,
                    )
                    db.profileDao().upsert(newEntity)
                    coordinator.syncExternalSurfaces(liveState.value, newEntity.id, newEntity.name)
                }
                null
            }
        }
    }

    fun deleteCustomProfile(profileId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = db.profileDao().getAllOnce().firstOrNull { it.id == profileId } ?: return@launch
            if (!ProfileCrudValidator.canDeleteProfile(target.id, target.isBuiltIn)) return@launch
            db.profileDao().deleteCustomById(profileId)
            if (liveState.value.activeProfileId == profileId) {
                coordinator.activateProfile("normal", "Normal", "Profile deleted")
            }
        }
    }

    fun updateOtherRules(otherApps: OtherRulePolicy, otherCallers: OtherRulePolicy) {
        _otherAppsPolicy.value = otherApps
        _otherCallersPolicy.value = otherCallers
        viewModelScope.launch(Dispatchers.IO) {
            val quiet = db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" } ?: return@launch
            db.profileDao().upsert(
                quiet.copy(
                    otherAppsPolicy = otherApps.name,
                    otherCallersPolicy = otherCallers.name,
                    revision = quiet.revision + 1,
                ),
            )
            coordinator.refreshActiveDndPolicyIfQuiet()
        }
    }

    // --- Conflict Resolution (Revision-Checked) ---

    fun saveConflictResolution(profileId: String, appId: String, personId: String, winner: AlertBehavior) {
        viewModelScope.launch(Dispatchers.IO) {
            val appRev = db.managedAppDao().getAllOnce().firstOrNull { it.packageName == appId }?.revision ?: 1
            val personRev = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId }?.revision ?: 1
            db.conflictDecisionDao().upsert(
                ConflictDecisionEntity(
                    id = "$profileId|$appId|$personId",
                    profileId = profileId,
                    appId = appId,
                    personId = personId,
                    winnerBehaviorName = winner.name,
                    appRuleRevision = appRev,
                    personRuleRevision = personRev,
                    updatedAtMillis = System.currentTimeMillis(),
                ),
            )
            coordinator.appendLog("CONFLICT", "$appId / $personId", winner.name, "Saved conflict resolution (rev $appRev/$personRev).")
        }
    }

    // --- Schedules ---

    fun findScheduleOverlap(candidate: PreviewSchedule): PreviewSchedule? {
        val candSpec = candidate.toDomainSpec(priorityOrder = schedules.value.size)
        return schedules.value.firstOrNull { existing ->
            ScheduleEvaluationEngine.schedulesOverlap(existing.toDomainSpec(0), candSpec)
        }
    }

    fun saveSchedule(schedule: PreviewSchedule) {
        viewModelScope.launch(Dispatchers.IO) {
            val count = db.scheduleDao().getAllOnce().size
            db.scheduleDao().upsert(PocScheduleEntity.fromDomain(schedule.toDomainSpec(count)))
            coordinator.reconcileSchedulesAndOverride()
        }
    }

    fun toggleSchedule(scheduleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.scheduleDao().getAllOnce().firstOrNull { it.id == scheduleId } ?: return@launch
            db.scheduleDao().upsert(existing.copy(enabled = !existing.enabled))
            coordinator.reconcileSchedulesAndOverride()
        }
    }

    // --- SAF Audio Import & Preview ---

    fun importSafAudio(uri: Uri, isRingtone: Boolean, onImported: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val imported = coordinator.audioHapticAdapter.importSafAudio(uri)
            db.customAudioAssetDao().upsert(
                CustomAudioAssetEntity(
                    uriString = imported.uriString,
                    displayName = imported.displayName,
                    kind = if (isRingtone) "RINGTONE" else "NOTIFICATION",
                    addedAtMillis = System.currentTimeMillis(),
                ),
            )
            coordinator.appendLog(
                category = "AUDIO",
                targetLabel = imported.displayName,
                statusBadge = "SAF Import",
                summary = "Imported via zero-permission Android SAF (persisted=${imported.persistedPermission}).",
            )
            withContext(Dispatchers.Main) {
                onImported(imported.displayName)
            }
        }
    }

    fun previewSoundAsync(
        name: String,
        isRingtone: Boolean,
        onResult: (PlaybackPreviewResult) -> Unit,
    ) {
        val kind = if (isRingtone) "RINGTONE" else "NOTIFICATION"
        val safUri = customAudioAssets.value.firstOrNull {
            it.kind == kind && it.displayName.equals(name, ignoreCase = true)
        }?.uriString
        viewModelScope.launch(Dispatchers.Default) {
            val res = coordinator.audioHapticAdapter.previewNotificationTone(
                toneLabel = name,
                isRingtone = isRingtone,
                customUriString = safUri,
                auditionOnMedia = true,
            )
            withContext(Dispatchers.IO) {
                coordinator.appendLog("AUDIO", name, if (res.started) "Played" else "Muted", res.note)
            }
            withContext(Dispatchers.Main) {
                onResult(res)
            }
        }
    }

    fun previewSound(name: String, isRingtone: Boolean): String {
        val kind = if (isRingtone) "RINGTONE" else "NOTIFICATION"
        val safUri = customAudioAssets.value.firstOrNull {
            it.kind == kind && it.displayName.equals(name, ignoreCase = true)
        }?.uriString
        val res = coordinator.audioHapticAdapter.previewNotificationTone(
            toneLabel = name,
            isRingtone = isRingtone,
            customUriString = safUri,
            auditionOnMedia = true,
        )
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.appendLog("AUDIO", name, if (res.started) "Played" else "Muted", res.note)
        }
        return res.note
    }

    fun previewHaptic(pattern: HapticPatternSpec): String {
        val res = coordinator.audioHapticAdapter.previewHaptic(pattern)
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.appendLog("HAPTIC", pattern.displayName, if (res.started) "Played" else "Unavailable", res.note)
        }
        return res.note
    }

    fun previewHapticAsync(pattern: HapticPatternSpec, onResult: (PlaybackPreviewResult) -> Unit) {
        viewModelScope.launch(Dispatchers.Default) {
            val res = coordinator.audioHapticAdapter.previewHaptic(pattern)
            withContext(Dispatchers.IO) {
                coordinator.appendLog("HAPTIC", pattern.displayName, if (res.started) "Played" else "Unavailable", res.note)
            }
            withContext(Dispatchers.Main) {
                onResult(res)
            }
        }
    }

    fun stopAudioHaptics() {
        coordinator.audioHapticAdapter.stopAll()
    }

    // --- Restore & Logs ---

    fun loadRestorePlan() {
        viewModelScope.launch(Dispatchers.IO) {
            _restorePlan.value = coordinator.buildRestorePlan()
        }
    }

    fun executeRestoreOriginalSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            val summary = coordinator.executeRestoreOriginalSettings()
            _restoreResultNote.value = summary.note
            _restorePlan.value = coordinator.buildRestorePlan()
            refreshProbesInternal()
        }
    }

    fun clearActivityLog() {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.clearActivityLog()
        }
    }

    override fun onCleared() {
        coordinator.audioHapticAdapter.stopAll()
        super.onCleared()
    }
}

sealed interface PendingDndAction {
    val label: String

    data object ToggleQuiet : PendingDndAction {
        override val label: String = "Quiet mode"
    }

    data class ActivateProfile(val profile: PreviewProfile) : PendingDndAction {
        override val label: String = profile.name
    }

    data class StartQuickQuiet(val durationLabel: String) : PendingDndAction {
        override val label: String = "Quick Quiet ($durationLabel)"
    }
}

object DndReturnHandoffCodec {
    private const val PREFIX_TOGGLE = "TOGGLE_QUIET"
    private const val PREFIX_QUICK = "QUICK_QUIET|"
    private const val PREFIX_PROFILE = "PROFILE|"

    fun encode(action: PendingDndAction?): String? = when (action) {
        null -> null
        PendingDndAction.ToggleQuiet -> PREFIX_TOGGLE
        is PendingDndAction.StartQuickQuiet -> "$PREFIX_QUICK${action.durationLabel}"
        is PendingDndAction.ActivateProfile -> "$PREFIX_PROFILE${action.profile.id}|${action.profile.name}"
    }

    fun decode(encoded: String?): PendingDndAction? {
        if (encoded.isNullOrBlank()) return null
        return when {
            encoded == PREFIX_TOGGLE -> PendingDndAction.ToggleQuiet
            encoded.startsWith(PREFIX_QUICK) -> {
                val dur = encoded.removePrefix(PREFIX_QUICK).takeIf { it.isNotBlank() } ?: return null
                PendingDndAction.StartQuickQuiet(dur)
            }
            encoded.startsWith(PREFIX_PROFILE) -> {
                val parts = encoded.removePrefix(PREFIX_PROFILE).split("|", limit = 2)
                if (parts.size < 2 || parts[0].isBlank() || parts[1].isBlank()) return null
                PendingDndAction.ActivateProfile(
                    PreviewProfile(
                        id = parts[0],
                        name = parts[1],
                        subtitle = "",
                        isReadOnly = false,
                        isBuiltIn = parts[0] == "quiet" || parts[0] == "normal",
                    ),
                )
            }
            else -> null
        }
    }

    fun isWithinTtl(
        sinceMillis: Long,
        nowMillis: Long,
        ttlMillis: Long = QuietieStateStore.PENDING_RETURN_TTL_MS,
    ): Boolean = sinceMillis > 0L && nowMillis >= sinceMillis && (nowMillis - sinceMillis) <= ttlMillis

    suspend fun pollUntilGranted(
        maxAttempts: Int = 5,
        retryDelayMs: Long = 300L,
        check: suspend () -> Boolean,
    ): Boolean {
        val attempts = maxAttempts.coerceAtLeast(1)
        for (attempt in 0 until attempts) {
            if (check()) return true
            if (attempt < attempts - 1 && retryDelayMs > 0L) {
                delay(retryDelayMs)
            }
        }
        return false
    }
}

private fun ManagedAppEntity.toUiModel(): PreviewAppRule = PreviewAppRule(
    id = packageName,
    name = displayName,
    monogram = monogram,
    tint = Color(tintArgb.toInt()),
    behavior = runCatching { AlertBehavior.valueOf(behaviorName) }.getOrDefault(AlertBehavior.DEFAULT),
    soundName = soundName,
    hapticName = hapticName,
    pinned = pinned,
    pausedByFreeCap = pausedByFreeCap,
)

private fun PreviewAppRule.toEntity(sortOrder: Int): ManagedAppEntity = ManagedAppEntity(
    packageName = id,
    displayName = name,
    monogram = monogram,
    tintArgb = tint.toArgb().toLong(),
    behaviorName = behavior.name,
    soundName = soundName,
    hapticName = hapticName,
    pinned = pinned,
    pausedByFreeCap = pausedByFreeCap,
    revision = 1,
    sortOrder = sortOrder,
)

private fun ManagedContactEntity.toUiModel(): PreviewPersonRule = PreviewPersonRule(
    id = contactId,
    name = displayName,
    initial = initial,
    behavior = runCatching { AlertBehavior.valueOf(behaviorName) }.getOrDefault(AlertBehavior.RING),
    isVip = isVip,
    ringtoneName = ringtoneName,
    hapticLabel = hapticLabel,
    pausedByFreeCap = pausedByFreeCap,
    phoneNumber = phoneNumber,
    overrideSoundSettings = overrideSoundSettings,
    priorityLevel = priorityLevel,
    hasActiveIndicator = hasActiveIndicator,
    avatarPath = avatarPath,
    avatarTintKey = avatarTintKey,
    systemContactName = systemContactName,
    secondaryPhoneNumber = secondaryPhoneNumber,
    relationshipTag = relationshipTag,
    personalNote = personalNote,
    repeatCallerBreakthrough = repeatCallerBreakthrough,
)

private fun PreviewPersonRule.toEntity(sortOrder: Int): ManagedContactEntity = ManagedContactEntity(
    contactId = id,
    displayName = name,
    initial = initial,
    behaviorName = behavior.name,
    isVip = isVip,
    ringtoneName = ringtoneName,
    hapticLabel = hapticLabel,
    pausedByFreeCap = pausedByFreeCap,
    revision = 1,
    sortOrder = sortOrder,
    phoneNumber = phoneNumber,
    overrideSoundSettings = overrideSoundSettings,
    priorityLevel = priorityLevel,
    hasActiveIndicator = hasActiveIndicator,
    avatarPath = avatarPath,
    avatarTintKey = avatarTintKey,
    systemContactName = systemContactName.ifBlank { name },
    secondaryPhoneNumber = secondaryPhoneNumber,
    relationshipTag = relationshipTag,
    personalNote = personalNote,
    repeatCallerBreakthrough = repeatCallerBreakthrough,
)

private fun ProfileEntity.toUiModel(): PreviewProfile = PreviewProfile(
    id = id,
    name = name,
    isBuiltIn = isBuiltIn,
    isReadOnly = isReadOnly,
    subtitle = subtitle,
)

private fun PocScheduleEntity.toUiModel(): PreviewSchedule {
    fun formatMin(min: Int): String {
        val h = (min / 60).coerceIn(0, 23)
        val m = (min % 60).coerceIn(0, 59)
        return "%02d:%02d".format(h, m)
    }
    return PreviewSchedule(
        id = id,
        name = name,
        profileName = profileId.replaceFirstChar { it.uppercase() },
        days = daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet(),
        startTime = formatMin(startMinuteOfDay),
        endTime = formatMin(endMinuteOfDay),
        overnight = startMinuteOfDay > endMinuteOfDay,
        enabled = enabled,
    )
}

private fun PreviewSchedule.toDomainSpec(priorityOrder: Int): ScheduleSpec {
    fun parseMin(hhmm: String): Int {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 22
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return (h * 60 + m).coerceIn(0, 1439)
    }
    return ScheduleSpec(
        id = id,
        name = name,
        profileId = profileName.lowercase(Locale.ROOT),
        days = days,
        startMinuteOfDay = parseMin(startTime),
        endMinuteOfDay = parseMin(endTime),
        enabled = enabled,
        priorityOrder = priorityOrder,
    )
}

private fun parseDurationLabelToMillis(label: String): Long? {
    return when {
        label.startsWith("15") -> 15L * 60_000L
        label.startsWith("30") -> 30L * 60_000L
        label.startsWith("1 hour", ignoreCase = true) -> 60L * 60_000L
        label.startsWith("2 hour", ignoreCase = true) -> 120L * 60_000L
        else -> null
    }
}

fun EffectiveModeState.toPreviewState(): PreviewEffectiveState = when (this) {
    EffectiveModeState.NORMAL -> PreviewEffectiveState.NORMAL
    EffectiveModeState.ACTIVATING -> PreviewEffectiveState.ACTIVATING
    EffectiveModeState.QUIET -> PreviewEffectiveState.QUIET
    EffectiveModeState.LIMITED -> PreviewEffectiveState.LIMITED
    EffectiveModeState.CHECK -> PreviewEffectiveState.CHECK
}

fun EntitlementStatus.toPreviewMode(): EntitlementPreviewMode = when (this) {
    EntitlementStatus.FREE -> EntitlementPreviewMode.FREE
    EntitlementStatus.TRIAL_ACTIVE -> EntitlementPreviewMode.TRIAL_ACTIVE
    EntitlementStatus.TRIAL_EXPIRED -> EntitlementPreviewMode.TRIAL_EXPIRED
    EntitlementStatus.PRO_OWNED -> EntitlementPreviewMode.PRO_OWNED
}
