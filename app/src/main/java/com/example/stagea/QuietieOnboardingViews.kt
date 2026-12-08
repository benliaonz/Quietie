package com.example.stagea

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhoneInTalk
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionState
import com.example.ui.theme.LocalQuietieColors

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
    configuredPeople: List<PreviewPersonRule> = QuietiePreviewFixtures.initialPeople,
    onQuickAddApp: (PreviewAppRule) -> Unit = {},
    onLaunchContactPicker: () -> Unit = onOpenAddPeople,
    onRequestCallScreeningRole: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {},
    onOpenQuietieRuleSettings: () -> Unit = onOpenDndSettings,
    onRunSafeDndCheck: () -> Unit = {},
    onPlaySoundTest: () -> String = { "Played locally" },
    onPlayVibrationTest: () -> String = { "Played locally" },
    onPinMiniWidget: () -> Unit = onOpenWidgetManualFallback,
    isFirstLaunchFlow: Boolean = false,
) {
    val extra = LocalQuietieColors.current
    var localStage by remember { mutableStateOf(currentStage) }
    val activeStage = if (isFirstLaunchFlow) currentStage else localStage

    fun goTo(next: OnboardingStage) {
        if (!isFirstLaunchFlow) localStage = next
        onChangeStage(next)
    }

    val dndRecord = permissionGateReport?.record(ManagedPermission.DND_CORE)
    val callRecord = permissionGateReport?.record(ManagedPermission.CALL_SCREENING)
    val usageRecord = permissionGateReport?.record(ManagedPermission.USAGE_ACCESS)

    val isDndReady = dndRecord?.state == PermissionState.READY || (dndRecord == null && dndGranted)
    val isDndVerifying = dndRecord?.state == PermissionState.VERIFYING
    val isDndRestricted = dndRecord?.state == PermissionState.RESTRICTED
    val isDndRecovery = dndRecord?.state == PermissionState.DENIED ||
        dndRecord?.state == PermissionState.REVOKED ||
        dndRecord?.state == PermissionState.UNAVAILABLE
    val isDndFunctionalIssue = dndRecord?.state == PermissionState.FUNCTIONAL_FAILURE ||
        dndRecord?.state == PermissionState.FUNCTION_CHECK_REQUIRED

    var soundTested by remember { mutableStateOf(false) }
    var vibrationTested by remember { mutableStateOf(false) }
    var testFeedback by remember { mutableStateOf<String?>(null) }

    // Auto-advance from Stage 2 as soon as DND is freshly verified (zero redundant "I granted" tap)
    var sawNonReadyInStage2 by remember { mutableStateOf(false) }
    LaunchedEffect(activeStage, isDndReady) {
        if (activeStage == OnboardingStage.ENABLE_CORE_DND) {
            if (!isDndReady) {
                sawNonReadyInStage2 = true
            } else if (sawNonReadyInStage2) {
                goTo(OnboardingStage.MY_APPS)
            }
        }
    }

    val stageNumber = activeStage.stageNumber.coerceIn(1, 6)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().testTag("onboarding_v12_root"),
    ) {
        item {
            SubViewHeader(
                title = if (isFirstLaunchFlow) "Set up Quietie" else "${strings.onboardingPreview} · $stageNumber / 6",
                onBack = {
                    if (activeStage == OnboardingStage.WELCOME) {
                        if (isFirstLaunchFlow) onPauseToLimitedHome() else onBack()
                    } else {
                        goTo(activeStage.previousStage())
                    }
                },
                trailing = {
                    if (activeStage != OnboardingStage.ADD_QUIET_BUTTON) {
                        TextButton(
                            onClick = onPauseToLimitedHome,
                            modifier = Modifier.testTag("onboarding_pause_button"),
                        ) {
                            Text("Later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
            )
        }

        // 6-stage calm progress bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Step $stageNumber of 6",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = activeStage.title,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    (1..6).forEach { stepIdx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (stepIdx <= stageNumber) extra.primaryButtonBg
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                                ),
                        )
                    }
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
                when (activeStage) {
                    // STAGE 1: WELCOME
                    OnboardingStage.WELCOME -> {
                        Spacer(modifier = Modifier.height(14.dp))
                        QuietieLogoMark(size = 104.dp, tint = extra.brandSage)
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "Quiet on your terms.",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Silence distractions while keeping the apps and people that matter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        QuietieCard(
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Calm, private by design",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                )
                                Text(
                                    text = "• Only 1 core permission (Do Not Disturb) is needed to start.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "• Everything runs 100% on-device. No accounts, no cloud sync.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "• Quietie always starts in Normal until you tap Quiet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        QuietiePillButton(
                            text = "Get started",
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
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onPauseToLimitedHome,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Explore app first", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // STAGE 2: ENABLE CORE DND (PVG-GATED)
                    OnboardingStage.ENABLE_CORE_DND -> {
                        val oemSpec = remember(oemFamily) {
                            DeviceCompatibilityAdvisor.guidanceFor(ManagedPermission.DND_CORE, oemFamily)
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            when {
                                isDndVerifying -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = extra.primaryButtonBg,
                                            strokeWidth = 3.dp,
                                            modifier = Modifier.size(44.dp),
                                        )
                                        Text(
                                            text = "Verifying Do Not Disturb readiness",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                        )
                                        Text(
                                            text = "Confirming Android permission and Quietie's own rule...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                isDndReady -> {
                                    QuietieCard(
                                        cornerRadius = 20.dp,
                                        contentPadding = PaddingValues(18.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CheckCircle,
                                                    contentDescription = "Verified",
                                                    tint = extra.primaryButtonBg,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                                Text(
                                                    text = "Do Not Disturb is verified",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                                )
                                            }
                                            Text(
                                                text = "Quietie's own Android 15+ rule is ready. Your existing modes and schedules remain untouched.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            dndRecord?.let { LayeredVerificationPills(layers = it.layers) }
                                        }
                                    }
                                    QuietiePillButton(
                                        text = "Continue to My Apps",
                                        onClick = { goTo(OnboardingStage.MY_APPS) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "on02_dnd_verified_continue",
                                    )
                                }

                                isDndRestricted -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Tune,
                                            contentDescription = "Rule disabled",
                                            tint = extra.attentionBannerTitle,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        Text(
                                            text = "Quietie's Android rule is turned off",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                        )
                                    }
                                    Text(
                                        text = "Quietie respects your Android settings and will not re-enable a disabled rule silently. Open Android settings to turn it back on.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    QuietiePillButton(
                                        text = "Review Quietie rule in Settings",
                                        onClick = onOpenQuietieRuleSettings,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "on02_review_rule",
                                    )
                                    TextButton(
                                        onClick = onPauseToLimitedHome,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Text("Pause setup for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                isDndFunctionalIssue -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ErrorOutline,
                                            contentDescription = "Check needed",
                                            tint = extra.attentionBannerTitle,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        Text(
                                            text = "Confirm Quiet rule readiness",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                        )
                                    }
                                    Text(
                                        text = functionalCheckResult?.detail ?: dndRecord?.summary.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    dndRecord?.let { LayeredVerificationPills(layers = it.layers) }
                                    QuietiePillButton(
                                        text = "Run safe DND rule check",
                                        onClick = onRunSafeDndCheck,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "on02_run_safe_check",
                                    )
                                    TextButton(
                                        onClick = { goTo(OnboardingStage.MY_APPS) },
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                    ) {
                                        Text("Continue to My Apps", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                else -> {
                                    // NOT_GRANTED, REQUESTING, or DENIED/REVOKED recovery
                                    Text(
                                        text = if (isDndRecovery) "One more step." else "Allow Quietie to quiet your phone.",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = if (isDndRecovery) {
                                            "Do Not Disturb access isn't enabled yet. Follow the short guide below, then tap Back — Quietie verifies automatically."
                                        } else {
                                            "Quietie creates its own Android 15+ Do Not Disturb rule so it never disrupts your phone's other modes or schedules."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    NumberedStepsCard(
                                        title = "3 quick taps in Android Settings",
                                        steps = listOf(
                                            "Find and tap Quietie in the Do Not Disturb list.",
                                            "Switch Allow Do Not Disturb ON.",
                                            "Return to Quietie — setup continues automatically.",
                                        ),
                                    )
                                    OemGuidanceCard(
                                        spec = oemSpec,
                                        initiallyExpanded = isDndRecovery,
                                    )
                                    QuietiePillButton(
                                        text = if (isDndRecovery) "Try again · Open Settings" else "Open Do Not Disturb settings",
                                        onClick = onOpenDndSettings,
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "on02_open_dnd_settings",
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        TextButton(
                                            onClick = onPauseToLimitedHome,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text("Pause setup", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        TextButton(
                                            onClick = { goTo(OnboardingStage.MY_APPS) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text("Configure rules first ›", color = extra.primaryButtonBg)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // STAGE 3: MY APPS
                    OnboardingStage.MY_APPS -> {
                        val existingIds = remember(configuredApps) { configuredApps.map { it.id }.toSet() }
                        val recommended = remember(discoveredApps, configuredApps) {
                            (configuredApps + discoveredApps.filterNot { it.id in existingIds })
                                .distinctBy { it.id }
                                .take(8)
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Choose your apps.",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = "Pick which apps should reach you during Quiet. Everything else stays calm.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                recommended.forEach { app ->
                                    val isAdded = app.id in existingIds
                                    QuietieCard(
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                        onClick = { if (!isAdded) onQuickAddApp(app) },
                                        modifier = Modifier.fillMaxWidth().testTag("on03_app_${app.id}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                DimensionalAppIcon(app = app)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(app.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                                    Text(
                                                        text = if (isAdded) "Added · ${app.behavior.name.lowercase().replaceFirstChar { it.uppercase() }}" else "Tap to add",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            QuietieCheckbox(checked = isAdded)
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenAddApps)
                                    .padding(horizontal = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = extra.primaryButtonBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Search all installed apps",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = extra.primaryButtonBg,
                                )
                            }

                            // Optional Tier 3 Usage Access — completely skippable
                            if (usageRecord?.state != PermissionState.READY) {
                                Surface(
                                    onClick = onOpenUsageAccess,
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Recent app suggestions (Optional)", style = MaterialTheme.typography.labelLarge)
                                            Text(
                                                text = "Skip anytime — Quietie already lists launcher apps without it.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text("Optional ›", style = MaterialTheme.typography.labelMedium, color = extra.primaryButtonBg)
                                    }
                                }
                            }

                            QuietiePillButton(
                                text = "Continue · ${configuredApps.size} apps",
                                onClick = { goTo(OnboardingStage.MY_PEOPLE) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on03_apps_continue",
                            )
                        }
                    }

                    // STAGE 4: MY PEOPLE
                    OnboardingStage.MY_PEOPLE -> {
                        val callScreeningHeld = callRecord?.state == PermissionState.READY
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Choose your people.",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = "Add people using Android's zero-permission contact picker. Quietie never asks for full contacts access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            QuietiePillButton(
                                text = "Pick from phone contacts",
                                style = QuietieButtonStyle.SECONDARY,
                                onClick = onLaunchContactPicker,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04_pick_contact",
                            )

                            if (configuredPeople.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    configuredPeople.take(5).forEach { person ->
                                        QuietieCard(
                                            cornerRadius = 14.dp,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    ContactAvatar(person = person, size = 36.dp)
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column {
                                                        Text(person.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                                        Text(
                                                            text = if (person.isVip) "VIP · Priority calls" else person.behavior.name.lowercase().replaceFirstChar { it.uppercase() },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                QuietieCheckbox(checked = true)
                                            }
                                        }
                                    }
                                }
                            }

                            // Contextual 1-tap Call Screening role prompt (Tier 2)
                            QuietieCard(
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(14.dp),
                                onClick = if (!callScreeningHeld) onRequestCallScreeningRole else null,
                                modifier = Modifier.fillMaxWidth().testTag("on04_call_screening_card"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PhoneInTalk,
                                            contentDescription = null,
                                            tint = if (callScreeningHeld) extra.primaryButtonBg else extra.brandSage,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column {
                                            Text(
                                                text = "Caller control (optional · 1 tap)",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            )
                                            Text(
                                                text = if (callScreeningHeld) {
                                                    "Enabled for per-contact Vibrate & Silent rules."
                                                } else {
                                                    "Enables per-contact Vibrate-only & Silent calls with zero call-log permission."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (callScreeningHeld) "Ready ✓" else "Allow ›",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = extra.primaryButtonBg,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(onClick = onOpenAddPeople),
                            ) {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp), tint = extra.primaryButtonBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Manage or add more contacts",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = extra.primaryButtonBg,
                                )
                            }

                            QuietiePillButton(
                                text = "Continue to verification",
                                onClick = { goTo(OnboardingStage.VERIFY_AND_FINISH) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04_people_continue",
                            )
                        }
                    }

                    // STAGE 5: VERIFY & FINISH
                    OnboardingStage.VERIFY_AND_FINISH -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Verify your setup.",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            )
                            Text(
                                text = "Check real device readiness before finishing. Quietie never fakes test passes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            QuietieCard(
                                cornerRadius = 18.dp,
                                contentPadding = PaddingValues(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Core Do Not Disturb",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                        )
                                        PermissionStateChip(
                                            state = dndRecord?.state ?: if (dndGranted) PermissionState.READY else PermissionState.NOT_GRANTED,
                                        )
                                    }
                                    dndRecord?.let { LayeredVerificationPills(layers = it.layers) }
                                    if (!isDndReady) {
                                        QuietiePillButton(
                                            text = if (dndGranted) "Run safe DND rule check" else "Enable Do Not Disturb",
                                            style = QuietieButtonStyle.SECONDARY,
                                            onClick = { if (dndGranted) onRunSafeDndCheck() else onOpenDndSettings() },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "on05_verify_dnd_action",
                                        )
                                    } else {
                                        QuietiePillButton(
                                            text = "Re-run safe DND check",
                                            style = QuietieButtonStyle.OUTLINED,
                                            onClick = onRunSafeDndCheck,
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "on05_rerun_dnd_check",
                                        )
                                    }
                                }
                            }

                            // Optional Notification Access (Tier 2) — never blocks
                            PermissionCardRow(
                                title = "Notification recognition · Optional",
                                subtitle = "On-device package metadata only; zero message text stored.",
                                badge = if (notificationAccessGranted) "Connected ›" else "Optional ›",
                                onClick = onOpenNotificationRationale,
                            )

                            GuidedTestContent(
                                soundTested = soundTested,
                                vibrationTested = vibrationTested,
                                onPlaySound = {
                                    soundTested = true
                                    testFeedback = onPlaySoundTest()
                                },
                                onPlayVibration = {
                                    vibrationTested = true
                                    testFeedback = onPlayVibrationTest()
                                },
                            )

                            if (!testFeedback.isNullOrBlank()) {
                                Text(
                                    text = testFeedback!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.primaryButtonBg,
                                )
                            }

                            QuietiePillButton(
                                text = "Continue",
                                onClick = { goTo(OnboardingStage.ADD_QUIET_BUTTON) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on05_continue_widget",
                            )
                        }
                    }

                    // STAGE 6: ADD YOUR QUIET BUTTON + FINISH IN NORMAL
                    OnboardingStage.ADD_QUIET_BUTTON, OnboardingStage.COMPLETED -> {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = extra.widgetQuietBg,
                            modifier = Modifier.size(92.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = extra.widgetQuietFg, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Quiet", style = MaterialTheme.typography.labelLarge, color = extra.widgetQuietFg)
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "One tap. That is all.",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pin the free 1×1 Quiet button to your home screen, or add Quietie to Android Quick Settings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        QuietiePillButton(
                            text = "Add home screen widget",
                            style = QuietieButtonStyle.SECONDARY,
                            onClick = onPinMiniWidget,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "on06_add_widget",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        QuietieCard(
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    Icon(Icons.Outlined.LightMode, contentDescription = "Normal", modifier = Modifier.size(22.dp))
                                }
                                Column {
                                    Text(
                                        text = if (isDndReady) "Starting in Normal" else "Starting in Normal (Setup paused)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                    )
                                    Text(
                                        text = "Quietie never turns on Quiet automatically during setup. Tap Quiet whenever you are ready.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        QuietiePillButton(
                            text = "Go to Home",
                            onClick = onFinishToHomeNormal,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "on06_go_home",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = onOpenTrialIntro,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("on06_try_pro"),
                        ) {
                            Text("Explore 14-day Pro trial (optional · no card)", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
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
            title = "Notification sound",
            subtitle = if (soundTested) "Played locally on device" else "Local audio preview",
            actionLabel = "Play",
            onClick = onPlaySound,
        )
        GuidedTestRow(
            title = "Vibration",
            subtitle = if (vibrationTested) "Played locally on device" else "Local haptic preview",
            actionLabel = "Play",
            onClick = onPlayVibration,
        )
        GuidedTestRow(
            title = "Priority call",
            subtitle = "User-assisted: requires a real incoming call",
            actionLabel = "Info",
            onClick = {},
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extra.warningBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Call test: user-assisted · Quietie never marks real call delivery as passed without an actual incoming call.",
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
