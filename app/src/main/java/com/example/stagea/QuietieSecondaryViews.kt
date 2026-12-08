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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.poc.platform.PlaybackPreviewResult
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.MidnightBackground
import com.example.ui.theme.MidnightContainer
import com.example.ui.theme.MidnightPrimaryButton
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.SoftUiBackground
import com.example.ui.theme.SoftUiContainer
import com.example.ui.theme.SoftUiPrimary
import com.example.ui.theme.SoftUiSurface
import com.example.ui.theme.ZenBackground
import com.example.ui.theme.ZenPrimary
import com.example.ui.theme.ZenPrimaryDeep
import com.example.ui.theme.ZenSageContainer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Brand & Theme Identity Preview
 */
@Composable
fun BrandLogoReviewView(
    strings: QuietieStrings,
    onSelectTheme: (QuietieThemeMode) -> Unit,
    onBack: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = strings.brandLogoPreview, onBack = onBack) }

        item {
            QuietieCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                ) {
                    Text(
                        text = "Quietie Brand Mark",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    QuietieLogoMark(size = 92.dp, tint = ZenPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Quietie",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Light, fontSize = 34.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Quiet on your terms.",
                        style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.6.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(ZenPrimary),
                        ) {
                            QuietieLogoMark(size = 42.dp, tint = ZenBackground)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(ZenPrimary),
                        ) {
                            QuietieLogoMark(size = 30.dp, tint = ZenBackground)
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface),
                        ) {
                            QuietieLogoMark(size = 24.dp, tint = MaterialTheme.colorScheme.surface)
                        }
                        QuietieLogoMark(size = 18.dp, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Adaptive · Round · Quick Tile · Small",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            QuietieCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme Palettes", style = MaterialTheme.typography.titleMedium)
                    SwatchRow("Zen (Default · Free)", listOf(ZenBackground, ZenSageContainer, ZenPrimary, ZenPrimaryDeep)) {
                        onSelectTheme(QuietieThemeMode.ZEN)
                    }
                    SwatchRow("Soft UI (Pro · Tactile Relief)", listOf(SoftUiBackground, SoftUiSurface, SoftUiContainer, SoftUiPrimary)) {
                        onSelectTheme(QuietieThemeMode.SOFT_UI)
                    }
                    SwatchRow("Midnight (Pro · Zero Neon)", listOf(MidnightBackground, MidnightSurface, MidnightContainer, MidnightPrimaryButton)) {
                        onSelectTheme(QuietieThemeMode.MIDNIGHT)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwatchRow(name: String, colors: List<Color>, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEach { Box(modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(it)) }
        }
    }
}

/**
 * Appearance & Language dedicated screen (wired to real DataStore preferences + localized)
 */
