package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.platform.QuietieMiniWidgetProvider
import com.example.poc.platform.QuietieNotificationListenerService
import com.example.poc.ui.QuietieViewModel
import com.example.poc.ui.toPreviewMode
import com.example.poc.ui.toPreviewState
import com.example.stagea.AddAppsSheet
import com.example.stagea.AddPeopleSheet
import com.example.stagea.AlertBehavior
import com.example.stagea.AppDetailSheet
import com.example.stagea.AppearanceLanguageView
import com.example.stagea.AudioHapticPickerSheet
import com.example.stagea.BrandLogoReviewView
import com.example.stagea.ContactDetailSheet
import com.example.stagea.HealthCheckView
import com.example.stagea.HomeSegment
import com.example.stagea.HomeTabScreen
import com.example.stagea.MainTab
import com.example.stagea.NotificationAccessSheet
import com.example.stagea.OnboardingPreviewView
import com.example.stagea.OtherRulesSheet
import com.example.stagea.PersonalAlertChannelsSheet
import com.example.stagea.PreviewEffectiveState
import com.example.stagea.PreviewModal
import com.example.stagea.PreviewSchedule
import com.example.stagea.PrivacyHelpSheet
import com.example.stagea.ProfileEditorView
import com.example.stagea.ProfilesTabScreen
import com.example.stagea.QuickDndAccessSheet
import com.example.stagea.QuickQuietSheet
import com.example.stagea.QuietieFloatingBottomDock
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietiePreviewFixtures
import com.example.stagea.QuietieProSheet
import com.example.stagea.RecentActivityView
import com.example.stagea.ResolveConflictSheet
import com.example.stagea.RestoreSettingsView
import com.example.stagea.RuleRestrictedSheet
import com.example.stagea.ScheduleEditorView
import com.example.stagea.ScheduleOverlapSheet
import com.example.stagea.ScheduleTabScreen
import com.example.stagea.SettingsSubRoute
import com.example.stagea.SettingsTabScreen
import com.example.stagea.SoundGuidanceSheet
import com.example.stagea.SoundsHubView
import com.example.stagea.StageAReviewSheet
import com.example.stagea.TrialExpirySheet
import com.example.stagea.TrialIntroSheet
import com.example.stagea.UsageAccessSheet
import com.example.stagea.WidgetConfigureView
import com.example.stagea.WidgetManualFallbackSheet
import com.example.stagea.WidgetsPreviewView
import com.example.stagea.stringsFor
import com.example.ui.theme.QuietieTheme
import com.example.ui.theme.QuietieThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openHealthCheckOnLaunch =
            intent?.getBooleanExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, false) == true

        setContent {
            val viewModel: QuietieViewModel = viewModel()
            val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
            val themeMode = remember(prefs.themeModeName) {
                runCatching { QuietieThemeMode.valueOf(prefs.themeModeName) }
                    .getOrDefault(QuietieThemeMode.ZEN)
            }

            SideEffect {
                val style = if (themeMode.isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            QuietieTheme(mode = themeMode) {
                QuietieAppShell(
                    viewModel = viewModel,
                    themeMode = themeMode,
                    openHealthCheckInitially = openHealthCheckOnLaunch,
                )
            }
        }
    }
}

