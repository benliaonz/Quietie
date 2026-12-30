package com.example.stagea

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.QuietieMonoFontFamily
import com.example.ui.theme.ceramicPuck

/**
 * APP-01 (p.6) — Add Apps Sheet (Suggested for you + Other installed apps + EX-01 link)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppsSheet(
    existingIds: Set<String>,
    onOpenUsageRationale: () -> Unit,
    onAddSelected: (List<PreviewAppRule>) -> Unit,
    onDismiss: () -> Unit,
    discoveredApps: List<PreviewAppRule> = emptyList(),
) {
    val extra = LocalQuietieColors.current
    var query by remember { mutableStateOf("") }
    var pickedIds by remember { mutableStateOf(setOf<String>()) }
    val sourceApps = if (discoveredApps.isNotEmpty()) discoveredApps else QuietiePreviewFixtures.suggestedAddApps
    val candidates = sourceApps.filter {
        it.id !in existingIds && (query.isBlank() || it.name.contains(query, ignoreCase = true))
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(tr("Add apps", "添加应用", "新增應用"), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr("Search installed apps", "搜索已安装应用", "搜尋已安裝應用")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    tr("Suggested for you", "为你推荐", "為你推薦"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onOpenUsageRationale) {
                    Text(
                        tr("Improve suggestions ›", "优化推荐 ›", "優化推薦 ›"),
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.primaryButtonBg,
                    )
                }
            }
            if (candidates.isEmpty()) {
                Text(
                    text = tr("No matching apps left to add.", "没有更多可添加的匹配应用。", "沒有更多可新增的符合應用。"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidates.forEach { app ->
                        val chosen = app.id in pickedIds
                        QuietieCard(
                            cornerRadius = 14.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            onClick = {
                                pickedIds = if (chosen) pickedIds - app.id else pickedIds + app.id
                            },
                            modifier = Modifier.fillMaxWidth(),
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
                                        Text(app.name, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            tr("Installed app", "已安装应用", "已安裝應用"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                QuietieCheckbox(checked = chosen)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = if (pickedIds.isEmpty()) {
                    tr("Done", "完成", "完成")
                } else {
                    tr("Add selected · ${pickedIds.size}", "添加所选 · ${pickedIds.size}", "新增所選 · ${pickedIds.size}")
                },
                onClick = {
                    if (pickedIds.isNotEmpty()) {
                        onAddSelected(candidates.filter { it.id in pickedIds })
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "app01_add_selected",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * APP-02 (p.6) — App Detail Sheet with 4 Stacked Radio Cards + AU-01 / HP-01 / CF-02 links
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailSheet(
    app: PreviewAppRule,
    duplicateSoundApps: List<String>,
    strings: QuietieStrings,
    onUpdateBehavior: (AlertBehavior) -> Unit,
    onOpenSoundPicker: () -> Unit,
    onOpenHapticPicker: () -> Unit,
    onPreviewBlocked: () -> Unit,
    onTogglePin: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAndroidChannelSettings: (() -> Unit)? = null,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    val options = listOf(
        Triple(AlertBehavior.RING, strings.behaviorRing, tr("Sound, optional vibration", "播放提示音，可选震动", "播放提示音，可選震動")),
        Triple(AlertBehavior.VIBRATE, strings.behaviorVibrate, tr("No sound", "仅震动，不响铃", "僅震動，不響鈴")),
        Triple(AlertBehavior.SILENT, strings.behaviorSilent, tr("Keep notification", "静默保留通知", "靜默保留通知")),
        Triple(AlertBehavior.DEFAULT, strings.systemDefault, tr("Do not override", "遵循系统默认设置", "遵循系統預設設定")),
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(app.name, style = MaterialTheme.typography.titleLarge)
            Text(tr("Alert behavior", "提醒方式", "提醒方式"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (mode, title, desc) ->
                    val selected = app.behavior == mode
                    QuietieCard(
                        cornerRadius = 14.dp,
                        containerColor = if (selected) extra.checkboxFill else MaterialTheme.colorScheme.surface,
                        borderStroke = if (selected) BorderStroke(1.dp, extra.primaryButtonBg.copy(alpha = 0.5f)) else null,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = { onUpdateBehavior(mode) },
                        modifier = Modifier.fillMaxWidth().testTag("app02_${mode.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            QuietieCheckbox(checked = selected)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onOpenSoundPicker,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(tr("Notification sound", "通知提示音", "通知提示音"), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${QuietieLocalization.soundName(app.soundName, lang)} ›",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (duplicateSoundApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tr(
                                    "Also used by ${duplicateSoundApps.joinToString(", ")}.",
                                    "同时用于：${duplicateSoundApps.joinToString("、")}",
                                    "同時用於：${duplicateSoundApps.joinToString("、")}",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.primaryButtonBg,
                            )
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onOpenHapticPicker,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Vibration", "震动模式", "震動模式"), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${QuietieLocalization.hapticName(app.hapticName, lang)} ›",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onOpenAndroidChannelSettings != null) {
                    QuietieCard(
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                        onClick = onOpenAndroidChannelSettings,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(tr("Android notification channels", "系统通知渠道设置", "系統通知頻道設定"), style = MaterialTheme.typography.bodyMedium)
                            Text(tr("System ›", "系统 ›", "系統 ›"), style = MaterialTheme.typography.bodySmall, color = extra.primaryButtonBg)
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onTogglePin,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (app.pinned) tr("Unpin from top", "取消置顶", "取消置頂") else tr("Pin to top", "置顶显示", "置頂顯示"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = onPreviewBlocked,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Android rule restriction info", "系统规则限制说明", "系統規則限制說明"), style = MaterialTheme.typography.bodyMedium)
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = {
                        onRemove()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            tr("Remove from ${strings.myApps}", "从「${strings.myApps}」移除", "從「${strings.myApps}」移除"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = extra.warningText,
                        )
                        Text("›", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tr(
                    "To avoid double sounds, adjust native channel sound in Android notification channels. Quietie never cancels or reposts notifications.",
                    "为避免重复响铃，可在系统通知渠道中调整应用原生提示音。Quietie 绝不会拦截或重发你的原始通知。",
                    "為避免重複響鈴，可在系統通知頻道中調整應用原生提示音。Quietie 絕不會攔截或重發你的原始通知。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(text = strings.done, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * PE-01 (p.7) — Add People Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPeopleSheet(
    existingIds: Set<String>,
    onAddSelected: (List<PreviewPersonRule>) -> Unit,
    onDismiss: () -> Unit,
    onLaunchSystemContactPicker: (() -> Unit)? = null,
) {
    val extra = LocalQuietieColors.current
    var picked by remember { mutableStateOf(setOf<String>()) }
    val showFallbackSuggestions = onLaunchSystemContactPicker == null
    val suggestions = if (showFallbackSuggestions) {
        QuietiePreviewFixtures.suggestedContacts.filter { it.id !in existingIds }
    } else {
        emptyList()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(tr("Add people", "添加重要联系人", "新增重要聯絡人"), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Pick directly from your phone's contacts with zero upfront Contacts permission.",
                    "通过系统通讯录选择器添加真实联系人，无需预先授予完整通讯录读取权限。",
                    "透過系統通訊錄選擇器新增真實聯絡人，無需預先授予完整通訊錄讀取權限。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Pick from phone contacts", "从手机通讯录选择", "從手機通訊錄選擇"),
                onClick = {
                    if (onLaunchSystemContactPicker != null) {
                        onLaunchSystemContactPicker()
                    } else {
                        val first = suggestions.firstOrNull()
                        if (first != null) onAddSelected(listOf(first))
                    }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "pe01_open_contacts",
            )
            if (showFallbackSuggestions && suggestions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    tr("Preview contacts", "预览联系人", "預覽聯絡人"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                suggestions.forEach { person ->
                    val chosen = person.id in picked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable {
                                picked = if (chosen) picked - person.id else picked + person.id
                            },
                    ) {
                        Text(person.name, style = MaterialTheme.typography.bodyLarge)
                        if (chosen) Icon(Icons.Outlined.Check, contentDescription = tr("Selected", "已选", "已選"), tint = extra.primaryButtonBg)
                        else Text("+", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            QuietiePillButton(
                text = if (picked.isEmpty()) {
                    tr("Cancel", "取消", "取消")
                } else {
                    tr("Add selected · ${picked.size}", "添加所选 · ${picked.size}", "新增所選 · ${picked.size}")
                },
                style = if (picked.isEmpty()) QuietieButtonStyle.OUTLINED else QuietieButtonStyle.SECONDARY,
                onClick = {
                    if (picked.isNotEmpty()) onAddSelected(suggestions.filter { it.id in picked })
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * PE-02 — Tactile Contact Detail Sheet matching video frames `00:04`–`00:06`:
 * - Translucent warm porcelain sheet with centered portrait avatar + green status badge
 * - Name + phone number subtitle
 * - `Allow Emergency Calls` & `Override Sound Settings` sage green switches
 * - Interactive tactile `Priority Level` slider (`High` -> `Max`) updating the contact row live
 * - Collapsible `More alert options` section preserving full ringtone/channel/conflict/remove controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailSheet(
    person: PreviewPersonRule,
    strings: QuietieStrings,
    onToggleVip: () -> Unit,
    onUpdateBehavior: (AlertBehavior) -> Unit,
    onOpenRingtonePicker: () -> Unit,
    onOpenPersonalChannels: () -> Unit,
    onPreviewConflict: () -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
    onToggleOverrideSound: () -> Unit = {},
    onToggleRepeatCaller: () -> Unit = {},
    onUpdatePriorityLevel: (Float) -> Unit = {},
    onPriorityTick: () -> Unit = {},
    callScreeningRoleHeld: Boolean = true,
    onRequestCallScreeningRole: () -> Unit = {},
    onChoosePhotoFromGallery: () -> Unit = {},
    onSyncPhotoFromContacts: () -> Unit = {},
    onRemovePhoto: () -> Unit = {},
    onSelectMonogramTone: (String) -> Unit = {},
    avatarStatusMessage: String? = null,
    onClearAvatarStatus: () -> Unit = {},
    onSaveProfile: (
        displayName: String,
        phoneNumber: String,
        secondaryPhoneNumber: String,
        relationshipTag: String,
        personalNote: String,
    ) -> Unit = { _, _, _, _, _ -> },
    onPreviewAlert: () -> Unit = {},
    onStopPreview: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    var sliderValue by remember(person.id, person.priorityLevel) {
        mutableFloatStateOf(person.priorityLevel)
    }
    var lastDetent by remember(person.id) {
        mutableIntStateOf((person.priorityLevel * 4f).toInt())
    }
    var showMoreOptions by remember { mutableStateOf(false) }
    var showAvatarStudio by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }
    var isTestingAlert by remember { mutableStateOf(false) }

    LaunchedEffect(isTestingAlert) {
        if (isTestingAlert) {
            delay(3200L)
            isTestingAlert = false
            onStopPreview()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopPreview()
        }
    }

    val sageSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = extra.primaryButtonBg,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = extra.trackBg,
        uncheckedBorderColor = Color.Transparent,
    )
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f)
    val localizedRingtone = QuietieLocalization.soundName(person.ringtoneName, lang)

    val quietSummaryText = remember(
        person.behavior,
        localizedRingtone,
        person.overrideSoundSettings,
        person.repeatCallerBreakthrough,
        person.isVip,
        lang,
    ) {
        fun loc(en: String, zhCn: String, zhTw: String): String = when (lang) {
            QuietieLanguage.EN -> en
            QuietieLanguage.ZH_CN -> zhCn
            QuietieLanguage.ZH_TW -> zhTw
        }
        val parts = mutableListOf<String>()
        when (person.behavior) {
            AlertBehavior.RING -> parts += loc(
                "Rings with $localizedRingtone",
                "响铃 · $localizedRingtone",
                "響鈴 · $localizedRingtone",
            )
            AlertBehavior.VIBRATE -> parts += loc("Vibrates in Quiet", "安静模式仅震动", "安靜模式僅震動")
            AlertBehavior.SILENT -> parts += loc("Silenced in Quiet", "安静模式静音", "安靜模式靜音")
            AlertBehavior.DEFAULT -> parts += if (person.isVip) {
                loc("Emergency ring · $localizedRingtone", "紧急来电响铃 · $localizedRingtone", "緊急來電響鈴 · $localizedRingtone")
            } else {
                loc("Follows Quiet default", "跟随安静默认规则", "跟隨安靜預設規則")
            }
        }
        if (person.overrideSoundSettings && (person.behavior == AlertBehavior.RING || person.isVip)) {
            parts += loc("Overrides Silent mode", "穿透静音模式", "穿透靜音模式")
        } else if (person.repeatCallerBreakthrough && (person.behavior == AlertBehavior.SILENT || person.behavior == AlertBehavior.VIBRATE)) {
            parts += loc("2nd call within 3 min rings", "3 分钟内第 2 通响铃", "3 分鐘內第 2 通響鈴")
        }
        parts.joinToString(" · ")
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopPreview()
            onDismiss()
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        scrimColor = Color.Black.copy(alpha = 0.28f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 4.dp),
        ) {
            // Header row: centered tappable 82dp portrait avatar + frosted camera badge + safe Delete button
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(94.dp)
                        .clip(CircleShape)
                        .clickable { showAvatarStudio = true }
                        .testTag("contact_avatar_edit_target"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        extra.brandSage.copy(alpha = if (isDark) 0.28f else 0.22f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )
                    ContactAvatar(
                        person = person,
                        size = 82.dp,
                        showStatusDot = false,
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.94f else 0.96f),
                        border = BorderStroke(
                            width = 1.25.dp,
                            color = extra.brandSage.copy(alpha = if (isDark) 0.72f else 0.55f),
                        ),
                        shadowElevation = if (isDark) 0.dp else 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 4.dp, bottom = 4.dp)
                            .size(28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = tr("Edit photo", "编辑头像", "編輯頭像"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { showRemoveConfirm = true },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("contact_quick_remove_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "${strings.removeAction} ${person.name}",
                        tint = extra.warningText,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Name + optional relationship badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (person.relationshipTag.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extra.brandSage.copy(alpha = if (isDark) 0.20f else 0.14f),
                        border = BorderStroke(0.9.dp, extra.brandSage.copy(alpha = if (isDark) 0.42f else 0.30f)),
                    ) {
                        Text(
                            text = localizedRelationshipTag(person.relationshipTag, lang),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = extra.brandSage,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            val phonesLine = remember(person.phoneNumber, person.secondaryPhoneNumber) {
                listOf(person.phoneNumber, person.secondaryPhoneNumber)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString("  ·  ")
            }
            if (phonesLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = phonesLine,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = QuietieMonoFontFamily,
                        fontSize = 12.5.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (person.personalNote.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = person.personalNote,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Balanced dual-action pill bar: Edit info + Test alert
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    onClick = { showEditProfile = true },
                    shape = RoundedCornerShape(50),
                    color = extra.brandSage.copy(alpha = if (isDark) 0.18f else 0.14f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = extra.brandSage.copy(alpha = if (isDark) 0.44f else 0.32f),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("contact_edit_info_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = extra.brandSage,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Edit info", "编辑信息", "編輯資訊"),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = extra.brandSage,
                            maxLines = 1,
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (isTestingAlert) {
                            isTestingAlert = false
                            onStopPreview()
                        } else {
                            isTestingAlert = true
                            onPreviewAlert()
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = if (isTestingAlert) {
                        extra.primaryButtonBg
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.36f else 0.56f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isTestingAlert) {
                            Color.Transparent
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.26f else 0.20f)
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("contact_test_alert_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (isTestingAlert) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = null,
                            tint = if (isTestingAlert) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isTestingAlert) {
                                tr("Stop", "停止试听", "停止試聽")
                            } else {
                                tr("Test alert", "试听提醒", "試聽提醒")
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = if (isTestingAlert) Color.White else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4-segment Quick Mode Capsule Bar: Ring | Vibrate | Silent | Default
            val modeOptions = listOf(
                AlertBehavior.RING to tr("Ring", "响铃", "響鈴"),
                AlertBehavior.VIBRATE to tr("Vibrate", "震动", "震動"),
                AlertBehavior.SILENT to tr("Silent", "静音", "靜音"),
                AlertBehavior.DEFAULT to tr("Default", "默认", "預設"),
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.28f else 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.20f else 0.16f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                ) {
                    modeOptions.forEach { (behavior, label) ->
                        val selected = person.behavior == behavior
                        Surface(
                            onClick = { onUpdateBehavior(behavior) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) extra.primaryButtonBg else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("contact_mode_${behavior.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Grouped frosted/smoked glass card for Ringtone, Emergency, Override, Repeat Calls & Priority
            QuietieCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Row 0: Direct Ringtone Picker shortcut
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(onClick = onOpenRingtonePicker)
                            .testTag("contact_ringtone_quick_row"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = tr("Ringtone", "来电铃声", "來電鈴聲"),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = localizedRingtone,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = extra.brandSage,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = extra.brandSage.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                    // Row 1: Allow Emergency Calls
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(onClick = onToggleVip)
                            .testTag("contact_allow_emergency_calls"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = strings.allowEmergencyCalls,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Switch(
                            checked = person.isVip,
                            onCheckedChange = { onToggleVip() },
                            colors = sageSwitchColors,
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                    // Row 2: Override Sound Settings
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(onClick = onToggleOverrideSound)
                            .testTag("contact_override_sound_settings"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(13.dp))
                            Text(
                                text = strings.overrideSoundSettings,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Switch(
                            checked = person.overrideSoundSettings,
                            onCheckedChange = { onToggleOverrideSound() },
                            colors = sageSwitchColors,
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                    // Row 3: Repeat Calls Breakthrough (2nd call within 3 min rings)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 58.dp)
                            .clickable(onClick = onToggleRepeatCaller)
                            .padding(vertical = 4.dp)
                            .testTag("contact_repeat_calls_toggle"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(13.dp))
                            Column {
                                Text(
                                    text = tr("Repeat Calls", "重复来电穿透", "重複來電穿透"),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = tr(
                                        "2nd call within 3 min rings",
                                        "3 分钟内第 2 通来电自动响铃",
                                        "3 分鐘內第 2 通來電自動響鈴",
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = person.repeatCallerBreakthrough,
                            onCheckedChange = { onToggleRepeatCaller() },
                            colors = sageSwitchColors,
                        )
                    }

                    HorizontalDivider(color = dividerColor, thickness = 0.75.dp)

                    // Row 4: Priority Level (High -> Max) tactile porcelain slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 6.dp),
                    ) {
                        Text(
                            text = strings.priorityLevel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = strings.priorityLevel,
                                tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Slider(
                                value = sliderValue,
                                onValueChange = { next ->
                                    sliderValue = next
                                    val detent = (next * 4f).toInt()
                                    if (detent != lastDetent) {
                                        lastDetent = detent
                                        onPriorityTick()
                                    }
                                    onUpdatePriorityLevel(next)
                                },
                                valueRange = 0f..1f,
                                thumb = {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .ceramicPuck(cornerRadius = null),
                                    )
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = Color.White,
                                    activeTrackColor = extra.primaryButtonBg,
                                    inactiveTrackColor = extra.trackBg,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("contact_priority_slider"),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 30.dp, end = 4.dp),
                        ) {
                            Text(
                                text = tr("High", "高", "高"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sliderValue < 0.72f) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (sliderValue < 0.72f) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = tr("Max", "最高", "最高"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (sliderValue >= 0.72f) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (sliderValue >= 0.72f) {
                                    extra.primaryButtonBg
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            // Dynamic 1-line Quiet behavior summary caption
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = quietSummaryText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
            )

            // If Vibrate or Silent is set and Call Screening role isn't granted yet, offer 1-tap enable
            if (!callScreeningRoleHeld &&
                (person.behavior == AlertBehavior.VIBRATE || person.behavior == AlertBehavior.SILENT)
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = onRequestCallScreeningRole,
                    shape = RoundedCornerShape(14.dp),
                    color = extra.warningBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_enable_call_screening_pill"),
                ) {
                    Text(
                        text = strings.enableCallerControlHint,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = extra.warningText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Discreet collapsible secondary options
            TextButton(
                onClick = { showMoreOptions = !showMoreOptions },
                modifier = Modifier.testTag("contact_more_options_toggle"),
            ) {
                Text(
                    text = if (showMoreOptions) strings.hideAlertOptions else strings.moreAlertOptions,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    RuleSheetRow(
                        tr("Personal alert settings", "个人提醒支持范围", "個人提醒支援範圍"),
                        tr("Boundaries ›", "说明 ›", "說明 ›"),
                        onClick = onOpenPersonalChannels,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    RuleSheetRow(tr("Preview conflict", "预览规则冲突处理", "預覽規則衝突處理"), "›", onClick = onPreviewConflict)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f))
                    RuleSheetRow("${strings.removeAction} · ${person.name}", "›") {
                        showRemoveConfirm = true
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showEditProfile) {
        ContactEditProfileSheet(
            person = person,
            avatarStatusMessage = avatarStatusMessage,
            onOpenAvatarStudio = { showAvatarStudio = true },
            onSyncPhotoFromContacts = onSyncPhotoFromContacts,
            onSave = onSaveProfile,
            onDismiss = {
                onClearAvatarStatus()
                showEditProfile = false
            },
        )
    }

    if (showAvatarStudio) {
        ContactAvatarEditorSheet(
            person = person,
            statusMessage = avatarStatusMessage,
            onChoosePhotoFromGallery = onChoosePhotoFromGallery,
            onSyncPhotoFromContacts = onSyncPhotoFromContacts,
            onRemovePhoto = onRemovePhoto,
            onSelectMonogramTone = onSelectMonogramTone,
            onDismiss = {
                onClearAvatarStatus()
                showAvatarStudio = false
            },
        )
    }

    if (showRemoveConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = tr(
                        "Remove ${person.name}?",
                        "移除联系人「${person.name}」？",
                        "移除聯絡人「${person.name}」？",
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            },
            text = {
                Text(
                    text = tr(
                        "They will be removed from My People in Quietie. Your phone's Contacts app is never modified.",
                        "仅从 Quietie 的「我的联系人」中移除，不会改动你手机通讯录里的原始联系人。",
                        "僅從 Quietie 的「我的聯絡人」中移除，不會改動你手機通訊錄裡的原始聯絡人。",
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemoveConfirm = false
                        onStopPreview()
                        onRemove()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("contact_remove_confirm_button"),
                ) {
                    Text(
                        text = strings.removeAction,
                        color = extra.warningText,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemoveConfirm = false },
                    modifier = Modifier.testTag("contact_remove_cancel_button"),
                ) {
                    Text(
                        text = tr("Cancel", "取消", "取消"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

/**
 * Avatar Studio Sheet ("Edit Photo"):
 * - Large live glowing circular avatar preview + inline status pill
 * - Grouped smoked/frosted glass card with 3 actions:
 *   1. Choose from Photos (zero-permission Android Photo Picker)
 *   2. Sync from Contacts (pulls latest contact photo with on-demand Contacts access)
 *   3. Remove Photo (restores monogram)
 * - 6 curated Quietie tonal gradient monogram swatches
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactAvatarEditorSheet(
    person: PreviewPersonRule,
    statusMessage: String? = null,
    onChoosePhotoFromGallery: () -> Unit,
    onSyncPhotoFromContacts: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSelectMonogramTone: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f)
    val hasPhoto = !person.avatarPath.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        scrimColor = Color.Black.copy(alpha = 0.32f),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 4.dp),
        ) {
            // Centered title + top-right close button
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("Edit Photo", "编辑头像", "編輯頭像"),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(40.dp)
                        .testTag("avatar_studio_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = tr("Close", "关闭", "關閉"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Large 88dp live glowing circular preview
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(106.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    extra.brandSage.copy(alpha = if (isDark) 0.34f else 0.24f),
                                    Color.Transparent,
                                ),
                            ),
                        ),
                )
                ContactAvatar(
                    person = person,
                    size = 88.dp,
                    showStatusDot = false,
                )
            }

            AnimatedVisibility(visible = !statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.brandSage.copy(alpha = if (isDark) 0.18f else 0.14f),
                    border = BorderStroke(0.8.dp, extra.brandSage.copy(alpha = 0.38f)),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Text(
                        text = statusMessage.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Grouped glass card with 3 crisp actions
            QuietieCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AvatarStudioActionRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = tr("Choose from Photos", "从相册选择", "從相簿選擇"),
                        subtitle = tr(
                            "System Photo Picker · Private",
                            "系统相册选择 · 无需存储权限",
                            "系統相簿選擇 · 無需儲存權限",
                        ),
                        tint = extra.brandSage,
                        onClick = onChoosePhotoFromGallery,
                        testTag = "avatar_action_choose_photo",
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                    )
                    AvatarStudioActionRow(
                        icon = Icons.Outlined.Sync,
                        title = tr("Sync from Contacts", "从通讯录同步", "從聯絡人同步"),
                        subtitle = tr(
                            "Pull latest photo from phone contacts",
                            "拉取通讯录中的最新联系人照片",
                            "拉取聯絡人中的最新大頭貼",
                        ),
                        tint = extra.brandSage,
                        onClick = onSyncPhotoFromContacts,
                        testTag = "avatar_action_sync_contacts",
                    )
                    HorizontalDivider(
                        color = dividerColor,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                    )
                    AvatarStudioActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        title = tr("Remove Photo", "移除照片", "移除照片"),
                        subtitle = null,
                        tint = if (hasPhoto) extra.warningText else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        titleColor = if (hasPhoto) extra.warningText else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        showChevron = false,
                        enabled = hasPhoto,
                        onClick = onRemovePhoto,
                        testTag = "avatar_action_remove_photo",
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Monogram Tone selector
            Text(
                text = tr("MONOGRAM TONE", "字母徽章色调", "字母徽章色調"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, bottom = 12.dp),
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            ) {
                val initialChar = person.initial.ifBlank { person.name.firstOrNull()?.uppercase() ?: "?" }
                ContactAvatarPalette.tones.forEach { tone ->
                    val isSelected = !hasPhoto && person.avatarTintKey == tone.key
                    val label = when (lang) {
                        QuietieLanguage.ZH_CN -> tone.labelZhCn
                        QuietieLanguage.ZH_TW -> tone.labelZhTw
                        QuietieLanguage.EN -> tone.labelEn
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMonogramTone(tone.key) }
                            .padding(vertical = 4.dp)
                            .testTag("avatar_tone_${tone.key}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) {
                                        Color.White.copy(alpha = if (isDark) 0.92f else 0.98f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.24f)
                                    },
                                    shape = CircleShape,
                                )
                                .padding(if (isSelected) 3.dp else 1.5.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(tone.topColor, tone.bottomColor))),
                        ) {
                            Text(
                                text = initialChar,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = tone.textColor,
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AvatarStudioActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
    enabled: Boolean = true,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tint.copy(alpha = if (isDark) 0.16f else 0.12f)),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * PE-03 (p.7) — Personal Alert Settings Capability Boundaries (Strictly Read-Only for Unverified Channels)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalAlertChannelsSheet(
    personName: String,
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
            Text(
                tr("Personal alert settings · $personName", "个人提醒支持范围 · $personName", "個人提醒支援範圍 · $personName"),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = extra.warningBg, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr(
                        "Quietie never exposes interactive toggles for unverified channels.",
                        "对于系统接口尚不支持的渠道，Quietie 不会提供虚假的交互开关。",
                        "對於系統介面尚不支援的頻道，Quietie 不會提供虛假的互動開關。",
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.warningText,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            RuleSheetRow(
                tr("Phone calls · Ordinary cellular calls", "电话来电 · 常规蜂窝通话", "電話來電 · 常規行動通話"),
                tr("Ring · Supported", "响铃 · 已支持", "響鈴 · 已支援"),
            ) {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow(
                tr("Text messages (SMS)", "短信（按单人）", "簡訊（按單人）"),
                tr("Unavailable · Not verified", "暂不支持 · 系统未开放", "暫不支援 · 系統未開放"),
            ) {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow(
                tr("WhatsApp (per-person)", "WhatsApp（按单人）", "WhatsApp（按單人）"),
                tr("Unavailable · Not verified", "暂不支持 · 系统未开放", "暫不支援 · 系統未開放"),
            ) {}
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow(
                tr("WeChat (per-person)", "微信（按单人）", "WeChat（按單人）"),
                tr("Unavailable · Not verified", "暂不支持 · 系统未开放", "暫不支援 · 系統未開放"),
            ) {}
            Spacer(modifier = Modifier.height(16.dp))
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
 * RL-01 (p.8) — Other Apps & Callers Default Policy
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtherRulesSheet(
    otherApps: OtherRulePolicy,
    otherCallers: OtherRulePolicy,
    onSave: (OtherRulePolicy, OtherRulePolicy) -> Unit,
    onDismiss: () -> Unit,
) {
    var appsChoice by remember { mutableStateOf(otherApps) }
    var callersChoice by remember { mutableStateOf(otherCallers) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text(tr("Other apps & callers", "其他未列应用与来电", "其他未列應用與來電"), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(14.dp))
            PolicyChoiceSection(tr("Other apps", "其他未列应用", "其他未列應用"), appsChoice) { appsChoice = it }
            Spacer(modifier = Modifier.height(14.dp))
            PolicyChoiceSection(tr("Other callers", "其他陌生/普通来电", "其他陌生/普通來電"), callersChoice) { callersChoice = it }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr(
                    "Actual behaviour depends on Android support. Review before applying.",
                    "实际效果取决于 Android 系统的勿扰支持策略，请在确认后保存。",
                    "實際效果取決於 Android 系統的勿擾支援策略，請在確認後儲存。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Save", "保存", "儲存"),
                onClick = {
                    onSave(appsChoice, callersChoice)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "rl01_save",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PolicyChoiceSection(
    title: String,
    current: OtherRulePolicy,
    onSelect: (OtherRulePolicy) -> Unit,
) {
    val extra = LocalQuietieColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                OtherRulePolicy.SYSTEM_DEFAULT to tr("System default", "跟随系统", "跟隨系統"),
                OtherRulePolicy.SILENT to tr("Silent", "静音", "靜音"),
            ).forEach { (policy, label) ->
                val selected = current == policy
                Surface(
                    onClick = { onSelect(policy) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) extra.pillButtonBg else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/**
 * CF-01 (p.8) & BS-01 (p.20) — Conflict Resolution Sheet with 2 Stacked Rule Cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResolveConflictSheet(
    appName: String,
    personName: String,
    strings: QuietieStrings,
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
            Text(
                tr("Two rules overlap.", "有两条规则发生冲突", "有兩條規則發生衝突"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("$appName · App rule", "$appName · 应用规则", "$appName · 應用規則"), style = MaterialTheme.typography.bodyMedium)
                    Text(strings.behaviorSilent, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(tr("$personName · Personal rule", "$personName · 联系人规则", "$personName · 聯絡人規則"), style = MaterialTheme.typography.bodyMedium)
                    Text(strings.behaviorRing, style = MaterialTheme.typography.labelMedium, color = LocalQuietieColors.current.primaryButtonBg)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                tr("Let $personName through?", "要允许 $personName 的提醒通过吗？", "要允許 $personName 的提醒通過嗎？"),
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = tr("Allow $personName", "允许 $personName 提醒", "允許 $personName 提醒"),
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
                testTag = "conflict_allow_person",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Keep $appName silent", "保持 $appName 静音", "保持 $appName 靜音"),
                style = QuietieButtonStyle.SECONDARY,
                onClick = onResolve,
                modifier = Modifier.fillMaxWidth(),
                testTag = "conflict_keep_silent",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr(
                    "Applies to this profile only. Sender-level filtering requires Notification access.",
                    "仅对当前安静模式生效。按发信人过滤需开启通知使用权。",
                    "僅對目前安靜模式生效。按發信人過濾需開啟通知使用權。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(strings.cancel, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * CF-02 (p.8) — Cannot Apply Rule / Android Restriction Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleRestrictedSheet(
    ruleTitle: String,
    onReviewSettings: () -> Unit,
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
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = extra.warningText, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(tr("Cannot apply this rule", "暂无法直接应用该规则", "暫無法直接套用該規則"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Android currently restricts $ruleTitle. Quietie cannot guarantee it will ring.",
                    "Android 系统当前对「$ruleTitle」存在限制，Quietie 无法保证其单独响铃。",
                    "Android 系統目前對「$ruleTitle」存在限制，Quietie 無法保證其單獨響鈴。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            RuleSheetRow(tr("Notification access", "通知使用权", "通知使用權"), tr("Open ›", "前往 ›", "前往 ›"), onClick = onReviewSettings)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            RuleSheetRow(tr("System DND", "系统勿扰设置", "系統勿擾設定"), tr("Open ›", "前往 ›", "前往 ›"), onClick = onReviewSettings)
            Spacer(modifier = Modifier.height(16.dp))
            QuietiePillButton(
                text = tr("Review Android settings", "查看系统设置", "檢視系統設定"),
                onClick = onReviewSettings,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Keep previous rule", "保持原有规则", "保持原有規則"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BS-02 (p.20) — One-Time Contextual Sound Guidance ("Make it recognisable.")
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundGuidanceSheet(
    targetName: String,
    onChooseSound: () -> Unit,
    onKeepSystemSound: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onKeepSystemSound, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = LocalQuietieColors.current.primaryButtonBg, modifier = Modifier.size(30.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(tr("Make it recognisable.", "一听便知是谁找你", "一聽便知是誰找你"), style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Give $targetName a calm, distinct tone so you know who is reaching you without looking.",
                    "为「$targetName」挑一个柔和又独特的提示音，无需点亮屏幕也能分辨来源。",
                    "為「$targetName」挑一個柔和又獨特的提示音，無需點亮螢幕也能分辨來源。",
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(text = tr("Choose a sound", "挑选专属音效", "挑選專屬音效"), onClick = onChooseSound, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = tr("Keep system sound", "暂用系统默认音", "暫用系統預設音"),
                style = QuietieButtonStyle.OUTLINED,
                onClick = onKeepSystemSound,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * BS-03 (p.20 Compact) & QQ-01 (p.10 Full 5-Option Duration List)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickQuietSheet(
    initialExpanded: Boolean,
    onStart: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val lang = LocalQuietieLanguage.current
    var expanded by remember { mutableStateOf(initialExpanded) }
    var selected by remember { mutableStateOf("30 minutes") }
    val durations = if (expanded) {
        listOf("15 minutes", "30 minutes", "1 hour", "2 hours", "Until turned off")
    } else {
        listOf("30 minutes", "1 hour")
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            Text(tr("Quick Quiet", "快速安静", "快速安靜"), style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                durations.forEach { d ->
                    val active = selected == d
                    QuietieCard(
                        cornerRadius = 14.dp,
                        containerColor = if (active) extra.checkboxFill else MaterialTheme.colorScheme.surface,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = { selected = d },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(QuietieLocalization.durationLabel(d, lang), style = MaterialTheme.typography.bodyLarge)
                            QuietieCheckbox(checked = active)
                        }
                    }
                }
            }
            if (!expanded) {
                TextButton(onClick = { expanded = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(tr("More durations", "更多时长", "更多時長"), color = extra.primaryButtonBg)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = tr("Start quiet", "开启快速安静", "開啟快速安靜"),
                onClick = { onStart(selected) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "quick_quiet_start",
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun RuleSheetRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(onClick = onClick),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