@Composable
fun AppearanceLanguageView(
    themeMode: QuietieThemeMode,
    language: QuietieLanguage,
    onSelectTheme: (QuietieThemeMode) -> Unit,
    onSelectLanguage: (QuietieLanguage) -> Unit,
    onBack: () -> Unit,
    hasProAccess: Boolean = true,
    onRequirePro: () -> Unit = {},
    followSystemDark: Boolean = false,
    onToggleFollowSystemDark: (Boolean) -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    val isZhCn = language == QuietieLanguage.ZH_CN
    val isZhTw = language == QuietieLanguage.ZH_TW
    fun tr(en: String, zhCn: String, zhTw: String): String = when {
        isZhCn -> zhCn
        isZhTw -> zhTw
        else -> en
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("Appearance & language", "外观与语言", "外觀與語言"), onBack = onBack) }

        item {
            Text(
                text = tr("Theme", "主题风格", "主題風格"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val themes = listOf(
                    Triple(
                        QuietieThemeMode.ZEN,
                        tr("Zen", "禅意浅色", "禪意淺色"),
                        tr("Free · Warm ivory & sage", "免费 · 温润瓷白与鼠尾草绿", "免費 · 溫潤瓷白與鼠尾草綠"),
                    ),
                    Triple(
                        QuietieThemeMode.ZEN_DARK,
                        tr("Zen Dark", "禅意深色", "禪意深色"),
                        tr("Free · Calm dark mode", "免费 · 护眼柔和深色", "免費 · 護眼柔和深色"),
                    ),
                    Triple(
                        QuietieThemeMode.SOFT_UI,
                        tr("Soft UI · Pro", "柔光浮雕 · Pro", "柔光浮雕 · Pro"),
                        tr("Pale blue-gray soft relief", "浅雾蓝灰微立体质感", "淺霧藍灰微立體質感"),
                    ),
                    Triple(
                        QuietieThemeMode.MIDNIGHT,
                        tr("Midnight · Pro", "午夜石墨 · Pro", "午夜石墨 · Pro"),
                        tr("Calm graphite, zero neon", "沉静石墨深色，无刺眼亮色", "沉靜石墨深色，無刺眼亮色"),
                    ),
                )
                themes.forEach { (mode, name, sub) ->
                    val isProTheme = mode == QuietieThemeMode.SOFT_UI || mode == QuietieThemeMode.MIDNIGHT
                    val isLocked = isProTheme && !hasProAccess
                    QuietieCard(
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = {
                            if (isLocked) onRequirePro() else onSelectTheme(mode)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(name, style = MaterialTheme.typography.bodyLarge)
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (isLocked) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = extra.pebbleRingBg,
                                ) {
                                    Text(
                                        text = "Pro",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.pebbleRingText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            } else {
                                QuietieCheckbox(checked = !followSystemDark && mode == themeMode)
                            }
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    onClick = { onToggleFollowSystemDark(!followSystemDark) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = tr("Follow system light / dark", "跟随系统浅色 / 深色", "跟隨系統淺色 / 深色"),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = tr(
                                    "Automatically switch between light and dark",
                                    "随手机深色模式自动切换",
                                    "隨手機深色模式自動切換",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = followSystemDark,
                            onCheckedChange = onToggleFollowSystemDark,
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = tr("Language", "语言", "語言"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val langs = listOf(
                    QuietieLanguage.EN to "English",
                    QuietieLanguage.ZH_CN to "简体中文",
                    QuietieLanguage.ZH_TW to "繁體中文",
                )
                langs.forEach { (lang, label) ->
                    QuietieCard(
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = { onSelectLanguage(lang) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            QuietieCheckbox(checked = lang == language)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget Gallery & Quick Settings Tile Setup (clean user-facing copy, zero internal spec codes)
 */
@Composable
fun WidgetsPreviewView(
    strings: QuietieStrings,
    onOpenConfigure: () -> Unit,
    onOpenManualFallback: () -> Unit,
    onBack: () -> Unit,
    onRequestPinWidget: () -> Unit = onOpenManualFallback,
    onRequestPinClassicWidget: () -> Unit = onOpenManualFallback,
    onRequestPinProfilesWidget: () -> Unit = onOpenManualFallback,
    language: QuietieLanguage = QuietieLanguage.EN,
) {
    val isZhCn = language == QuietieLanguage.ZH_CN
    val isZhTw = language == QuietieLanguage.ZH_TW
    fun tr(en: String, zhCn: String, zhTw: String): String = when {
        isZhCn -> zhCn
        isZhTw -> zhTw
        else -> en
    }

    var previewClassicQuiet by remember { mutableStateOf(true) }
    var previewDeckSelected by remember { mutableIntStateOf(1) } // 0 = Normal, 1 = Quiet, 2 = 1h Quiet
    var previewDeckQuick30m by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = strings.widgetSetup, onBack = onBack) }

        // --- 1x1 Mini Obsidian Dial ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = tr("1×1 Mini Dial · Free", "1×1 黑曜石迷你表盘 · 免费", "1×1 黑曜石迷你錶盤 · 免費"),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ObsidianMiniDialTile(
                        state = ObsidianTileState.QUIET,
                        label = strings.stateQuiet,
                        modifier = Modifier.weight(1f),
                    )
                    ObsidianMiniDialTile(
                        state = ObsidianTileState.NORMAL,
                        label = strings.stateNormal,
                        modifier = Modifier.weight(1f),
                    )
                    ObsidianMiniDialTile(
                        state = ObsidianTileState.CHECK,
                        label = tr("Check", "检查", "檢查"),
                        modifier = Modifier.weight(1f),
                    )
                }
                QuietiePillButton(
                    text = tr("Add 1×1 widget to home screen", "添加 1×1 小组件到桌面", "新增 1×1 小工具到桌面"),
                    onClick = onRequestPinWidget,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "wg01_pin_widget",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietiePillButton(
                        text = tr("Default action", "默认行为", "預設行為"),
                        style = QuietieButtonStyle.SECONDARY,
                        onClick = onOpenConfigure,
                        modifier = Modifier.weight(1f),
                    )
                    QuietiePillButton(
                        text = tr("Manual steps", "手动添加指引", "手動新增指引"),
                        style = QuietieButtonStyle.OUTLINED,
                        onClick = onOpenManualFallback,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // --- 2x1 Classic Obsidian Capsule ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr("2×1 Classic Capsule · Pro", "2×1 黑曜石经典胶囊 · Pro", "2×1 黑曜石經典膠囊 · Pro"),
                    style = MaterialTheme.typography.titleMedium,
                )
                ObsidianClassicCapsulePreview(
                    isQuiet = previewClassicQuiet,
                    title = if (previewClassicQuiet) strings.stateQuiet else strings.stateNormal,
                    subtitle = if (previewClassicQuiet) {
                        tr("Priority only", "仅保留重要提醒", "僅保留重要提醒")
                    } else {
                        tr("All alerts active", "全部提醒正常", "全部提醒正常")
                    },
                    onClick = { previewClassicQuiet = !previewClassicQuiet },
                )
                QuietiePillButton(
                    text = tr("Add 2×1 widget to home screen", "添加 2×1 小组件到桌面", "新增 2×1 小工具到桌面"),
                    style = QuietieButtonStyle.SECONDARY,
                    onClick = onRequestPinClassicWidget,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "wg02_pin_classic_widget",
                )
            }
        }

        // --- 4x2 Obsidian Dial Control Deck ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr("4×2 Mode Control Deck · Pro", "4×2 情景控制面板 · Pro", "4×2 情景控制面板 · Pro"),
                    style = MaterialTheme.typography.titleMedium,
                )
                ObsidianProfilesDeckPreview(
                    selectedIndex = previewDeckSelected,
                    quick30mActive = previewDeckQuick30m,
                    headerTitle = when {
                        previewDeckSelected == 0 -> tr("Normal Mode", "正常模式", "正常模式")
                        previewDeckSelected == 2 -> tr("1h Quiet", "专注 1h", "專注 1h")
                        else -> tr("Quiet Mode", "安静模式", "安靜模式")
                    },
                    quickChipText = if (previewDeckQuick30m) {
                        tr("30m · Quiet", "30分 · 安静", "30分 · 安靜")
                    } else {
                        tr("Quick 30m ›", "快速 30分 ›", "快速 30分 ›")
                    },
                    normalLabel = strings.stateNormal,
                    quietLabel = strings.stateQuiet,
                    thirdLabel = tr("1h Quiet", "专注 1h", "專注 1h"),
                    onSelectMode = { idx ->
                        previewDeckSelected = idx
                        if (idx == 0) previewDeckQuick30m = false
                    },
                    onToggleQuick30m = {
                        previewDeckQuick30m = !previewDeckQuick30m
                        if (previewDeckQuick30m) previewDeckSelected = 1
                    },
                )
                QuietiePillButton(
                    text = tr("Add 4×2 widget to home screen", "添加 4×2 小组件到桌面", "新增 4×2 小工具到桌面"),
                    style = QuietieButtonStyle.SECONDARY,
                    onClick = onRequestPinProfilesWidget,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "wg03_pin_profiles_widget",
                )
            }
        }

        // --- Quick Settings Tile ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr("Quick Settings Tile · Free", "下拉控制中心快捷磁贴 · 免费", "下拉控制中心快捷磚 · 免費"),
                    style = MaterialTheme.typography.titleMedium,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianWidgetPalette.QuietShellStart, ObsidianWidgetPalette.QuietShellEnd),
                            ),
                        )
                        .border(1.dp, ObsidianWidgetPalette.SageRim, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(ObsidianWidgetPalette.SubtleMedallionTop, ObsidianWidgetPalette.SubtleMedallionBottom),
                                    ),
                                )
                                .border(1.dp, ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.6f), CircleShape),
                        ) {
                            QuietieLogoMark(size = 20.dp, tint = ObsidianWidgetPalette.SageMoon)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Quietie · ${strings.stateQuiet}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianWidgetPalette.TextPrimary,
                            )
                            Text(
                                text = tr(
                                    "Instant status sync · Switch directly from Quick Settings",
                                    "状态实时同步 · 下拉通知栏即可一键切换，无需打开 App",
                                    "狀態即時同步 · 下拉通知列即可一鍵切換，無需開啟 App",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianWidgetPalette.TextMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class ObsidianTileState { QUIET, NORMAL, CHECK }

private object ObsidianWidgetPalette {
    val QuietShellStart = Color(0xFF1D2820)
    val QuietShellEnd = Color(0xFF101512)
    val NormalShellStart = Color(0xFF1B201D)
    val NormalShellEnd = Color(0xFF111512)
    val CheckShellStart = Color(0xFF241B12)
    val CheckShellEnd = Color(0xFF16120E)

    val SageRim = Color(0xFF5D7A60)
    val SageBorderBright = Color(0xFFB2D3AE)
    val SageAura = Color(0xFF9AC29C)
    val NeutralRim = Color(0x30FFFFFF)
    val AmberRim = Color(0x88E5AD5C)

    val DialBezelTop = Color(0xFF526854)
    val DialBezelBottom = Color(0xFF1A221C)
    val DialWellDark = Color(0xFF141C16)

    val SageMedallionTop = Color(0xFFBDD8B8)
    val SageMedallionBottom = Color(0xFF90B48C)
    val SubtleMedallionTop = Color(0xFF3C5240)
    val SubtleMedallionBottom = Color(0xFF233226)
    val DarkMedallionTop = Color(0xFF292F2B)
    val DarkMedallionBottom = Color(0xFF171B18)

    val SageMoon = Color(0xFFB9D7B3)
    val DarkMoon = Color(0xFF151F17)
    val WarmSun = Color(0xFFF4E5CA)
    val WarmAmber = Color(0xFFF0B96A)

    val SwitchTrackOn = Color(0xFF49614C)
    val SwitchTrackOff = Color(0xFF202522)
    val SwitchThumbOff = Color(0xFF6B726D)

    val ModeBtnActiveTop = Color(0xFF3A523E)
    val ModeBtnActiveBottom = Color(0xFF243527)
    val ModeBtnIdleTop = Color(0xFF1E2420)
    val ModeBtnIdleBottom = Color(0xFF141916)

    val ChipIdle = Color(0xFF222924)
    val ChipActive = Color(0xFF2D4331)

    val TextPrimary = Color(0xFFF4F6F3)
    val TextSecondary = Color(0xFFC4CEC5)
    val TextMuted = Color(0xFF97A399)
}

@Composable
private fun ObsidianMiniDialTile(
    state: ObsidianTileState,
    label: String,
    modifier: Modifier = Modifier,
) {
    val shellBrush = when (state) {
        ObsidianTileState.QUIET -> Brush.radialGradient(
            listOf(Color(0xFF2D4532), Color(0xFF17201A), ObsidianWidgetPalette.QuietShellEnd),
        )
        ObsidianTileState.NORMAL -> Brush.linearGradient(
            listOf(ObsidianWidgetPalette.NormalShellStart, ObsidianWidgetPalette.NormalShellEnd),
        )
        ObsidianTileState.CHECK -> Brush.linearGradient(
            listOf(ObsidianWidgetPalette.CheckShellStart, ObsidianWidgetPalette.CheckShellEnd),
        )
    }
    val rimColor = when (state) {
        ObsidianTileState.QUIET -> ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.55f)
        ObsidianTileState.NORMAL -> ObsidianWidgetPalette.NeutralRim
        ObsidianTileState.CHECK -> ObsidianWidgetPalette.AmberRim
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(104.dp)
            .shadow(
                elevation = if (state == ObsidianTileState.QUIET) 10.dp else 4.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = if (state == ObsidianTileState.QUIET) ObsidianWidgetPalette.SageAura else Color.Black,
                spotColor = if (state == ObsidianTileState.QUIET) ObsidianWidgetPalette.SageAura else Color.Black,
            )
            .clip(RoundedCornerShape(24.dp))
            .background(shellBrush)
            .border(1.dp, rimColor, RoundedCornerShape(24.dp))
            .padding(8.dp),
    ) {
        if (state == ObsidianTileState.QUIET) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(ObsidianWidgetPalette.DialBezelTop, ObsidianWidgetPalette.DialBezelBottom),
                        ),
                    )
                    .border(1.dp, ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.5f), CircleShape)
                    .padding(5.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(ObsidianWidgetPalette.DialWellDark)
                        .border(0.75.dp, ObsidianWidgetPalette.SageAura.copy(alpha = 0.25f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = label,
                        tint = ObsidianWidgetPalette.SageMoon,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = ObsidianWidgetPalette.SageMoon,
                        maxLines = 1,
                    )
                }
            }
        } else {
            val icon = if (state == ObsidianTileState.NORMAL) Icons.Rounded.WbSunny else Icons.Outlined.ErrorOutline
            val tint = if (state == ObsidianTileState.NORMAL) ObsidianWidgetPalette.WarmSun else ObsidianWidgetPalette.WarmAmber
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = if (state == ObsidianTileState.NORMAL) ObsidianWidgetPalette.TextMuted else ObsidianWidgetPalette.WarmAmber,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ObsidianClassicCapsulePreview(
    isQuiet: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val shellBrush = if (isQuiet) {
        Brush.horizontalGradient(listOf(ObsidianWidgetPalette.QuietShellStart, ObsidianWidgetPalette.QuietShellEnd))
    } else {
        Brush.horizontalGradient(listOf(ObsidianWidgetPalette.NormalShellStart, ObsidianWidgetPalette.NormalShellEnd))
    }
    val rimColor = if (isQuiet) ObsidianWidgetPalette.SageRim else ObsidianWidgetPalette.NeutralRim

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(shellBrush)
            .border(1.dp, rimColor, RoundedCornerShape(34.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Left Circular Medallion
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isQuiet) {
                            Brush.verticalGradient(
                                listOf(ObsidianWidgetPalette.SageMedallionTop, ObsidianWidgetPalette.SageMedallionBottom),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(ObsidianWidgetPalette.DarkMedallionTop, ObsidianWidgetPalette.DarkMedallionBottom),
                            )
                        },
                    )
                    .border(
                        width = 1.dp,
                        color = if (isQuiet) Color.White.copy(alpha = 0.35f) else ObsidianWidgetPalette.NeutralRim,
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = if (isQuiet) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                    contentDescription = title,
                    tint = if (isQuiet) ObsidianWidgetPalette.DarkMoon else ObsidianWidgetPalette.WarmSun,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianWidgetPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianWidgetPalette.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right Tactile Pill Toggle
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isQuiet) ObsidianWidgetPalette.SwitchTrackOn else ObsidianWidgetPalette.SwitchTrackOff)
                    .border(
                        width = 1.dp,
                        color = if (isQuiet) ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.45f) else ObsidianWidgetPalette.NeutralRim,
                        shape = RoundedCornerShape(14.dp),
                    )
                    .padding(3.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .align(if (isQuiet) Alignment.CenterEnd else Alignment.CenterStart)
                        .clip(CircleShape)
                        .background(
                            if (isQuiet) {
                                Brush.verticalGradient(
                                    listOf(ObsidianWidgetPalette.SageMedallionTop, ObsidianWidgetPalette.SageMedallionBottom),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(ObsidianWidgetPalette.SwitchThumbOff, Color(0xFF535955)),
                                )
                            },
                        ),
                )
            }

            Spacer(modifier = Modifier.width(4.dp))
        }
    }
}

