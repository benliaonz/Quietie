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
    val lang = LocalQuietieLanguage.current
    val dndCopy = remember(dndRecord, lang) { QuietieLocalization.permissionRecord(dndRecord, lang) }
    val oemSpec = remember(oemFamily, dndRecord.state, lang) {
        QuietieLocalization.oemGuidance(
            permission = ManagedPermission.DND_CORE,
            base = DeviceCompatibilityAdvisor.guidanceFor(
                permission = ManagedPermission.DND_CORE,
                oemFamily = oemFamily,
            ),
            showBackgroundTip = false,
            lang = lang,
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
                        LayeredVerificationPills(layers = dndRecord.layers, localizedCopy = dndCopy)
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
                                contentDescription = tr("Verified", "已验证", "已驗證"),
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
                        LayeredVerificationPills(layers = dndRecord.layers, localizedCopy = dndCopy)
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
                            contentDescription = tr("Rule paused", "规则已暂停", "規則已暫停"),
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
                    LayeredVerificationPills(layers = dndRecord.layers, localizedCopy = dndCopy)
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
                            contentDescription = tr("Check required", "需要检查", "需要檢查"),
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (dndRecord.state == PermissionState.FUNCTIONAL_FAILURE) {
                                tr("Quiet rule check needs attention", "安静规则核验需处理", "安靜規則核驗需處理")
                            } else {
                                tr("Confirm Quiet rule readiness", "确认安静规则就绪状态", "確認安靜規則就緒狀態")
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = functionalCheckResult?.let { QuietieLocalization.functionalCheckDetail(it, lang) } ?: dndCopy.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = dndRecord.layers, localizedCopy = dndCopy)
                    QuietiePillButton(
                        text = tr("Run safe DND rule check", "运行勿扰规则安全核验", "執行勿擾規則安全核驗"),
                        onClick = onRunSafeDndCheck,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_run_safe_check",
                    )
                    QuietiePillButton(
                        text = tr("Open Do Not Disturb settings", "前往系统勿扰设置", "前往系統勿擾設定"),
                        style = QuietieButtonStyle.SECONDARY,
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_open_settings_fallback",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(tr("Not now", "暂不处理", "暫不處理"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                PermissionState.DENIED, PermissionState.REVOKED, PermissionState.UNAVAILABLE -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.GppMaybe,
                            contentDescription = tr("Attention", "请注意", "請注意"),
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = if (dndRecord.state == PermissionState.REVOKED) {
                                tr("Do Not Disturb access was turned off.", "勿扰权限已被关闭", "勿擾權限已被關閉")
                            } else {
                                tr("One more step.", "还差一步", "還差一步")
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = dndCopy.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OemGuidanceCard(spec = oemSpec, initiallyExpanded = true)
                    QuietiePillButton(
                        text = tr("Open Do Not Disturb settings", "前往系统勿扰设置", "前往系統勿擾設定"),
                        onClick = onOpenDndSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_dnd_recovery_try_again",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(tr("Set up later", "稍后设置", "稍後設定"), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        text = tr(
                            "Quietie uses its own Android 15+ rule to activate $actionSummary without changing your other modes or schedules.",
                            "Quietie 会使用专属的 Android 15+ 规则启动「$actionSummary」，不会改动你原有的系统模式或日程。",
                            "Quietie 會使用專屬的 Android 15+ 規則啟動「$actionSummary」，不會更動你原有的系統模式或排程。",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    NumberedStepsCard(
                        title = tr("What to tap in Android settings", "在系统设置中的操作步骤", "在系統設定中的操作步驟"),
                        steps = listOf(
                            tr("Tap Quietie in the Do Not Disturb list.", "在勿扰权限列表中轻点 Quietie。", "在勿擾權限清單中輕點 Quietie。"),
                            tr("Turn on Allow Do Not Disturb.", "打开「允许勿扰权限」开关。", "開啟「允許勿擾權限」開關。"),
                            tr("Return to Quietie — readiness verifies automatically.", "返回 Quietie，应用将自动完成核验。", "返回 Quietie，應用將自動完成核驗。"),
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
    val lang = LocalQuietieLanguage.current
    val oemSpec = remember(oemFamily, lang) {
        QuietieLocalization.oemGuidance(
            permission = ManagedPermission.DND_CORE,
            base = DeviceCompatibilityAdvisor.guidanceFor(ManagedPermission.DND_CORE, oemFamily),
            showBackgroundTip = false,
            lang = lang,
        )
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
                    contentDescription = tr("Access revoked", "权限已关闭", "權限已關閉"),
                    tint = extra.attentionBannerTitle,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = tr("Do Not Disturb access was turned off", "勿扰权限已被关闭", "勿擾權限已被關閉"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Text(
                text = tr(
                    "Quiet mode is paused in Normal until Do Not Disturb access is restored. All your selected apps, priority people, and schedules are safely kept.",
                    "在重新开启勿扰权限前，Quietie 将保持在正常模式。你添加的应用、重要联系人和定时计划均已安全保留。",
                    "在重新開啟勿擾權限前，Quietie 將保持在正常模式。你新增的應用、重要聯絡人與定時排程均已安全保留。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OemGuidanceCard(spec = oemSpec, initiallyExpanded = false)
            QuietiePillButton(
                text = tr("Restore Do Not Disturb access", "重新开启勿扰权限", "重新開啟勿擾權限"),
                onClick = onRestoreAccess,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pvg_revoked_restore_button",
            )
            TextButton(
                onClick = onContinueLimited,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text(tr("Stay in Normal for now", "暂时保持正常模式", "暫時保持正常模式"), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val lang = LocalQuietieLanguage.current
    val isGrantedDisconnected = listenerRecord.state == PermissionState.GRANTED
    val isReady = listenerRecord.state == PermissionState.READY
    val listenerCopy = remember(listenerRecord, lang) { QuietieLocalization.permissionRecord(listenerRecord, lang) }
    val oemSpec = remember(oemFamily, isGrantedDisconnected, lang) {
        QuietieLocalization.oemGuidance(
            permission = ManagedPermission.NOTIFICATION_LISTENER,
            base = DeviceCompatibilityAdvisor.guidanceFor(
                permission = ManagedPermission.NOTIFICATION_LISTENER,
                oemFamily = oemFamily,
                showBackgroundTip = isGrantedDisconnected,
            ),
            showBackgroundTip = isGrantedDisconnected,
            lang = lang,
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
                            contentDescription = tr("Reconnect", "重连", "重連"),
                            tint = extra.attentionBannerTitle,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = tr("Notification service paused by Android", "通知监听服务被系统暂停", "通知監聽服務被系統暫停"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = tr(
                            "Notification access is still granted, but Android temporarily disconnected Quietie's listener service. Tap Reconnect to request a rebind.",
                            "通知使用权仍处于开启状态，但系统暂时断开了 Quietie 的监听服务。轻点「重连服务」即可重新绑定。",
                            "通知使用權仍處於開啟狀態，但系統暫時中斷了 Quietie 的監聽服務。輕點「重連服務」即可重新綁定。",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = listenerRecord.layers, localizedCopy = listenerCopy)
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
                        text = tr("Reconnect service", "重连服务", "重連服務"),
                        onClick = onReconnectService,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_reconnect",
                    )
                    QuietiePillButton(
                        text = tr("Open Quietie Notification Access", "前往 Quietie 通知使用权设置", "前往 Quietie 通知使用權設定"),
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
                            contentDescription = tr("Connected", "已连接", "已連線"),
                            tint = extra.primaryButtonBg,
                            modifier = Modifier.size(26.dp),
                        )
                        Text(
                            text = tr("Notification recognition is connected", "应用通知识别已连接", "應用通知識別已連線"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = tr(
                            "Quietie observes package metadata on-device only. Zero message text is read, stored, or uploaded.",
                            "Quietie 仅在本机识别应用包名元数据，绝不读取、保存或上传任何消息正文。",
                            "Quietie 僅在本機識別應用套件名中繼資料，絕不讀取、儲存或上傳任何訊息正文。",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LayeredVerificationPills(layers = listenerRecord.layers, localizedCopy = listenerCopy)
                    if (functionalCheckResult != null && functionalCheckResult.permission == ManagedPermission.NOTIFICATION_LISTENER) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (functionalCheckResult.passed) extra.pebbleRingBg else extra.warningBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = QuietieLocalization.functionalCheckDetail(functionalCheckResult, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (functionalCheckResult.passed) extra.pebbleRingText else extra.warningText,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    QuietiePillButton(
                        text = tr("Test listener event", "运行本地监听自检", "執行本機監聽自檢"),
                        onClick = onRunSelfTest,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_self_test",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(tr("Done", "完成", "完成"), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            text = tr("App alert recognition (optional)", "应用提醒识别（可选）", "應用提醒識別（可選）"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Text(
                        text = tr(
                            "Core Quiet mode works with Do Not Disturb alone. Turn this on only if you want Quietie to recognise which app posted an alert on-device.",
                            "仅凭勿扰权限即可使用核心安静模式。若希望安静模式下区分不同应用的响铃与震动，请开启此项。",
                            "僅憑勿擾權限即可使用核心安靜模式。若希望安靜模式下區分不同應用的響鈴與震動，請開啟此項。",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    QuietieCard(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrivacyBulletRow(
                                tr(
                                    "Package metadata only — zero message text is read or stored.",
                                    "仅识别应用包名元数据，绝不读取或保存任何聊天内容。",
                                    "僅識別應用套件名中繼資料，絕不讀取或儲存任何聊天內容。",
                                ),
                            )
                            PrivacyBulletRow(
                                tr(
                                    "100% on-device — Quietie has no accounts, cloud sync, or trackers.",
                                    "100% 本机处理，无账号体系、无云端同步、无任何统计追踪。",
                                    "100% 本機處理，無帳號體系、無雲端同步、無任何統計追蹤。",
                                ),
                            )
                            PrivacyBulletRow(
                                tr(
                                    "Honest Android note: Android controls each app's channel sound; Notification Access cannot cancel third-party sound before playback.",
                                    "如实说明：Android 系统掌控第三方应用的通知渠道提示音；Quietie 不会拦截或删除你的原始通知。",
                                    "如實說明：Android 系統掌控第三方應用的通知頻道提示音；Quietie 不會攔截或刪除你的原始通知。",
                                ),
                            )
                        }
                    }
                    QuietiePillButton(
                        text = tr("Open Quietie Notification Access", "前往 Quietie 通知使用权设置", "前往 Quietie 通知使用權設定"),
                        onClick = onOpenDirectSettings,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pvg_listener_open_direct",
                    )
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(tr("Not now", "暂不开启", "暫不開啟"), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    contentDescription = if (expanded) {
                        tr("Collapse device guide", "收起机型指南", "收合機型指南")
                    } else {
                        tr("Expand device guide", "展开机型指南", "展開機型指南")
                    },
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
    localizedCopy: LocalizedPermissionCopy? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        VerificationLayerRow(
            layerTitle = tr("Level A · Permission", "A 项 · 系统权限", "A 項 · 系統權限"),
            status = layers.levelAPermission,
            detail = localizedCopy?.levelADetail ?: layers.levelADetail,
        )
        VerificationLayerRow(
            layerTitle = tr("Level B · Rule / Service", "B 项 · 规则与服务", "B 項 · 規則與服務"),
            status = layers.levelBServiceOrRule,
            detail = localizedCopy?.levelBDetail ?: layers.levelBDetail,
        )
        VerificationLayerRow(
            layerTitle = tr("Level C · Functional", "C 项 · 功能验证", "C 項 · 功能驗證"),
            status = layers.levelCFunctional,
            detail = localizedCopy?.levelCDetail ?: layers.levelCDetail,
        )
    }
}

@Composable
private fun VerificationLayerRow(
    layerTitle: String,
    status: VerificationLayerStatus,
    detail: String,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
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
                text = QuietieLocalization.verificationLayerStatus(status, lang),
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
    val lang = LocalQuietieLanguage.current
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
            text = QuietieLocalization.permissionState(state, lang),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}
