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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.poc.platform.PlaybackPreviewResult
import com.example.ui.theme.LocalQuietieColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * AU-01 / AU-02 / HP-01 (p.11) — Contextual Audio & Haptic Pickers
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioHapticPickerSheet(
    title: String,
    items: List<Pair<String, String>>,
    initialSelection: String,
    proImportLabel: String,
    duplicateLookup: (String) -> List<String> = { emptyList() },
    showPreviewToggle: Boolean = true,
    extraImportedItems: List<Pair<String, String>> = emptyList(),
    onPreviewItem: (String) -> Unit = {},
    onImportCustomAudio: (() -> Unit)? = null,
    onSelectDone: (String) -> Unit,
    onDismiss: () -> Unit,
    hasProAccess: Boolean = true,
    onRequirePro: () -> Unit = {},
    onPreviewAsync: ((String, (PlaybackPreviewResult) -> Unit) -> Unit)? = null,
    onStopPreview: () -> Unit = {},
    language: QuietieLanguage = QuietieLanguage.EN,
) {
    val extra = LocalQuietieColors.current
    val scope = rememberCoroutineScope()
    val isZhCn = language == QuietieLanguage.ZH_CN
    val isZhTw = language == QuietieLanguage.ZH_TW
    fun tr(en: String, zhCn: String, zhTw: String): String = when {
        isZhCn -> zhCn
        isZhTw -> zhTw
        else -> en
    }
    var selected by remember { mutableStateOf(initialSelection) }
    var previewOnSelect by remember { mutableStateOf(true) }
    var playingItem by remember { mutableStateOf<String?>(null) }
    var previewWarningNote by remember { mutableStateOf<String?>(null) }
    var resetJob by remember { mutableStateOf<Job?>(null) }

    fun stopCurrentPreview() {
        resetJob?.cancel()
        resetJob = null
        playingItem = null
        onStopPreview()
    }

    fun playItem(name: String) {
        resetJob?.cancel()
        playingItem = name
        previewWarningNote = null
        if (onPreviewAsync != null) {
            onPreviewAsync(name) { res ->
                if (!res.started) {
                    playingItem = null
                    previewWarningNote = res.note
                } else {
                    previewWarningNote = null
                    resetJob?.cancel()
                    resetJob = scope.launch {
                        delay(res.durationMs.coerceIn(600L, 6500L))
                        if (playingItem == name) {
                            playingItem = null
                        }
                    }
                }
            }
        } else {
            onPreviewItem(name)
            resetJob = scope.launch {
                delay(1800L)
                if (playingItem == name) {
                    playingItem = null
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            resetJob?.cancel()
            onStopPreview()
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            stopCurrentPreview()
            onDismiss()
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (showPreviewToggle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(
                        text = tr("Preview on selection", "选中时自动试听", "選中時自動試聽"),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = previewOnSelect, onCheckedChange = { previewOnSelect = it })
                }
            }
            if (previewWarningNote != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extra.warningBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .testTag("audio_picker_volume_hint"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VolumeOff,
                            contentDescription = null,
                            tint = extra.warningText,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = previewWarningNote ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.warningText,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            val fullList = listOf("System Default" to tr("Use Android default", "使用系统默认", "使用系統預設")) + extraImportedItems + items
            fullList.forEach { (name, desc) ->
                val isProItem = desc.contains("Pro", ignoreCase = true)
                val isLocked = isProItem && !hasProAccess
                val isSelected = selected.equals(name, ignoreCase = true)
                val isPlaying = playingItem == name
                val dupes = duplicateLookup(name)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isLocked) {
                                playItem(name)
                                onRequirePro()
                            } else {
                                selected = name
                                if (previewOnSelect || !showPreviewToggle) {
                                    playItem(name)
                                }
                            }
                        }
                        .padding(vertical = 8.dp)
                        .testTag("audio_picker_row_${name.lowercase().replace(" ", "_")}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        IconButton(
                            onClick = {
                                if (isPlaying) {
                                    stopCurrentPreview()
                                } else {
                                    playItem(name)
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("audio_picker_play_${name.lowercase().replace(" ", "_")}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPlaying) extra.primaryButtonBg else extra.trackBg,
                                    ),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop preview $name" else "Play preview $name",
                                    tint = if (isPlaying) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isPlaying) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurface,
                                )
                                if (isLocked) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = extra.pebbleRingBg,
                                    ) {
                                        Text(
                                            text = "Pro",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extra.pebbleRingText,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isPlaying) {
                                    tr("Playing preview...", "正在试听...", "正在試聽...")
                                } else {
                                    desc
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPlaying) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isSelected && !isLocked) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = extra.primaryButtonBg)
                        } else if (isLocked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Pro locked",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (isSelected && dupes.isNotEmpty()) {
                        Text(
                            text = tr(
                                "Also used by ${dupes.joinToString(", ")}.",
                                "同时用于：${dupes.joinToString("、")}",
                                "同時用於：${dupes.joinToString("、")}",
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.primaryButtonBg,
                            modifier = Modifier.padding(start = 54.dp, top = 4.dp),
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
            if (onImportCustomAudio != null) {
                RuleSheetRow(
                    label = proImportLabel,
                    value = if (hasProAccess) tr("Choose file ›", "选择音频 ›", "選擇音訊 ›") else "Pro ›",
                    onClick = {
                        if (!hasProAccess) {
                            stopCurrentPreview()
                            onRequirePro()
                        } else {
                            onImportCustomAudio.invoke()
                        }
                    },
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = tr("Done", "完成", "完成"),
                onClick = {
                    stopCurrentPreview()
                    onSelectDone(selected)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "audio_picker_done_button",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * SC-03 (p.10) — Schedule Overlap Resolution Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleOverlapSheet(
    candidateName: String,
    existingName: String,
    window: String,
    onResolve: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Schedules overlap", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$existingName and $candidateName overlap ($window). Choose which profile should apply during the overlap.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(text = "Use $existingName in overlap", onClick = onResolve, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Use $candidateName in overlap",
                style = QuietieButtonStyle.SECONDARY,
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Change times", style = QuietieButtonStyle.OUTLINED, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * PER-01 (p.3) — Notification Access Rationale & 3 Local Privacy Trust Cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationAccessSheet(
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = extra.warningText, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text("Recognise notifications.", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            listOf(
                "On-device processing",
                "No message text stored",
                "Nothing uploaded",
            ).forEach { trust ->
                QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = extra.primaryButtonBg, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(trust, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Text(
                text = "Android may expose notification content. Quietie minimises access.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = "Open Android settings",
                onClick = {
                    onOpenSettings()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Not now", style = QuietieButtonStyle.OUTLINED, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * EX-01 (p.21) — Optional Usage Access Rationale ("Better suggestions")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageAccessSheet(
    isGranted: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Better suggestions", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Optional: grant Usage access so Quietie can highlight apps you recently used. Everything stays strictly on your phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            QuietieCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Usage access", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (isGranted) "Granted" else "Not granted · Optional",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalQuietieColors.current.primaryButtonBg,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = "Open Android settings",
                onClick = {
                    onOpenSettings()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Not now", style = QuietieButtonStyle.OUTLINED, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * EX-02 (p.21) — Manual Widget Placement Fallback ("Add your quiet button")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetManualFallbackSheet(onDismiss: () -> Unit) {
    val steps = listOf(
        "1. Touch and hold an empty space on your home screen.",
        "2. Tap Widgets.",
        "3. Find Quietie.",
        "4. Drag the 1×1 Quiet button onto your home screen.",
    )
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Add your quiet button", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your launcher did not open the automatic widget prompt. You can add it in 4 quick steps:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            steps.forEach { s ->
                QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Text(s, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(text = "Done", style = QuietieButtonStyle.SECONDARY, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BI-01 (p.16) — 14-Day Free Trial Intro Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrialIntroSheet(
    onStartTrial: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Try Quietie Pro", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "14 days full access · No card or automatic charge.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            listOf(
                "Unlimited My Apps & My People",
                "Custom profiles & automatic schedules",
                "Soft UI & Midnight themes, full audio library & Pro widgets",
            ).forEach { b ->
                Text("•  $b", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
            }
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(text = "Start 14-day trial", onClick = onStartTrial, modifier = Modifier.fillMaxWidth(), testTag = "bi01_start_trial")
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Continue with Free", style = QuietieButtonStyle.OUTLINED, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BI-02 (p.16) — Quietie Pro One-Time Purchase Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuietieProSheet(
    strings: QuietieStrings,
    onUnlockPreview: () -> Unit,
    onOpenTrial: () -> Unit,
    onDismiss: () -> Unit,
    isAuthorTestingAvailable: Boolean = false,
    isAuthorUnlocked: Boolean = false,
    onTriggerAuthorGate: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    var logoTapCount by remember { mutableIntStateOf(0) }
    var purchaseNotice by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(extra.switchActiveFill)
                    .clickable(enabled = isAuthorTestingAvailable) {
                        logoTapCount += 1
                        if (logoTapCount >= 7) {
                            logoTapCount = 0
                            onTriggerAuthorGate()
                        }
                    }
                    .testTag("pro_sheet_logo"),
            ) {
                QuietieLogoMark(size = 44.dp, tint = extra.primaryButtonBg)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(strings.makeQuietYours, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(10.dp))
            listOf(
                "Unlimited apps & people (Free: 3 + 3)",
                "Custom profiles & automatic schedules",
                "All 12 tones, 8 ringtones, 8 haptics & import",
                "Soft UI & Midnight themes + 2×1 / 4×2 widgets",
            ).forEach { b ->
                Text("•  $b", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("$4.99", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium))
            Text(strings.onePayment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (purchaseNotice != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = purchaseNotice ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.primaryButtonBg,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = if (isAuthorUnlocked) "${strings.unlockPro} (Author)" else strings.unlockPro,
                onClick = {
                    if (isAuthorUnlocked) {
                        onUnlockPreview()
                    } else {
                        purchaseNotice = "Google Play Billing unlocks Pro in store builds. Use Author Code in Settings to test Paid/Free."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "bi02_unlock_pro",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Start 14-day trial", style = QuietieButtonStyle.SECONDARY, onClick = onOpenTrial, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onDismiss) { Text(strings.continueFree, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = {
                    if (isAuthorUnlocked) {
                        onUnlockPreview()
                    } else {
                        purchaseNotice = "No Google Play purchase found on this test build."
                    }
                }) { Text(strings.restorePurchase, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * BI-03 (p.16) — Trial Expiry: Choose 3 Apps & 3 People to Keep Active ("Saved, paused")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrialExpirySheet(
    apps: List<PreviewAppRule>,
    people: List<PreviewPersonRule>,
    onConfirmSelection: (Set<String>, Set<String>) -> Unit,
    onUnlockPro: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var keptApps by remember { mutableStateOf(apps.take(3).map { it.id }.toSet()) }
    var keptPeople by remember { mutableStateOf(people.take(3).map { it.id }.toSet()) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Continue with Free", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Your 14-day trial ended. Choose up to 3 active apps and 3 active people. Extra rules stay Saved, paused — never deleted.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("My Apps (${keptApps.size} / 3 active)", style = MaterialTheme.typography.labelLarge, color = extra.primaryButtonBg)
            apps.forEach { app ->
                val active = app.id in keptApps
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            keptApps = if (active) keptApps - app.id
                            else if (keptApps.size < 3) keptApps + app.id else keptApps
                        },
                ) {
                    Text(app.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (active) "Active ✓" else "Saved, paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text("My People (${keptPeople.size} / 3 active)", style = MaterialTheme.typography.labelLarge, color = extra.primaryButtonBg)
            people.forEach { person ->
                val active = person.id in keptPeople
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            keptPeople = if (active) keptPeople - person.id
                            else if (keptPeople.size < 3) keptPeople + person.id else keptPeople
                        },
                ) {
                    Text(person.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (active) "Active ✓" else "Saved, paused",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = "Review and continue",
                onClick = { onConfirmSelection(keptApps, keptPeople) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "bi03_review_continue",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Unlock Pro", style = QuietieButtonStyle.SECONDARY, onClick = onUnlockPro, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * ST-01 -> Privacy / Help & Support Sheets
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyHelpSheet(
    isPrivacy: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text(if (isPrivacy) "Privacy" else "Help & support", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isPrivacy) {
                    "Quietie is 100% local-first. Zero accounts, zero cloud sync, zero analytics uploads, and zero message text stored. Only Google Play Billing connects to the Play Store for optional Pro unlock."
                } else {
                    "Need help with Android DND, OEM battery settings, or widgets? Use Health Check to inspect live permission status, or Restore original settings before uninstalling."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(text = "Done", style = QuietieButtonStyle.SECONDARY, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Author Access PIN Gate (Debug Builds Only) — Salted SHA-256 verification without storing plaintext PIN.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorPinGateSheet(
    onVerifyPin: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (onVerifyPin(pinInput)) {
            errorMessage = null
            onSuccess()
        } else {
            errorMessage = "Invalid unique code."
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = extra.primaryButtonBg,
                    modifier = Modifier.size(22.dp),
                )
                Text("Author Testing Access", style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enter your unique author code to switch between Free (non-paid), 14-day Trial, and Pro (paid) states.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = { next ->
                    if (next.length <= 12 && next.all { it.isDigit() }) {
                        pinInput = next
                        errorMessage = null
                    }
                },
                label = { Text("Unique code") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                isError = errorMessage != null,
                supportingText = if (errorMessage != null) {
                    { Text(errorMessage ?: "", color = MaterialTheme.colorScheme.error) }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_pin_input"),
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = "Unlock testing panel",
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "author_pin_submit",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Cancel",
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Author Paid vs Non-Paid Testing Panel — allows instant switching across Free, Trial, Trial Expired, and Pro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorTestingPanelSheet(
    currentMode: EntitlementPreviewMode,
    activeAppsCount: Int,
    activePeopleCount: Int,
    onSelectFree: () -> Unit,
    onSelectTrial: () -> Unit,
    onSelectTrialExpired: () -> Unit,
    onSelectPro: () -> Unit,
    onLockAuthorMode: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val options = listOf(
        Triple(
            EntitlementPreviewMode.FREE,
            "Free (Non-Paid)",
            "3 active apps + 3 active people cap; extras Saved, paused; Pro themes, tones & schedules locked.",
        ),
        Triple(
            EntitlementPreviewMode.TRIAL_ACTIVE,
            "14-Day Trial",
            "Full Pro access active for 14 days with countdown banner.",
        ),
        Triple(
            EntitlementPreviewMode.TRIAL_EXPIRED,
            "Trial Expired",
            "Triggers Trial Expiry sheet to choose 3 apps + 3 people to keep active.",
        ),
        Triple(
            EntitlementPreviewMode.PRO_OWNED,
            "Pro (Paid Lifetime)",
            "Unlimited apps & people, all themes, ringtones, local audio import & schedules unlocked.",
        ),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text("Author Paid / Free Tester", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Active rules: $activeAppsCount apps · $activePeopleCount people. Debug-only testing panel.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            options.forEach { (mode, title, desc) ->
                val selected = currentMode == mode
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = {
                        when (mode) {
                            EntitlementPreviewMode.FREE -> onSelectFree()
                            EntitlementPreviewMode.TRIAL_ACTIVE -> onSelectTrial()
                            EntitlementPreviewMode.TRIAL_EXPIRED -> onSelectTrialExpired()
                            EntitlementPreviewMode.PRO_OWNED -> onSelectPro()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .testTag("author_mode_${mode.name.lowercase()}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        QuietieCheckbox(checked = selected)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Lock Author Mode",
                style = QuietieButtonStyle.OUTLINED,
                onClick = {
                    onLockAuthorMode()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "author_lock_button",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Done",
                style = QuietieButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
