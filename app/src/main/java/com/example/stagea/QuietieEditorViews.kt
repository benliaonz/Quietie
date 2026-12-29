package com.example.stagea

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.poc.domain.CapabilityStatus
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.domain.PocCapabilityItem
import com.example.poc.domain.RestorePlanItem
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FeatureReadiness
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionState
import com.example.poc.platform.DeviceEnvironmentSnapshot
import com.example.ui.theme.LocalQuietieColors

/**
 * DG-01 (p.14) — Calm Health Check & Permissions Readiness
 * Keeps everyday authorization minimal (1 required permission, 1 optional) while preserving
 * full technical capability diagnostics inside a collapsed expandable section.
 */
@Composable
fun HealthCheckView(
    strings: QuietieStrings,
    onOpenNotificationRationale: () -> Unit,
    onOpenRecentActivity: () -> Unit,
    onOpenRestoreSettings: () -> Unit,
    onBack: () -> Unit,
    envSnapshot: DeviceEnvironmentSnapshot? = null,
    capabilities: List<PocCapabilityItem> = emptyList(),
    liveStatusNote: String? = null,
    onRefreshProbe: () -> Unit = {},
    onOpenDndSettings: () -> Unit = {},
    onPinMiniWidget: () -> Unit = {},
    onOpenContactPickerTest: () -> Unit = {},
    onPlaySoundTest: () -> String = { "Sound test played" },
    onPlayHapticTest: (HapticPatternSpec) -> String = { "Haptic played" },
    onStopAudioHaptics: () -> Unit = {},
    permissionGateReport: PermissionGateReport? = null,
    oemFamily: DeviceOemFamily = DeviceOemFamily.GENERIC_ANDROID_15,
    functionalCheckResult: FunctionalCheckResult? = null,
    onRunSafeDndCheck: () -> Unit = {},
    onRepairDndRule: () -> Unit = onRunSafeDndCheck,
    supportsDirectRuleSettings: Boolean = false,
    onOpenQuietieZenRuleSettings: () -> Unit = onOpenDndSettings,
    onReconnectListener: () -> Unit = {},
    onRunListenerSelfTest: () -> Unit = {},
    onRequestCallScreeningRole: () -> Unit = {},
    onOpenUsageAccess: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    val dndRecord = permissionGateReport?.record(ManagedPermission.DND_CORE)
    val listenerRecord = permissionGateReport?.record(ManagedPermission.NOTIFICATION_LISTENER)
    val callRecord = permissionGateReport?.record(ManagedPermission.CALL_SCREENING)
    val usageRecord = permissionGateReport?.record(ManagedPermission.USAGE_ACCESS)
    val dndCopy = remember(dndRecord, lang) { dndRecord?.let { QuietieLocalization.permissionRecord(it, lang) } }

    val dndReady = dndRecord?.state == PermissionState.READY || (dndRecord == null && envSnapshot?.dndGranted == true)
    val dndGranted = envSnapshot?.dndGranted == true
    val listenerDisconnected = permissionGateReport?.listenerGrantedButDisconnected == true
    val oemSpec = remember(oemFamily, listenerDisconnected, lang) {
        QuietieLocalization.oemGuidance(
            permission = ManagedPermission.DND_CORE,
            base = DeviceCompatibilityAdvisor.guidanceFor(
                permission = ManagedPermission.DND_CORE,
                oemFamily = oemFamily,
                showBackgroundTip = listenerDisconnected,
            ),
            showBackgroundTip = listenerDisconnected,
            lang = lang,
        )
    }

    var showInlineTest by remember { mutableStateOf(false) }
    var showAdvancedDetails by remember { mutableStateOf(false) }
    var soundTested by remember { mutableStateOf(false) }
    var vibrationTested by remember { mutableStateOf(false) }
    var testResultNote by remember { mutableStateOf<String?>(null) }
    var selectedHapticIdx by remember { mutableStateOf(1) } // Double Tap default

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().testTag("pvg_diagnostics_screen"),
    ) {
        item { SubViewHeader(title = strings.permissionsDiagnostics, onBack = onBack) }

        // Layered Core Readiness Summary Card (V1.2 Section 12 & 13 #20)
        item {
            val readiness = permissionGateReport?.coreReadiness ?: if (dndReady) FeatureReadiness.READY else FeatureReadiness.SETUP_REQUIRED
            QuietieCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = when (readiness) {
                                FeatureReadiness.READY -> strings.diagCoreVerified
                                FeatureReadiness.SYSTEM_RESTRICTION -> strings.diagRulePaused
                                FeatureReadiness.CHECK_REQUIRED -> strings.diagCheckNeeded
                                FeatureReadiness.LIMITED_FUNCTIONALITY -> strings.diagLimited
                                FeatureReadiness.SETUP_REQUIRED -> strings.diagCoreSetupNeeded
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (readiness == FeatureReadiness.READY) extra.pebbleRingBg else extra.attentionBannerBg,
                        ) {
                            Text(
                                text = QuietieLocalization.featureReadiness(readiness, lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (readiness == FeatureReadiness.READY) extra.pebbleRingText else extra.attentionBannerTitle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = dndCopy?.summary ?: if (dndGranted) {
                            tr(
                                "Do Not Disturb access is enabled. Run a safe check to confirm Quietie's rule.",
                                "勿扰权限已开启。可运行一次安全核验确认 Quietie 规则就绪。",
                                "勿擾權限已開啟。可執行一次安全核驗確認 Quietie 規則就緒。",
                            )
                        } else {
                            tr(
                                "Quietie needs Do Not Disturb access before Quiet mode can silence distractions.",
                                "请先授予勿扰权限，Quietie 才能在安静模式下静音无关打扰。",
                                "請先授予勿擾權限，Quietie 才能在安靜模式下靜音無關打擾。",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dndRecord?.let { LayeredVerificationPills(layers = it.layers, localizedCopy = dndCopy) }

                    if (functionalCheckResult != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (functionalCheckResult.passed) extra.pebbleRingBg else extra.warningBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = QuietieLocalization.functionalCheckDetail(functionalCheckResult, lang),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (functionalCheckResult.passed) extra.pebbleRingText else extra.warningText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (dndRecord?.state == PermissionState.RESTRICTED) {
                            QuietiePillButton(
                                text = strings.reEnableQuietRuleButton,
                                onClick = onRepairDndRule,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "dg01_repair_dnd_rule",
                            )
                            if (supportsDirectRuleSettings) {
                                QuietiePillButton(
                                    text = strings.openRuleSettingsButton,
                                    style = QuietieButtonStyle.SECONDARY,
                                    onClick = onOpenQuietieZenRuleSettings,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "dg01_review_rule_settings",
                                )
                            }
                        } else if (!dndGranted) {
                            QuietiePillButton(
                                text = strings.allowDndButton,
                                onClick = onOpenDndSettings,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "dg01_open_dnd_settings",
                            )
                        } else {
                            QuietiePillButton(
                                text = strings.runSafeDndCheckButton,
                                style = if (dndReady) QuietieButtonStyle.SECONDARY else QuietieButtonStyle.PRIMARY,
                                onClick = onRunSafeDndCheck,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "dg01_run_safe_dnd_check",
                            )
                        }
                    }
                }
            }
        }

        // Layered Permissions List (Tier 1 Core, Tier 2 Feature-Dependent, Tier 3 Optional)
        item {
            Text(
                text = strings.permissionsByTier,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    DiagRow(
                        label = tr("Do Not Disturb · Tier 1 Core", "勿扰权限 · 核心必需", "勿擾權限 · 核心必需"),
                        trailing = "${dndRecord?.let { QuietieLocalization.permissionState(it.state, lang) } ?: if (dndGranted) tr("Ready", "已就绪", "已就緒") else tr("Not granted", "未开启", "未開啟")} ›",
                        onClick = if (dndRecord?.state == PermissionState.RESTRICTED) onRepairDndRule else onOpenDndSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = tr("Notification access · Tier 2 Optional", "通知使用权 · 应用识别（可选）", "通知使用權 · 應用識別（可選）"),
                        trailing = "${if (listenerDisconnected) tr("Disconnected", "已断开", "已中斷") else listenerRecord?.let { QuietieLocalization.permissionState(it.state, lang) } ?: tr("Optional", "可选", "可選")} ›",
                        onClick = onOpenNotificationRationale,
                    )
                    if (listenerDisconnected) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        ) {
                            QuietiePillButton(
                                text = tr("Reconnect listener", "重连通知服务", "重連通知服務"),
                                style = QuietieButtonStyle.SECONDARY,
                                onClick = onReconnectListener,
                                modifier = Modifier.weight(1f),
                                testTag = "dg01_reconnect_listener",
                            )
                        }
                    } else if (listenerRecord?.state == PermissionState.READY) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        ) {
                            QuietiePillButton(
                                text = tr("Test listener event", "运行监听自检", "執行監聽自檢"),
                                style = QuietieButtonStyle.OUTLINED,
                                onClick = onRunListenerSelfTest,
                                modifier = Modifier.weight(1f),
                                testTag = "dg01_test_listener_event",
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = tr("Caller control · Tier 2 (Call Screening)", "来电控制 · 按联系人静音/震动", "來電控制 · 按聯絡人靜音/震動"),
                        trailing = "${callRecord?.let { QuietieLocalization.permissionState(it.state, lang) } ?: tr("Optional", "可选", "可選")} ›",
                        onClick = onRequestCallScreeningRole,
                    )
                }
            }
        }

        // Device & OEM-specific guide card (OPPO ColorOS priority, Pixel, Samsung, Xiaomi, Generic)
        item {
            OemGuidanceCard(spec = oemSpec, initiallyExpanded = false)
        }

        // Compact everyday tools
        item {
            Text(
                text = tr("Tools", "实用工具", "實用工具"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    DiagRow(
                        label = tr("Test sound & vibration", "测试提示音与震动", "測試提示音與震動"),
                        trailing = if (showInlineTest) tr("Hide", "收起", "收合") else tr("Open ›", "展开 ›", "展開 ›"),
                        onClick = { showInlineTest = !showInlineTest },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = tr("Recent activity", "近期活动记录", "近期活動紀錄"),
                        trailing = tr("Open ›", "查看 ›", "檢視 ›"),
                        onClick = onOpenRecentActivity,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = tr("Restore original settings", "恢复原始系统设置", "還原原始系統設定"),
                        trailing = tr("Open ›", "查看 ›", "檢視 ›"),
                        onClick = onOpenRestoreSettings,
                    )
                }
            }
        }

        if (showInlineTest) {
            item {
                val patterns = HapticPatternSpec.entries
                val currentPattern = patterns[selectedHapticIdx % patterns.size]
                QuietieCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GuidedTestContent(
                            soundTested = soundTested,
                            vibrationTested = vibrationTested,
                            onPlaySound = {
                                soundTested = true
                                testResultNote = QuietieLocalization.statusNote(onPlaySoundTest(), lang)
                            },
                            onPlayVibration = {
                                vibrationTested = true
                                testResultNote = QuietieLocalization.statusNote(onPlayHapticTest(currentPattern), lang)
                            },
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = tr(
                                    "Haptic: ${currentPattern.displayName}",
                                    "当前震动：${QuietieLocalization.hapticName(currentPattern.displayName, lang)}",
                                    "目前震動：${QuietieLocalization.hapticName(currentPattern.displayName, lang)}",
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuietiePillButton(
                                    text = tr("Next pattern", "切换波形", "切換波形"),
                                    style = QuietieButtonStyle.SECONDARY,
                                    onClick = { selectedHapticIdx = (selectedHapticIdx + 1) % patterns.size },
                                )
                                QuietiePillButton(
                                    text = tr("Stop", "停止", "停止"),
                                    style = QuietieButtonStyle.OUTLINED,
                                    onClick = {
                                        onStopAudioHaptics()
                                        testResultNote = lang.tr("Stopped active preview.", "已停止当前试听。", "已停止目前試聽。")
                                    },
                                )
                            }
                        }
                        if (!testResultNote.isNullOrBlank()) {
                            Text(
                                text = testResultNote!!,
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.primaryButtonBg,
                            )
                        }
                    }
                }
            }
        }

        // Collapsible advanced device details — hidden by default to keep UI serene
        if (capabilities.isNotEmpty() || envSnapshot != null) {
            item {
                DiagCardRow(
                    label = tr("Device capabilities & diagnostics", "设备能力与底层诊断", "裝置能力與底層診斷"),
                    trailing = if (showAdvancedDetails) tr("Hide", "收起", "收合") else tr("Show ›", "展开 ›", "展開 ›"),
                    onClick = {
                        showAdvancedDetails = !showAdvancedDetails
                        if (showAdvancedDetails) onRefreshProbe()
                    },
                )
            }
        }

        if (showAdvancedDetails) {
            if (envSnapshot != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${envSnapshot.manufacturer} ${envSnapshot.model} · Android API ${envSnapshot.sdkInt} · ${tr("Ringer", "铃声模式", "鈴聲模式")}: ${QuietieLocalization.ringerModeLabel(envSnapshot.hardwareAudioHaptics.ringerModeLabel, lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!liveStatusNote.isNullOrBlank()) {
                                Text(
                                    text = QuietieLocalization.statusNote(liveStatusNote, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            items(capabilities, key = { it.id }) { cap ->
                val (capTitle, capSummary) = QuietieLocalization.capabilityItem(cap, lang)
                val badgeBg = when (cap.status) {
                    CapabilityStatus.SUPPORTED -> extra.pebbleRingBg
                    CapabilityStatus.LIMITED -> extra.warningBg
                    CapabilityStatus.UNSUPPORTED, CapabilityStatus.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
                }
                val badgeFg = when (cap.status) {
                    CapabilityStatus.SUPPORTED -> extra.pebbleRingText
                    CapabilityStatus.LIMITED -> extra.warningText
                    CapabilityStatus.UNSUPPORTED, CapabilityStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = {
                        when (cap.id) {
                            "poc_dnd_zen_rule" -> onOpenDndSettings()
                            "poc_notification_listener" -> onOpenNotificationRationale()
                            "poc_contacts_calls" -> onOpenContactPickerTest()
                            "poc_sound_haptics" -> showInlineTest = !showInlineTest
                            "poc_widget_qs_tile" -> onPinMiniWidget()
                            "poc_schedule_restore" -> onOpenRestoreSettings()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("dg01_cap_${cap.id}"),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = capTitle,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                                Text(
                                    text = QuietieLocalization.capabilityStatus(cap.status, lang),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = capSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagCardRow(label: String, trailing: String, onClick: (() -> Unit)? = null) {
    QuietieCard(
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DiagRow(label: String, trailing: String, onClick: (() -> Unit)? = null) {
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .then(clickModifier),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * DG-02 (p.14) — Recent Activity (Local P1 Metadata Only)
 */
@Composable
fun RecentActivityView(
    records: List<PreviewActivityRecord>,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("Recent activity", "近期活动记录", "近期活動紀錄"), onBack = onBack) }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        "Local P1 metadata only · Stored on-device in Room, excluded from cloud backup · Zero message text stored. Applied is not proof of audible outcome.",
                        "仅保存本机状态元数据 · 不参与云端备份 · 绝不存储消息正文。已应用规则不代表系统外放音量一定可听见。",
                        "僅保存本機狀態中繼資料 · 不參與雲端備份 · 絕不儲存訊息正文。已套用規則不代表系統外放音量一定可聽見。",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.warningText,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        if (records.isEmpty()) {
            item {
                QuietieCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = tr(
                            "No recent activity recorded yet. Toggle Quiet mode or test alerts to record local P1 metadata.",
                            "暂无活动记录。切换安静模式或试听提示音后，将在此显示本机状态日志。",
                            "暫無活動紀錄。切換安靜模式或試聽提示音後，將在此顯示本機狀態日誌。",
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(records, key = { it.id }) { rec ->
                QuietieCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(QuietieLocalization.activitySummary(rec.summary, lang), style = MaterialTheme.typography.bodyMedium)
                            Text(QuietieLocalization.activityTime(rec.time, lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = QuietieLocalization.activityStatus(rec.status, lang),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            QuietiePillButton(
                text = tr("Clear activity", "清空记录", "清除紀錄"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onClear,
                enabled = records.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                testTag = "dg02_clear_activity",
            )
        }
    }
}

/**
 * ST-03 (p.15) — Restore Original Settings (Live Compare-before-restore)
 */
@Composable
fun RestoreSettingsView(
    onConfirmRestore: () -> Unit,
    onBack: () -> Unit,
    restorePlan: List<RestorePlanItem> = emptyList(),
    restoreResultNote: String? = null,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    var restoredClicked by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("Restore settings", "恢复原始设置", "還原原始設定"), onBack = onBack) }

        item {
            Text(
                text = tr(
                    "Review what Quietie owns and will revert. External changes made outside Quietie are always left untouched.",
                    "查看 Quietie 创建并即将撤销的改动。你在系统设置中自行修改的其他选项将保持不变。",
                    "檢視 Quietie 建立並即將撤銷的更動。你在系統設定中自行修改的其他選項將保持不變。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (restorePlan.isNotEmpty()) {
            items(restorePlan, key = { it.snapshot.id }) { item ->
                val (label, decision, note) = QuietieLocalization.restorePlanItem(item, lang)
                QuietieCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(decision, style = MaterialTheme.typography.labelSmall, color = extra.primaryButtonBg)
                        }
                        Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiagCardRow(
                        tr("Quietie AutomaticZenRule", "Quietie 专属勿扰规则", "Quietie 專屬勿擾規則"),
                        tr("Remove only if owned", "仅移除自有规则", "僅移除自有規則"),
                    )
                    DiagCardRow(
                        tr("Contact ringtones", "联系人铃声设置", "聯絡人鈴聲設定"),
                        tr("Revert Quietie changes only", "仅还原 Quietie 改动", "僅還原 Quietie 更動"),
                    )
                    DiagCardRow(
                        tr("External changes", "外部系统设置修改", "外部系統設定修改"),
                        tr("Leave untouched", "保持不变", "保持不變"),
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        "Android does not run app code on uninstall. Use this screen to restore your original settings before uninstalling Quietie.",
                        "Android 在卸载应用时不会运行清理代码。如需卸载 Quietie，建议先在此页一键恢复原始系统设置。",
                        "Android 在解除安裝應用時不會執行清理程式碼。如需解除安裝 Quietie，建議先在此頁一鍵還原原始系統設定。",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.warningText,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        if (restoredClicked || !restoreResultNote.isNullOrBlank()) {
            item {
                Text(
                    text = restoreResultNote?.let { QuietieLocalization.statusNote(it, lang) } ?: tr(
                        "Restored Quietie-owned settings and returned to Normal.",
                        "已安全恢复 Quietie 管理的设置，并切回正常模式。",
                        "已安全還原 Quietie 管理的設定，並切回正常模式。",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.primaryButtonBg,
                )
            }
        }

        item {
            QuietiePillButton(
                text = tr("Restore original settings", "恢复原始系统设置", "還原原始系統設定"),
                onClick = {
                    restoredClicked = true
                    onConfirmRestore()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "st03_restore_confirm",
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(
                text = tr("Cancel", "取消", "取消"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * PR-02 (p.9) — Create / Edit Custom Profile
 */
@Composable
fun ProfileEditorView(
    appsCount: Int,
    peopleCount: Int,
    onOpenApps: () -> Unit = {},
    onOpenPeople: () -> Unit = {},
    onOpenOtherRules: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    var name by remember { mutableStateOf(lang.tr("Meeting", "会议", "會議")) }
    var startFrom by remember { mutableStateOf("Quiet") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("Create profile", "创建模式", "建立模式"), onBack = onBack) }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Name", "模式名称", "模式名稱")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("pr02_name_input"),
            )
        }

        item {
            Text(tr("Start from", "基于模板", "基於範本"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "Quiet" to tr("Quiet", "安静模式", "安靜模式"),
                    "Blank profile" to tr("Blank profile", "空白模式", "空白模式"),
                ).forEach { (optionKey, optionLabel) ->
                    val selected = startFrom == optionKey
                    Surface(
                        onClick = { startFrom = optionKey },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) extra.pillButtonBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                            Text(optionLabel, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    DiagRow(tr("My Apps", "我的应用", "我的應用"), tr("$appsCount rules ›", "$appsCount 条规则 ›", "$appsCount 條規則 ›"), onClick = onOpenApps)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(tr("My People", "重要联系人", "重要聯絡人"), tr("$peopleCount rules ›", "$peopleCount 条规则 ›", "$peopleCount 條規則 ›"), onClick = onOpenPeople)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(tr("Other apps & callers", "其他未列应用与来电", "其他未列應用與來電"), tr("Configure ›", "设置 ›", "設定 ›"), onClick = onOpenOtherRules)
                }
            }
        }

        item {
            QuietiePillButton(
                text = tr("Save profile", "保存模式", "儲存模式"),
                enabled = name.isNotBlank(),
                onClick = { onSaveProfile(name.trim(), startFrom) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "pr02_save_profile",
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(
                text = tr("Cancel", "取消", "取消"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * SC-02 (p.10) — New / Edit Schedule Form (triggers SC-03 on overlap)
 */
@Composable
fun ScheduleEditorView(
    profiles: List<PreviewProfile>,
    existingSchedules: List<PreviewSchedule>,
    onTriggerOverlap: (PreviewSchedule, PreviewSchedule) -> Unit,
    onSaveSchedule: (PreviewSchedule) -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    var name by remember {
        mutableStateOf(
            if (existingSchedules.isEmpty()) lang.tr("Bedtime", "夜间睡眠", "夜間睡眠")
            else lang.tr("Late Meeting", "晚间会议", "晚間會議"),
        )
    }
    var profileName by remember { mutableStateOf(profiles.firstOrNull { !it.isReadOnly }?.name ?: "Quiet") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4)) }
    var startTime by remember { mutableStateOf(if (existingSchedules.isEmpty()) "22:00" else "23:00") }
    var endTime by remember { mutableStateOf(if (existingSchedules.isEmpty()) "07:00" else "01:00") }
    var enabled by remember { mutableStateOf(true) }

    val dayLetters = QuietieLocalization.dayShortLabels(lang)
    val overnight = startTime > endTime
    val matchedProfile = profiles.firstOrNull { it.name == profileName }
    val displayProfileName = QuietieLocalization.profileName(matchedProfile?.id ?: "", profileName, lang)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("New schedule", "新建定时计划", "新增定時排程"), onBack = onBack) }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(tr("Name", "计划名称", "排程名稱")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("sc02_name_input"),
            )
        }

        item {
            Text(tr("Repeat", "重复周期", "重複週期"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                dayLetters.forEachIndexed { idx, letter ->
                    val on = idx in selectedDays
                    Surface(
                        onClick = {
                            selectedDays = if (on) selectedDays - idx else selectedDays + idx
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (on) extra.primaryButtonBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (on) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (on) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        item {
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    DiagRow(tr("Profile", "应用模式", "套用模式"), "$displayProfileName ›", onClick = {
                        val editable = profiles.filterNot { it.isReadOnly }
                        val idx = editable.indexOfFirst { it.name == profileName }
                        if (editable.isNotEmpty()) profileName = editable[(idx + 1) % editable.size].name
                    })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(tr("Starts", "开始时间", "開始時間"), startTime, onClick = {
                        startTime = if (startTime == "22:00") "23:00" else if (startTime == "23:00") "09:00" else "22:00"
                    })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(tr("Ends", "结束时间", "結束時間"), endTime, onClick = {
                        endTime = if (endTime == "07:00") "01:00" else if (endTime == "01:00") "17:00" else "07:00"
                    })
                    if (overnight) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extra.pillButtonBg,
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            Text(
                                text = tr("Ends the following day", "次日结束（跨夜）", "隔日結束（跨夜）"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = extra.pillButtonText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 54.dp),
                    ) {
                        Text(tr("Enabled", "启用该计划", "啟用該排程"), style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
            }
        }

        item {
            QuietiePillButton(
                text = tr("Save schedule", "保存定时计划", "儲存定時排程"),
                enabled = name.isNotBlank() && selectedDays.isNotEmpty(),
                onClick = {
                    val candidate = PreviewSchedule(
                        id = "sch_${System.currentTimeMillis()}",
                        name = name.trim(),
                        profileName = profileName,
                        days = selectedDays,
                        startTime = startTime,
                        endTime = endTime,
                        overnight = overnight,
                        enabled = enabled,
                    )
                    val conflict = existingSchedules.firstOrNull { ex ->
                        ex.enabled && enabled && ex.days.intersect(selectedDays).isNotEmpty()
                    }
                    if (conflict != null) {
                        onTriggerOverlap(candidate, conflict)
                    } else {
                        onSaveSchedule(candidate)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "sc02_save_schedule",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tr(
                    "Tap Starts/Ends to cycle times. Adding an overlapping schedule will let you choose which profile takes priority.",
                    "轻点「开始时间 / 结束时间」可快速切换时段；若计划时间重叠，保存时可选择优先模式。",
                    "輕點「開始時間 / 結束時間」可快速切換時段；若排程時間重疊，儲存時可選擇優先模式。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
