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
import com.example.poc.data.QuietieUserPreferences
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
import com.example.poc.platform.DeviceEnvironmentSnapshot
import com.example.poc.platform.QuietiePocCoordinator
import com.example.stagea.AlertBehavior
import com.example.stagea.EntitlementPreviewMode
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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

    val apps: StateFlow<List<PreviewAppRule>> = db.managedAppDao().observeAll()
        .map { rows -> rows.map { it.toUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuietiePreviewFixtures.initialApps)

    val people: StateFlow<List<PreviewPersonRule>> = db.managedContactDao().observeAll()
        .map { rows -> rows.map { it.toUiModel() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuietiePreviewFixtures.initialPeople)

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

    init {
        viewModelScope.launch(Dispatchers.IO) {
            seedBuiltInDataIfFirstLaunch()
            loadLauncherApps()
            coordinator.reconcileSchedulesAndOverride()
            refreshProbesInternal()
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
        if (db.managedAppDao().getAllOnce().isEmpty()) {
            db.managedAppDao().upsertAll(
                QuietiePreviewFixtures.initialApps.mapIndexed { idx, app ->
                    app.toEntity(sortOrder = idx)
                },
            )
        }
        if (db.managedContactDao().getAllOnce().isEmpty()) {
            db.managedContactDao().upsertAll(
                QuietiePreviewFixtures.initialPeople.mapIndexed { idx, p ->
                    p.toEntity(sortOrder = idx)
                },
            )
        }
        db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" }?.let { quiet ->
            _otherAppsPolicy.value = runCatching { OtherRulePolicy.valueOf(quiet.otherAppsPolicy) }
                .getOrDefault(OtherRulePolicy.SYSTEM_DEFAULT)
            _otherCallersPolicy.value = runCatching { OtherRulePolicy.valueOf(quiet.otherCallersPolicy) }
                .getOrDefault(OtherRulePolicy.SILENT)
        }
    }

    private fun loadLauncherApps() {
        val installed = coordinator.appsContactsAdapter.queryLauncherApps()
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
    }

    fun refreshProbes() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshProbesInternal()
        }
    }

    fun clearPendingDndAction() {
        _pendingDndAction.value = null
    }

    /**
     * Automatically refreshes live OS permission probes when returning from Android Settings.
     * If Do Not Disturb access was just granted, completes any pending Quiet/Profile/Quick Quiet
     * activation automatically with zero extra user taps, and clears any stale CHECK state.
     */
    fun onAppResumed(onDndGrantCompleted: () -> Unit = {}) {
        viewModelScope.launch {
            val dndGranted = withContext(Dispatchers.IO) {
                refreshProbesInternal()
                coordinator.dndAdapter.isPolicyAccessGranted()
            }
            if (!dndGranted) return@launch

            val pending = _pendingDndAction.value
            if (pending != null) {
                _pendingDndAction.value = null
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
                onDndGrantCompleted()
            } else if (liveState.value.effectiveMode == EffectiveModeState.CHECK) {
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
                onDndGrantCompleted()
            }
        }
    }

    private fun refreshProbesInternal() {
        val snap = coordinator.capabilityProbe.snapshotEnvironment()
        _envSnapshot.value = snap
        _capabilities.value = coordinator.capabilityProbe.buildCapabilityReport(snap)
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
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(themeModeName = mode.name) }
        }
    }

    fun setLanguage(lang: QuietieLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.stateStore.updatePreferences { it.copy(languageCode = lang.name) }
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
            coordinator.appendLog("ENTITLEMENT", QuietieEntitlementEngine.PRO_PRODUCT_ID, "Pro", "Pro lifetime unlocked locally (Play Billing production release pending store sign-off).")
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

    fun toggleMainSwitch(onRequireDndAccess: () -> Unit) {
        viewModelScope.launch {
            val needsDnd = withContext(Dispatchers.IO) {
                liveState.value.effectiveMode != EffectiveModeState.QUIET &&
                    !coordinator.dndAdapter.isPolicyAccessGranted()
            }
            if (needsDnd) {
                _pendingDndAction.value = PendingDndAction.ToggleQuiet
                onRequireDndAccess()
                return@launch
            }
            val res = withContext(Dispatchers.IO) {
                coordinator.toggleMode(source = "Home Switch")
            }
            refreshProbes()
            if (res.requiresHealthCheck) {
                _pendingDndAction.value = PendingDndAction.ToggleQuiet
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
                _pendingDndAction.value = PendingDndAction.ActivateProfile(profile)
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
            if (res.requiresHealthCheck) {
                _pendingDndAction.value = PendingDndAction.ActivateProfile(profile)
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
                _pendingDndAction.value = PendingDndAction.StartQuickQuiet(durationLabel)
                onRequireDndAccess()
                return@launch
            }
            val res = withContext(Dispatchers.IO) {
                coordinator.startQuickQuiet(durationLabel = durationLabel, durationMillis = durationMs)
            }
            refreshProbes()
            if (res.requiresHealthCheck) {
                _pendingDndAction.value = PendingDndAction.StartQuickQuiet(durationLabel)
                onRequireDndAccess()
            }
        }
    }

    // --- App CRUD (Persisted in Room) ---

    fun addApps(newApps: List<PreviewAppRule>) {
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
        viewModelScope.launch(Dispatchers.IO) {
            db.managedAppDao().deleteByPackage(appId)
        }
    }

    // --- People / Contact CRUD (Persisted in Room) ---

    fun addPeople(newPeople: List<PreviewPersonRule>) {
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
        }
    }

    fun importPickedContactUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val picked = coordinator.appsContactsAdapter.resolvePickedContact(uri) ?: return@launch
            val existing = db.managedContactDao().getAllOnce()
            if (existing.any { it.contactId == picked.lookupUriString }) return@launch
            val isPro = evaluateEntitlement().hasProAccess
            val pause = !isPro && existing.count { !it.pausedByFreeCap } >= FreeTierCapEngine.FREE_MAX_PEOPLE
            db.managedContactDao().upsert(
                ManagedContactEntity(
                    contactId = picked.lookupUriString,
                    displayName = picked.displayName,
                    initial = picked.displayName.firstOrNull()?.uppercase() ?: "?",
                    behaviorName = AlertBehavior.RING.name,
                    isVip = picked.isStarred,
                    ringtoneName = if (picked.currentCustomRingtone != null) "Custom" else "System Default",
                    hapticLabel = "Unavailable · Check",
                    pausedByFreeCap = pause,
                    revision = 1,
                    sortOrder = existing.size,
                ),
            )
            coordinator.appendLog(
                category = "CONTACTS",
                targetLabel = picked.displayName,
                statusBadge = "Picked (0 perm)",
                summary = "Added contact via zero-permission Android picker (Starred=${picked.isStarred}).",
            )
        }
    }

    fun updatePersonBehavior(personId: String, behavior: AlertBehavior) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(existing.copy(behaviorName = behavior.name, revision = existing.revision + 1))
        }
    }

    fun togglePersonVip(personId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(existing.copy(isVip = !existing.isVip, revision = existing.revision + 1))
        }
    }

    fun updatePersonRingtone(personId: String, ringtoneName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = db.managedContactDao().getAllOnce().firstOrNull { it.contactId == personId } ?: return@launch
            db.managedContactDao().upsert(existing.copy(ringtoneName = ringtoneName))
        }
    }

    fun removePerson(personId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            db.managedContactDao().deleteById(personId)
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

    fun previewSound(name: String, isRingtone: Boolean): String {
        val kind = if (isRingtone) "RINGTONE" else "NOTIFICATION"
        val safUri = customAudioAssets.value.firstOrNull {
            it.kind == kind && it.displayName.equals(name, ignoreCase = true)
        }?.uriString
        val res = coordinator.audioHapticAdapter.previewNotificationTone(
            toneLabel = name,
            isRingtone = isRingtone,
            customUriString = safUri,
        )
        viewModelScope.launch(Dispatchers.IO) {
            coordinator.appendLog("AUDIO", name, if (res.started) "Played" else "Respected OS", res.note)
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