@Composable
private fun ObsidianProfilesDeckPreview(
    selectedIndex: Int,
    quick30mActive: Boolean,
    headerTitle: String,
    quickChipText: String,
    normalLabel: String,
    quietLabel: String,
    thirdLabel: String,
    onSelectMode: (Int) -> Unit,
    onToggleQuick30m: () -> Unit,
) {
    val isQuiet = selectedIndex != 0
    val cardBrush = if (isQuiet) {
        Brush.verticalGradient(listOf(ObsidianWidgetPalette.QuietShellStart, ObsidianWidgetPalette.QuietShellEnd))
    } else {
        Brush.verticalGradient(listOf(ObsidianWidgetPalette.NormalShellStart, ObsidianWidgetPalette.NormalShellEnd))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isQuiet) 10.dp else 4.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = if (isQuiet) ObsidianWidgetPalette.SageAura else Color.Black,
                spotColor = if (isQuiet) ObsidianWidgetPalette.SageAura else Color.Black,
            )
            .clip(RoundedCornerShape(26.dp))
            .background(cardBrush)
            .border(
                width = 1.dp,
                color = if (isQuiet) ObsidianWidgetPalette.SageRim else ObsidianWidgetPalette.NeutralRim,
                shape = RoundedCornerShape(26.dp),
            )
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isQuiet) {
                                Brush.verticalGradient(
                                    listOf(ObsidianWidgetPalette.SubtleMedallionTop, ObsidianWidgetPalette.SubtleMedallionBottom),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(ObsidianWidgetPalette.DarkMedallionTop, ObsidianWidgetPalette.DarkMedallionBottom),
                                )
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (isQuiet) ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.55f) else ObsidianWidgetPalette.NeutralRim,
                            shape = CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = if (isQuiet) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                        contentDescription = headerTitle,
                        tint = if (isQuiet) ObsidianWidgetPalette.SageMoon else ObsidianWidgetPalette.WarmSun,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianWidgetPalette.TextPrimary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (quick30mActive) ObsidianWidgetPalette.ChipActive else ObsidianWidgetPalette.ChipIdle)
                        .border(
                            width = 1.dp,
                            color = if (quick30mActive) ObsidianWidgetPalette.SageBorderBright.copy(alpha = 0.7f) else ObsidianWidgetPalette.NeutralRim,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable(onClick = onToggleQuick30m)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = quickChipText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (quick30mActive) ObsidianWidgetPalette.SageMoon else ObsidianWidgetPalette.TextSecondary,
                        maxLines = 1,
                    )
                }
            }

            // Bottom 3 sculpted mode cards
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val items = listOf(
                    Triple(0, Icons.Outlined.LightMode, normalLabel),
                    Triple(1, Icons.Outlined.DarkMode, quietLabel),
                    Triple(2, Icons.Outlined.AutoAwesome, thirdLabel),
                )
                items.forEach { (idx, icon, label) ->
                    val active = selectedIndex == idx
                    val isNormalBtn = idx == 0
                    val activeBg = if (isNormalBtn) {
                        Brush.verticalGradient(listOf(Color(0xFF323631), Color(0xFF212421)))
                    } else {
                        Brush.verticalGradient(
                            listOf(ObsidianWidgetPalette.ModeBtnActiveTop, ObsidianWidgetPalette.ModeBtnActiveBottom),
                        )
                    }
                    val activeBorder = if (isNormalBtn) Color(0xFFDDD4C0) else ObsidianWidgetPalette.SageBorderBright
                    val activeTint = if (isNormalBtn) ObsidianWidgetPalette.WarmSun else ObsidianWidgetPalette.SageMoon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(70.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (active) {
                                    activeBg
                                } else {
                                    Brush.verticalGradient(
                                        listOf(ObsidianWidgetPalette.ModeBtnIdleTop, ObsidianWidgetPalette.ModeBtnIdleBottom),
                                    )
                                },
                            )
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) activeBorder else ObsidianWidgetPalette.NeutralRim,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectMode(idx) },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) activeTint else ObsidianWidgetPalette.TextSecondary,
                                modifier = Modifier.size(23.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) ObsidianWidgetPalette.TextPrimary else ObsidianWidgetPalette.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Widget One-Time Configuration ("Your quiet button.")
 */
