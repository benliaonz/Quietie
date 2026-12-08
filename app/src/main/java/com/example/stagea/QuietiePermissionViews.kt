package com.example.stagea

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.LayeredVerificationSnapshot
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OemGuidanceSpec
import com.example.poc.permission.PermissionGateRecord
import com.example.poc.permission.PermissionState
import com.example.poc.permission.VerificationLayerStatus
import com.example.ui.theme.LocalQuietieColors

/**
 * Calm Warm Porcelain Permission Verification Gate sheet for Core DND Access (V1.2 Sections 7–9, 13–14).
 * Covers: Explain + Settings Preview, Verifying, Verified, Calm Guided Recovery (Denied),
 * User-Disabled Rule (Restricted), Functional Check Failure, and OEM-specific assistance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DndPermissionGateSheet(
    actionSummary: String,
    dndRecord: PermissionGateRecord,
    oemFamily: DeviceOemFamily,
    functionalCheckResult: FunctionalCheckResult?,
    onOpenDndSettings: () -> Unit,
    onOpenRuleSettings: () -> Unit,
    onRunSafeDndCheck: () -> Unit,
    onDismiss: () -> Unit,
    onReadyAutoDismissed: () -> Unit = onDismiss,
    autoDismissReadyDelayMs: Long = 700L,
    onRepairDndRule: () -> Unit = onRunSafeDndCheck,
    supportsDirectRuleSettings: Boolean = false,
    strings: QuietieStrings = stringsFor(QuietieLanguage.EN),
) {
    val extra = LocalQuietieColors.current
    val haptic = LocalHapticFeedback.current
    val oemSpec = remember(oemFamily, dndRecord.state) {
        DeviceCompatibilityAdvisor.guidanceFor(
            permission = ManagedPermission.DND_CORE,
            oemFamily = oemFamily,
        )
    }
    var showOemGuide by remember(dndRecord.state, dndRecord.retryCount) {
        mutableStateOf(
            dndRecord.state == PermissionState.DENIED ||
                dndRecord.state == PermissionState.UNAVAILABLE ||
                dndRecord.retryCount > 0,
        )
    }

    // Zero-tap confirmation: briefly celebrate verified readiness with a gentle tactile tick,
    // then auto-dismiss smoothly so the user never gets stuck on a completed permission prompt.
    LaunchedEffect(dndRecord.state) {
        if (dndRecord.state == PermissionState.READY) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
            if (autoDismissReadyDelayMs > 0L) {
                delay(autoDismissReadyDelayMs)
            }
            onReadyAutoDismissed()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("pvg_dnd_gate_sheet"),
        ) {
            AnimatedContent(
                targetState = dndRecord.state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "dnd_gate_state_transition",
            ) { state ->
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
            when (state) {
                PermissionState.VERIFYING, PermissionState.REQUESTING -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("pvg_dnd_verifying_view"),
                    ) {
                        CircularProgressIndicator(
                            color = extra.primaryButtonBg,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(44.dp),
                        )
                        Text(
                            text = strings.confirmingDndTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = strings.confirmingDndSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LayeredVerificationPills(layers = dndRecord.layers)
                    }
                }

                PermissionState.READY -> {
                    val checkScale = remember { Animatable(0.7f) }
                    LaunchedEffect(Unit) {
                        checkScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .testTag("pvg_dnd_ready_view"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .scale(checkScale.value)
                                .clip(CircleShape)
                                .background(extra.primaryButtonBg.copy(alpha = 0.14f)),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Verified",
                                tint = extra.primaryButtonBg,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        Text(
                            text = strings.dndReadyTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = strings.dndReadyAutoContinue,
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.primaryButtonBg,
                        )
                        LayeredVerificationPills(layers = dndRecord.layers)
                        QuietiePillButton(
                            text = strings.done,
                            style = QuietieButtonStyle.SECONDARY,
                            onClick = onReadyAutoDismissed,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pvg_dnd_ready_continue",
                        )
                    }
                }

                PermissionState.RESTRICTED -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Rule paused",
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = strings.dndRulePausedTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = strings.dndRulePausedDetail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = dndRecord.layers)
                    QuietiePillButton(
                        text = strings.reEnableQuietRuleButton,
                        onClick = onRepairDndRule,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_repair_rule",
                    )
                    if (supportsDirectRuleSettings) {
                        QuietiePillButton(
                            text = strings.openRuleSettingsButton,
                            style = QuietieButtonStyle.SECONDARY,
                            onClick = onOpenRuleSettings,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "pvg_dnd_review_rule",
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(strings.stayInNormalButton, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                PermissionState.FUNCTIONAL_FAILURE, PermissionState.FUNCTION_CHECK_REQUIRED -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "Check required",
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (dndRecord.state == PermissionState.FUNCTIONAL_FAILURE) {
                                "Quiet rule check needs attention"
                            } else {
                                "Confirm Quiet rule readiness"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = functionalCheckResult?.detail ?: dndRecord.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = dndRecord.layers)
                    QuietiePillButton(
                        text = "Run safe DND rule check",
                        onClick = onRunSafeDndCheck,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_run_safe_check",
                    )
                    QuietiePillButton(
                        text = "Open Do Not Disturb settings",
                        style = QuietieButtonStyle.SECONDARY,
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_open_settings_fallback",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                PermissionState.DENIED, PermissionState.REVOKED, PermissionState.UNAVAILABLE -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.GppMaybe,
                            contentDescription = "Attention",
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (dndRecord.state == PermissionState.REVOKED) {
                                "Do Not Disturb access was turned off."
                            } else {
                                "One more step."
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = dndRecord.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OemGuidanceCard(spec = oemSpec, initiallyExpanded = true)
                    QuietiePillButton(
                        text = "Open Do Not Disturb settings",
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_recovery_try_again",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Set up later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                else -> {
                    // NOT_GRANTED
                    Text(
                        text = strings.enableDndSheetTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Quietie uses its own Android 15+ rule to activate $actionSummary without changing your other modes or schedules.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NumberedStepsCard(
                        title = "What to tap in Android settings",
                        steps = listOf(
                            "Tap Quietie in the Do Not Disturb list.",
                            "Turn on Allow Do Not Disturb.",
                            "Return to Quietie — readiness verifies automatically.",
                        ),
                    )
                    OemGuidanceCard(
                        spec = oemSpec,
                        initiallyExpanded = showOemGuide,
                        onToggleExpanded = { showOemGuide = !showOemGuide },
                    )
                    QuietiePillButton(
                        text = strings.openDndSettingsButton,
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_open_settings",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(strings.setUpLaterButton, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Calm recovery modal shown when Do Not Disturb access is revoked after onboarding (V1.2 Section 13 #17).
 * Assures user that all apps, people, and schedules remain safely preserved.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionRevokedSheet(
    oemFamily: DeviceOemFamily,
    onRestoreAccess: () -> Unit,
    onContinueLimited: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val oemSpec = remember(oemFamily) {
        DeviceCompatibilityAdvisor.guidanceFor(ManagedPermission.DND_CORE, oemFamily)
    }

    ModalBottomSheet(
        onDismissRequest = onContinueLimited,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("pvg_revoked_sheet"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Outlined.GppMaybe,
                    contentDescription = "Access revoked",
                    tint = extra.attentionBannerTitle,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = "Do Not Disturb access was turned off",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = "Quiet mode is paused in Normal until Do Not Disturb access is restored. All your selected apps, priority people, and schedules are safely kept.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OemGuidanceCard(spec = oemSpec, initiallyExpanded = false)
            QuietiePillButton(
                text = "Restore Do Not Disturb access",
                onClick = onRestoreAccess,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pvg_revoked_restore_button",
            )
            TextButton(
                onClick = onContinueLimited,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Stay in Normal for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * PVG-backed Notification Listener sheet covering:
 * - Privacy-first rationale + honest Android sound limitation disclosure
 * - Direct ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS launch
 * - Distinct Granted-but-Disconnected recovery state with Reconnect + conditional OEM background tip
 * - Optional local self-test once connected
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationListenerGateSheet(
    listenerRecord: PermissionGateRecord,
    oemFamily: DeviceOemFamily,
    functionalCheckResult: FunctionalCheckResult?,
    onOpenDirectSettings: () -> Unit,
    onReconnectService: () -> Unit,
    onRunSelfTest: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val isGrantedDisconnected = listenerRecord.state == PermissionState.GRANTED
    val isReady = listenerRecord.state == PermissionState.READY
    val oemSpec = remember(oemFamily, isGrantedDisconnected) {
        DeviceCompatibilityAdvisor.guidanceFor(
            permission = ManagedPermission.NOTIFICATION_LISTENER,
            oemFamily = oemFamily,
            showBackgroundTip = isGrantedDisconnected,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("pvg_listener_gate_sheet"),
        ) {
            when {
                isGrantedDisconnected -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Reconnect",
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Notification service paused by Android",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Notification access is still granted, but Android temporarily disconnected Quietie's listener service. Tap Reconnect to request a rebind.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = listenerRecord.layers)
                    oemSpec.backgroundStabilityTip?.let { tip ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = extra.attentionBannerBg,
                            border = BorderStroke(1.dp, extra.attentionBannerBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.attentionBannerSubtitle,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                    QuietiePillButton(
                        text = "Reconnect service",
                        onClick = onReconnectService,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_reconnect",
                    )
                    QuietiePillButton(
                        text = "Open Quietie Notification Access",
                        style = QuietieButtonStyle.SECONDARY,
                        onClick = onOpenDirectSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_open_direct_fallback",
                    )
                }

                isReady -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Connected",
                            tint = extra.primaryButtonBg,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "Notification recognition is connected",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Quietie observes package metadata on-device only. Zero message text is read, stored, or uploaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = listenerRecord.layers)
                    if (functionalCheckResult != null && functionalCheckResult.permission == ManagedPermission.NOTIFICATION_LISTENER) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (functionalCheckResult.passed) extra.pebbleRingBg else extra.warningBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = functionalCheckResult.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (functionalCheckResult.passed) extra.pebbleRingText else extra.warningText,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    QuietiePillButton(
                        text = "Test listener event",
                        onClick = onRunSelfTest,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_self_test",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Done", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = extra.brandSage,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = "App alert recognition (optional)",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = "Core Quiet mode works with Do Not Disturb alone. Turn this on only if you want Quietie to recognise which app posted an alert on-device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    QuietieCard(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrivacyBulletRow("Package metadata only — zero message text is read or stored.")
                            PrivacyBulletRow("100% on-device — Quietie has no accounts, cloud sync, or trackers.")
                            PrivacyBulletRow("Honest Android note: Android controls each app's channel sound; Notification Access cannot cancel third-party sound before playback.")
                        }
                    }
                    QuietiePillButton(
                        text = "Open Quietie Notification Access",
                        onClick = onOpenDirectSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_open_direct",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PrivacyBulletRow(text: String) {
    val extra = LocalQuietieColors.current
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = extra.brandSage,
            modifier = Modifier.padding(top = 2.dp).size(15.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Calm resume banner shown on Home when the user paused onboarding earlier (V1.2 Section 11 & 13 #18).
 */
