package com.example.stagea

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionRouteKind
import com.example.poc.permission.PermissionState
import com.example.ui.theme.LocalQuietieColors
import kotlinx.coroutines.delay

/**
 * 6-Stage V1.2 First-Time Onboarding Flow (Section 11):
 * Stage 1: Welcome
 * Stage 2: Enable Core DND (PVG-gated, auto-verifying on return, OEM-guided recovery, pauseable)
 * Stage 3: My Apps (real launcher apps + optional skippable Usage Access)
 * Stage 4: My People (zero-permission phone contact picker + contextual 1-tap Call Screening role)
 * Stage 5: Verify & Finish (layered Level A/B/C DND check + real audio/vibration preview + honest call test)
 * Stage 6: Add Your Quiet Button (1×1 widget pin + Quick Settings Tile hint + Normal finish)
 */
@Composable
fun OnboardingPreviewView(
    strings: QuietieStrings,
    onOpenAddApps: () -> Unit,
    onOpenAddPeople: () -> Unit,
    onOpenNotificationRationale: () -> Unit,
    onOpenWidgetManualFallback: () -> Unit,
    onOpenTrialIntro: () -> Unit,
    onFinishToHomeNormal: () -> Unit,
    onBack: () -> Unit,
    dndGranted: Boolean = false,
    notificationAccessGranted: Boolean = false,
    onOpenDndSettings: () -> Unit = {},
    currentStage: OnboardingStage = OnboardingStage.WELCOME,
    onChangeStage: (OnboardingStage) -> Unit = {},
    onPauseToLimitedHome: () -> Unit = onFinishToHomeNormal,
    permissionGateReport: PermissionGateReport? = null,
    oemFamily: DeviceOemFamily = DeviceOemFamily.GENERIC_ANDROID_15,
    functionalCheckResult: FunctionalCheckResult? = null,
    configuredApps: List<PreviewAppRule> = QuietiePreviewFixtures.initialApps,
    discoveredApps: List<PreviewAppRule> = emptyList(),
    configuredPeople: List<PreviewPersonRule> = emptyList(),
    onQuickAddApp: (PreviewAppRule) -> Unit = {},
    onRemoveApp: (String) -> Unit = {},
    onLaunchContactPicker: () -> Unit = onOpenAddPeople,
    onRemovePerson: (String) -> Unit = {},
    onRequestCallScreeningRole: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {},
    onOpenQuietieRuleSettings: () -> Unit = onOpenDndSettings,
    onRunSafeDndCheck: () -> Unit = {},
    onPlaySoundTest: () -> String = { "Played locally" },
    onPlayVibrationTest: () -> String = { "Played locally" },
    onPinMiniWidget: () -> Unit = onOpenWidgetManualFallback,
    onPinClassicWidget: () -> Unit = onOpenWidgetManualFallback,
    onPinProfilesWidget: () -> Unit = onOpenWidgetManualFallback,
    isFirstLaunchFlow: Boolean = false,
    selectedLanguage: QuietieLanguage = LocalQuietieLanguage.current,
    onSelectLanguage: (QuietieLanguage) -> Unit = {},
    languageStepCompleted: Boolean = !isFirstLaunchFlow,
    onCompleteLanguageStep: () -> Unit = {},
    onReturnToLanguageStep: () -> Unit = {},
    onCancelDndVerification: () -> Unit = {},
    resolvedDndRouteKind: PermissionRouteKind? = null,
    onExitSetupKeepProgress: (() -> Unit)? = null,
    onOpenDiagnostics: (() -> Unit)? = null,
    activeSimulationLabel: String? = null,
    onResetSimulation: (() -> Unit)? = null,
) {
    val extra = LocalQuietieColors.current
    val lang = selectedLanguage
    var localStage by remember { mutableStateOf(OnboardingStage.WELCOME) }
    var localLanguageChosen by remember { mutableStateOf(false) }
    var backBlockedHintVisible by remember { mutableStateOf(false) }

    val activeStage = if (isFirstLaunchFlow) currentStage else localStage
    val isLanguageStep = if (isFirstLaunchFlow) !languageStepCompleted else !localLanguageChosen

    fun goTo(next: OnboardingStage) {
        backBlockedHintVisible = false
        if (!isFirstLaunchFlow) localStage = next
        onChangeStage(next)
    }

    val dndRecord = permissionGateReport?.record(ManagedPermission.DND_CORE)
    val callRecord = permissionGateReport?.record(ManagedPermission.CALL_SCREENING)
    val usageRecord = permissionGateReport?.record(ManagedPermission.USAGE_ACCESS)
    val dndCopy = remember(dndRecord, lang) { dndRecord?.let { QuietieLocalization.permissionRecord(it, lang) } }
    val effectiveDndRouteKind = resolvedDndRouteKind
        ?: dndRecord?.routeKind
        ?: PermissionRouteKind.PERMISSION_APP_LIST

    val isDndReady = dndRecord?.state == PermissionState.READY || (dndRecord == null && dndGranted)
    val isDndVerifying = dndRecord?.state == PermissionState.VERIFYING
    val isDndRestricted = dndRecord?.state == PermissionState.RESTRICTED
    val isDndRecovery = dndRecord?.state == PermissionState.DENIED ||
        dndRecord?.state == PermissionState.REVOKED ||
        dndRecord?.state == PermissionState.UNAVAILABLE
    val isDndFunctionalIssue = dndRecord?.state == PermissionState.FUNCTIONAL_FAILURE ||
        dndRecord?.state == PermissionState.FUNCTION_CHECK_REQUIRED
    val isCallControlReady = callRecord?.state == PermissionState.READY
    val isCallControlUnavailable = callRecord?.state == PermissionState.UNAVAILABLE
    val isCallControlVerifying = callRecord?.state == PermissionState.VERIFYING

    fun goBackOneStep() {
        when {
            isLanguageStep -> {
                if (isFirstLaunchFlow) {
                    backBlockedHintVisible = true
                } else {
                    onBack()
                }
            }
            activeStage == OnboardingStage.WELCOME -> {
                backBlockedHintVisible = false
                if (isFirstLaunchFlow) {
                    onReturnToLanguageStep()
                } else {
                    localLanguageChosen = false
                }
            }
            activeStage == OnboardingStage.VERIFY_AND_FINISH && (isCallControlReady || isCallControlUnavailable) -> {
                goTo(OnboardingStage.MY_PEOPLE)
            }
            else -> {
                if (activeStage == OnboardingStage.ENABLE_CORE_DND) {
                    onCancelDndVerification()
                }
                goTo(activeStage.previousStage())
            }
        }
    }

    // Intercept system Back gesture/button so onboarding always steps backward one stage
    // and NEVER skips into the main app interface during mandatory first-launch setup.
    BackHandler(enabled = true) {
        goBackOneStep()
    }

    var soundTested by remember { mutableStateOf(false) }
    var vibrationTested by remember { mutableStateOf(false) }
    var testFeedback by remember { mutableStateOf<String?>(null) }

    // Auto-advance from Stage 2 with gentle green check animation (~700ms) and double-advance guard
    var sawNonReadyInStage2 by remember { mutableStateOf(false) }
    var hasAutoAdvancedStage2 by remember { mutableStateOf(false) }
    LaunchedEffect(activeStage, isDndReady, isLanguageStep) {
        if (activeStage != OnboardingStage.ENABLE_CORE_DND) {
            hasAutoAdvancedStage2 = false
        } else if (!isLanguageStep) {
            if (!isDndReady) {
                sawNonReadyInStage2 = true
                hasAutoAdvancedStage2 = false
            } else if (sawNonReadyInStage2 && !hasAutoAdvancedStage2) {
                hasAutoAdvancedStage2 = true
                delay(700L)
                goTo(OnboardingStage.MY_APPS)
            }
        }
    }

    // Auto-advance from Call Control mandatory step (~700ms) with double-advance guard
    var sawNonReadyInCallControl by remember { mutableStateOf(false) }
    var hasAutoAdvancedCallControl by remember { mutableStateOf(false) }
    var callControlAttempted by remember { mutableStateOf(false) }
    LaunchedEffect(activeStage, isCallControlReady, isLanguageStep) {
        if (activeStage != OnboardingStage.ENABLE_CALL_CONTROL) {
            hasAutoAdvancedCallControl = false
        } else if (!isLanguageStep) {
            if (!isCallControlReady) {
                sawNonReadyInCallControl = true
                hasAutoAdvancedCallControl = false
            } else if (sawNonReadyInCallControl && !hasAutoAdvancedCallControl) {
                hasAutoAdvancedCallControl = true
                delay(700L)
                goTo(OnboardingStage.VERIFY_AND_FINISH)
            }
        }
    }

    val totalSteps = 8
    val displayStepNumber = if (isLanguageStep) 1 else (activeStage.stageNumber.coerceIn(1, 7) + 1)

    var showWidgetSizePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("onboarding_v12_root"),
    ) {
        // Option A ultra-light minimal top bar: floating frosted back circle + whisper-thin hairline progress
        OnboardingMinimalTopBar(
            currentStep = displayStepNumber,
            totalSteps = totalSteps,
            showBackButton = !(isFirstLaunchFlow && isLanguageStep),
            onBack = { goBackOneStep() },
            trailing = when {
                !isLanguageStep && activeStage == OnboardingStage.WELCOME -> {
                    {
                        Surface(
                            onClick = {
                                if (isFirstLaunchFlow) onReturnToLanguageStep() else localLanguageChosen = false
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.75f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("onboarding_change_language_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = tr("Change language", "切换语言", "切換語言"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = when (lang) {
                                        QuietieLanguage.EN -> "EN"
                                        QuietieLanguage.ZH_CN -> "简中"
                                        QuietieLanguage.ZH_TW -> "繁中"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                !isFirstLaunchFlow && activeStage != OnboardingStage.ADD_QUIET_BUTTON -> {
                    {
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("onboarding_pause_button"),
                        ) {
                            Text(
                                text = tr("Close", "关闭", "關閉"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                else -> null
            },
        )

        // Scrollable atmospheric body
        LazyColumn(
            contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isLanguageStep) {
                        // STEP 1: LANGUAGE SELECTION (Luminous Q1-C mist halo + harmonized frosted language cards)
                        Spacer(modifier = Modifier.height(6.dp))
                        LuminousLogoMistHero(size = 152.dp, logoSize = 52.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        OnboardingStepHeader(
                            title = tr("Choose your language", "选择你的语言", "選擇你的語言"),
                            subtitle = "Language · 简体中文 · 繁體中文",
                        )
                        Spacer(modifier = Modifier.height(22.dp))

                        val languageChoices = listOf(
                            Triple(QuietieLanguage.EN, "English", "Quiet on your terms."),
                            Triple(QuietieLanguage.ZH_CN, "简体中文", "按你的方式，静享此刻。"),
                            Triple(QuietieLanguage.ZH_TW, "繁體中文", "按你的方式，靜享此刻。"),
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            languageChoices.forEach { (option, title, subtitle) ->
                                val isSelected = lang == option
                                Surface(
                                    onClick = {
                                        backBlockedHintVisible = false
                                        onSelectLanguage(option)
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (isSelected) {
                                        extra.primaryButtonBg.copy(alpha = 0.13f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) {
                                            extra.primaryButtonBg
                                        } else {
                                            Color.White.copy(alpha = 0.90f)
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 62.dp)
                                        .testTag("on00_lang_${option.name.lowercase()}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 13.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Normal,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (isSelected) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(extra.primaryButtonBg),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = tr("Selected", "已选", "已選"),
                                                    tint = extra.primaryButtonText,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f)),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (backBlockedHintVisible) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = extra.warningBg,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tr(
                                        "Please complete setup before entering Quietie.",
                                        "请先完成初始配置，再进入应用主界面。",
                                        "請先完成初始設定，再進入應用主介面。",
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extra.warningText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    } else when (activeStage) {
                        // STEP 2: WELCOME (Option A Panel 1 — Luminous Q1-C Mist Hero + 3 frosted promise badges)
                        OnboardingStage.WELCOME -> {
                            Spacer(modifier = Modifier.height(12.dp))
                            LuminousLogoMistHero(size = 184.dp, logoSize = 62.dp)
                            Spacer(modifier = Modifier.height(24.dp))
                            OnboardingStepHeader(
                                title = strings.slogan,
                                subtitle = tr(
                                    "Silence noise while keeping the apps and people that matter.",
                                    "静享片刻宁静，同时不错过真正重要的应用与人。",
                                    "靜享片刻寧靜，同時不錯過真正重要的應用與人。",
                                ),
                                isHeroTitle = true,
                            )
                            Spacer(modifier = Modifier.height(30.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                FrostedPromiseBadge(
                                    icon = Icons.Outlined.CheckCircle,
                                    label = tr("1 core\npermission", "仅需 1 项\n核心权限", "僅需 1 項\n核心權限"),
                                    modifier = Modifier.weight(1f),
                                )
                                FrostedPromiseBadge(
                                    icon = Icons.Outlined.VerifiedUser,
                                    label = tr("100%\non-device", "100%\n本地隐私", "100%\n本機隱私"),
                                    modifier = Modifier.weight(1f),
                                )
                                FrostedPromiseBadge(
                                    icon = Icons.Outlined.TouchApp,
                                    label = tr("One-tap\nanytime", "随时一键\n自由开启", "隨時一鍵\n自由開啟"),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // STEP 3: ENABLE CORE DND (Option A Panel 2 — Frosted Shield Hero + 3-step frosted card)
                        OnboardingStage.ENABLE_CORE_DND -> {
                            val oemSpec = remember(oemFamily, lang) {
                                QuietieLocalization.oemGuidance(
                                    permission = ManagedPermission.DND_CORE,
                                    base = DeviceCompatibilityAdvisor.guidanceFor(ManagedPermission.DND_CORE, oemFamily),
                                    showBackgroundTip = false,
                                    lang = lang,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                when {
                                    isDndVerifying -> {
                                        val isSyncDelayed = dndRecord?.failureCategory == FailureCategory.SYNC_DELAYED
                                        Spacer(modifier = Modifier.height(22.dp))
                                        CircularProgressIndicator(
                                            color = extra.primaryButtonBg,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(48.dp),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        OnboardingStepHeader(
                                            title = if (isSyncDelayed) {
                                                tr("Syncing with Android…", "正在等待系统同步…", "正在等待系統同步…")
                                            } else {
                                                tr("Verifying Quiet readiness", "正在核验勿扰就绪状态", "正在核驗勿擾就緒狀態")
                                            },
                                            subtitle = if (isSyncDelayed) {
                                                tr(
                                                    "Some devices take a moment to update after toggling. Checking automatically…",
                                                    "部分机型切换开关后需要片刻同步，正在自动复检…",
                                                    "部分機型切換開關後需要片刻同步，正在自動複檢…",
                                                )
                                            } else {
                                                tr(
                                                    "Confirming Android permission and Quietie's dedicated rule...",
                                                    "正在确认系统勿扰授权与 Quietie 专属规则…",
                                                    "正在確認系統勿擾授權與 Quietie 專屬規則…",
                                                )
                                            },
                                        )
                                        if (!activeSimulationLabel.isNullOrBlank() && onResetSimulation != null) {
                                            SimulationActiveBanner(
                                                label = activeSimulationLabel,
                                                onReset = onResetSimulation,
                                            )
                                        }
                                    }

                                    isDndReady -> {
                                        Spacer(modifier = Modifier.height(14.dp))
                                        PermissionVerifiedCelebration(size = 96.dp, playHaptic = true)
                                        OnboardingStepHeader(
                                            title = tr("Quiet permission ready", "安静权限已就绪", "安靜權限已就緒"),
                                            subtitle = tr(
                                                "Verified! Moving to the next step automatically…",
                                                "已核验通过，即将自动进入下一步…",
                                                "已核驗通過，即將自動進入下一步…",
                                            ),
                                        )
                                        FrostedZenCard(
                                            cornerRadius = 22.dp,
                                            contentPadding = PaddingValues(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            dndRecord?.let { LayeredVerificationPills(layers = it.layers, localizedCopy = dndCopy) }
                                        }
                                    }

                                    isDndRestricted -> {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        DndShieldMistHero(size = 112.dp)
                                        OnboardingStepHeader(
                                            title = tr("Quietie's rule is turned off", "Quietie 的系统规则已暂停", "Quietie 的系統規則已暫停"),
                                            subtitle = tr(
                                                "Quietie respects your Android settings and will not re-enable a disabled rule silently.",
                                                "Quietie 尊重你的系统设置，不会私自覆盖已手动暂停的规则。请前往系统设置重新开启。",
                                                "Quietie 尊重你的系統設定，不會私自覆寫已手動暫停的規則。請前往系統設定重新開啟。",
                                            ),
                                        )
                                        if (dndRecord != null) {
                                            ProgressiveFailureRecoveryCard(
                                                record = dndRecord,
                                                oemFamily = oemFamily,
                                                onRetry = onOpenQuietieRuleSettings,
                                                onOpenDiagnostics = onOpenDiagnostics,
                                            )
                                        }
                                    }

                                    isDndFunctionalIssue -> {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        DndShieldMistHero(size = 112.dp)
                                        OnboardingStepHeader(
                                            title = tr("Confirm Quiet readiness", "确认安静规则状态", "確認安靜規則狀態"),
                                            subtitle = functionalCheckResult?.let { QuietieLocalization.functionalCheckDetail(it, lang) }
                                                ?: dndCopy?.summary.orEmpty(),
                                        )
                                        FrostedZenCard(
                                            cornerRadius = 22.dp,
                                            contentPadding = PaddingValues(16.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            dndRecord?.let { LayeredVerificationPills(layers = it.layers, localizedCopy = dndCopy) }
                                        }
                                    }

                                    else -> {
                                        if (!activeSimulationLabel.isNullOrBlank() && onResetSimulation != null) {
                                            SimulationActiveBanner(
                                                label = activeSimulationLabel,
                                                onReset = onResetSimulation,
                                            )
                                        }
                                        // Adaptive visual guidance driven by the REAL resolved Settings route
                                        OnboardingStepHeader(
                                            title = when {
                                                dndRecord?.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED ->
                                                    tr("Open Settings manually", "请手动打开系统设置", "請手動開啟系統設定")
                                                isDndRecovery ->
                                                    tr("One more step", "还差一步", "還差一步")
                                                else ->
                                                    tr("Enable Quiet permission", "开启安静权限", "開啟安靜權限")
                                            },
                                            subtitle = when {
                                                dndRecord?.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED ->
                                                    tr(
                                                        "This device blocked auto-navigation. Follow the path below, then return.",
                                                        "当前设备阻止了自动跳转，请按下方路径开启后返回。",
                                                        "目前裝置阻止了自動跳轉，請按下方路徑開啟後返回。",
                                                    )
                                                isDndRecovery ->
                                                    tr(
                                                        "Do Not Disturb access is required for Quiet mode to work.",
                                                        "勿扰权限是安静模式生效的必要条件，开启后返回即可自动继续。",
                                                        "勿擾權限是安靜模式生效的必要條件，開啟後返回即可自動繼續。",
                                                    )
                                                else ->
                                                    tr(
                                                        "Required so Quietie can create its own Android 15+ rule without changing your other modes.",
                                                        "必须开启，Quietie 将创建专属勿扰规则，不会影响原有模式。",
                                                        "必須開啟，Quietie 將建立專屬勿擾規則，不會影響原有模式。",
                                                    )
                                            },
                                        )
                                        AdaptivePermissionRouteGuide(
                                            routeKind = effectiveDndRouteKind,
                                            forceExpandedList = (dndRecord?.retryCount ?: 0) >= 2 &&
                                                effectiveDndRouteKind != PermissionRouteKind.UNAVAILABLE &&
                                                effectiveDndRouteKind != PermissionRouteKind.APP_INFO_FALLBACK,
                                        )
                                        if (dndRecord != null &&
                                            (dndRecord.retryCount > 0 || isDndRecovery || dndRecord.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED)
                                        ) {
                                            ProgressiveFailureRecoveryCard(
                                                record = dndRecord,
                                                oemFamily = oemFamily,
                                                onRetry = onOpenDndSettings,
                                                onOpenDiagnostics = onOpenDiagnostics,
                                            )
                                        }
                                        OemGuidanceCard(
                                            spec = oemSpec,
                                            initiallyExpanded = isDndRecovery || (dndRecord?.retryCount ?: 0) >= 2,
                                        )
                                    }
                                }
                            }
                        }

                        // STEP 4: MY APPS (Frosted grouped list + sleek search pill)
                        OnboardingStage.MY_APPS -> {
                            val existingIds = remember(configuredApps) { configuredApps.map { it.id }.toSet() }
                            var seenApps by remember { mutableStateOf<List<PreviewAppRule>>(emptyList()) }
                            val recommended = remember(seenApps, configuredApps, discoveredApps) {
                                val byId = LinkedHashMap<String, PreviewAppRule>()
                                seenApps.forEach { byId[it.id] = it }
                                configuredApps.forEach { byId[it.id] = it }
                                if (byId.size < 8) {
                                    discoveredApps.forEach { app ->
                                        if (byId.size < 8 && app.id !in byId) {
                                            byId[app.id] = app
                                        }
                                    }
                                }
                                byId.values.toList()
                            }
                            LaunchedEffect(recommended) {
                                if (seenApps != recommended) {
                                    seenApps = recommended
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OnboardingStepHeader(
                                    title = tr("Choose your apps", "挑选重要应用", "挑選重要應用"),
                                    subtitle = tr(
                                        "Pick apps allowed to reach you during Quiet. Everything else stays calm.",
                                        "选择安静模式下仍需提醒你的应用，其余保持安静。",
                                        "選擇安靜模式下仍需提醒你的應用，其餘保持安靜。",
                                    ),
                                )

                                if (recommended.isNotEmpty()) {
                                    FrostedZenCard(
                                        cornerRadius = 24.dp,
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            recommended.forEachIndexed { index, app ->
                                                key(app.id) {
                                                    val isAdded = app.id in existingIds
                                                    val behaviorText = when (app.behavior) {
                                                        AlertBehavior.RING -> strings.behaviorRing
                                                        AlertBehavior.VIBRATE -> strings.behaviorVibrate
                                                        AlertBehavior.SILENT -> strings.behaviorSilent
                                                        AlertBehavior.DEFAULT -> strings.systemDefault
                                                    }
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 56.dp)
                                                            .toggleable(
                                                                value = isAdded,
                                                                role = Role.Checkbox,
                                                                onValueChange = { shouldAllow ->
                                                                    if (shouldAllow) onQuickAddApp(app) else onRemoveApp(app.id)
                                                                },
                                                            )
                                                            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                                            .testTag("on03_app_${app.id}"),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f),
                                                        ) {
                                                            DimensionalAppIcon(app = app)
                                                            Spacer(modifier = Modifier.width(12.dp))
                                                            Column {
                                                                Text(
                                                                    text = app.name,
                                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                                        fontSize = 15.5.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                    ),
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                Text(
                                                                    text = if (isAdded) {
                                                                        tr("Allowed · $behaviorText", "已允许 · $behaviorText", "已允許 · $behaviorText")
                                                                    } else {
                                                                        tr("Tap to allow", "轻点允许提醒", "輕點允許提醒")
                                                                    },
                                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                                        fontSize = 13.sp,
                                                                        fontWeight = FontWeight.Normal,
                                                                    ),
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                )
                                                            }
                                                        }
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .size(48.dp)
                                                                .testTag("on03_app_checkbox_${app.id}"),
                                                        ) {
                                                            QuietieCheckbox(checked = isAdded)
                                                        }
                                                    }
                                                    if (index < recommended.lastIndex) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                                                            modifier = Modifier.padding(horizontal = 16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    onClick = onOpenAddApps,
                                    shape = CircleShape,
                                    color = extra.pillButtonBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 50.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = extra.pillButtonText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr("Search all installed apps", "搜索全部已安装应用", "搜尋全部已安裝應用"),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = extra.pillButtonText,
                                        )
                                    }
                                }
                            }
                        }

                        // STEP 5: MY PEOPLE (Pure, distraction-free contact selection)
                        OnboardingStage.MY_PEOPLE -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OnboardingStepHeader(
                                    title = tr("Choose your people", "挑选重要联系人", "挑選重要聯絡人"),
                                    subtitle = tr(
                                        "Pick via Android's zero-permission selector. Quietie never reads your full contacts.",
                                        "通过系统零权限选择器添加，绝不读取完整通讯录。",
                                        "透過系統零權限選擇器新增，絕不讀取完整通訊錄。",
                                    ),
                                )

                                if (configuredPeople.isEmpty()) {
                                    QuietPeopleShieldCard(
                                        onPickFromContacts = onLaunchContactPicker,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                } else {
                                    FrostedZenCard(
                                        cornerRadius = 24.dp,
                                        contentPadding = PaddingValues(vertical = 4.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            configuredPeople.forEachIndexed { index, person ->
                                                val personBehavior = when (person.behavior) {
                                                    AlertBehavior.RING -> strings.behaviorRing
                                                    AlertBehavior.VIBRATE -> strings.behaviorVibrate
                                                    AlertBehavior.SILENT -> strings.behaviorSilent
                                                    AlertBehavior.DEFAULT -> strings.systemDefault
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        ContactAvatar(person = person, size = 38.dp)
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column {
                                                            Text(
                                                                text = person.name,
                                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                                    fontSize = 15.5.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            Text(
                                                                text = if (person.isVip) {
                                                                    tr("Priority ring", "优先响铃", "優先響鈴")
                                                                } else {
                                                                    personBehavior
                                                                },
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.Normal,
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { onRemovePerson(person.id) },
                                                        modifier = Modifier
                                                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                            .testTag("on04_remove_person_${person.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = tr("Remove contact", "移除联系人", "移除聯絡人"),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                                            modifier = Modifier.size(19.dp),
                                                        )
                                                    }
                                                }
                                                if (index < configuredPeople.lastIndex) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                                                        modifier = Modifier.padding(horizontal = 16.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        onClick = onLaunchContactPicker,
                                        shape = CircleShape,
                                        color = extra.pillButtonBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 50.dp)
                                            .testTag("on04_pick_contact"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 13.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = null,
                                                tint = extra.pillButtonText,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = tr("Add another", "继续添加", "繼續新增"),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontSize = 14.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = extra.pillButtonText,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 6: MANDATORY CALL CONTROL (Option A — Dedicated 1-Tap Role Gate)
                        OnboardingStage.ENABLE_CALL_CONTROL -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("on04b_call_control_stage"),
                            ) {
                                // Core Required Badge
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCallControlReady) {
                                        extra.statusDotGreen.copy(alpha = 0.16f)
                                    } else {
                                        extra.brandSage.copy(alpha = 0.16f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isCallControlReady) {
                                            extra.statusDotGreen.copy(alpha = 0.45f)
                                        } else {
                                            extra.brandSage.copy(alpha = 0.36f)
                                        },
                                    ),
                                ) {
                                    Text(
                                        text = when {
                                            isCallControlReady -> tr(
                                                "CALL CONTROL · READY ✓",
                                                "来电精准控制 · 已开启 ✓",
                                                "來電精準控制 · 已開啟 ✓",
                                            )
                                            isCallControlUnavailable -> tr(
                                                "DEVICE NOTICE",
                                                "设备提示",
                                                "裝置提示",
                                            )
                                            else -> tr(
                                                "CORE ACCESS · REQUIRED",
                                                "核心权限 · 必选",
                                                "核心權限 · 必選",
                                            )
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.9.sp,
                                        ),
                                        color = if (isCallControlReady) {
                                            extra.statusDotGreen
                                        } else {
                                            extra.brandSage
                                        },
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    )
                                }

                                OnboardingStepHeader(
                                    title = when {
                                        isCallControlReady -> tr(
                                            "Call control enabled",
                                            "来电精准控制已开启",
                                            "來電精準控制已開啟",
                                        )
                                        isCallControlUnavailable -> tr(
                                            "No cellular calling detected",
                                            "当前设备无通话筛选模块",
                                            "目前裝置無通話篩選模組",
                                        )
                                        else -> tr(
                                            "Enable precise call control",
                                            "开启来电精准控制",
                                            "開啟來電精準控制",
                                        )
                                    },
                                    subtitle = when {
                                        isCallControlReady -> tr(
                                            "Quietie can now silence everyday calls and let your chosen people ring through.",
                                            "Quietie 现已在安静模式下精准接管来电，即将自动进入下一步。",
                                            "Quietie 現已在安靜模式下精準接管來電，即將自動進入下一步。",
                                        )
                                        isCallControlUnavailable -> tr(
                                            "This device doesn't offer Android's Call Screening role. You can continue safely.",
                                            "该设备不支持系统来电筛选角色，你可以直接进入下一步。",
                                            "此裝置不支援系統來電篩選角色，你可以直接進入下一步。",
                                        )
                                        else -> tr(
                                            "Grant Android's native Call Screening channel so Quietie controls every incoming call in Quiet mode.",
                                            "授权系统来电筛选通道，让 Quietie 在安静模式下精准接管每一通来电。",
                                            "授權系統來電篩選通道，讓 Quietie 在安靜模式下精準接管每一通來電。",
                                        )
                                    },
                                )

                                // Hero frosted porcelain card with concentric acoustic shield emblem + 3 structured benefit rows
                                FrostedZenCard(
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("on04_call_screening_card"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(18.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        // Acoustic ripple shield emblem or verified green celebration
                                        if (isCallControlReady) {
                                            PermissionVerifiedCelebration(size = 112.dp, playHaptic = true)
                                        } else {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.size(116.dp),
                                            ) {
                                                val accentColor = extra.brandSage
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val center = Offset(size.width / 2f, size.height / 2f)
                                                    val maxR = size.minDimension / 2f
                                                    listOf(0.98f to 0.12f, 0.78f to 0.20f, 0.58f to 0.28f).forEach { (ratio, alpha) ->
                                                        drawCircle(
                                                            color = accentColor.copy(alpha = alpha),
                                                            radius = maxR * ratio,
                                                            center = center,
                                                            style = Stroke(width = 1.25.dp.toPx()),
                                                        )
                                                    }
                                                }
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accentColor.copy(alpha = 0.18f),
                                                    border = BorderStroke(1.25.dp, accentColor.copy(alpha = 0.45f)),
                                                    modifier = Modifier.size(62.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.PhoneInTalk,
                                                            contentDescription = null,
                                                            tint = accentColor,
                                                            modifier = Modifier.size(30.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (callRecord != null &&
                                            (callRecord.retryCount > 0 || callRecord.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED)
                                        ) {
                                            ProgressiveFailureRecoveryCard(
                                                record = callRecord,
                                                oemFamily = oemFamily,
                                                onRetry = onRequestCallScreeningRole,
                                                onOpenDiagnostics = onOpenDiagnostics,
                                            )
                                        }

                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                                        )

                                        // 3 clear benefit rows
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            CallControlBenefitRow(
                                                icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                                title = tr("Important people", "重要联系人", "重要聯絡人"),
                                                detail = tr(
                                                    "Custom ringtone or vibration so you never miss family or emergencies.",
                                                    "按个人规则专属响铃或震动，绝不漏接家人急电。",
                                                    "依個人規則專屬響鈴或震動，絕不漏接家人急電。",
                                                ),
                                            )
                                            CallControlBenefitRow(
                                                icon = Icons.Outlined.DarkMode,
                                                title = tr("Everyday & unknown calls", "普通与陌生来电", "普通與陌生來電"),
                                                detail = tr(
                                                    "Automatically silenced during Quiet mode so spam never breaks focus.",
                                                    "安静模式下自动静音，彻底远离推销与无关打扰。",
                                                    "安靜模式下自動靜音，徹底遠離推銷與無關打擾。",
                                                ),
                                            )
                                            CallControlBenefitRow(
                                                icon = Icons.Outlined.VerifiedUser,
                                                title = tr("Zero privacy risk", "零隐私顾虑", "零隱私顧慮"),
                                                detail = tr(
                                                    "Uses Android's official screening channel — never reads your call log.",
                                                    "仅使用系统原生筛选通道，绝不读取你的通话记录。",
                                                    "僅使用系統原生篩選通道，絕不讀取你的通話紀錄。",
                                                ),
                                            )
                                        }

                                        // Gentle inline helper if user dismissed the 1-tap system popup
                                        AnimatedVisibility(visible = callControlAttempted && !isCallControlReady && !isCallControlUnavailable) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = extra.warningBg.copy(alpha = 0.92f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.ErrorOutline,
                                                        contentDescription = null,
                                                        tint = extra.warningText,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                    Text(
                                                        text = tr(
                                                            "Select \"Quietie\" and tap \"Set as default\" in the system dialog to continue.",
                                                            "请在系统弹窗中选择「Quietie」并点「设为默认」，开启后将自动进入下一步。",
                                                            "請在系統彈窗中選擇「Quietie」並點「設為預設」，開啟後將自動進入下一步。",
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontSize = 12.5.sp,
                                                            lineHeight = 18.sp,
                                                        ),
                                                        color = extra.warningText,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // STEP 6: QUICK CHECK (Frosted 2×2 Bento Grid)
                        OnboardingStage.VERIFY_AND_FINISH -> {
                            val callReady = callRecord?.state == PermissionState.READY
                            var showDndDetails by remember { mutableStateOf(false) }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OnboardingStepHeader(
                                    title = tr("Quick check", "快速确认", "快速確認"),
                                    subtitle = tr(
                                        "Tap any card to test or inspect status",
                                        "轻点下方卡片可试听或查看状态",
                                        "輕點下方卡片可試聽或檢視狀態",
                                    ),
                                )

                                // 2×2 Frosted Bento Grid
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        QuickCheckBentoTile(
                                            icon = if (isDndReady) Icons.Outlined.VerifiedUser else Icons.Outlined.Shield,
                                            iconTint = if (isDndReady) extra.primaryButtonBg else extra.attentionBannerTitle,
                                            title = tr("Quiet engine", "勿扰引擎", "勿擾引擎"),
                                            badgeText = when {
                                                isDndReady -> tr("Ready", "正常", "正常")
                                                dndGranted -> tr("Tap to verify", "点击核验", "點擊核驗")
                                                else -> tr("Enable", "待开启", "待開啟")
                                            },
                                            badgeBg = if (isDndReady) extra.pillButtonBg else extra.warningBg,
                                            badgeFg = if (isDndReady) extra.pillButtonText else extra.warningText,
                                            outlinedBadge = false,
                                            onClick = {
                                                if (!isDndReady) {
                                                    if (dndGranted) onRunSafeDndCheck() else onOpenDndSettings()
                                                } else {
                                                    showDndDetails = !showDndDetails
                                                }
                                            },
                                            modifier = Modifier.weight(1f).testTag("on05_bento_dnd"),
                                        )

                                        QuickCheckBentoTile(
                                            icon = Icons.Outlined.PhoneInTalk,
                                            iconTint = if (callReady) extra.primaryButtonBg else extra.brandSage,
                                            title = tr("Call control", "来电控制", "來電控制"),
                                            badgeText = when {
                                                callReady -> tr("Ready", "正常", "正常")
                                                isCallControlUnavailable -> tr("Not supported", "不支持", "不支援")
                                                else -> tr("Enable", "待开启", "待開啟")
                                            },
                                            badgeBg = when {
                                                callReady -> extra.pillButtonBg
                                                isCallControlUnavailable -> Color.Transparent
                                                else -> extra.warningBg
                                            },
                                            badgeFg = when {
                                                callReady -> extra.pillButtonText
                                                isCallControlUnavailable -> MaterialTheme.colorScheme.onSurfaceVariant
                                                else -> extra.warningText
                                            },
                                            outlinedBadge = isCallControlUnavailable,
                                            onClick = {
                                                if (!callReady && !isCallControlUnavailable) onRequestCallScreeningRole()
                                            },
                                            modifier = Modifier.weight(1f).testTag("on05_bento_calls"),
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        QuickCheckBentoTile(
                                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                                            iconTint = extra.primaryButtonBg,
                                            title = tr("Alert tone", "提示音", "提示音"),
                                            badgeText = if (soundTested) tr("Played ✓", "已试听 ✓", "已試聽 ✓") else tr("Tap to test", "点我试听", "點我試聽"),
                                            badgeBg = if (soundTested) extra.pillButtonBg else Color.Transparent,
                                            badgeFg = if (soundTested) extra.pillButtonText else MaterialTheme.colorScheme.onSurface,
                                            outlinedBadge = !soundTested,
                                            onClick = {
                                                soundTested = true
                                                testFeedback = QuietieLocalization.statusNote(onPlaySoundTest(), lang)
                                            },
                                            modifier = Modifier.weight(1f).testTag("on05_bento_sound"),
                                        )

                                        QuickCheckBentoTile(
                                            icon = Icons.Outlined.Vibration,
                                            iconTint = extra.primaryButtonBg,
                                            title = tr("Vibration", "震动反馈", "震動回饋"),
                                            badgeText = if (vibrationTested) tr("Tested ✓", "已试震 ✓", "已試震 ✓") else tr("Tap to test", "点我试震", "點我試震"),
                                            badgeBg = if (vibrationTested) extra.pillButtonBg else Color.Transparent,
                                            badgeFg = if (vibrationTested) extra.pillButtonText else MaterialTheme.colorScheme.onSurface,
                                            outlinedBadge = !vibrationTested,
                                            onClick = {
                                                vibrationTested = true
                                                testFeedback = QuietieLocalization.statusNote(onPlayVibrationTest(), lang)
                                            },
                                            modifier = Modifier.weight(1f).testTag("on05_bento_vibration"),
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = showDndDetails || isDndFunctionalIssue) {
                                    FrostedZenCard(
                                        cornerRadius = 20.dp,
                                        contentPadding = PaddingValues(14.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            dndRecord?.let { LayeredVerificationPills(layers = it.layers, localizedCopy = dndCopy) }
                                            QuietiePillButton(
                                                text = tr("Re-run DND check", "重新核验勿扰状态", "重新核驗勿擾狀態"),
                                                style = QuietieButtonStyle.OUTLINED,
                                                onClick = onRunSafeDndCheck,
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "on05_rerun_dnd_check",
                                            )
                                        }
                                    }
                                }

                                // Slim frosted optional app notification filtering row
                                FrostedZenCard(
                                    cornerRadius = 18.dp,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    onClick = onOpenNotificationRationale,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("on05_app_filter_optional"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = tr("Smart app filtering (optional)", "应用精准过滤（可选）", "應用精準過濾（可選）"),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (notificationAccessGranted) {
                                            Text(
                                                text = tr("Connected ✓", "已开启 ✓", "已開啟 ✓"),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = extra.primaryButtonBg,
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.ChevronRight,
                                                contentDescription = tr("Configure", "去设置", "去設定"),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }

                                if (!testFeedback.isNullOrBlank()) {
                                    Text(
                                        text = testFeedback!!,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extra.primaryButtonBg,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }

                        // STEP 7: ADD YOUR QUIET BUTTON (Frosted miniature desktop preview floating in morning mist)
                        OnboardingStage.ADD_QUIET_BUTTON, OnboardingStage.COMPLETED -> {
                            Spacer(modifier = Modifier.height(14.dp))
                            HomeScreenWidgetPreviewCard(
                                quietLabel = tr("Quiet", "安静", "安靜"),
                            )
                            Spacer(modifier = Modifier.height(26.dp))
                            OnboardingStepHeader(
                                title = tr("Quiet, one tap away", "一键开启安静", "一鍵開啟安靜"),
                                subtitle = tr(
                                    "Pin Quietie to your home screen to toggle Quiet in a single tap.",
                                    "将安静按钮放到桌面，随时轻点切换。",
                                    "將安靜按鈕放到桌面，隨時輕點切換。",
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Option A stably anchored bottom action dock
        OnboardingBottomDock {
            if (isLanguageStep) {
                QuietiePillButton(
                    text = tr("Continue", "继续", "繼續"),
                    onClick = {
                        backBlockedHintVisible = false
                        onSelectLanguage(lang)
                        if (isFirstLaunchFlow) {
                            onCompleteLanguageStep()
                        } else {
                            localLanguageChosen = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "on00_language_continue",
                )
            } else when (activeStage) {
                OnboardingStage.WELCOME -> {
                    QuietiePillButton(
                        text = tr("Get started", "开始配置", "開始設定"),
                        onClick = {
                            if (isDndReady) {
                                goTo(OnboardingStage.MY_APPS)
                            } else {
                                goTo(OnboardingStage.ENABLE_CORE_DND)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on01_get_started",
                    )
                }

                OnboardingStage.ENABLE_CORE_DND -> {
                    when {
                        isDndVerifying -> {
                            Text(
                                text = tr(
                                    "Checking real permission status · No action needed",
                                    "正在核验真实权限状态，请稍候…",
                                    "正在核驗真實權限狀態，請稍候…",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("on02_verifying_status_note"),
                            )
                        }

                        isDndReady -> {
                            QuietiePillButton(
                                text = tr("Continue to My Apps", "下一步：挑选应用", "下一步：挑選應用"),
                                onClick = { goTo(OnboardingStage.MY_APPS) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on02_dnd_verified_continue",
                            )
                        }

                        isDndRestricted -> {
                            QuietiePillButton(
                                text = tr("Review Quietie rule in Settings", "在系统设置中重新开启规则", "在系統設定中重新開啟規則"),
                                onClick = onOpenQuietieRuleSettings,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on02_review_rule",
                            )
                        }

                        isDndFunctionalIssue -> {
                            QuietiePillButton(
                                text = tr("Run safe DND rule check", "运行勿扰规则安全核验", "執行勿擾規則安全核驗"),
                                onClick = onRunSafeDndCheck,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on02_run_safe_check",
                            )
                        }

                        else -> {
                            QuietiePillButton(
                                text = if (isDndRecovery) {
                                    tr("Try again · Open Settings", "重试 · 前往系统设置", "重試 · 前往系統設定")
                                } else {
                                    tr("Open Do Not Disturb settings", "前往系统开启", "前往系統開啟")
                                },
                                onClick = onOpenDndSettings,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on02_open_dnd_settings",
                            )
                        }
                    }
                    // Mandatory core permission has NO Skip button. Users may exit and resume here later.
                    if (!isDndReady && onExitSetupKeepProgress != null) {
                        TextButton(
                            onClick = onExitSetupKeepProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("on02_exit_keep_progress"),
                        ) {
                            Text(
                                text = tr("Exit setup (progress saved)", "暂退引导（进度已保存）", "暫退引導（進度已儲存）"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OnboardingStage.MY_APPS -> {
                    QuietiePillButton(
                        text = tr("Continue · ${configuredApps.size} apps", "下一步 · 已选 ${configuredApps.size} 个应用", "下一步 · 已選 ${configuredApps.size} 個應用"),
                        onClick = { goTo(OnboardingStage.MY_PEOPLE) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on03_apps_continue",
                    )
                }

                OnboardingStage.MY_PEOPLE -> {
                    QuietiePillButton(
                        text = tr("Next", "下一步", "下一步"),
                        onClick = {
                            if (isCallControlReady || isCallControlUnavailable) {
                                goTo(OnboardingStage.VERIFY_AND_FINISH)
                            } else {
                                callControlAttempted = false
                                goTo(OnboardingStage.ENABLE_CALL_CONTROL)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on04_people_continue",
                    )
                }

                OnboardingStage.ENABLE_CALL_CONTROL -> {
                    when {
                        isCallControlVerifying -> {
                            Text(
                                text = tr(
                                    "Confirming Call Screening status…",
                                    "正在核验来电筛选授权状态…",
                                    "正在核驗來電篩選授權狀態…",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            )
                        }
                        isCallControlReady -> {
                            QuietiePillButton(
                                text = tr("Enabled · Continue", "已开启 · 下一步", "已開啟 · 下一步"),
                                onClick = { goTo(OnboardingStage.VERIFY_AND_FINISH) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04b_call_control_continue",
                            )
                        }
                        isCallControlUnavailable -> {
                            QuietiePillButton(
                                text = tr("Continue", "继续下一步", "繼續下一步"),
                                onClick = { goTo(OnboardingStage.VERIFY_AND_FINISH) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04b_call_control_unavailable_continue",
                            )
                        }
                        else -> {
                            QuietiePillButton(
                                text = if (callControlAttempted || (callRecord?.retryCount ?: 0) > 0) {
                                    tr("Open system popup again", "重新唤起授权弹窗", "重新喚起授權彈窗")
                                } else {
                                    tr("Enable call control", "一键开启来电控制", "一鍵開啟來電控制")
                                },
                                onClick = {
                                    callControlAttempted = true
                                    onRequestCallScreeningRole()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04b_enable_call_control_cta",
                            )
                            Text(
                                text = tr(
                                    "Tap Quietie, then Set as default · Advances automatically",
                                    "轻点 Quietie，再点「设为默认」· 开启后自动进入下一步",
                                    "輕點 Quietie，再點「設為預設」· 開啟後自動進入下一步",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                            )
                        }
                    }
                    if (!isCallControlReady && !isCallControlUnavailable && onExitSetupKeepProgress != null) {
                        TextButton(
                            onClick = onExitSetupKeepProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("on04b_exit_keep_progress"),
                        ) {
                            Text(
                                text = tr("Exit setup (progress saved)", "暂退引导（进度已保存）", "暫退引導（進度已儲存）"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                OnboardingStage.VERIFY_AND_FINISH -> {
                    QuietiePillButton(
                        text = tr("Next", "下一步", "下一步"),
                        onClick = { goTo(OnboardingStage.ADD_QUIET_BUTTON) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on05_continue_widget",
                    )
                }

                OnboardingStage.ADD_QUIET_BUTTON, OnboardingStage.COMPLETED -> {
                    QuietiePillButton(
                        text = tr("Add home screen widget", "添加桌面小组件", "新增桌面小工具"),
                        style = QuietieButtonStyle.SECONDARY,
                        onClick = { showWidgetSizePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on06_add_widget",
                    )
                    QuietiePillButton(
                        text = tr("Go to Home", "进入首页", "進入首頁"),
                        onClick = onFinishToHomeNormal,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "on06_go_home",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDndReady) {
                                tr("Starts in Normal mode — tap Quiet when ready", "默认以正常模式启动", "預設以正常模式啟動")
                            } else {
                                tr("Starts in Normal mode (DND can be enabled anytime)", "默认以正常模式启动（随时可补开勿扰）", "預設以正常模式啟動（隨時可補開勿擾）")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }

    if (showWidgetSizePicker) {
        OnboardingWidgetSizePickerSheet(
            onDismiss = { showWidgetSizePicker = false },
            onSelectMini = {
                showWidgetSizePicker = false
                onPinMiniWidget()
            },
            onSelectClassic = {
                showWidgetSizePicker = false
                onPinClassicWidget()
            },
            onSelectProfiles = {
                showWidgetSizePicker = false
                onPinProfilesWidget()
            },
            onOpenManualGuide = {
                showWidgetSizePicker = false
                onOpenWidgetManualFallback()
            },
        )
    }
}

@Composable
fun GuidedTestContent(
    soundTested: Boolean,
    vibrationTested: Boolean,
    onPlaySound: () -> Unit,
    onPlayVibration: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        GuidedTestRow(
            title = tr("Notification sound", "通知提示音", "通知提示音"),
            subtitle = if (soundTested) {
                tr("Played locally on device", "已在本机试听", "已在本機試聽")
            } else {
                tr("Local audio preview", "本机音频试听", "本機音訊試聽")
            },
            actionLabel = tr("Play", "试听", "試聽"),
            onClick = onPlaySound,
        )
        GuidedTestRow(
            title = tr("Vibration", "震动反馈", "震動回饋"),
            subtitle = if (vibrationTested) {
                tr("Played locally on device", "已在本机试震", "已在本機試震")
            } else {
                tr("Local haptic preview", "本机震动试震", "本機震動試震")
            },
            actionLabel = tr("Play", "试震", "試震"),
            onClick = onPlayVibration,
        )
        GuidedTestRow(
            title = tr("Priority call", "紧急来电测试", "緊急來電測試"),
            subtitle = tr("User-assisted: requires a real incoming call", "需用另一部手机拨打真实来电确认", "需用另一部手機撥打真實來電確認"),
            actionLabel = tr("Info", "说明", "說明"),
            onClick = {},
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extra.warningBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = tr(
                    "Call test: user-assisted · Quietie never marks real call delivery as passed without an actual incoming call.",
                    "来电测试说明：未经过真实来电呼叫时，Quietie 绝不会虚假标记为已通过。",
                    "來電測試說明：未經過真實來電呼叫時，Quietie 絕不會虛假標記為已通過。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = extra.warningText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun GuidedTestRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                color = extra.pillButtonBg,
                modifier = Modifier.defaultMinSize(minHeight = 36.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = extra.pillButtonText)
                }
            }
        }
    }
}

@Composable
private fun PermissionCardRow(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(badge, style = MaterialTheme.typography.labelMedium, color = LocalQuietieColors.current.primaryButtonBg)
        }
    }
}

/**
 * Option A ("极简禅意涟漪盾牌") native Compose schematic for Onboarding Stage 4 (My People).
 * Shows calm concentric ripples, central crescent shield, muted outer noise dots, and two
 * abstract priority nodes ("Family" / "Partner") breaking through with soundwaves & badges,
 * followed by the zero-permission phone contact picker pill inside the card.
 */
@Composable
private fun QuietPeopleShieldCard(
    onPickFromContacts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val sageColor = extra.brandSage
    val deepAccent = extra.primaryButtonBg

    val priorityBadgeText = tr("Priority ring", "优先响铃", "優先響鈴")
    val familyLabel = tr("Family", "家人", "家人")
    val partnerLabel = tr("Partner", "伴侣", "伴侶")

    FrostedZenCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 20.dp),
        modifier = modifier.testTag("on04_people_diagram_card"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(242.dp),
            ) {
                val stageW = maxWidth
                val stageH = maxHeight
                val centerX = stageW * 0.43f
                val centerY = stageH * 0.50f
                val nodeOffsetX = (stageW * 0.21f).coerceIn(52.dp, 68.dp)
                val node1X = centerX + nodeOffsetX
                val node1Y = centerY - 56.dp
                val node2X = centerX + nodeOffsetX
                val node2Y = centerY + 56.dp

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = centerX.toPx()
                    val cy = centerY.toPx()
                    val n1x = node1X.toPx()
                    val n1y = node1Y.toPx()
                    val n2x = node2X.toPx()
                    val n2y = node2Y.toPx()

                    // 1. Four calm concentric ripple rings around central Quiet shield
                    val ringRadii = listOf(35.dp.toPx(), 56.dp.toPx(), 78.dp.toPx(), 100.dp.toPx())
                    val ringAlphas = listOf(0.75f, 0.52f, 0.36f, 0.22f)
                    val ringWidths = listOf(1.9.dp.toPx(), 1.6.dp.toPx(), 1.4.dp.toPx(), 1.2.dp.toPx())
                    ringRadii.indices.forEach { idx ->
                        drawCircle(
                            color = sageColor.copy(alpha = ringAlphas[idx]),
                            radius = ringRadii[idx],
                            center = Offset(cx, cy),
                            style = Stroke(width = ringWidths[idx]),
                        )
                    }

                    // 2. Subtle muted distraction dots kept calmly outside the ripples
                    val dotSpecs = listOf(
                        Triple(Offset((cx - 94.dp.toPx()).coerceAtLeast(10.dp.toPx()), cy - 52.dp.toPx()), 4.2.dp.toPx(), 0.44f),
                        Triple(Offset((cx - 112.dp.toPx()).coerceAtLeast(8.dp.toPx()), cy - 22.dp.toPx()), 2.2.dp.toPx(), 0.26f),
                        Triple(Offset((cx - 122.dp.toPx()).coerceAtLeast(10.dp.toPx()), cy + 4.dp.toPx()), 4.2.dp.toPx(), 0.42f),
                        Triple(Offset((cx - 96.dp.toPx()).coerceAtLeast(10.dp.toPx()), cy + 54.dp.toPx()), 4.2.dp.toPx(), 0.40f),
                        Triple(Offset((cx + 114.dp.toPx()).coerceAtMost(size.width - 10.dp.toPx()), cy - 12.dp.toPx()), 4.2.dp.toPx(), 0.40f),
                        Triple(Offset((cx + 118.dp.toPx()).coerceAtMost(size.width - 10.dp.toPx()), cy + 20.dp.toPx()), 3.8.dp.toPx(), 0.36f),
                    )
                    dotSpecs.forEach { (pos, radius, alpha) ->
                        drawCircle(
                            color = outlineColor.copy(alpha = alpha),
                            radius = radius,
                            center = pos,
                        )
                    }

                    // 3. Central Quiet Shield with crescent moon emblem
                    val sw = 40.dp.toPx()
                    val sh = 46.dp.toPx()
                    val shieldPath = Path().apply {
                        moveTo(cx, cy - sh * 0.50f)
                        cubicTo(
                            cx + sw * 0.28f, cy - sh * 0.36f,
                            cx + sw * 0.48f, cy - sh * 0.34f,
                            cx + sw * 0.50f, cy - sh * 0.28f,
                        )
                        cubicTo(
                            cx + sw * 0.50f, cy + sh * 0.14f,
                            cx + sw * 0.28f, cy + sh * 0.38f,
                            cx, cy + sh * 0.50f,
                        )
                        cubicTo(
                            cx - sw * 0.28f, cy + sh * 0.38f,
                            cx - sw * 0.50f, cy + sh * 0.14f,
                            cx - sw * 0.50f, cy - sh * 0.28f,
                        )
                        cubicTo(
                            cx - sw * 0.48f, cy - sh * 0.34f,
                            cx - sw * 0.28f, cy - sh * 0.36f,
                            cx, cy - sh * 0.50f,
                        )
                        close()
                    }
                    drawPath(path = shieldPath, color = sageColor.copy(alpha = 0.65f))
                    drawPath(
                        path = shieldPath,
                        color = deepAccent.copy(alpha = 0.88f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )

                    // 4. Clean backdrop & radiating soundwave arcs for both priority contact nodes
                    listOf(Offset(n1x, n1y), Offset(n2x, n2y)).forEach { nodeCenter ->
                        drawCircle(
                            color = surfaceColor,
                            radius = 23.dp.toPx(),
                            center = nodeCenter,
                        )
                        val waveSpecs = listOf(
                            25.dp.toPx() to 0.72f,
                            31.5.dp.toPx() to 0.44f,
                        )
                        waveSpecs.forEach { (r, alpha) ->
                            val arcTopLeft = Offset(nodeCenter.x - r, nodeCenter.y - r)
                            val arcSize = Size(r * 2f, r * 2f)
                            val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
                            // Left soundwave arc
                            drawArc(
                                color = sageColor.copy(alpha = alpha),
                                startAngle = 148f,
                                sweepAngle = 64f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = stroke,
                            )
                            // Right soundwave arc
                            drawArc(
                                color = sageColor.copy(alpha = alpha),
                                startAngle = -32f,
                                sweepAngle = 64f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = stroke,
                            )
                        }
                    }
                }

                // Crescent moon centered cleanly inside the shield
                Icon(
                    imageVector = Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = surfaceColor,
                    modifier = Modifier
                        .offset(x = centerX - 11.dp, y = centerY - 11.dp)
                        .size(22.dp),
                )

                // Priority Node 1: Family
                PrioritySilhouetteNode(
                    label = familyLabel,
                    avatarBg = surfaceVariantColor.copy(alpha = 0.90f),
                    borderColor = outlineColor.copy(alpha = 0.30f),
                    iconTint = onSurfaceColor.copy(alpha = 0.88f),
                    labelColor = onSurfaceColor.copy(alpha = 0.82f),
                    modifier = Modifier.offset(x = node1X - 28.dp, y = node1Y - 20.dp),
                )

                // Priority Node 2: Partner
                PrioritySilhouetteNode(
                    label = partnerLabel,
                    avatarBg = surfaceVariantColor.copy(alpha = 0.90f),
                    borderColor = outlineColor.copy(alpha = 0.30f),
                    iconTint = onSurfaceColor.copy(alpha = 0.88f),
                    labelColor = onSurfaceColor.copy(alpha = 0.82f),
                    modifier = Modifier.offset(x = node2X - 28.dp, y = node2Y - 20.dp),
                )

                // Top-right "Priority ring" pill badge near Family node
                PriorityDiagramBadge(
                    text = priorityBadgeText,
                    bg = extra.pillButtonBg,
                    fg = extra.pillButtonText,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 2.dp),
                )

                // Lower-right "Priority ring" pill badge beside Partner node
                PriorityDiagramBadge(
                    text = priorityBadgeText,
                    bg = extra.pillButtonBg,
                    fg = extra.pillButtonText,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 52.dp, end = 0.dp),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary in-card contact picker CTA (matches Option A's serene sage pill)
            Surface(
                onClick = onPickFromContacts,
                shape = CircleShape,
                color = extra.pillButtonBg,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("on04_pick_contact"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = extra.pillButtonText,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = tr("Pick from phone contacts", "从手机通讯录选择", "從手機通訊錄選擇"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = extra.pillButtonText,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrioritySilhouetteNode(
    label: String,
    avatarBg: androidx.compose.ui.graphics.Color,
    borderColor: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    labelColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.width(56.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = avatarBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = labelColor,
            maxLines = 1,
        )
    }
}

@Composable
private fun PriorityDiagramBadge(
    text: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * Option C: Tactile square Bento tile for Step 6 (Quick Check).
 */
@Composable
private fun QuickCheckBentoTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    badgeText: String,
    badgeBg: Color,
    badgeFg: Color,
    outlinedBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FrostedZenCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 15.dp),
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = 122.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = CircleShape,
                color = badgeBg,
                border = if (outlinedBadge) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.50f))
                } else {
                    null
                },
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = badgeFg,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Option C: Miniature frosted home-screen wallpaper preview for Step 7 showing
 * how Quietie's Quiet button sits harmoniously alongside home-screen icons.
 */
@Composable
private fun HomeScreenWidgetPreviewCard(
    quietLabel: String,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val surface = MaterialTheme.colorScheme.surface
    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val tileTintA = extra.brandSage.copy(alpha = 0.24f)
    val tileTintB = extra.pillButtonBg.copy(alpha = 0.80f)
    val tileTintC = surface.copy(alpha = 0.68f)
    val tileTintD = extra.attentionBannerBg.copy(alpha = 0.72f)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
        modifier = modifier.size(width = 170.dp, height = 208.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            surface.copy(alpha = 0.88f),
                            extra.brandSage.copy(alpha = 0.16f),
                            surfaceVariant.copy(alpha = 0.88f),
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    // Top row of 4 soft miniature app icons
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MiniHomeAppTile(color = tileTintB)
                        MiniHomeAppTile(color = tileTintD)
                        MiniHomeAppTile(color = tileTintC)
                        MiniHomeAppTile(color = tileTintA)
                    }

                    // Middle section: 2x2 mini app icons on left + crisp Quietie widget on right
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                MiniHomeAppTile(color = tileTintC)
                                MiniHomeAppTile(color = tileTintD)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                MiniHomeAppTile(color = tileTintB)
                                MiniHomeAppTile(color = tileTintA)
                            }
                        }

                        // Featured Quietie widget card sitting naturally on the home grid
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extra.widgetQuietBg,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DarkMode,
                                    contentDescription = null,
                                    tint = extra.widgetQuietFg,
                                    modifier = Modifier.size(21.dp),
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = quietLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = extra.widgetQuietFg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Bottom frosted dock row
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MiniHomeAppTile(color = surface.copy(alpha = 0.72f))
                    MiniHomeAppTile(color = surface.copy(alpha = 0.72f))
                    MiniHomeAppTile(color = surface.copy(alpha = 0.72f))
                    MiniHomeAppTile(color = surface.copy(alpha = 0.72f))
                }
            }
        }
    }
}

@Composable
private fun MiniHomeAppTile(color: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(color),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingWidgetSizePickerSheet(
    onDismiss: () -> Unit,
    onSelectMini: () -> Unit,
    onSelectClassic: () -> Unit,
    onSelectProfiles: () -> Unit,
    onOpenManualGuide: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val quietLabel = tr("Quiet", "安静", "安靜")
    val normalLabel = tr("Normal", "正常", "正常")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = tr("Choose a widget size", "选择桌面小组件尺寸", "選擇桌面小工具尺寸"),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = tr(
                    "All 3 widgets sync with your Quietie theme and can be added anytime.",
                    "全部 3 种尺寸均会随当前主题同步变色，也可随时在桌面添加。",
                    "全部 3 種尺寸均會隨目前主題同步變色，也可隨時在桌面新增。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // 1×1 Dial
            WidgetSizeOptionCard(
                sizeBadge = "1×1",
                title = tr("Mini Dial", "迷你表盘", "迷你錶盤"),
                subtitle = tr("Compact one-tap Quiet switch", "极简一键开关，随处安放", "極簡一鍵開關，隨處安放"),
                onClick = onSelectMini,
                testTag = "on06_pick_widget_1x1",
                preview = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extra.widgetQuietBg,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = extra.widgetQuietFg,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = quietLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = extra.widgetQuietFg,
                                maxLines = 1,
                            )
                        }
                    }
                },
            )

            // 2×1 Capsule
            WidgetSizeOptionCard(
                sizeBadge = "2×1",
                title = tr("Classic Capsule", "经典胶囊", "經典膠囊"),
                subtitle = tr("Live status capsule with one-tap toggle", "横向胶囊，当前状态一目了然", "橫向膠囊，目前狀態一目了然"),
                onClick = onSelectClassic,
                testTag = "on06_pick_widget_2x1",
                preview = {
                    Surface(
                        shape = CircleShape,
                        color = extra.widgetQuietBg,
                        modifier = Modifier.size(width = 76.dp, height = 38.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = extra.widgetQuietFg,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = quietLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                                color = extra.widgetQuietFg,
                                maxLines = 1,
                            )
                        }
                    }
                },
            )

            // 4×2 Control Deck
            WidgetSizeOptionCard(
                sizeBadge = "4×2",
                title = tr("Control Deck", "情景面板", "情景面板"),
                subtitle = tr("Quick-switch Normal, Quiet & timed presets", "正常、安静与定时专注一键切换", "正常、安靜與定時專注一鍵切換"),
                onClick = onSelectProfiles,
                testTag = "on06_pick_widget_4x2",
                preview = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)),
                        modifier = Modifier.size(width = 76.dp, height = 46.dp),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                            modifier = Modifier.padding(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(extra.widgetQuietBg),
                                ) {
                                    Text(
                                        text = quietLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = extra.widgetQuietFg,
                                        maxLines = 1,
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.surface),
                                ) {
                                    Text(
                                        text = normalLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(extra.pillButtonBg),
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(12.dp)
                                        .clip(CircleShape)
                                        .background(extra.pillButtonBg),
                                )
                            }
                        }
                    }
                },
            )

            TextButton(
                onClick = onOpenManualGuide,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("on06_widget_manual_guide"),
            ) {
                Text(
                    text = tr("How to add manually from home screen ›", "如何从桌面手动添加小组件 ›", "如何從桌面手動新增小工具 ›"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WidgetSizeOptionCard(
    sizeBadge: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    preview: @Composable () -> Unit,
) {
    val extra = LocalQuietieColors.current
    QuietieCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 76.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(78.dp),
            ) {
                preview()
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Surface(
                        shape = CircleShape,
                        color = extra.pillButtonBg,
                    ) {
                        Text(
                            text = sizeBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = extra.pillButtonText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = tr("Add", "添加", "新增"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CallControlBenefitRow(
    icon: ImageVector,
    title: String,
    detail: String,
) {
    val extra = LocalQuietieColors.current
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = CircleShape,
            color = extra.brandSage.copy(alpha = 0.14f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = extra.brandSage,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}




