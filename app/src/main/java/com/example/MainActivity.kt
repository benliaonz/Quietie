package com.example

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionState
import com.example.poc.platform.AudioHapticPocAdapter
import com.example.poc.platform.QuietieMiniWidgetProvider
import com.example.poc.ui.QuietieViewModel
import com.example.poc.ui.toPreviewMode
import com.example.poc.ui.toPreviewState
import com.example.stagea.AddAppsSheet
import com.example.stagea.AddPeopleSheet
import com.example.stagea.AlertBehavior
import com.example.stagea.AppDetailSheet
import com.example.stagea.AppearanceLanguageView
import com.example.stagea.AudioHapticPickerSheet
import com.example.stagea.AuthorPinGateSheet
import com.example.stagea.AuthorTestingPanelSheet
import com.example.stagea.BrandLogoReviewView
import com.example.stagea.ContactDetailSheet
import com.example.stagea.DndPermissionGateSheet
import com.example.stagea.HealthCheckView
import com.example.stagea.HomeSegment
import com.example.stagea.HomeTabScreen
import com.example.stagea.MainTab
import com.example.stagea.NotificationListenerGateSheet
import com.example.stagea.OnboardingPreviewView
import com.example.stagea.OtherRulesSheet
import com.example.stagea.PermissionRevokedSheet
import com.example.stagea.PersonalAlertChannelsSheet
import com.example.stagea.PreviewEffectiveState
import com.example.stagea.PreviewModal
import com.example.stagea.PreviewSchedule
import com.example.stagea.PrivacyHelpSheet
import com.example.stagea.ProfileEditorView
import com.example.stagea.ProfilesTabScreen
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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val openHealthCheckOnLaunch =
            intent?.getBooleanExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, false) == true

        setContent {
            val viewModel: QuietieViewModel = viewModel()
            val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val baseThemeMode = remember(prefs.themeModeName) {
                runCatching { QuietieThemeMode.valueOf(prefs.themeModeName) }
                    .getOrDefault(QuietieThemeMode.ZEN)
            }
            val themeMode = remember(baseThemeMode, prefs.followSystemDark, systemDark) {
                if (!prefs.followSystemDark) {
                    baseThemeMode
                } else if (baseThemeMode == QuietieThemeMode.SOFT_UI || baseThemeMode == QuietieThemeMode.MIDNIGHT) {
                    if (systemDark) QuietieThemeMode.MIDNIGHT else QuietieThemeMode.SOFT_UI
                } else {
                    if (systemDark) QuietieThemeMode.ZEN_DARK else QuietieThemeMode.ZEN
                }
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
    val permissionGateReport by viewModel.permissionGateReport.collectAsStateWithLifecycle()
    val functionalCheckResult by viewModel.functionalCheckResult.collectAsStateWithLifecycle()
    val revokedAlertPending by viewModel.revokedAlertPending.collectAsStateWithLifecycle()

    val language = remember(prefs.languageCode) {
        runCatching { QuietieLanguage.valueOf(prefs.languageCode) }.getOrDefault(QuietieLanguage.EN)
    }
    val strings = remember(language) { stringsFor(language) }
    val entitlementEval = remember(prefs, apps, people) { viewModel.evaluateEntitlement() }
    val entitlement = entitlementEval.status.toPreviewMode()
    val authorTestingAvailable = remember { viewModel.isAuthorTestingAvailable() }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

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
    var autoOnboardingChecked by remember { mutableStateOf(false) }

    val savedOnboardingStage = remember(prefs.onboardingStageName) {
        runCatching { OnboardingStage.valueOf(prefs.onboardingStageName) }
            .getOrDefault(OnboardingStage.WELCOME)
    }

    // Automatically open 6-stage onboarding on fresh install (once persisted prefs have loaded)
    LaunchedEffect(prefs.initialSeedDone, prefs.onboardingCompleted, prefs.onboardingPaused) {
        if (prefs.initialSeedDone && !autoOnboardingChecked) {
            autoOnboardingChecked = true
            if (!prefs.onboardingCompleted && !prefs.onboardingPaused && !openHealthCheckInitially) {
                subRoute = SettingsSubRoute.ONBOARDING
            }
        }
    }

    // Show calm post-onboarding revocation recovery modal if DND access was turned off externally
    LaunchedEffect(revokedAlertPending) {
        if (revokedAlertPending && activeModal == null && subRoute != SettingsSubRoute.ONBOARDING) {
            activeModal = PreviewModal.PermissionRevoked
        }
    }

    // Reactive guard: never trap the user on a DND/Revoked sheet if Android reports DND is granted
    val dndGateState = permissionGateReport.record(ManagedPermission.DND_CORE).state
    LaunchedEffect(activeModal, envSnapshot.dndGranted, dndGateState) {
        when (activeModal) {
            PreviewModal.PermissionRevoked -> {
                if (envSnapshot.dndGranted) {
                    activeModal = null
                    snackbarHostState.showSnackbar("Do Not Disturb access restored.")
                }
            }
            PreviewModal.QuickDndAccess -> {
                if (envSnapshot.dndGranted &&
                    dndGateState != PermissionState.READY &&
                    dndGateState != PermissionState.VERIFYING &&
                    dndGateState != PermissionState.RESTRICTED
                ) {
                    viewModel.verifyDndIfNeededWhileSheetOpen()
                }
            }
            else -> Unit
        }
    }

    // Re-probe live Android permissions & system DND status automatically when returning from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppResumed(
                    onDndGrantCompleted = {
                        if (activeModal == PreviewModal.PermissionRevoked) {
                            activeModal = null
                        }
                        // When PreviewModal.QuickDndAccess is open, DndPermissionGateSheet enters READY,
                        // shows a brief tactile checkmark confirmation (~700ms), and auto-dismisses cleanly.
                    },
                    onDndRecoveryNeeded = {
                        if (subRoute != SettingsSubRoute.ONBOARDING) {
                            activeModal = PreviewModal.QuickDndAccess
                        }
                    },
                )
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

    // Live foreground BroadcastReceiver for external Android DND toggles (Quick Settings / OS Settings)
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action == NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED ||
                    action == NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED
                ) {
                    viewModel.onSystemDndChangedExternally()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    LaunchedEffect(subRoute) {
        if (subRoute == SettingsSubRoute.RESTORE_SETTINGS) {
            viewModel.loadRestorePlan()
        } else if (subRoute == SettingsSubRoute.HEALTH_CHECK) {
            viewModel.refreshProbes()
        }
    }

    // Zero-permission Android Phone Contact Picker (captures real phone number for CallScreeningService)
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val uri = result.data?.data
        if (uri != null) {
            viewModel.importPickedContactUri(uri)
        }
    }

    fun launchPhoneContactPicker() {
        runCatching {
            contactPickerLauncher.launch(viewModel.coordinator.appsContactsAdapter.createPickPhoneContactIntent())
        }
    }

    // Play-compliant ROLE_CALL_SCREENING request launcher (1-tap native dialog)
    val callScreeningRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshProbes()
        viewModel.onSystemDndChangedExternally()
    }

    fun launchCallScreeningRoleRequest() {
        val route = viewModel.preparePermissionRoute(ManagedPermission.CALL_SCREENING)
        val intent = route.intent
        if (intent != null) {
            runCatching { callScreeningRoleLauncher.launch(intent) }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Call Screening role is unavailable on this device.")
            }
        }
    }

    // Tier 2 on-demand POST_NOTIFICATIONS launcher — ONLY requested if user triggers listener self-test
    val postNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshProbes()
        if (granted) {
            viewModel.runLocalListenerSelfTest()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Notification permission is optional — only needed for the local self-test.")
            }
        }
    }

    // App notification permission launcher (prompts runtime dialog first; opens Quietie notification settings if denied/disabled)
    val appNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshProbes()
        if (!granted) {
            runCatching {
                context.startActivity(viewModel.coordinator.openAppNotificationSettingsIntent(context.packageName))
            }
        }
    }

    fun requestAppNotificationsPermission() {
        val permGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (permGranted && !envSnapshot.appNotificationsEnabled) {
            // Permission granted, but user disabled Quietie notifications in OS App Notification Settings
            runCatching {
                context.startActivity(viewModel.coordinator.openAppNotificationSettingsIntent(context.packageName))
            }
        } else if (!permGranted) {
            appNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshProbes()
        }
    }

    fun triggerListenerSelfTest() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.runLocalListenerSelfTest()
        } else {
            postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun launchManagedPermission(permission: ManagedPermission) {
        val route = viewModel.preparePermissionRoute(permission)
        val launched = viewModel.coordinator.intentRouter.launchRouteSafely(route)
        if (!launched) {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Could not open ${route.destinationLabel}. Follow the manual device guide.")
            }
        }
    }

    val supportsDirectRuleSettings = remember(liveState.ownedZenRuleId) {
        viewModel.supportsDirectZenRuleSettings()
    }

    fun repairDndRuleInApp(activateQuietAfterRepair: Boolean = false) {
        viewModel.repairAndVerifyDndRule(
            activateQuietAfterRepair = activateQuietAfterRepair,
        ) { passed, detail ->
            coroutineScope.launch {
                val msg = if (passed) strings.dndReadyTitle else detail
                snackbarHostState.showSnackbar(msg)
            }
        }
    }

    fun launchQuietieZenRuleSettings() {
        val route = viewModel.resolveQuietieRuleSettingsRoute()
        if (route.isAvailable && route.intent != null) {
            val launched = viewModel.coordinator.intentRouter.launchRouteSafely(route)
            if (launched) return
        }
        // Device (e.g., OPPO ColorOS) does not expose per-rule settings:
        // repair Quietie's rule directly in-app when DND access is already granted instead of looping back to DND list.
        if (envSnapshot.dndGranted) {
            repairDndRuleInApp(activateQuietAfterRepair = false)
        } else {
            launchManagedPermission(ManagedPermission.DND_CORE)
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

    val importedToneSubtitle = when (language) {
        QuietieLanguage.ZH_CN -> "本地导入提示音"
        QuietieLanguage.ZH_TW -> "本機匯入提示音"
        QuietieLanguage.EN -> "Custom audio"
    }
    val importedRingtoneSubtitle = when (language) {
        QuietieLanguage.ZH_CN -> "本地导入铃声"
        QuietieLanguage.ZH_TW -> "本機匯入鈴聲"
        QuietieLanguage.EN -> "Custom ringtone"
    }
    val importedTones = remember(customAudioAssets, importedToneSubtitle) {
        customAudioAssets.filter { it.kind == "NOTIFICATION" }.map { it.displayName to importedToneSubtitle }
    }
    val importedRingtones = remember(customAudioAssets, importedRingtoneSubtitle) {
        customAudioAssets.filter { it.kind == "RINGTONE" }.map { it.displayName to importedRingtoneSubtitle }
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
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp),
            )
        },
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
                                viewModel.completeOnboardingKeepNormal()
                                activeTab = MainTab.HOME
                                subRoute = SettingsSubRoute.NONE
                            },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                            dndGranted = envSnapshot.dndGranted,
                            notificationAccessGranted = envSnapshot.listenerEnabledInSettings,
                            onOpenDndSettings = { launchManagedPermission(ManagedPermission.DND_CORE) },
                            currentStage = savedOnboardingStage,
                            onChangeStage = { stage -> viewModel.setOnboardingStage(stage) },
                            onPauseToLimitedHome = {
                                viewModel.pauseOnboardingToLimitedHome()
                                activeTab = MainTab.HOME
                                subRoute = SettingsSubRoute.NONE
                            },
                            permissionGateReport = permissionGateReport,
                            oemFamily = viewModel.oemFamily,
                            functionalCheckResult = functionalCheckResult,
                            configuredApps = apps,
                            discoveredApps = discoveredLauncherApps,
                            configuredPeople = people,
                            onQuickAddApp = { app -> viewModel.addApps(listOf(app)) },
                            onLaunchContactPicker = { launchPhoneContactPicker() },
                            onRequestCallScreeningRole = { launchCallScreeningRoleRequest() },
                            onOpenUsageAccess = { activeModal = PreviewModal.UsageAccess },
                            onOpenQuietieRuleSettings = { launchQuietieZenRuleSettings() },
                            onRunSafeDndCheck = { viewModel.runSafeDndCheck() },
                            onPlaySoundTest = { viewModel.previewSound("Dew", isRingtone = false) },
                            onPlayVibrationTest = { viewModel.previewHaptic(HapticPatternSpec.DOUBLE_TAP) },
                            onPinMiniWidget = {
                                val pinned = QuietieMiniWidgetProvider.requestPinMiniWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            isFirstLaunchFlow = !prefs.onboardingCompleted,
                        )

                        SettingsSubRoute.APPEARANCE_LANGUAGE -> AppearanceLanguageView(
                            themeMode = themeMode,
                            language = language,
                            onSelectTheme = { viewModel.setThemeMode(it) },
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onBack = { subRoute = SettingsSubRoute.NONE },
                            hasProAccess = entitlementEval.hasProAccess,
                            onRequirePro = { activeModal = PreviewModal.ProPurchase },
                            followSystemDark = prefs.followSystemDark,
                            onToggleFollowSystemDark = { viewModel.setFollowSystemDark(it) },
                        )

                        SettingsSubRoute.SOUNDS_HUB -> SoundsHubView(
                            strings = strings,
                            onBack = {
                                viewModel.stopAudioHaptics()
                                subRoute = SettingsSubRoute.NONE
                            },
                            language = language,
                            hasProAccess = entitlementEval.hasProAccess,
                            importedTones = importedTones,
                            importedRingtones = importedRingtones,
                            onPreviewSoundAsync = { name, isRing, cb ->
                                viewModel.previewSoundAsync(name, isRingtone = isRing, onResult = cb)
                            },
                            onPreviewHapticAsync = { name, cb ->
                                viewModel.previewHapticAsync(HapticPatternSpec.fromDisplayName(name), onResult = cb)
                            },
                            onStopPreview = { viewModel.stopAudioHaptics() },
                            onImportCustomTone = {
                                pendingSafImportIsRingtone = false
                                pendingSafTargetId = null
                                runCatching { safAudioLauncher.launch(arrayOf("audio/*")) }
                            },
                            onImportCustomRingtone = {
                                pendingSafImportIsRingtone = true
                                pendingSafTargetId = null
                                runCatching { safAudioLauncher.launch(arrayOf("audio/*")) }
                            },
                            onRequirePro = { activeModal = PreviewModal.ProPurchase },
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
                            onRequestPinClassicWidget = {
                                val pinned = com.example.poc.platform.QuietieClassicWidgetProvider.requestPinClassicWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            onRequestPinProfilesWidget = {
                                val pinned = com.example.poc.platform.QuietieProfilesWidgetProvider.requestPinProfilesWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            language = language,
                        )

                        SettingsSubRoute.WIDGET_CONFIG -> WidgetConfigureView(
                            profiles = profiles,
                            onSave = { subRoute = SettingsSubRoute.WIDGETS },
                            onBack = { subRoute = SettingsSubRoute.WIDGETS },
                            language = language,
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
                            onOpenDndSettings = { launchManagedPermission(ManagedPermission.DND_CORE) },
                            onPinMiniWidget = {
                                val pinned = QuietieMiniWidgetProvider.requestPinMiniWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            onOpenContactPickerTest = { launchPhoneContactPicker() },
                            onPlaySoundTest = { viewModel.previewSound("Dew", isRingtone = false) },
                            onPlayHapticTest = { pattern -> viewModel.previewHaptic(pattern) },
                            onStopAudioHaptics = { viewModel.stopAudioHaptics() },
                            permissionGateReport = permissionGateReport,
                            oemFamily = viewModel.oemFamily,
                            functionalCheckResult = functionalCheckResult,
                            onRunSafeDndCheck = { viewModel.runSafeDndCheck() },
                            onRepairDndRule = { repairDndRuleInApp(activateQuietAfterRepair = false) },
                            supportsDirectRuleSettings = supportsDirectRuleSettings,
                            onOpenQuietieZenRuleSettings = { launchQuietieZenRuleSettings() },
                            onReconnectListener = { viewModel.reconnectNotificationListener() },
                            onRunListenerSelfTest = { triggerListenerSelfTest() },
                            onRequestCallScreeningRole = { launchCallScreeningRoleRequest() },
                            onOpenUsageAccess = { activeModal = PreviewModal.UsageAccess },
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
                                onSelectSegment = {
                                    if (segment != it) {
                                        viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                        segment = it
                                    }
                                },
                                onOpenQuickQuiet = {
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    activeModal = PreviewModal.QuickQuiet(expanded = false)
                                },
                                onOpenHealthCheck = { subRoute = SettingsSubRoute.HEALTH_CHECK },
                                onOpenAddApps = {
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    activeModal = PreviewModal.AddApps
                                },
                                onOpenAddPeople = {
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    activeModal = PreviewModal.AddPeople
                                },
                                onInlineUpdateAppBehavior = { appId, behavior ->
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    viewModel.updateAppBehavior(appId, behavior)
                                    if (behavior == AlertBehavior.RING && !prefs.soundGuidanceShown) {
                                        viewModel.markSoundGuidanceShown()
                                        val name = apps.firstOrNull { it.id == appId }?.name ?: "this app"
                                        activeModal = PreviewModal.SoundGuidance(name, isPerson = false)
                                    }
                                },
                                onInlineUpdatePersonBehavior = { personId, behavior ->
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    viewModel.updatePersonBehavior(personId, behavior)
                                },
                                onSelectApp = {
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    activeModal = PreviewModal.AppDetail(it.id)
                                },
                                onSelectPerson = {
                                    viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                                    activeModal = PreviewModal.ContactDetail(it.id)
                                },
                                onOpenOtherRules = { activeModal = PreviewModal.OtherRules },
                                onOpenStageAReview = {
                                    if (authorTestingAvailable) {
                                        activeModal = if (prefs.authorModeUnlocked) {
                                            PreviewModal.AuthorTestingPanel
                                        } else {
                                            PreviewModal.AuthorPinGate
                                        }
                                    }
                                },
                                dndGranted = envSnapshot.dndGranted,
                                onRequestDndAccess = { activeModal = PreviewModal.QuickDndAccess },
                                onRepairDndRule = { repairDndRuleInApp(activateQuietAfterRepair = false) },
                                callScreeningRoleHeld = envSnapshot.callScreeningRoleHeld,
                                onRequestCallScreeningRole = { launchCallScreeningRoleRequest() },
                                notificationAccessReady = envSnapshot.listenerEnabledInSettings && envSnapshot.listenerBoundLive,
                                onRequestNotificationAccess = { activeModal = PreviewModal.NotificationAccess },
                                appNotificationsEnabled = envSnapshot.appNotificationsEnabled,
                                onRequestAppNotifications = { requestAppNotificationsPermission() },
                                permissionGateReport = permissionGateReport,
                                onboardingPaused = prefs.onboardingPaused && !prefs.onboardingCompleted,
                                onResumeOnboarding = {
                                    viewModel.resumeOnboardingFromFirstIncomplete()
                                    subRoute = SettingsSubRoute.ONBOARDING
                                },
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
                                authorTestingAvailable = authorTestingAvailable,
                                authorModeUnlocked = prefs.authorModeUnlocked,
                                onOpenAuthorGate = { activeModal = PreviewModal.AuthorPinGate },
                                onOpenAuthorPanel = { activeModal = PreviewModal.AuthorTestingPanel },
                            )
                        }
                    }
                }
            }

            if (subRoute == SettingsSubRoute.NONE) {
                QuietieFloatingBottomDock(
                    activeTab = activeTab,
                    strings = strings,
                    onSelect = {
                        if (activeTab != it) {
                            viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK)
                            activeTab = it
                        }
                    },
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
                    onRemove = {
                        val removed = app
                        viewModel.removeApp(app.id)
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "${strings.removeAction} ${removed.name}",
                                actionLabel = strings.undoAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.restoreRemovedApp(removed)
                            }
                        }
                    },
                    onDismiss = { activeModal = null },
                )
            } else {
                activeModal = null
            }
        }

        PreviewModal.AddPeople -> AddPeopleSheet(
            existingIds = people.map { it.id }.toSet(),
            onAddSelected = { added -> viewModel.addPeople(added) },
            onLaunchSystemContactPicker = { launchPhoneContactPicker() },
            onDismiss = { activeModal = null },
        )

        is PreviewModal.ContactDetail -> {
            val person = people.firstOrNull { it.id == modal.personId }
            if (person != null) {
                ContactDetailSheet(
                    person = person,
                    strings = strings,
                    onToggleVip = { viewModel.togglePersonVip(person.id) },
                    onToggleOverrideSound = { viewModel.togglePersonOverrideSound(person.id) },
                    onUpdatePriorityLevel = { level -> viewModel.updatePersonPriorityLevel(person.id, level) },
                    onPriorityTick = { viewModel.playUiCue(AudioHapticPocAdapter.UiTactileCue.SOFT_TICK) },
                    onUpdateBehavior = { b -> viewModel.updatePersonBehavior(person.id, b) },
                    onOpenRingtonePicker = { activeModal = PreviewModal.RingtonePicker(person.id, person.ringtoneName) },
                    onOpenPersonalChannels = { activeModal = PreviewModal.PersonalChannels(person.name) },
                    onPreviewConflict = { activeModal = PreviewModal.Conflict("WhatsApp", person.name) },
                    onRemove = {
                        val removed = person
                        viewModel.removePerson(person.id)
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = "${strings.removeAction} ${removed.name}",
                                actionLabel = strings.undoAction,
                                duration = SnackbarDuration.Short,
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                viewModel.restoreRemovedPerson(removed)
                            }
                        }
                    },
                    onDismiss = { activeModal = null },
                    callScreeningRoleHeld = envSnapshot.callScreeningRoleHeld,
                    onRequestCallScreeningRole = { launchCallScreeningRoleRequest() },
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
            title = when (language) {
                QuietieLanguage.ZH_CN -> "通知提示音"
                QuietieLanguage.ZH_TW -> "通知提示音"
                QuietieLanguage.EN -> "Notification sound"
            },
            items = QuietiePreviewFixtures.notificationTones,
            extraImportedItems = importedTones,
            initialSelection = modal.current,
            proImportLabel = when (language) {
                QuietieLanguage.ZH_CN -> "从手机导入自定义提示音"
                QuietieLanguage.ZH_TW -> "從手機匯入自訂提示音"
                QuietieLanguage.EN -> "Choose your own sound"
            },
            duplicateLookup = { tone ->
                apps.filter { it.id != modal.targetAppId && it.soundName == tone }.map { it.name }
            },
            onPreviewItem = { chosen -> viewModel.previewSound(chosen, isRingtone = false) },
            onPreviewAsync = { chosen, cb -> viewModel.previewSoundAsync(chosen, isRingtone = false, onResult = cb) },
            onStopPreview = { viewModel.stopAudioHaptics() },
            hasProAccess = entitlementEval.hasProAccess,
            onRequirePro = { activeModal = PreviewModal.ProPurchase },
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
            language = language,
        )

        is PreviewModal.RingtonePicker -> AudioHapticPickerSheet(
            title = when (language) {
                QuietieLanguage.ZH_CN -> "来电铃声"
                QuietieLanguage.ZH_TW -> "來電鈴聲"
                QuietieLanguage.EN -> "Call ringtone"
            },
            items = QuietiePreviewFixtures.ringtones,
            extraImportedItems = importedRingtones,
            initialSelection = modal.current,
            proImportLabel = when (language) {
                QuietieLanguage.ZH_CN -> "从手机导入自定义铃声"
                QuietieLanguage.ZH_TW -> "從手機匯入自訂鈴聲"
                QuietieLanguage.EN -> "Choose your own ringtone"
            },
            onPreviewItem = { chosen -> viewModel.previewSound(chosen, isRingtone = true) },
            onPreviewAsync = { chosen, cb -> viewModel.previewSoundAsync(chosen, isRingtone = true, onResult = cb) },
            onStopPreview = { viewModel.stopAudioHaptics() },
            hasProAccess = entitlementEval.hasProAccess,
            onRequirePro = { activeModal = PreviewModal.ProPurchase },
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
            language = language,
        )

        is PreviewModal.HapticPicker -> AudioHapticPickerSheet(
            title = when (language) {
                QuietieLanguage.ZH_CN -> "震动模式"
                QuietieLanguage.ZH_TW -> "震動模式"
                QuietieLanguage.EN -> "Vibration pattern"
            },
            items = QuietiePreviewFixtures.haptics,
            initialSelection = modal.current,
            proImportLabel = "",
            showPreviewToggle = false,
            onPreviewItem = { chosen ->
                viewModel.previewHaptic(HapticPatternSpec.fromDisplayName(chosen))
            },
            onPreviewAsync = { chosen, cb ->
                viewModel.previewHapticAsync(HapticPatternSpec.fromDisplayName(chosen), onResult = cb)
            },
            onStopPreview = { viewModel.stopAudioHaptics() },
            hasProAccess = entitlementEval.hasProAccess,
            onRequirePro = { activeModal = PreviewModal.ProPurchase },
            onSelectDone = { chosen ->
                viewModel.stopAudioHaptics()
                modal.targetAppId?.let { id -> viewModel.updateAppHaptic(id, chosen) }
            },
            onDismiss = {
                viewModel.stopAudioHaptics()
                activeModal = null
            },
            language = language,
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

        PreviewModal.QuickDndAccess -> DndPermissionGateSheet(
            actionSummary = pendingDndAction?.label ?: "Quiet mode",
            dndRecord = permissionGateReport.record(ManagedPermission.DND_CORE),
            oemFamily = viewModel.oemFamily,
            functionalCheckResult = functionalCheckResult,
            onOpenDndSettings = { launchManagedPermission(ManagedPermission.DND_CORE) },
            onOpenRuleSettings = { launchQuietieZenRuleSettings() },
            onRunSafeDndCheck = { viewModel.runSafeDndCheck() },
            onRepairDndRule = {
                repairDndRuleInApp(activateQuietAfterRepair = pendingDndAction != null)
            },
            supportsDirectRuleSettings = supportsDirectRuleSettings,
            strings = strings,
            onDismiss = {
                viewModel.clearPendingDndAction()
                activeModal = null
            },
            onReadyAutoDismissed = {
                activeModal = null
                val note = if (liveState.effectiveMode == EffectiveModeState.QUIET) {
                    "${strings.dndReadyTitle} · ${strings.stateQuiet}"
                } else {
                    strings.dndReadyTitle
                }
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(note)
                }
            },
        )

        PreviewModal.PermissionRevoked -> PermissionRevokedSheet(
            oemFamily = viewModel.oemFamily,
            onRestoreAccess = {
                viewModel.dismissRevokedAlert()
                activeModal = PreviewModal.QuickDndAccess
                launchManagedPermission(ManagedPermission.DND_CORE)
            },
            onContinueLimited = {
                viewModel.dismissRevokedAlert()
                activeModal = null
            },
        )

        PreviewModal.NotificationAccess -> NotificationListenerGateSheet(
            listenerRecord = permissionGateReport.record(ManagedPermission.NOTIFICATION_LISTENER),
            oemFamily = viewModel.oemFamily,
            functionalCheckResult = functionalCheckResult,
            onOpenDirectSettings = { launchManagedPermission(ManagedPermission.NOTIFICATION_LISTENER) },
            onReconnectService = { viewModel.reconnectNotificationListener() },
            onRunSelfTest = { triggerListenerSelfTest() },
            onDismiss = { activeModal = null },
        )

        PreviewModal.UsageAccess -> UsageAccessSheet(
            isGranted = envSnapshot.usageAccessGranted,
            onOpenSettings = { launchManagedPermission(ManagedPermission.USAGE_ACCESS) },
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
            isAuthorTestingAvailable = authorTestingAvailable,
            isAuthorUnlocked = prefs.authorModeUnlocked,
            onTriggerAuthorGate = {
                activeModal = if (prefs.authorModeUnlocked) {
                    PreviewModal.AuthorTestingPanel
                } else {
                    PreviewModal.AuthorPinGate
                }
            },
        )

        PreviewModal.AuthorPinGate -> AuthorPinGateSheet(
            onVerifyPin = { code -> viewModel.verifyAndUnlockAuthorMode(code) },
            onSuccess = { activeModal = PreviewModal.AuthorTestingPanel },
            onDismiss = { activeModal = null },
        )

        PreviewModal.AuthorTestingPanel -> AuthorTestingPanelSheet(
            currentMode = entitlement,
            activeAppsCount = apps.count { !it.pausedByFreeCap },
            activePeopleCount = people.count { !it.pausedByFreeCap },
            onSelectFree = { viewModel.authorSwitchToFree() },
            onSelectTrial = { viewModel.startFreeTrial() },
            onSelectTrialExpired = {
                viewModel.authorSimulateTrialExpired()
                activeModal = PreviewModal.TrialExpiry
            },
            onSelectPro = { viewModel.unlockProLifetimeDemo() },
            onLockAuthorMode = { viewModel.lockAuthorMode() },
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
