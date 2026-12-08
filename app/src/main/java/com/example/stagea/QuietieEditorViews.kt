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
    val dndRecord = permissionGateReport?.record(ManagedPermission.DND_CORE)
    val listenerRecord = permissionGateReport?.record(ManagedPermission.NOTIFICATION_LISTENER)
    val callRecord = permissionGateReport?.record(ManagedPermission.CALL_SCREENING)
    val usageRecord = permissionGateReport?.record(ManagedPermission.USAGE_ACCESS)

    val dndReady = dndRecord?.state == PermissionState.READY || (dndRecord == null && envSnapshot?.dndGranted == true)
    val dndGranted = envSnapshot?.dndGranted == true
    val listenerDisconnected = permissionGateReport?.listenerGrantedButDisconnected == true
    val oemSpec = remember(oemFamily, listenerDisconnected) {
        DeviceCompatibilityAdvisor.guidanceFor(
            permission = ManagedPermission.DND_CORE,
            oemFamily = oemFamily,
            showBackgroundTip = listenerDisconnected,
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
                                text = readiness.badgeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = if (readiness == FeatureReadiness.READY) extra.pebbleRingText else extra.attentionBannerTitle,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Text(
                        text = dndRecord?.summary ?: if (dndGranted) {
                            "Do Not Disturb access is enabled. Run a safe check to confirm Quietie's rule."
                        } else {
                            "Quietie needs Do Not Disturb access before Quiet mode can silence distractions."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    dndRecord?.let { LayeredVerificationPills(layers = it.layers) }

                    if (functionalCheckResult != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (functionalCheckResult.passed) extra.pebbleRingBg else extra.warningBg,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = functionalCheckResult.detail,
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
                        label = "Do Not Disturb · Tier 1 Core",
                        trailing = "${dndRecord?.state?.displayLabel ?: if (dndGranted) "Ready" else "Not granted"} ›",
                        onClick = if (dndRecord?.state == PermissionState.RESTRICTED) onRepairDndRule else onOpenDndSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = "Notification access · Tier 2 Optional",
                        trailing = "${if (listenerDisconnected) "Disconnected" else listenerRecord?.state?.displayLabel ?: "Optional"} ›",
                        onClick = onOpenNotificationRationale,
                    )
                    if (listenerDisconnected) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        ) {
                            QuietiePillButton(
                                text = "Reconnect listener",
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
                                text = "Test listener event",
                                style = QuietieButtonStyle.OUTLINED,
                                onClick = onRunListenerSelfTest,
                                modifier = Modifier.weight(1f),
                                testTag = "dg01_test_listener_event",
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = "Caller control · Tier 2 (Call Screening)",
                        trailing = "${callRecord?.state?.displayLabel ?: "Optional"} ›",
                        onClick = onRequestCallScreeningRole,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = "Usage access · Tier 3 Optional",
                        trailing = "${usageRecord?.state?.displayLabel ?: "Optional"} ›",
                        onClick = onOpenUsageAccess,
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
                text = "Tools",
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
                        label = "Test sound & vibration",
                        trailing = if (showInlineTest) "Hide" else "Open ›",
                        onClick = { showInlineTest = !showInlineTest },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = "Recent activity",
                        trailing = "Open ›",
                        onClick = onOpenRecentActivity,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow(
                        label = "Restore original settings",
                        trailing = "Open ›",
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
                                testResultNote = onPlaySoundTest()
                            },
                            onPlayVibration = {
                                vibrationTested = true
                                testResultNote = onPlayHapticTest(currentPattern)
                            },
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Haptic: ${currentPattern.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QuietiePillButton(
                                    text = "Next pattern",
                                    style = QuietieButtonStyle.SECONDARY,
                                    onClick = { selectedHapticIdx = (selectedHapticIdx + 1) % patterns.size },
                                )
                                QuietiePillButton(
                                    text = "Stop",
                                    style = QuietieButtonStyle.OUTLINED,
                                    onClick = {
                                        onStopAudioHaptics()
                                        testResultNote = "Stopped active preview."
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
                    label = "Device capabilities & diagnostics",
                    trailing = if (showAdvancedDetails) "Hide" else "Show ›",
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
                                text = "${envSnapshot.manufacturer} ${envSnapshot.model} · Android API ${envSnapshot.sdkInt} · Ringer: ${envSnapshot.hardwareAudioHaptics.ringerModeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!liveStatusNote.isNullOrBlank()) {
                                Text(
                                    text = liveStatusNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            items(capabilities, key = { it.id }) { cap ->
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
                                text = cap.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                                Text(
                                    text = cap.status.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = cap.summary,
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
private fun DiagCardRow(label: String, trailing: String, onClick: () -> Unit) {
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
private fun DiagRow(label: String, trailing: String, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .clickable(onClick = onClick),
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
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "Recent activity", onBack = onBack) }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Local P1 metadata only · Stored on-device in Room, excluded from cloud backup · Zero message text stored. Applied is not proof of audible outcome.",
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
                        text = "No recent activity recorded yet. Toggle Quiet mode or test alerts to record local P1 metadata.",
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
                            Text(rec.summary, style = MaterialTheme.typography.bodyMedium)
                            Text(rec.time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = rec.status,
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
                text = "Clear activity",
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
    var restoredClicked by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "Restore settings", onBack = onBack) }

        item {
            Text(
                text = "Review what Quietie owns and will revert. External changes made outside Quietie are always left untouched.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (restorePlan.isNotEmpty()) {
            items(restorePlan, key = { it.snapshot.id }) { item ->
                QuietieCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(item.snapshot.displayLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(item.decision.label, style = MaterialTheme.typography.labelSmall, color = extra.primaryButtonBg)
                        }
                        Text(item.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiagCardRow("Quietie AutomaticZenRule", "Remove only if owned", onClick = {})
                    DiagCardRow("Contact ringtones", "Revert Quietie changes only", onClick = {})
                    DiagCardRow("External changes", "Leave untouched", onClick = {})
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Android does not run app code on uninstall. Use this screen to restore your original settings before uninstalling Quietie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.warningText,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        if (restoredClicked || !restoreResultNote.isNullOrBlank()) {
            item {
                Text(
                    text = restoreResultNote ?: "Restored Quietie-owned settings and returned to Normal.",
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.primaryButtonBg,
                )
            }
        }

        item {
            QuietiePillButton(
                text = "Restore original settings",
                onClick = {
                    restoredClicked = true
                    onConfirmRestore()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "st03_restore_confirm",
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(
                text = "Cancel",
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
    onOpenOtherRules: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var name by remember { mutableStateOf("Meeting") }
    var startFrom by remember { mutableStateOf("Quiet") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "Create profile", onBack = onBack) }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("pr02_name_input"),
            )
        }

        item {
            Text("Start from", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Quiet", "Blank profile").forEach { option ->
                    val selected = startFrom == option
                    Surface(
                        onClick = { startFrom = option },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) extra.pillButtonBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                            Text(option, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    DiagRow("My Apps", "$appsCount rules ›", onClick = {})
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow("My People", "$peopleCount rules ›", onClick = {})
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow("Other apps & callers", "Configure ›", onClick = onOpenOtherRules)
                }
            }
        }

        item {
            QuietiePillButton(
                text = "Save profile",
                enabled = name.isNotBlank(),
                onClick = { onSaveProfile(name.trim(), startFrom) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "pr02_save_profile",
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(
                text = "Cancel",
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
    var name by remember { mutableStateOf(if (existingSchedules.isEmpty()) "Bedtime" else "Late Meeting") }
    var profileName by remember { mutableStateOf(profiles.firstOrNull { !it.isReadOnly }?.name ?: "Quiet") }
    var selectedDays by remember { mutableStateOf(setOf(0, 1, 2, 3, 4)) }
    var startTime by remember { mutableStateOf(if (existingSchedules.isEmpty()) "22:00" else "23:00") }
    var endTime by remember { mutableStateOf(if (existingSchedules.isEmpty()) "07:00" else "01:00") }
    var enabled by remember { mutableStateOf(true) }

    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    val overnight = startTime > endTime

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "New schedule", onBack = onBack) }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("sc02_name_input"),
            )
        }

        item {
            Text("Repeat", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    DiagRow("Profile", "$profileName ›", onClick = {
                        val editable = profiles.filterNot { it.isReadOnly }
                        val idx = editable.indexOfFirst { it.name == profileName }
                        if (editable.isNotEmpty()) profileName = editable[(idx + 1) % editable.size].name
                    })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow("Starts", startTime, onClick = {
                        startTime = if (startTime == "22:00") "23:00" else if (startTime == "23:00") "09:00" else "22:00"
                    })
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    DiagRow("Ends", endTime, onClick = {
                        endTime = if (endTime == "07:00") "01:00" else if (endTime == "01:00") "17:00" else "07:00"
                    })
                    if (overnight) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extra.pillButtonBg,
                            modifier = Modifier.padding(bottom = 10.dp),
                        ) {
                            Text(
                                text = "Ends the following day",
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
                        Text("Enabled", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                }
            }
        }

        item {
            QuietiePillButton(
                text = "Save schedule",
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
                text = "Tap Starts/Ends to cycle times. Adding a second overlapping schedule previews SC-03 overlap resolution.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