@Composable
fun WidgetConfigureView(
    profiles: List<PreviewProfile>,
    onSave: () -> Unit,
    onBack: () -> Unit,
    language: QuietieLanguage = QuietieLanguage.EN,
) {
    val extra = LocalQuietieColors.current
    val isZhCn = language == QuietieLanguage.ZH_CN
    val isZhTw = language == QuietieLanguage.ZH_TW
    fun tr(en: String, zhCn: String, zhTw: String): String = when {
        isZhCn -> zhCn
        isZhTw -> zhTw
        else -> en
    }

    val options = remember(profiles) {
        profiles.filterNot { it.isReadOnly }.map { it.name }.ifEmpty { listOf("Quiet") }
    }
    var selectedProfile by remember(options) { mutableStateOf(options.first()) }
    val durations = listOf(
        tr("Until I turn it off", "直到我手动关闭", "直到我手動關閉"),
        tr("30 minutes", "30 分钟", "30 分鐘"),
        tr("1 hour", "1 小时", "1 小時"),
        tr("2 hours", "2 小时", "2 小時"),
    )
    var durationIdx by remember { mutableIntStateOf(0) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = tr("Your quiet button", "桌面快捷开关设置", "桌面快捷開關設定"), onBack = onBack) }

        item {
            Text(tr("Activate profile", "默认开启模式", "預設開啟模式"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    options.forEachIndexed { idx, name ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { selectedProfile = name },
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            if (selectedProfile == name) {
                                Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = extra.primaryButtonBg)
                            }
                        }
                        if (idx < options.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    }
                }
            }
        }

        item {
            Text(tr("Stay quiet for", "默认保持时长", "預設保持時長"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    durations.forEachIndexed { idx, d ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { durationIdx = idx },
                        ) {
                            Text(d, style = MaterialTheme.typography.bodyLarge)
                            if (durationIdx == idx) {
                                Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = extra.primaryButtonBg)
                            }
                        }
                        if (idx < durations.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    }
                }
            }
        }

        item {
            QuietiePillButton(
                text = tr("Save", "保存设置", "儲存設定"),
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                testTag = "wg05_save_widget",
            )
        }
    }
}