@Composable
fun SetupPausedBanner(
    onResumeSetup: () -> Unit,
    modifier: Modifier = Modifier,
    strings: QuietieStrings = stringsFor(QuietieLanguage.EN),
) {
    val extra = LocalQuietieColors.current
    Surface(
        onClick = onResumeSetup,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("home_setup_paused_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = extra.primaryButtonBg,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.setupPausedBanner,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = strings.resumeAction,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = extra.primaryButtonBg,
            )
        }
    }
}

@Composable
fun NumberedStepsCard(
    title: String,
    steps: List<String>,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    QuietieCard(
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            steps.forEachIndexed { idx, stepText ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(extra.pebbleRingBg),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = extra.pebbleRingText,
                        )
                    }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

/**
 * Expandable OEM guidance card (OPPO ColorOS priority, Google Pixel, Samsung One UI, Xiaomi HyperOS, generic).
 */
@Composable
fun OemGuidanceCard(
    spec: OemGuidanceSpec,
    initiallyExpanded: Boolean = false,
    onToggleExpanded: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    var localExpanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val expanded = localExpanded

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth().testTag("oem_guidance_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable {
                        localExpanded = !localExpanded
                        onToggleExpanded?.invoke()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = extra.brandSage,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = spec.headline,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = spec.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse device guide" else "Expand device guide",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                ) {
                    Text(
                        text = spec.settingsPathHint,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = extra.primaryButtonBg,
                    )
                    spec.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact visual breakdown of PVG Level A (Permission), Level B (Service/Rule), and Level C (Functional).
 */
@Composable
fun LayeredVerificationPills(
    layers: LayeredVerificationSnapshot,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        VerificationLayerRow("Level A · Permission", layers.levelAPermission, layers.levelADetail)
        VerificationLayerRow("Level B · Rule / Service", layers.levelBServiceOrRule, layers.levelBDetail)
        VerificationLayerRow("Level C · Functional", layers.levelCFunctional, layers.levelCDetail)
    }
}

@Composable
private fun VerificationLayerRow(
    layerTitle: String,
    status: VerificationLayerStatus,
    detail: String,
) {
    val extra = LocalQuietieColors.current
    val (bg, fg) = when (status) {
        VerificationLayerStatus.PASSED -> extra.pebbleRingBg to extra.pebbleRingText
        VerificationLayerStatus.FAILED -> extra.attentionBannerBg to extra.attentionBannerTitle
        VerificationLayerStatus.PENDING -> extra.warningBg to extra.warningText
        VerificationLayerStatus.USER_ASSISTED, VerificationLayerStatus.NOT_APPLICABLE ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = layerTitle,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(shape = RoundedCornerShape(8.dp), color = bg) {
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
                color = fg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
fun PermissionStateChip(
    state: PermissionState,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val (bg, fg) = when (state) {
        PermissionState.READY -> extra.pebbleRingBg to extra.pebbleRingText
        PermissionState.NOT_REQUIRED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        PermissionState.VERIFYING, PermissionState.REQUESTING, PermissionState.FUNCTION_CHECK_REQUIRED, PermissionState.GRANTED ->
            extra.warningBg to extra.warningText
        PermissionState.NOT_GRANTED, PermissionState.DENIED, PermissionState.REVOKED, PermissionState.RESTRICTED, PermissionState.FUNCTIONAL_FAILURE, PermissionState.UNAVAILABLE ->
            extra.attentionBannerBg to extra.attentionBannerTitle
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bg,
        modifier = modifier,
    ) {
        Text(
            text = state.displayLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}
