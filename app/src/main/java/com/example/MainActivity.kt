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
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.runtime.CompositionLocalProvider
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
import com.example.stagea.AppearanceView
import com.example.stagea.LanguageView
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
import com.example.stagea.LocalQuietieLanguage
import com.example.stagea.QuietieLocalization
import com.example.stagea.WidgetManualFallbackSheet
import com.example.stagea.WidgetsPreviewView
import com.example.stagea.stringsFor
import com.example.stagea.tr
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
                } else when (baseThemeMode) {
                    QuietieThemeMode.ZEN, QuietieThemeMode.ZEN_DARK ->
                        if (systemDark) QuietieThemeMode.ZEN_DARK else QuietieThemeMode.ZEN
                    QuietieThemeMode.SOFT_UI, QuietieThemeMode.MIDNIGHT ->
                        if (systemDark) QuietieThemeMode.MIDNIGHT else QuietieThemeMode.SOFT_UI
                    else -> baseThemeMode
                }
            }

            var appearancePreviewMode by remember { mutableStateOf<QuietieThemeMode?>(null) }
            val effectiveThemeMode = appearancePreviewMode ?: themeMode

            LaunchedEffect(themeMode, prefs.initialSeedDone) {
                if (prefs.initialSeedDone) {
                    viewModel.syncWidgetTheme(themeMode)
                }
            }

            SideEffect {
                val style = if (effectiveThemeMode.isDark) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            val appLanguage = remember(prefs.languageCode) {
                runCatching { QuietieLanguage.valueOf(prefs.languageCode) }.getOrDefault(QuietieLanguage.EN)
            }

            QuietieTheme(mode = effectiveThemeMode) {
                CompositionLocalProvider(LocalQuietieLanguage provides appLanguage) {
                    QuietieAppShell(
                        viewModel = viewModel,
                        themeMode = themeMode,
                        previewThemeMode = appearancePreviewMode,
                        onPreviewTheme = { appearancePreviewMode = it },
                        openHealthCheckInitially = openHealthCheckOnLaunch,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuietieAppShell(
    viewModel: QuietieViewModel,
    themeMode: QuietieThemeMode,
    previewThemeMode: QuietieThemeMode?,
    onPreviewTheme: (QuietieThemeMode?) -> Unit,
    openHealthCheckInitially: Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val prefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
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
    val resolvedRoutes by viewModel.resolvedRoutes.collectAsStateWithLifecycle()
    val permissionSimulation by viewModel.permissionSimulation.collectAsStateWithLifecycle()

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

    val savedOnboardingStage = remember(prefs.onboardingStageName) {
        runCatching { OnboardingStage.valueOf(prefs.onboardingStageName) }
            .getOrDefault(OnboardingStage.WELCOME)
    }

    // Strict first-launch gate: user MUST complete welcome/setup before accessing main app UI
    val requiresMandatoryOnboarding = prefsLoaded && !prefs.onboardingCompleted && !openHealthCheckInitially
    val effectiveSubRoute = if (requiresMandatoryOnboarding) SettingsSubRoute.ONBOARDING else subRoute

    // Show calm post-onboarding revocation recovery modal if DND access was turned off externally
    LaunchedEffect(revokedAlertPending, effectiveSubRoute) {
        if (revokedAlertPending && activeModal == null && effectiveSubRoute != SettingsSubRoute.ONBOARDING) {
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
                    snackbarHostState.showSnackbar(
                        language.tr(
                            "Do Not Disturb access restored.",
                            "勿扰权限已恢复。",
                            "勿擾權限已恢復。",
                        ),
                    )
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
                        if (effectiveSubRoute != SettingsSubRoute.ONBOARDING) {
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

    // Zero-permission Android Phone Contact Picker (captures real phone number + contact photo)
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

    // Zero-permission Android Photo Picker for custom contact avatars (Google Play compliant)
    var avatarStatusMessage by remember { mutableStateOf<String?>(null) }
    var pendingAvatarPhotoPersonId by remember { mutableStateOf<String?>(null) }
    val avatarPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val targetId = pendingAvatarPhotoPersonId
        pendingAvatarPhotoPersonId = null
        if (uri != null && targetId != null) {
            viewModel.updatePersonAvatarFromPhotoUri(targetId, uri) { saved ->
                avatarStatusMessage = if (saved) {
                    language.tr("Photo updated", "头像已更新", "頭像已更新")
                } else {
                    language.tr("Couldn't load that photo", "无法读取该照片", "無法讀取該照片")
                }
            }
        }
    }

    // Contact Picker fallback when auto-match by URI/phone/name didn't locate a photo
    var pendingContactPhotoSyncPersonId by remember { mutableStateOf<String?>(null) }
    val contactPhotoSyncPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val targetId = pendingContactPhotoSyncPersonId
        pendingContactPhotoSyncPersonId = null
        val uri = result.data?.data
        if (uri != null && targetId != null) {
            viewModel.syncPersonAvatarFromPickedContactUri(targetId, uri) { synced ->
                avatarStatusMessage = if (synced) {
                    language.tr("Synced contact photo", "已同步通讯录头像", "已同步聯絡人頭像")
                } else {
                    language.tr("No photo found on that contact", "该通讯录联系人暂无头像", "該聯絡人暫無大頭貼")
                }
            }
        }
    }

    fun runAuthorizedContactPhotoSync(personId: String) {
        viewModel.trySilentSyncPersonAvatar(personId) { synced ->
            if (synced) {
                avatarStatusMessage = language.tr("Synced contact photo", "已同步通讯录头像", "已同步聯絡人頭像")
                viewModel.backfillMissingContactAvatars()
            } else {
                pendingContactPhotoSyncPersonId = personId
                runCatching {
                    contactPhotoSyncPickerLauncher.launch(
                        viewModel.coordinator.appsContactsAdapter.createPickPhoneContactIntent(),
                    )
                }
            }
        }
    }

    // On-demand READ_CONTACTS launcher — ONLY requested when user taps "Sync from Contacts"
    var pendingContactsPermPersonId by remember { mutableStateOf<String?>(null) }
    val readContactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val targetId = pendingContactsPermPersonId
        pendingContactsPermPersonId = null
        if (granted && targetId != null) {
            runAuthorizedContactPhotoSync(targetId)
        } else if (!granted) {
            avatarStatusMessage = language.tr(
                "Contacts permission needed to read contact photos — or choose from Photos above.",
                "需要通讯录权限以读取联系人头像，也可直接从上方相册选择。",
                "需要聯絡人權限以讀取大頭貼，也可直接從上方相簿選擇。",
            )
        }
    }

    fun launchAvatarPhotoPicker(personId: String) {
        avatarStatusMessage = null
        pendingAvatarPhotoPersonId = personId
        runCatching {
            avatarPhotoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }

    fun syncAvatarFromContacts(personId: String) {
        avatarStatusMessage = null
        if (viewModel.isReadContactsGranted()) {
            runAuthorizedContactPhotoSync(personId)
        } else {
            pendingContactsPermPersonId = personId
            readContactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    // Play-compliant ROLE_CALL_SCREENING request launcher (1-tap native dialog)
    val callScreeningRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onCallScreeningActivityResult()
    }

    fun launchCallScreeningRoleRequest() {
        val route = viewModel.preparePermissionRoute(ManagedPermission.CALL_SCREENING)
        val intent = route.intent
        if (intent != null) {
            val launched = runCatching {
                callScreeningRoleLauncher.launch(intent)
                true
            }.getOrDefault(false)
            if (!launched) {
                viewModel.markPermissionLaunchFailed(ManagedPermission.CALL_SCREENING)
            }
        } else {
            viewModel.markPermissionLaunchFailed(ManagedPermission.CALL_SCREENING)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    language.tr(
                        "Call Screening role is unavailable on this device.",
                        "当前设备不支持来电筛选权限。",
                        "目前裝置不支援來電篩選權限。",
                    ),
                )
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
                snackbarHostState.showSnackbar(
                    language.tr(
                        "Notification permission is optional — only needed for the local self-test.",
                        "通知权限为可选项，仅在执行本地自检时需要。",
                        "通知權限為可選項，僅在執行本機自檢時需要。",
                    ),
                )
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
            viewModel.markPermissionLaunchFailed(permission)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    language.tr(
                        "Could not open ${route.destinationLabel}. Follow the manual device guide.",
                        "无法自动跳转系统设置，请按照下方步骤手动开启。",
                        "無法自動跳轉系統設定，請按照下方步驟手動開啟。",
                    ),
                )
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
                val msg = if (passed) strings.dndReadyTitle else QuietieLocalization.statusNote(detail, language)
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
    val activeQuickDuration = liveState.manualOverrideDurationLabel?.let {
        QuietieLocalization.durationLabel(it, language)
    }
    val activeProfileId = if (liveState.activeProfileId == "normal") "quiet" else liveState.activeProfileId
    val activeProfileObj = profiles.firstOrNull { it.id == activeProfileId }
    val activeProfileName = if (activeProfileObj != null) {
        QuietieLocalization.profileName(activeProfileObj.id, activeProfileObj.name, language)
    } else {
        strings.stateQuiet
    }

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

    BackHandler(enabled = effectiveSubRoute != SettingsSubRoute.NONE && effectiveSubRoute != SettingsSubRoute.ONBOARDING) {
        if (subRoute == SettingsSubRoute.APPEARANCE) {
            onPreviewTheme(null)
        }
        subRoute = when (subRoute) {
            SettingsSubRoute.RECENT_ACTIVITY -> SettingsSubRoute.HEALTH_CHECK
            SettingsSubRoute.WIDGET_CONFIG -> SettingsSubRoute.WIDGETS
            else -> SettingsSubRoute.NONE
        }
    }
    BackHandler(enabled = effectiveSubRoute == SettingsSubRoute.NONE && activeTab != MainTab.HOME) {
        activeTab = MainTab.HOME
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
            if (prefsLoaded && effectiveSubRoute == SettingsSubRoute.ONBOARDING) {
                com.example.stagea.OnboardingMorningMistBackdrop()
            } else if (prefsLoaded && effectiveSubRoute == SettingsSubRoute.NONE) {
                com.example.stagea.FlagshipMainAmbientBackdrop()
            }
            if (!prefsLoaded && !openHealthCheckInitially) {
                // Avoid flashing main Home screen before DataStore determines onboarding state
                Box(modifier = Modifier.fillMaxSize())
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 4.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when (effectiveSubRoute) {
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
                            onBack = {
                                if (!requiresMandatoryOnboarding) {
                                    subRoute = SettingsSubRoute.NONE
                                }
                            },
                            dndGranted = envSnapshot.dndGranted,
                            notificationAccessGranted = envSnapshot.listenerEnabledInSettings,
                            onOpenDndSettings = { launchManagedPermission(ManagedPermission.DND_CORE) },
                            currentStage = savedOnboardingStage,
                            onChangeStage = { stage -> viewModel.setOnboardingStage(stage) },
                            onPauseToLimitedHome = {
                                if (!requiresMandatoryOnboarding) {
                                    subRoute = SettingsSubRoute.NONE
                                }
                            },
                            permissionGateReport = permissionGateReport,
                            oemFamily = viewModel.oemFamily,
                            functionalCheckResult = functionalCheckResult,
                            configuredApps = apps,
                            discoveredApps = discoveredLauncherApps,
                            configuredPeople = people,
                            onQuickAddApp = { app -> viewModel.addApps(listOf(app)) },
                            onRemoveApp = { appId -> viewModel.removeApp(appId) },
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
                            onPinClassicWidget = {
                                val pinned = com.example.poc.platform.QuietieClassicWidgetProvider.requestPinClassicWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            onPinProfilesWidget = {
                                val pinned = com.example.poc.platform.QuietieProfilesWidgetProvider.requestPinProfilesWidget(context)
                                if (!pinned) activeModal = PreviewModal.WidgetManualFallback
                            },
                            isFirstLaunchFlow = requiresMandatoryOnboarding,
                            selectedLanguage = language,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            languageStepCompleted = prefs.onboardingLanguageChosen,
                            resolvedDndRouteKind = resolvedRoutes[ManagedPermission.DND_CORE]?.routeKind,
                            onExitSetupKeepProgress = {
                                if (requiresMandatoryOnboarding) {
                                    (context as? android.app.Activity)?.finish()
                                } else {
                                    subRoute = SettingsSubRoute.NONE
                                }
                            },
                            onOpenDiagnostics = if (!requiresMandatoryOnboarding) {
                                { subRoute = SettingsSubRoute.HEALTH_CHECK }
                            } else null,
                            activeSimulationLabel = if (authorTestingAvailable && permissionSimulation.active) {
                                permissionSimulation.activeScenarioLabel
                            } else null,
                            onResetSimulation = if (authorTestingAvailable) {
                                { viewModel.resetPermissionSimulation() }
                            } else null,
                            onCompleteLanguageStep = { viewModel.setOnboardingLanguageChosen(true) },
                            onReturnToLanguageStep = { viewModel.setOnboardingLanguageChosen(false) },
                            onCancelDndVerification = { viewModel.cancelPendingPermissionVerification() },
                            onRemovePerson = { personId -> viewModel.removePerson(personId) },
                        )

                        SettingsSubRoute.APPEARANCE -> AppearanceView(
                            themeMode = themeMode,
                            language = language,
                            onSelectTheme = { viewModel.setThemeMode(it) },
                            onBack = {
                                onPreviewTheme(null)
                                subRoute = SettingsSubRoute.NONE
                            },
                            hasProAccess = entitlementEval.hasProAccess,
                            onRequirePro = { activeModal = PreviewModal.ProPurchase },
                            followSystemDark = prefs.followSystemDark,
                            onToggleFollowSystemDark = { viewModel.setFollowSystemDark(it) },
                            previewThemeMode = previewThemeMode,
                            onPreviewTheme = onPreviewTheme,
                        )

                        SettingsSubRoute.LANGUAGE -> LanguageView(
                            language = language,
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onBack = { subRoute = SettingsSubRoute.NONE },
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
                            themeMode = themeMode,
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
                            onOpenApps = {
                                subRoute = SettingsSubRoute.NONE
                                activeTab = MainTab.HOME
                                segment = HomeSegment.APPS
                            },
                            onOpenPeople = {
                                subRoute = SettingsSubRoute.NONE
                                activeTab = MainTab.HOME
                                segment = HomeSegment.PEOPLE
                            },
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
                                        val name = apps.firstOrNull { it.id == appId }?.name
                                            ?: language.tr("this app", "此应用", "此應用")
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
                                appsCount = apps.size,
                                peopleCount = people.size,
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
                                onOpenStageAReview = {
                                    if (authorTestingAvailable) {
                                        activeModal = PreviewModal.StageAReview
                                    }
                                },
                                authorTestingAvailable = authorTestingAvailable,
                                authorModeUnlocked = prefs.authorModeUnlocked,
                                onOpenAuthorGate = { activeModal = PreviewModal.AuthorPinGate },
                                onOpenAuthorPanel = { activeModal = PreviewModal.AuthorTestingPanel },
                            )
                        }
                    }
                }
            }

            if (effectiveSubRoute == SettingsSubRoute.NONE) {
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
                    onToggleRepeatCaller = { viewModel.togglePersonRepeatCaller(person.id) },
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
                    onDismiss = {
                        avatarStatusMessage = null
                        activeModal = null
                    },
                    callScreeningRoleHeld = envSnapshot.callScreeningRoleHeld,
                    onRequestCallScreeningRole = { launchCallScreeningRoleRequest() },
                    onChoosePhotoFromGallery = { launchAvatarPhotoPicker(person.id) },
                    onSyncPhotoFromContacts = { syncAvatarFromContacts(person.id) },
                    onRemovePhoto = {
                        avatarStatusMessage = null
                        viewModel.removePersonAvatar(person.id)
                    },
                    onSelectMonogramTone = { toneKey ->
                        avatarStatusMessage = null
                        viewModel.updatePersonMonogramTone(person.id, toneKey)
                    },
                    avatarStatusMessage = avatarStatusMessage,
                    onClearAvatarStatus = { avatarStatusMessage = null },
                    onSaveProfile = { name, phone, phone2, relation, note ->
                        viewModel.updatePersonProfile(
                            personId = person.id,
                            displayName = name,
                            phoneNumber = phone,
                            secondaryPhoneNumber = phone2,
                            relationshipTag = relation,
                            personalNote = note,
                        )
                    },
                    onPreviewAlert = { viewModel.previewPersonAlert(person) },
                    onStopPreview = { viewModel.stopAudioHaptics() },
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
            actionSummary = QuietieLocalization.pendingDndActionLabel(pendingDndAction, language),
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
            resolvedRouteKind = resolvedRoutes[ManagedPermission.DND_CORE]?.routeKind,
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
            permissionSimulation = permissionSimulation,
            onApplyPermissionSimulation = { sim -> viewModel.applyPermissionSimulation(sim) },
            onResetPermissionSimulation = { viewModel.resetPermissionSimulation() },
            onSimulateExitAndResume = { stage ->
                viewModel.simulateExitAndResumeOnboarding(stage)
                subRoute = SettingsSubRoute.ONBOARDING
            },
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