/**
 * Interactive Sounds & Haptics Library from Settings -> Sounds & haptics.
 * Every tone, ringtone, and haptic card supports instant 1-tap audition & stop directly in-place.
 */
@Composable
fun SoundsHubView(
    strings: QuietieStrings,
    onOpenSoundPicker: () -> Unit = {},
    onOpenRingtonePicker: () -> Unit = {},
    onOpenHapticPicker: () -> Unit = {},
    onBack: () -> Unit,
    language: QuietieLanguage = QuietieLanguage.EN,
    hasProAccess: Boolean = true,
    importedTones: List<Pair<String, String>> = emptyList(),
    importedRingtones: List<Pair<String, String>> = emptyList(),
    onPreviewSoundAsync: (name: String, isRingtone: Boolean, onResult: (PlaybackPreviewResult) -> Unit) -> Unit = { _, _, cb ->
        cb(PlaybackPreviewResult(true, "Preview", 1400L))
    },
    onPreviewHapticAsync: (name: String, onResult: (PlaybackPreviewResult) -> Unit) -> Unit = { _, cb ->
        cb(PlaybackPreviewResult(true, "Vibrated", 900L))
    },
    onStopPreview: () -> Unit = {},
    onImportCustomTone: (() -> Unit)? = null,
    onImportCustomRingtone: (() -> Unit)? = null,
    onRequirePro: () -> Unit = {},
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

    var tab by remember { mutableIntStateOf(0) }
    var playingKey by remember { mutableStateOf<String?>(null) }
    var previewWarningNote by remember { mutableStateOf<String?>(null) }
    var resetJob by remember { mutableStateOf<Job?>(null) }

    fun stopCurrentPreview() {
        resetJob?.cancel()
        resetJob = null
        playingKey = null
        onStopPreview()
    }

    fun triggerPreview(tabIndex: Int, name: String) {
        val key = "$tabIndex:$name"
        if (playingKey == key) {
            stopCurrentPreview()
            return
        }
        resetJob?.cancel()
        playingKey = key
        previewWarningNote = null

        val handleResult: (PlaybackPreviewResult) -> Unit = { res ->
            if (!res.started) {
                playingKey = null
                previewWarningNote = tr(
                    res.note,
                    "当前媒体与闹钟音量均为 0%，请调高音量后再试听。",
                    "目前媒體與鬧鐘音量皆為 0%，請調高音量後再試聽。",
                )
            } else {
                previewWarningNote = null
                resetJob?.cancel()
                resetJob = scope.launch {
                    delay(res.durationMs.coerceIn(650L, 6500L))
                    if (playingKey == key) {
                        playingKey = null
                    }
                }
            }
        }

        when (tabIndex) {
            0 -> onPreviewSoundAsync(name, false, handleResult)
            1 -> onPreviewSoundAsync(name, true, handleResult)
            else -> onPreviewHapticAsync(name, handleResult)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            resetJob?.cancel()
            onStopPreview()
        }
    }

    val toneItems = importedTones + QuietiePreviewFixtures.notificationTones
    val ringtoneItems = importedRingtones + QuietiePreviewFixtures.ringtones
    val hapticItems = QuietiePreviewFixtures.haptics

    val currentList = when (tab) {
        0 -> toneItems
        1 -> ringtoneItems
        else -> hapticItems
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SubViewHeader(
                title = strings.soundsAndHaptics,
                onBack = {
                    stopCurrentPreview()
                    onBack()
                },
            )
        }
        item {
            Text(
                text = tr(
                    "Tap any tone, ringtone, or vibration pattern below to preview it immediately. Tap again to stop.",
                    "点击任意提示音、铃声或震动模式即可立即试听体验，再次点击即可停止。",
                    "點擊任意提示音、鈴聲或震動模式即可立即試聽體驗，再次點擊即可停止。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            val tabLabels = listOf(
                tr("Tones (${toneItems.size})", "提示音 (${toneItems.size})", "提示音 (${toneItems.size})"),
                tr("Ringtones (${ringtoneItems.size})", "铃声 (${ringtoneItems.size})", "鈴聲 (${ringtoneItems.size})"),
                tr("Haptics (${hapticItems.size})", "震动 (${hapticItems.size})", "震動 (${hapticItems.size})"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { idx, label ->
                    val active = tab == idx
                    Surface(
                        onClick = {
                            if (tab != idx) {
                                stopCurrentPreview()
                                previewWarningNote = null
                                tab = idx
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("sounds_hub_tab_$idx"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (active) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (previewWarningNote != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.warningBg,
                    modifier = Modifier.fillMaxWidth().testTag("sounds_hub_volume_warning"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
        }

        // Import custom audio CTA on Tones & Ringtones tabs only (no dead button on Haptics)
        if (tab == 0 && onImportCustomTone != null) {
            item {
                QuietieCard(
                    cornerRadius = 16.dp,
                    containerColor = extra.checkboxFill.copy(alpha = 0.7f),
                    borderStroke = BorderStroke(1.dp, extra.primaryButtonBg.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = {
                        stopCurrentPreview()
                        if (hasProAccess) onImportCustomTone() else onRequirePro()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sounds_hub_import_tone"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = extra.primaryButtonBg,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = tr("Import local notification sound", "导入手机本地提示音", "匯入手機本機提示音"),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!hasProAccess) {
                            Surface(shape = RoundedCornerShape(50), color = extra.pebbleRingBg) {
                                Text(
                                    text = "Pro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.pebbleRingText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else if (tab == 1 && onImportCustomRingtone != null) {
            item {
                QuietieCard(
                    cornerRadius = 16.dp,
                    containerColor = extra.checkboxFill.copy(alpha = 0.7f),
                    borderStroke = BorderStroke(1.dp, extra.primaryButtonBg.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    onClick = {
                        stopCurrentPreview()
                        if (hasProAccess) onImportCustomRingtone() else onRequirePro()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sounds_hub_import_ringtone"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = extra.primaryButtonBg,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = tr("Import local call ringtone", "导入手机本地来电铃声", "匯入手機本機來電鈴聲"),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!hasProAccess) {
                            Surface(shape = RoundedCornerShape(50), color = extra.pebbleRingBg) {
                                Text(
                                    text = "Pro",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.pebbleRingText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        items(currentList, key = { "$tab:${it.first}" }) { (name, desc) ->
            val itemKey = "$tab:$name"
            val isPlaying = playingKey == itemKey
            val isProItem = desc.contains("Pro", ignoreCase = true)
            val cleanDesc = desc
                .replace(" · Free", "")
                .replace(" · Pro", "")
                .trim()
            val playingLabel = if (tab == 2) {
                tr("Vibrating preview...", "正在体验震动...", "正在體驗震動...")
            } else {
                tr("Playing preview... Tap to stop", "正在试听... 再次点击停止", "正在試聽... 再次點擊停止")
            }

            QuietieCard(
                cornerRadius = 16.dp,
                containerColor = if (isPlaying) extra.checkboxFill else MaterialTheme.colorScheme.surface,
                borderStroke = if (isPlaying) {
                    BorderStroke(1.2.dp, extra.primaryButtonBg)
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = { triggerPreview(tab, name) },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 62.dp)
                    .testTag("sounds_hub_item_${name.lowercase().replace(" ", "_")}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) extra.primaryButtonBg else extra.trackBg),
                    ) {
                        Icon(
                            imageVector = when {
                                isPlaying -> Icons.Outlined.Stop
                                tab == 2 -> Icons.Outlined.Vibration
                                else -> Icons.Outlined.PlayArrow
                            },
                            contentDescription = if (isPlaying) "Stop $name" else "Preview $name",
                            tint = if (isPlaying) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (isPlaying) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isPlaying) playingLabel else cleanDesc,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPlaying) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isProItem) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasProAccess) extra.trackBg else extra.pebbleRingBg,
                        ) {
                            Text(
                                text = "Pro",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasProAccess) MaterialTheme.colorScheme.onSurfaceVariant else extra.pebbleRingText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