@Composable
private fun QuietieAppShell(
    viewModel: QuietieViewModel,
    themeMode: QuietieThemeMode,
    openHealthCheckInitially: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val customAudioAssets by viewModel.customAudioAssets.collectAsStateWithLifecycle()
    val recentActivity by viewModel.recentActivity.collectAsStateWithLifecycle()
    val envSnapshot by viewModel.envSnapshot.collectAsStateWithLifecycle()
    val capabilityItems by viewModel.capabilities.collectAsStateWithLifecycle()
    val discoveredLauncherApps by viewModel.discoveredLauncherApps.collectAsStateWithLifecycle()
    val restorePlan by viewModel.restorePlan.collectAsStateWithLifecycle()
    val restoreResultNote by viewModel.restoreResultNote.collectAsStateWithLifecycle()
    val otherAppsPolicy by viewModel.otherAppsPolicy.collectAsStateWithLifecycle()
    val otherCallersPolicy by viewModel.otherCallersPolicy.collectAsStateWithLifecycle()
    val pendingDndAction by viewModel.pendingDndAction.collectAsStateWithLifecycle()

    val language = remember(prefs.languageCode) {
        runCatching { QuietieLanguage.valueOf(prefs.languageCode) }.getOrDefault(QuietieLanguage.EN)
    }
    val strings = remember(language) { stringsFor(language) }
    val entitlementEval = remember(prefs, apps, people) { viewModel.evaluateEntitlement() }
    val entitlement = entitlementEval.status.toPreviewMode()

    var previewStateOverride by remember { mutableStateOf<PreviewEffectiveState?>(null) }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subRoute by remember {
        mutableStateOf(if (openHealthCheckInitially) SettingsSubRoute.HEALTH_CHECK else SettingsSubRoute.NONE)
    }
    var segment by remember { mutableStateOf(HomeSegment.APPS) }
    var pendingSchedule by remember { mutableStateOf<PreviewSchedule?>(null) }
    var activeModal by remember { mutableStateOf<PreviewModal?>(null) }
    var pendingSafImportIsRingtone by remember { mutableStateOf(false) }
    var pendingSafTargetId by remember { mutableStateOf<String?>(null) }

    // Re-probe live Android permissions when returning from Android Settings; auto-complete pending Quiet activation
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed {
                    if (activeModal == PreviewModal.QuickDndAccess) {
                        activeModal = null
                    }
                }
            } else if (event == Lifecycle.Event.ON_STOP) {
                viewModel.stopAudioHaptics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopAudioHaptics()
        }
    }

    LaunchedEffect(subRoute) {
        if (subRoute == SettingsSubRoute.RESTORE_SETTINGS) {
            viewModel.loadRestorePlan()
        } else if (subRoute == SettingsSubRoute.HEALTH_CHECK) {
            viewModel.refreshProbes()
        }
    }

    // Zero-permission Android native Contact Picker (PE-01)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact(),
    ) { uri ->
        if (uri != null) {
            viewModel.importPickedContactUri(uri)
        }
    }

    // Zero-permission Android Storage Access Framework (SAF) audio import (Pro · AU-01/AU-02)
    val safAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val isRingtone = pendingSafImportIsRingtone
            val targetId = pendingSafTargetId
            viewModel.importSafAudio(uri, isRingtone = isRingtone) { importedName ->
                if (isRingtone && targetId != null) {
                    viewModel.updatePersonRingtone(targetId, importedName)
                } else if (!isRingtone && targetId != null) {
                    viewModel.updateAppSound(targetId, importedName)
                }
            }
        }
    }

    val effectiveState = previewStateOverride ?: liveState.effectiveMode.toPreviewState()
    val activeQuickDuration = liveState.manualOverrideDurationLabel
    val activeProfileId = if (liveState.activeProfileId == "normal") "quiet" else liveState.activeProfileId
    val activeProfileName = profiles.firstOrNull { it.id == activeProfileId }?.name ?: strings.stateQuiet

    val importedTones = remember(customAudioAssets) {
        customAudioAssets.filter { it.kind == "NOTIFICATION" }.map { it.displayName to "Imported audio (SAF)" }
    }
    val importedRingtones = remember(customAudioAssets) {
        customAudioAssets.filter { it.kind == "RINGTONE" }.map { it.displayName to "Imported ringtone (SAF)" }
    }

    BackHandler(enabled = subRoute != SettingsSubRoute.NONE) {
        subRoute = when (subRoute) {
            SettingsSubRoute.RECENT_ACTIVITY -> SettingsSubRoute.HEALTH_CHECK
            SettingsSubRoute.WIDGET_CONFIG -> SettingsSubRoute.WIDGETS
            else -> SettingsSubRoute.NONE
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when (subRoute) {
                        SettingsSubRoute.BRAND_LOGO -> BrandLogoReviewView(
                            strings = strings,
                            onSelectTheme = { viewModel.setThemeMode(it) },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.ONBOARDING -> OnboardingPreviewView(
                            strings = strings,
                            onOpenAddApps = { activeModal = PreviewModal.AddApps },
                            onOpenAddPeople = { activeModal = PreviewModal.AddPeople },
                            onOpenNotificationRationale = { activeModal = PreviewModal.NotificationAccess },
                            onOpenWidgetManualFallback = { activeModal = PreviewModal.WidgetManualFallback },
                            onOpenTrialIntro = { activeModal = PreviewModal.TrialIntro },
                            onFinishToHomeNormal = {
                                previewStateOverride = null
                                activeTab = MainTab.HOME
                                subRoute = SettingsSubRoute.NONE
                            },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                            dndGranted = envSnapshot.dndGranted,
                            notificationAccessGranted = envSnapshot.listenerEnabledInSettings,
                            onOpenDndSettings = {
                                runCatching {
                                    context.startActivity(viewModel.coordinator.dndAdapter.openPolicyAccessSettingsIntent())
                                }
                            },
                        )

                        SettingsSubRoute.APPEARANCE_LANGUAGE -> AppearanceLanguageView(
                            themeMode = themeMode,
                            language = language,
                            onSelectTheme = { viewModel.setThemeMode(it) },
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.SOUNDS_HUB -> SoundsHubView(
                            strings = strings,
                            onOpenSoundPicker = { activeModal = PreviewModal.SoundPicker(null, "Dew") },
                            onOpenRingtonePicker = { activeModal = PreviewModal.RingtonePicker(null, "Sunrise") },
                            onOpenHapticPicker = { activeModal = PreviewModal.HapticPicker(null, "Double Tap") },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.WIDGETS -> WidgetsPreviewView(
                            strings = strings,
                            onOpenConfigure = { subRoute = SettingsSubRoute.WIDGET_CONFIG },
                            onOpenManualFallback = { activeModal = PreviewModal.WidgetManualFallback },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                            onRequestPinWidget = {
                                val pinned = QuietieMiniWidgetProvider.requestPinMiniWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                        )

                        SettingsSubRoute.WIDGET_CONFIG -> WidgetConfigureView(
                            profiles = profiles,
                            onSave = { subRoute = SettingsSubRoute.WIDGETS },
                            onBack = { subRoute = SettingsSubRoute.WIDGETS },
                        )

                        SettingsSubRoute.HEALTH_CHECK -> HealthCheckView(
                            strings = strings,
                            onOpenNotificationRationale = { activeModal = PreviewModal.NotificationAccess },
                            onOpenRecentActivity = { subRoute = SettingsSubRoute.RECENT_ACTIVITY },
                            onOpenRestoreSettings = { subRoute = SettingsSubRoute.RESTORE_SETTINGS },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                            envSnapshot = envSnapshot,
                            capabilities = capabilityItems,
                            liveStatusNote = liveState.lastStatusNote,
                            onRefreshProbe = { viewModel.refreshProbes() },
                            onOpenDndSettings = {
                                runCatching {
                                    context.startActivity(viewModel.coordinator.dndAdapter.openPolicyAccessSettingsIntent())
                                }
                            },
                            onPinMiniWidget = {
                                val pinned = QuietieMiniWidgetProvider.requestPinMiniWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            onOpenContactPickerTest = {
                                runCatching { contactPickerLauncher.launch(null) }
                            },
                            onPlaySoundTest = { viewModel.previewSound("Dew", isRingtone = false) },
                            onPlayHapticTest = { pattern -> viewModel.previewHaptic(pattern) },
                            onStopAudioHaptics = { viewModel.stopAudioHaptics() },
                        )

                        SettingsSubRoute.RECENT_ACTIVITY -> RecentActivityView(
                            records = recentActivity,
                            onClear = { viewModel.clearActivityLog() },
                            onBack = { subRoute = SettingsSubRoute.HEALTH_CHECK },
                        )

                        SettingsSubRoute.RESTORE_SETTINGS -> RestoreSettingsView(
                            restorePlan = restorePlan,
                            restoreResultNote = restoreResultNote,
                            onConfirmRestore = {
                                previewStateOverride = null
                                viewModel.executeRestoreOriginalSettings()
                            },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.PROFILE_EDITOR -> ProfileEditorView(
                            appsCount = apps.size,
                            peopleCount = people.size,
                            onOpenOtherRules = { activeModal = PreviewModal.OtherRules },
                            onSaveProfile = { name, startFrom ->
                                val error = viewModel.createCustomProfile(name, startFrom)
                                if (error == null) {
                                    subRoute = SettingsSubRoute.NONE
                                }
                            },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.SCHEDULE_EDITOR -> ScheduleEditorView(
                            profiles = profiles,
                            existingSchedules = schedules,
                            onTriggerOverlap = { candidate, existing ->
                                pendingSchedule = candidate
                                activeModal = PreviewModal.ScheduleOverlap(
                                    candidateName = candidate.name,
                                    existingName = existing.name,
                                    window = "${candidate.startTime}–${candidate.endTime}",
                                )
                            },
                            onSaveSchedule = { sch ->
                                val overlap = viewModel.findScheduleOverlap(sch)
                                if (overlap != null) {
                                    pendingSchedule = sch
                                    activeModal = PreviewModal.ScheduleOverlap(
                                        candidateName = sch.name,
                                        existingName = overlap.name,
                                        window = "${sch.startTime}–${sch.endTime}",
                                    )
                                } else {
                                    viewModel.saveSchedule(sch)
                                    subRoute = SettingsSubRoute.NONE
                                }
                            },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                        )

                        SettingsSubRoute.NONE -> when (activeTab) {
                            MainTab.HOME -> HomeTabScreen(
                                effectiveState = effectiveState,
                                activeProfileName = activeProfileName,
                                activeQuickDuration = activeQuickDuration,
                                segment = segment,
                                apps = apps,
                                people = people,
                                otherAppsPolicy = otherAppsPolicy,
                                otherCallersPolicy = otherCallersPolicy,
                                strings = strings,
                                onToggleMainSwitch = {
                                    previewStateOverride = null
                                    viewModel.toggleMainSwitch {
                                        activeModal = PreviewModal.QuickDndAccess
                                    }
                                },
                                onSelectSegment = { segment = it },
                                onOpenQuickQuiet = { activeModal = PreviewModal.QuickQuiet(expanded = false) },
                                onOpenHealthCheck = { subRoute = SettingsSubRoute.HEALTH_CHECK },
                                onOpenAddApps = { activeModal = PreviewModal.AddApps },
                                onOpenAddPeople = { activeModal = PreviewModal.AddPeople },
                                onInlineUpdateAppBehavior = { appId, behavior ->
                                    viewModel.updateAppBehavior(appId, behavior)
                                    if (behavior == AlertBehavior.RING && !prefs.soundGuidanceShown) {
                                        viewModel.markSoundGuidanceShown()
                                        val name = apps.firstOrNull { it.id == appId }?.name ?: "this app"
                                        activeModal = PreviewModal.SoundGuidance(name, isPerson = false)
                                    }
                                },
                                onInlineUpdatePersonBehavior = { personId, behavior ->
                                    viewModel.updatePersonBehavior(personId, behavior)
                                },
                                onSelectApp = { activeModal = PreviewModal.AppDetail(it.id) },
                                onSelectPerson = { activeModal = PreviewModal.ContactDetail(it.id) },
                                onOpenOtherRules = { activeModal = PreviewModal.OtherRules },
                                onOpenStageAReview = { activeModal = PreviewModal.StageAReview },
                            )

                            MainTab.PROFILES -> ProfilesTabScreen(
                                effectiveState = effectiveState,
                                activeProfileId = activeProfileId,
                                profiles = profiles,
                                strings = strings,
                                onSelectProfile = { profile ->
                                    previewStateOverride = null
                                    viewModel.activateProfile(profile) {
                                        activeModal = PreviewModal.QuickDndAccess
                                    }
                                },
                                onCreateProfile = {
                                    if (entitlementEval.hasProAccess) {
                                        subRoute = SettingsSubRoute.PROFILE_EDITOR
                                    } else {
                                        activeModal = PreviewModal.ProPurchase
                                    }
                                },
                                onDeleteCustomProfile = { id -> viewModel.deleteCustomProfile(id) },
                            )

                            MainTab.SCHEDULE -> ScheduleTabScreen(
                                schedules = schedules,
                                manualOverrideUntil = if (effectiveState == PreviewEffectiveState.QUIET) activeQuickDuration else null,
                                strings = strings,
                                onAddSchedule = {
                                    if (entitlementEval.hasProAccess) {
                                        subRoute = SettingsSubRoute.SCHEDULE_EDITOR
                                    } else {
                                        activeModal = PreviewModal.ProPurchase
                                    }
                                },
                                onToggleSchedule = { id -> viewModel.toggleSchedule(id) },
                                onEndManualQuiet = {
                                    previewStateOverride = null
                                    viewModel.toggleMainSwitch {}
                                },
                                onAddSampleSchedule = {
                                    viewModel.saveSchedule(QuietiePreviewFixtures.sampleScheduleBedtime)
                                },
                                onOpenHelp = { activeModal = PreviewModal.HelpSupport },
                            )

                            MainTab.SETTINGS -> SettingsTabScreen(
                                themeMode = themeMode,
                                language = language,
                                entitlement = entitlement,
                                strings = strings,
                                onNavigateSub = { subRoute = it },
                                onOpenPrivacy = { activeModal = PreviewModal.PrivacyInfo },
                                onOpenHelp = { activeModal = PreviewModal.HelpSupport },
                                onOpenPro = {
                                    activeModal = if (entitlementEval.requiresFreeCapSelection) {
                                        PreviewModal.TrialExpiry
                                    } else {
                                        PreviewModal.ProPurchase
                                    }
                                },
                                onOpenStageAReview = { activeModal = PreviewModal.StageAReview },
                            )
                        }
                    }
                }
            }

            if (subRoute == SettingsSubRoute.NONE) {
                QuietieFloatingBottomDock(
                    activeTab = activeTab,
                    strings = strings,
                    onSelect = { activeTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 600.dp),
                )
            }
        }
    }

    // Modal Bottom Sheets
    when (val modal = activeModal) {
        null -> Unit

        PreviewModal.AddApps -> AddAppsSheet(
            existingIds = apps.map { it.id }.toSet(),
            discoveredApps = discoveredLauncherApps,
            onOpenUsageRationale = { activeModal = PreviewModal.UsageAccess },
            onAddSelected = { added -> viewModel.addApps(added) },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.AppDetail -> {
            val app = apps.firstOrNull { it.id == modal.appId }
            if (app != null) {
                val dupes = apps.filter { it.id != app.id && it.soundName == app.soundName }.map { it.name }
                AppDetailSheet(
                    app = app,
                    duplicateSoundApps = dupes,
                    strings = strings,
                    onUpdateBehavior = { b -> viewModel.updateAppBehavior(app.id, b) },
                    onOpenSoundPicker = { activeModal = PreviewModal.SoundPicker(app.id, app.soundName) },
                    onOpenHapticPicker = { activeModal = PreviewModal.HapticPicker(app.id, app.hapticName) },
                    onOpenAndroidChannelSettings = {
                        runCatching {
                            context.startActivity(viewModel.coordinator.openAppNotificationSettingsIntent(app.id))
                        }
                    },
                    onPreviewBlocked = { activeModal = PreviewModal.RuleRestricted(app.name) },
                    onTogglePin = { viewModel.toggleAppPin(app.id) },
                    onRemove = { viewModel.removeApp(app.id) },
                    onDismiss = { activeModal = null },
                )
            } else {
                activeModal = null
            }
        }

        PreviewModal.AddPeople -> AddPeopleSheet(
            existingIds = people.map { it.id }.toSet(),
            onAddSelected = { added -> viewModel.addPeople(added) },
            onLaunchSystemContactPicker = {
                runCatching { contactPickerLauncher.launch(null) }
            },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.ContactDetail -> {
            val person = people.firstOrNull { it.id == modal.personId }
            if (person != null) {
                ContactDetailSheet(
                    person = person,
                    strings = strings,
                    onToggleVip = { viewModel.togglePersonVip(person.id) },
                    onUpdateBehavior = { b -> viewModel.updatePersonBehavior(person.id, b) },
                    onOpenRingtonePicker = { activeModal = PreviewModal.RingtonePicker(person.id, person.ringtoneName) },
                    onOpenPersonalChannels = { activeModal = PreviewModal.PersonalChannels(person.name) },
                    onPreviewConflict = { activeModal = PreviewModal.Conflict("WhatsApp", person.name) },
                    onRemove = { viewModel.removePerson(person.id) },
                    onDismiss = { activeModal = null },
                )
            } else {
                activeModal = null
            }
        }

        is PreviewModal.PersonalChannels -> PersonalAlertChannelsSheet(
            personName = modal.personName,
            onDismiss = { activeModal = null },
        )

        PreviewModal.OtherRules -> OtherRulesSheet(
            otherApps = otherAppsPolicy,
            otherCallers = otherCallersPolicy,
            onSave = { a, c -> viewModel.updateOtherRules(a, c) },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.Conflict -> ResolveConflictSheet(
            appName = modal.appName,
            personName = modal.personName,
            strings = strings,
            onResolve = {
                viewModel.saveConflictResolution(
                    profileId = activeProfileId,
                    appId = modal.appName,
                    personId = modal.personName,
                    winner = AlertBehavior.RING,
                )
                activeModal = null
            },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.RuleRestricted -> RuleRestrictedSheet(
            ruleTitle = modal.ruleTitle,
            onReviewSettings = {
                activeModal = null
                subRoute = SettingsSubRoute.HEALTH_CHECK
            },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.SoundGuidance -> SoundGuidanceSheet(
            targetName = modal.targetName,
            onChooseSound = {
                activeModal = if (modal.isPerson) {
                    PreviewModal.RingtonePicker(null, "Sunrise")
                } else {
                    PreviewModal.SoundPicker(null, "Dew")
                }
            },
            onKeepSystemSound = { activeModal = null },
        )

        is PreviewModal.QuickQuiet -> QuickQuietSheet(
            initialExpanded = modal.expanded,
            onStart = { durationLabel ->
                previewStateOverride = null
                activeModal = null
                viewModel.startQuickQuiet(durationLabel) {
                    activeModal = PreviewModal.QuickDndAccess
                }
            },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.SoundPicker -> AudioHapticPickerSheet(
            title = "Notification sound",
            items = QuietiePreviewFixtures.notificationTones,
            extraImportedItems = importedTones,
            initialSelection = modal.current,
            proImportLabel = "Choose your own sound",
            duplicateLookup = { tone ->
                apps.filter { it.id != modal.targetAppId && it.soundName == tone }.map { it.name }
            },
            onPreviewItem = { chosen -> viewModel.previewSound(chosen, isRingtone = false) },
            onImportCustomAudio = {
                pendingSafImportIsRingtone = false
                pendingSafTargetId = modal.targetAppId
                runCatching { safAudioLauncher.launch(arrayOf("audio/*")) }
            },
            onSelectDone = { chosen ->
                viewModel.stopAudioHaptics()
                modal.targetAppId?.let { id -> viewModel.updateAppSound(id, chosen) }
            },
            onDismiss = {
                viewModel.stopAudioHaptics()
                activeModal = null
            },
        )

        is PreviewModal.RingtonePicker -> AudioHapticPickerSheet(
            title = "Call ringtone",
            items = QuietiePreviewFixtures.ringtones,
            extraImportedItems = importedRingtones,
            initialSelection = modal.current,
            proImportLabel = "Choose your own ringtone",
            onPreviewItem = { chosen -> viewModel.previewSound(chosen, isRingtone = true) },
            onImportCustomAudio = {
                pendingSafImportIsRingtone = true
                pendingSafTargetId = modal.targetPersonId
                runCatching { safAudioLauncher.launch(arrayOf("audio/*")) }
            },
            onSelectDone = { chosen ->
                viewModel.stopAudioHaptics()
                modal.targetPersonId?.let { id -> viewModel.updatePersonRingtone(id, chosen) }
            },
            onDismiss = {
                viewModel.stopAudioHaptics()
                activeModal = null
            },
        )

        is PreviewModal.HapticPicker -> AudioHapticPickerSheet(
            title = "Vibration pattern",
            items = QuietiePreviewFixtures.haptics,
            initialSelection = modal.current,
            proImportLabel = "Custom pattern",
            showPreviewToggle = false,
            onPreviewItem = { chosen ->
                viewModel.previewHaptic(HapticPatternSpec.fromDisplayName(chosen))
            },
            onSelectDone = { chosen ->
                viewModel.stopAudioHaptics()
                modal.targetAppId?.let { id -> viewModel.updateAppHaptic(id, chosen) }
            },
            onDismiss = {
                viewModel.stopAudioHaptics()
                activeModal = null
            },
        )

        is PreviewModal.ScheduleOverlap -> ScheduleOverlapSheet(
            candidateName = modal.candidateName,
            existingName = modal.existingName,
            window = modal.window,
            onResolve = {
                pendingSchedule?.let { sch -> viewModel.saveSchedule(sch) }
                pendingSchedule = null
                activeModal = null
                subRoute = SettingsSubRoute.NONE
            },
            onDismiss = {
                pendingSchedule = null
                activeModal = null
            },
        )

        PreviewModal.QuickDndAccess -> QuickDndAccessSheet(
            actionSummary = pendingDndAction?.label ?: "Quiet mode",
            onOpenDndSettings = {
                runCatching {
                    context.startActivity(viewModel.coordinator.dndAdapter.openPolicyAccessSettingsIntent())
                }
            },
            onDismiss = {
                viewModel.clearPendingDndAction()
                activeModal = null
            },
        )

        PreviewModal.NotificationAccess -> NotificationAccessSheet(
            onOpenSettings = {
                runCatching { context.startActivity(QuietieNotificationListenerService.openListenerSettingsIntent()) }
            },
            onDismiss = { activeModal = null },
        )

        PreviewModal.UsageAccess -> UsageAccessSheet(
            isGranted = envSnapshot.usageAccessGranted,
            onOpenSettings = {
                runCatching { context.startActivity(viewModel.coordinator.appsContactsAdapter.openUsageAccessSettingsIntent()) }
            },
            onDismiss = { activeModal = null },
        )

        PreviewModal.WidgetManualFallback -> WidgetManualFallbackSheet(onDismiss = { activeModal = null })

        PreviewModal.TrialIntro -> TrialIntroSheet(
            onStartTrial = {
                viewModel.startFreeTrial()
                activeModal = null
            },
            onDismiss = { activeModal = null },
        )

        PreviewModal.ProPurchase -> QuietieProSheet(
            strings = strings,
            onUnlockPreview = {
                viewModel.unlockProLifetimeDemo()
                activeModal = null
            },
            onOpenTrial = { activeModal = PreviewModal.TrialIntro },
            onDismiss = { activeModal = null },
        )

        PreviewModal.TrialExpiry -> TrialExpirySheet(
            apps = apps,
            people = people,
            onConfirmSelection = { keptApps, keptPeople ->
                viewModel.applyTrialExpiryFreeSelection(keptApps, keptPeople)
                activeModal = null
            },
            onUnlockPro = { activeModal = PreviewModal.ProPurchase },
            onDismiss = { activeModal = null },
        )

        PreviewModal.PrivacyInfo -> PrivacyHelpSheet(isPrivacy = true, onDismiss = { activeModal = null })
        PreviewModal.HelpSupport -> PrivacyHelpSheet(isPrivacy = false, onDismiss = { activeModal = null })

        PreviewModal.StageAReview -> StageAReviewSheet(
            themeMode = themeMode,
            language = language,
            effectiveState = effectiveState,
            entitlement = entitlement,
            strings = strings,
            onSelectTheme = { viewModel.setThemeMode(it) },
            onSelectLanguage = { viewModel.setLanguage(it) },
            onSelectState = { previewStateOverride = it },
            onCycleEntitlement = {
                when (entitlementEval.status) {
                    com.example.poc.domain.EntitlementStatus.FREE -> viewModel.startFreeTrial()
                    com.example.poc.domain.EntitlementStatus.TRIAL_ACTIVE -> viewModel.unlockProLifetimeDemo()
                    else -> viewModel.applyTrialExpiryFreeSelection(
                        apps.take(3).map { it.id }.toSet(),
                        people.take(3).map { it.id }.toSet(),
                    )
                }
            },
            onOpenOnboarding = { subRoute = SettingsSubRoute.ONBOARDING },
            onOpenBrandLogo = { subRoute = SettingsSubRoute.BRAND_LOGO },
            onOpenTrialExpiry = { activeModal = PreviewModal.TrialExpiry },
            onDismiss = { activeModal = null },
        )
    }
}
