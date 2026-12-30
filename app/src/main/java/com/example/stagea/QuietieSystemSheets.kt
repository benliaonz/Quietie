package com.example.stagea

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionFlowSimulation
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
    language: QuietieLanguage = LocalQuietieLanguage.current,
) {
    val extra = LocalQuietieColors.current
    val scope = rememberCoroutineScope()
    val isHapticPicker = !showPreviewToggle && proImportLabel.isBlank()
    val isRingtonePicker = items === QuietiePreviewFixtures.ringtones
    fun trLocal(en: String, zhCn: String, zhTw: String = zhCn): String = language.tr(en, zhCn, zhTw)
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
                    previewWarningNote = QuietieLocalization.statusNote(res.note, language)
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
                        text = trLocal("Preview on selection", "选中时自动试听", "選中時自動試聽"),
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
            val fullList = listOf("System Default" to trLocal("Use Android default", "使用系统默认", "使用系統預設")) + extraImportedItems + items
            fullList.forEach { (name, desc) ->
                val isProItem = desc.contains("Pro", ignoreCase = true)
                val isLocked = isProItem && !hasProAccess
                val isSelected = selected.equals(name, ignoreCase = true)
                val isPlaying = playingItem == name
                val dupes = duplicateLookup(name)
                val displayName = when {
                    name.equals("System Default", ignoreCase = true) ->
                        QuietieLocalization.soundName(name, language)
                    isHapticPicker ->
                        QuietieLocalization.hapticName(name, language)
                    else ->
                        QuietieLocalization.soundName(name, language)
                }
                val displayDesc = when {
                    name.equals("System Default", ignoreCase = true) -> desc
                    isHapticPicker -> QuietieLocalization.hapticDescription(name, desc, language)
                    else -> QuietieLocalization.soundDescription(name, isRingtone = isRingtonePicker, fallbackEn = desc, lang = language)
                }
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
                                    contentDescription = if (isPlaying) {
                                        trLocal("Stop preview $displayName", "停止试听 $displayName", "停止試聽 $displayName")
                                    } else {
                                        trLocal("Play preview $displayName", "试听 $displayName", "試聽 $displayName")
                                    },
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
                                    text = displayName,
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
                                    trLocal("Playing preview...", "正在试听...", "正在試聽...")
                                } else {
                                    displayDesc
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPlaying) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isSelected && !isLocked) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = trLocal("Selected", "已选", "已選"),
                                tint = extra.primaryButtonBg,
                            )
                        } else if (isLocked) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = trLocal("Pro locked", "需解锁 Pro", "需解鎖 Pro"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (isSelected && dupes.isNotEmpty()) {
                        Text(
                            text = trLocal(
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
                    value = if (hasProAccess) trLocal("Choose file ›", "选择音频 ›", "選擇音訊 ›") else "Pro ›",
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
                text = trLocal("Done", "完成", "完成"),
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
            Text(tr("Schedules overlap", "定时计划时间重叠", "排程時間重疊"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "$existingName and $candidateName overlap ($window). Choose which profile should apply during the overlap.",
                    "「$existingName」与「$candidateName」存在时间重叠（$window）。请选择重叠时段内优先启用的模式。",
                    "「$existingName」與「$candidateName」存在時間重疊（$window）。請選擇重疊時段內優先啟用的模式。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Use $existingName in overlap", "重叠时段优先使用 $existingName", "重疊時段優先使用 $existingName"),
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Use $candidateName in overlap", "重叠时段优先使用 $candidateName", "重疊時段優先使用 $candidateName"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Change times", "调整时间", "調整時間"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
            Text(tr("Recognise notifications.", "识别应用通知", "識別應用通知"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            listOf(
                tr("On-device processing", "完全在本机处理", "完全在本機處理"),
                tr("No message text stored", "绝不保存消息正文", "絕不儲存訊息正文"),
                tr("Nothing uploaded", "绝不上传任何数据", "絕不上傳任何資料"),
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
                text = tr(
                    "Android may expose notification content. Quietie minimises access.",
                    "系统可能会开放通知内容权限，Quietie 仅读取最小范围的应用来源信息。",
                    "系統可能會開放通知內容權限，Quietie 僅讀取最小範圍的應用來源資訊。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Open Android settings", "前往系统设置", "前往系統設定"),
                onClick = {
                    onOpenSettings()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Not now", "暂不开启", "暫不開啟"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
            Text(tr("Better suggestions", "更贴心的应用推荐", "更貼心的應用推薦"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Optional: grant Usage access so Quietie can highlight apps you recently used. Everything stays strictly on your phone.",
                    "可选：开启「使用情况访问权限」后，Quietie 会优先推荐你近期常用的应用。所有数据严格保留在本机。",
                    "可選：開啟「使用情況存取權限」後，Quietie 會優先推薦你近期常用的應用。所有資料嚴格保留在本機。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            QuietieCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("Usage access", "使用情况访问权限", "使用情況存取權限"), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (isGranted) {
                            tr("Granted", "已开启", "已開啟")
                        } else {
                            tr("Not granted · Optional", "未开启 · 可选", "未開啟 · 可選")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalQuietieColors.current.primaryButtonBg,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Open Android settings", "前往系统设置", "前往系統設定"),
                onClick = {
                    onOpenSettings()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Not now", "暂不开启", "暫不開啟"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
        tr("1. Touch and hold an empty space on your home screen.", "1. 长按手机桌面的空白处。", "1. 長按手機桌面的空白處。"),
        tr("2. Tap Widgets.", "2. 轻点「小组件 / 卡片」。", "2. 輕點「小工具 / 卡片」。"),
        tr("3. Find Quietie.", "3. 在列表中找到 Quietie。", "3. 在清單中找到 Quietie。"),
        tr("4. Drag the 1×1 Quiet button onto your home screen.", "4. 将 1×1「安静按钮」拖放到桌面即可。", "4. 將 1×1「安靜按鈕」拖放到桌面即可。"),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text(tr("Add your quiet button", "添加桌面安静按钮", "新增桌面安靜按鈕"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Your launcher did not open the automatic widget prompt. You can add it in 4 quick steps:",
                    "当前桌面未弹出自动添加提示，只需 4 步即可手动添加：",
                    "目前桌面未彈出自動新增提示，只需 4 步即可手動新增：",
                ),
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
            QuietiePillButton(
                text = tr("Done", "完成", "完成"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
            Text(tr("Try Quietie Pro", "体验 Quietie Pro", "體驗 Quietie Pro"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "14 days full access · No card or automatic charge.",
                    "14 天完整体验 · 无需绑卡，不会自动扣费。",
                    "14 天完整體驗 · 無需綁卡，不會自動扣款。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            listOf(
                tr("Unlimited My Apps & My People", "不限数量添加「我的应用」与「重要联系人」", "不限數量新增「我的應用」與「重要聯絡人」"),
                tr("Custom profiles & automatic schedules", "自定义安静模式与自动定时计划", "自訂安靜模式與自動定時排程"),
                tr("All pastel & dark themes, full audio library & Pro widgets", "全部清甜/深色主题、完整音频库与 Pro 小组件", "全部清甜/深色主題、完整音訊庫與 Pro 小工具"),
            ).forEach { b ->
                Text("•  $b", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
            }
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(
                text = tr("Start 14-day trial", "开启 14 天免费试用", "開啟 14 天免費試用"),
                onClick = onStartTrial,
                modifier = Modifier.fillMaxWidth(),
                testTag = "bi01_start_trial",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Continue with Free", "继续使用免费版", "繼續使用免費版"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
    val lang = LocalQuietieLanguage.current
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
                tr("Unlimited apps & people (Free: 3 + 3)", "不限数量的应用与联系人（免费版各 3 个）", "不限數量的應用與聯絡人（免費版各 3 個）"),
                tr("Custom profiles & automatic schedules", "自定义安静模式与自动定时计划", "自訂安靜模式與自動定時排程"),
                tr("All 12 tones, 8 ringtones, 8 haptics & import", "全部 12 首通知音、8 首铃声、8 种震动与本地导入", "全部 12 首通知音、8 首鈴聲、8 種震動與本機匯入"),
                tr("All designer themes + 2×1 / 4×2 widgets", "全部精选主题配色 + 2×1 / 4×2 桌面小组件", "全部精選主題配色 + 2×1 / 4×2 桌面小工具"),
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
                text = if (isAuthorUnlocked) {
                    "${strings.unlockPro} (${tr("Author", "作者", "作者")})"
                } else {
                    strings.unlockPro
                },
                onClick = {
                    if (isAuthorUnlocked) {
                        onUnlockPreview()
                    } else {
                        purchaseNotice = lang.tr(
                            "In-app purchases aren't enabled in this build yet. All core Quietie features remain available offline.",
                            "当前版本暂未开启应用内购买，Quietie 的全部核心功能仍可离线免费使用。",
                            "目前版本暫未開啟應用程式內購買，Quietie 的全部核心功能仍可離線免費使用。",
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "bi02_unlock_pro",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Start 14-day trial", "开启 14 天免费试用", "開啟 14 天免費試用"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onOpenTrial,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onDismiss) { Text(strings.continueFree, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = {
                    if (isAuthorUnlocked) {
                        onUnlockPreview()
                    } else {
                        purchaseNotice = lang.tr(
                            "No purchases to restore in this offline build.",
                            "当前离线版本暂无可恢复的购买记录。",
                            "目前離線版本暫無可還原的購買紀錄。",
                        )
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
            Text(tr("Continue with Free", "继续使用免费版", "繼續使用免費版"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    "Your 14-day trial ended. Choose up to 3 active apps and 3 active people. Extra rules stay Saved, paused — never deleted.",
                    "14 天试用已结束。请选择最多 3 个启用应用与 3 位启用联系人；其余规则将保持「已保存·暂停」，绝不会删除。",
                    "14 天試用已結束。請選擇最多 3 個啟用應用與 3 位啟用聯絡人；其餘規則將保持「已儲存·暫停」，絕不會刪除。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr("My Apps (${keptApps.size} / 3 active)", "我的应用（已启用 ${keptApps.size} / 3）", "我的應用（已啟用 ${keptApps.size} / 3）"),
                style = MaterialTheme.typography.labelLarge,
                color = extra.primaryButtonBg,
            )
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
                        text = if (active) tr("Active ✓", "已启用 ✓", "已啟用 ✓") else tr("Saved, paused", "已保存·暂停", "已儲存·暫停"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr("My People (${keptPeople.size} / 3 active)", "重要联系人（已启用 ${keptPeople.size} / 3）", "重要聯絡人（已啟用 ${keptPeople.size} / 3）"),
                style = MaterialTheme.typography.labelLarge,
                color = extra.primaryButtonBg,
            )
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
                        text = if (active) tr("Active ✓", "已启用 ✓", "已啟用 ✓") else tr("Saved, paused", "已保存·暂停", "已儲存·暫停"),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Review and continue", "确认并继续", "確認並繼續"),
                onClick = { onConfirmSelection(keptApps, keptPeople) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "bi03_review_continue",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Unlock Pro", "解锁 Pro", "解鎖 Pro"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onUnlockPro,
                modifier = Modifier.fillMaxWidth(),
            )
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
    val context = LocalContext.current
    val privacyPolicyUrl = stringResource(R.string.privacy_policy_url).trim()
    val supportEmail = stringResource(R.string.support_email).trim()
    val hasValidPrivacyUrl = privacyPolicyUrl.startsWith("https://")
    val hasSupportEmail = supportEmail.contains("@") && !supportEmail.contains(" ")

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text(
                text = if (isPrivacy) tr("Privacy", "隐私说明", "隱私說明") else tr("Help & support", "帮助与支持", "說明與支援"),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isPrivacy) {
                    tr(
                        "Quietie is 100% local-first and offline in this build. Zero accounts, zero cloud sync, zero analytics uploads, zero network permissions, and zero message text stored.",
                        "Quietie 当前版本坚持 100% 本地优先与纯离线运行：无需账号、无云端同步、无埋点上传、无网络权限，绝不存储任何消息正文。",
                        "Quietie 目前版本堅持 100% 本機優先與純離線運作：無需帳號、無雲端同步、無分析上傳、無網路權限，絕不儲存任何訊息正文。",
                    )
                } else {
                    tr(
                        "Need help with Android DND, OEM battery settings, or widgets? Use Health Check to inspect live permission status, or Restore original settings before uninstalling.",
                        "如果在使用系统勿扰、厂商后台省电或桌面小组件时遇到问题，可前往「权限与诊断」查看实时状态，或在卸载前通过「恢复原始设置」安全还原。",
                        "如果在使用系統勿擾、廠商背景省電或桌面小工具時遇到問題，可前往「權限與診斷」查看即時狀態，或在解除安裝前透過「還原原始設定」安全還原。",
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isPrivacy && hasValidPrivacyUrl) {
                Spacer(modifier = Modifier.height(14.dp))
                QuietiePillButton(
                    text = tr("Open Privacy Policy", "打开隐私政策网页", "開啟隱私權政策網頁"),
                    style = QuietieButtonStyle.OUTLINED,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyPolicyUrl)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "privacy_policy_link_button",
                )
            }
            if (!isPrivacy && hasSupportEmail) {
                Spacer(modifier = Modifier.height(14.dp))
                QuietiePillButton(
                    text = tr("Contact support", "联系支持邮箱", "聯絡支援信箱"),
                    style = QuietieButtonStyle.OUTLINED,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$supportEmail")).apply {
                                    putExtra(Intent.EXTRA_SUBJECT, "Quietie Support")
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "support_email_button",
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(
                text = tr("Done", "完成", "完成"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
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
    val lang = LocalQuietieLanguage.current
    var pinInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (onVerifyPin(pinInput)) {
            errorMessage = null
            onSuccess()
        } else {
            errorMessage = lang.tr("Invalid unique code.", "验证代码无效。", "驗證代碼無效。")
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
                Text(tr("Author Testing Access", "作者测试入口", "作者測試入口"), style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Enter your unique author code to switch between Free (non-paid), 14-day Trial, and Pro (paid) states.",
                    "输入专属作者代码，即可在免费版、14 天试用与 Pro 已解锁状态之间即时切换。",
                    "輸入專屬作者代碼，即可在免費版、14 天試用與 Pro 已解鎖狀態之間即時切換。",
                ),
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
                label = { Text(tr("Unique code", "专属代码", "專屬代碼")) },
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
                text = tr("Unlock testing panel", "解锁测试面板", "解鎖測試面板"),
                onClick = { submit() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "author_pin_submit",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Cancel", "取消", "取消"),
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
    permissionSimulation: PermissionFlowSimulation = PermissionFlowSimulation.Inactive,
    onApplyPermissionSimulation: (PermissionFlowSimulation) -> Unit = {},
    onResetPermissionSimulation: () -> Unit = {},
    onSimulateExitAndResume: (OnboardingStage) -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    val options = listOf(
        Triple(
            EntitlementPreviewMode.FREE,
            tr("Free (Non-Paid)", "免费版（未付费）", "免費版（未付費）"),
            tr(
                "3 active apps + 3 active people cap; extras Saved, paused; Pro themes, tones & schedules locked.",
                "最多启用 3 个应用与 3 位联系人，其余规则保持「已保存·暂停」；Pro 主题、音效与定时计划已锁定。",
                "最多啟用 3 個應用與 3 位聯絡人，其餘規則保持「已儲存·暫停」；Pro 主題、音效與定時排程已鎖定。",
            ),
        ),
        Triple(
            EntitlementPreviewMode.TRIAL_ACTIVE,
            tr("14-Day Trial", "14 天免费试用", "14 天免費試用"),
            tr(
                "Full Pro access active for 14 days with countdown banner.",
                "完整 Pro 权益生效 14 天，顶部显示试用倒计时提示。",
                "完整 Pro 權益生效 14 天，頂部顯示試用倒數提示。",
            ),
        ),
        Triple(
            EntitlementPreviewMode.TRIAL_EXPIRED,
            tr("Trial Expired", "试用已到期", "試用已到期"),
            tr(
                "Triggers Trial Expiry sheet to choose 3 apps + 3 people to keep active.",
                "触发试用到期选择面板，挑选保留启用的 3 个应用与 3 位联系人。",
                "觸發試用到期選擇面板，挑選保留啟用的 3 個應用與 3 位聯絡人。",
            ),
        ),
        Triple(
            EntitlementPreviewMode.PRO_OWNED,
            tr("Pro (Paid Lifetime)", "Pro（永久解锁）", "Pro（永久解鎖）"),
            tr(
                "Unlimited apps & people, all themes, ringtones, local audio import & schedules unlocked.",
                "不限数量应用与联系人，解锁全部主题、铃声、本地音频导入与定时计划。",
                "不限數量應用與聯絡人，解鎖全部主題、鈴聲、本機音訊匯入與定時排程。",
            ),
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
            Text(tr("Author Paid / Free Tester", "作者权益状态切换器", "作者權益狀態切換器"), style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    "Active rules: $activeAppsCount apps · $activePeopleCount people. Debug-only testing panel.",
                    "当前生效规则：$activeAppsCount 个应用 · $activePeopleCount 位联系人（仅调试版可用）。",
                    "目前生效規則：$activeAppsCount 個應用 · $activePeopleCount 位聯絡人（僅偵錯版可用）。",
                ),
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
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tr("Permission Flow Simulator (Debug Only)", "权限与引导流程模拟器（仅调试版）", "權限與引導流程模擬器（僅偵錯版）"),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    "In-memory only. Never bypasses real checks in release builds.",
                    "仅内存生效，不会在正式版中绕过任何真实权限验证。",
                    "僅記憶體生效，不會在正式版中繞過任何真實權限驗證。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (permissionSimulation.active) {
                Spacer(modifier = Modifier.height(10.dp))
                SimulationActiveBanner(
                    label = permissionSimulation.activeScenarioLabel,
                    onReset = onResetPermissionSimulation,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            val simScenarios = listOf(
                Triple("sim_direct", tr("Direct toggle page", "直达开关页", "直達開關頁"), PermissionFlowSimulation.directTogglePage()),
                Triple("sim_list", tr("App list only", "仅应用列表", "僅應用清單"), PermissionFlowSimulation.appListOnly()),
                Triple("sim_launch_fail", tr("Settings launch failed", "设置页打开失败", "設定頁開啟失敗"), PermissionFlowSimulation.settingsLaunchFailure()),
                Triple("sim_first_deny", tr("First denial (1x)", "首次拒绝", "首次拒絕"), PermissionFlowSimulation.firstDenial()),
                Triple("sim_repeat_fail", tr("Repeated failures (3x)", "连续失败（3次）", "連續失敗（3次）"), PermissionFlowSimulation.repeatedFailures()),
                Triple("sim_sync_delay", tr("Delayed OS sync", "系统状态同步延迟", "系統狀態同步延遲"), PermissionFlowSimulation.delayedOsSync()),
                Triple("sim_disconnected", tr("Listener disconnected", "监听服务断开", "監聽服務斷線"), PermissionFlowSimulation.serviceDisconnected()),
                Triple("sim_revoked", tr("Permission revoked", "权限被外部撤销", "權限被外部撤銷"), PermissionFlowSimulation.permissionRevoked()),
                Triple("sim_no_call", tr("No Call Screening device", "无通话筛选设备", "無通話篩選裝置"), PermissionFlowSimulation.noCallScreeningDevice()),
            )
            simScenarios.forEach { (tag, label, sim) ->
                val isSelected = permissionSimulation.active && permissionSimulation.activeScenarioLabel == sim.activeScenarioLabel
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = { onApplyPermissionSimulation(sim) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("author_$tag"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = if (isSelected) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurface,
                        )
                        QuietieCheckbox(checked = isSelected)
                    }
                }
            }
            QuietiePillButton(
                text = tr("Simulate mid-setup exit & resume (DND)", "模拟中途退出并恢复（勿扰步骤）", "模擬中途退出並恢復（勿擾步驟）"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = {
                    onSimulateExitAndResume(OnboardingStage.ENABLE_CORE_DND)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "author_sim_resume_dnd",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Reset to real device state", "恢复真实设备状态", "還原真實裝置狀態"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onResetPermissionSimulation,
                modifier = Modifier.fillMaxWidth(),
                testTag = "author_sim_reset",
            )
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(12.dp))
            QuietiePillButton(
                text = tr("Lock Author Mode", "锁定作者模式", "鎖定作者模式"),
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
                text = tr("Done", "完成", "完成"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
