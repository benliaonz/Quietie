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
import com.example.poc.platform.QuietieWidgetThemeRenderer
import com.example.poc.platform.WidgetThemeSpec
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
                        text = tr("Quietie Brand Mark", "Quietie 品牌标识", "Quietie 品牌標誌"),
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
                        text = strings.slogan,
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
                        text = tr("Adaptive · Round · Quick Tile · Small", "自适应图标 · 圆形 · 快捷磁贴 · 迷你图标", "自適應圖示 · 圓形 · 快速設定磚 · 迷你圖示"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            QuietieCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(tr("Theme Palettes", "主题色板", "主題色板"), style = MaterialTheme.typography.titleMedium)
                    SwatchRow(tr("Zen (Default · Free)", "禅意浅色（默认 · 免费）", "禪意淺色（預設 · 免費）"), listOf(ZenBackground, ZenSageContainer, ZenPrimary, ZenPrimaryDeep)) {
                        onSelectTheme(QuietieThemeMode.ZEN)
                    }
                    SwatchRow(tr("Soft UI (Pro · Tactile Relief)", "柔光浮雕（Pro · 微立体）", "柔光浮雕（Pro · 微立體）"), listOf(SoftUiBackground, SoftUiSurface, SoftUiContainer, SoftUiPrimary)) {
                        onSelectTheme(QuietieThemeMode.SOFT_UI)
                    }
                    SwatchRow(tr("Midnight (Pro · Zero Neon)", "午夜石墨（Pro · 护眼深色）", "午夜石墨（Pro · 護眼深色）"), listOf(MidnightBackground, MidnightSurface, MidnightContainer, MidnightPrimaryButton)) {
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
 * Appearance dedicated screen — themes & system dark mode follow only
 */
@Composable
fun AppearanceView(
    themeMode: QuietieThemeMode,
    language: QuietieLanguage,
    onSelectTheme: (QuietieThemeMode) -> Unit,
    onBack: () -> Unit,
    hasProAccess: Boolean = true,
    onRequirePro: () -> Unit = {},
    followSystemDark: Boolean = false,
    onToggleFollowSystemDark: (Boolean) -> Unit = {},
) {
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
        item { SubViewHeader(title = tr("Appearance", "外观主题", "外觀主題"), onBack = onBack) }

        item {
            Text(
                text = tr("Tech & Neon", "硬核科技 · 赛博霓虹", "硬核科技 · 賽博霓虹"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = tr(
                    "Home screen widgets automatically match your selected theme.",
                    "桌面小组件配色会随你选择的主题自动同步变化。",
                    "桌面小工具配色會隨你選擇的主題自動同步變化。",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val techThemes = listOf(
                    Triple(
                        QuietieThemeMode.CYBER_NEON,
                        tr("Cyber Neon", "赛博霓虹", "賽博霓虹"),
                        tr("Carbon void, electric cyan & cyber magenta", "深黑碳纤 · 电光青蓝与赛博品红双色光环", "深黑碳纖 · 電光青藍與賽博品紅雙色光環"),
                    ),
                    Triple(
                        QuietieThemeMode.TITANIUM_STEALTH,
                        tr("Titanium Stealth", "钛金暗影", "鈦金暗影"),
                        tr("Brushed gunmetal & tactical action orange", "拉丝枪灰钛金 · 战术橙机械表冠", "拉絲槍灰鈦金 · 戰術橙機械錶冠"),
                    ),
                    Triple(
                        QuietieThemeMode.MATRIX_TERMINAL,
                        tr("Matrix Terminal", "矩阵绿光", "矩陣綠光"),
                        tr("Pitch-black OLED & phosphor emerald glow", "极夜纯黑 OLED · 荧光矩阵翡翠绿", "極夜純黑 OLED · 螢光矩陣翡翠綠"),
                    ),
                    Triple(
                        QuietieThemeMode.COBALT_MECHA,
                        tr("Cobalt Mecha", "钴蓝机甲", "鈷藍機甲"),
                        tr("Abyssal sapphire & arc-reactor cobalt", "深海钴蓝装甲 · 方舟反应堆冰蓝光束", "深海鈷藍裝甲 · 方舟反應堆冰藍光束"),
                    ),
                    Triple(
                        QuietieThemeMode.CRIMSON_OVERDRIVE,
                        tr("Crimson Overdrive", "赤焰超频", "赤焰超頻"),
                        tr("Forged carbon & laser redline crimson", "锻造碳黑 · 超跑红线激光赤焰", "鍛造碳黑 · 超跑紅線雷射赤焰"),
                    ),
                )
                techThemes.forEach { (mode, name, sub) ->
                    ThemeOptionCard(
                        mode = mode,
                        name = name,
                        subtitle = sub,
                        selected = mode == themeMode,
                        isLocked = false,
                        onClick = { onSelectTheme(mode) },
                    )
                }
            }
        }

        item {
            Text(
                text = tr("Youthful & Pastel", "粉彩少女主题", "粉彩少女主題"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val youthfulThemes = listOf(
                    Triple(
                        QuietieThemeMode.SAKURA_MILK,
                        tr("Sakura Milk", "樱花初雪", "櫻花初雪"),
                        tr("Porcelain blush & berry-rose moon", "奶油樱花粉 · 莓果玫瑰月牙", "奶油櫻花粉 · 莓果玫瑰月牙"),
                    ),
                    Triple(
                        QuietieThemeMode.LAVENDER_CLOUD,
                        tr("Lavender Cloud", "微风薰衣草", "微風薰衣草"),
                        tr("Pastel lilac mist & iris-violet", "梦幻香芋紫 · 鸢尾紫罗兰", "夢幻香芋紫 · 鳶尾紫羅蘭"),
                    ),
                    Triple(
                        QuietieThemeMode.MINT_CREAM,
                        tr("Mint Cream", "海盐薄荷", "海鹽薄荷"),
                        tr("Ice-mint ceramic & eucalyptus teal", "清爽薄荷冰 · 尤加利青绿", "清爽薄荷冰 · 尤加利青綠"),
                    ),
                    Triple(
                        QuietieThemeMode.PEACH_LATTE,
                        tr("Peach Latte", "蜜桃奶杏", "蜜桃奶杏"),
                        tr("Apricot cream & warm terracotta", "暖调蜜桃杏 · 烤奶橘棕", "暖調蜜桃杏 · 烤奶橘棕"),
                    ),
                    Triple(
                        QuietieThemeMode.VELVET_ROSE,
                        tr("Velvet Rose · Dark", "丝绒玫瑰 · 深色", "絲絨玫瑰 · 深色"),
                        tr("Plum-obsidian & soft sakura glow", "黑莓酒红暗夜 · 柔粉玫瑰光晕", "黑莓酒紅暗夜 · 柔粉玫瑰光暈"),
                    ),
                    Triple(
                        QuietieThemeMode.STARRY_LILAC,
                        tr("Starry Lilac · Dark", "星空香芋 · 深色", "星空香芋 · 深色"),
                        tr("Midnight indigo & luminous lilac", "午夜星空蓝紫 · 柔光淡紫月牙", "午夜星空藍紫 · 柔光淡紫月牙"),
                    ),
                )
                youthfulThemes.forEach { (mode, name, sub) ->
                    ThemeOptionCard(
                        mode = mode,
                        name = name,
                        subtitle = sub,
                        selected = mode == themeMode,
                        isLocked = false,
                        onClick = { onSelectTheme(mode) },
                    )
                }
            }
        }

        item {
            Text(
                text = tr("Classic Themes", "经典静谧主题", "經典靜謐主題"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val classicThemes = listOf(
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
                classicThemes.forEach { (mode, name, sub) ->
                    val isProTheme = mode == QuietieThemeMode.SOFT_UI || mode == QuietieThemeMode.MIDNIGHT
                    val isLocked = isProTheme && !hasProAccess
                    ThemeOptionCard(
                        mode = mode,
                        name = name,
                        subtitle = sub,
                        selected = !followSystemDark && mode == themeMode,
                        isLocked = isLocked,
                        onClick = { if (isLocked) onRequirePro() else onSelectTheme(mode) },
                    )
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
                                    "Applies to Classic themes only",
                                    "仅对经典静谧主题生效，科技与粉彩主题保持固定配色",
                                    "僅對經典靜謐主題生效，科技與粉彩主題保持固定配色",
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
    }
}

/**
 * Language dedicated screen — app display language selection only
 */
@Composable
fun LanguageView(
    language: QuietieLanguage,
    onSelectLanguage: (QuietieLanguage) -> Unit,
    onBack: () -> Unit,
) {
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
        item { SubViewHeader(title = tr("Language", "语言", "語言"), onBack = onBack) }

        item {
            Text(
                text = tr(
                    "Changes apply immediately across Quietie.",
                    "切换后会立即应用到 Quietie 全部界面。",
                    "切換後會立即套用到 Quietie 全部介面。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("language_option_${lang.name.lowercase()}"),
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

@Composable
private fun ThemeOptionCard(
    mode: QuietieThemeMode,
    name: String,
    subtitle: String,
    selected: Boolean,
    isLocked: Boolean,
    onClick: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val spec = remember(mode) { QuietieWidgetThemeRenderer.specFor(mode) }
    QuietieCard(
        cornerRadius = 15.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_option_${mode.name.lowercase()}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Circular 3-tone palette swatch preview (shell + dial well + crescent accent)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(spec.shellQuietStart), Color(spec.shellQuietEnd)),
                        ),
                    )
                    .border(1.25.dp, Color(spec.quietRim), CircleShape)
                    .padding(4.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(spec.dialWellFill))
                        .border(0.75.dp, Color(spec.quietRimBright).copy(alpha = 0.65f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = Color(spec.moonIcon),
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyLarge)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
                QuietieCheckbox(checked = selected)
            }
        }
    }
}

/**
 * Widget Gallery & Quick Settings Tile Setup (live theme-synced previews matching real Home Screen widgets)
 */
@Composable
fun WidgetsPreviewView(
    strings: QuietieStrings,
    themeMode: QuietieThemeMode = QuietieThemeMode.ZEN,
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

    val spec = remember(themeMode) { QuietieWidgetThemeRenderer.specFor(themeMode) }
    var previewClassicQuiet by remember { mutableStateOf(true) }
    var previewDeckSelected by remember { mutableIntStateOf(1) } // 0 = Normal, 1 = Quiet, 2 = 1h Quiet
    var previewDeckQuick30m by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = strings.widgetSetup, onBack = onBack) }

        // --- 1x1 Mini Dial ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = tr("1×1 Mini Dial · Synced to Theme", "1×1 迷你表盘 · 随主题变色", "1×1 迷你錶盤 · 隨主題變色"),
                    style = MaterialTheme.typography.titleMedium,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ThemedMiniDialTile(
                        spec = spec,
                        state = ThemedTileState.QUIET,
                        label = strings.stateQuiet,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedMiniDialTile(
                        spec = spec,
                        state = ThemedTileState.NORMAL,
                        label = strings.stateNormal,
                        modifier = Modifier.weight(1f),
                    )
                    ThemedMiniDialTile(
                        spec = spec,
                        state = ThemedTileState.CHECK,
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

        // --- 2x1 Classic Capsule ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr("2×1 Classic Capsule · Synced to Theme", "2×1 经典胶囊 · 随主题变色", "2×1 經典膠囊 · 隨主題變色"),
                    style = MaterialTheme.typography.titleMedium,
                )
                ThemedClassicCapsulePreview(
                    spec = spec,
                    isQuiet = previewClassicQuiet,
                    title = if (previewClassicQuiet) strings.stateQuiet else strings.stateNormal,
                    subtitle = if (previewClassicQuiet) {
                        tr("Priority", "重要提醒", "重要提醒")
                    } else {
                        tr("All on", "全部提醒", "全部提醒")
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

        // --- 4x2 Control Deck ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr("4×2 Mode Control Deck · Synced to Theme", "4×2 情景控制面板 · 随主题变色", "4×2 情景控制面板 · 隨主題變色"),
                    style = MaterialTheme.typography.titleMedium,
                )
                ThemedProfilesDeckPreview(
                    spec = spec,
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
                                listOf(Color(spec.shellQuietStart), Color(spec.shellQuietEnd)),
                            ),
                        )
                        .border(1.dp, Color(spec.quietRim), RoundedCornerShape(24.dp))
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
                                        listOf(Color(spec.medallionSubtleTop), Color(spec.medallionSubtleBottom)),
                                    ),
                                )
                                .border(1.dp, Color(spec.quietRimBright).copy(alpha = 0.6f), CircleShape),
                        ) {
                            QuietieLogoMark(size = 20.dp, tint = Color(spec.moonIcon))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Quietie · ${strings.stateQuiet}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(spec.textPrimary),
                            )
                            Text(
                                text = tr(
                                    "Instant status sync · Switch directly from Quick Settings",
                                    "状态实时同步 · 下拉通知栏即可一键切换，无需打开 App",
                                    "狀態即時同步 · 下拉通知列即可一鍵切換，無需開啟 App",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(spec.textMuted),
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class ThemedTileState { QUIET, NORMAL, CHECK }

@Composable
private fun ThemedMiniDialTile(
    spec: WidgetThemeSpec,
    state: ThemedTileState,
    label: String,
    modifier: Modifier = Modifier,
) {
    val shellBrush = when (state) {
        ThemedTileState.QUIET -> Brush.radialGradient(
            listOf(Color(spec.shellQuietStart), Color(spec.shellQuietMid), Color(spec.shellQuietEnd)),
        )
        ThemedTileState.NORMAL -> Brush.linearGradient(
            listOf(Color(spec.shellNormalStart), Color(spec.shellNormalEnd)),
        )
        ThemedTileState.CHECK -> Brush.linearGradient(
            listOf(Color(spec.shellCheckStart), Color(spec.shellCheckEnd)),
        )
    }
    val rimColor = when (state) {
        ThemedTileState.QUIET -> Color(spec.quietRim)
        ThemedTileState.NORMAL -> Color(spec.normalRim)
        ThemedTileState.CHECK -> Color(spec.checkRim)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(104.dp)
            .shadow(
                elevation = if (state == ThemedTileState.QUIET) 8.dp else 3.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = if (state == ThemedTileState.QUIET) Color(spec.quietAura) else Color.Black.copy(alpha = 0.2f),
                spotColor = if (state == ThemedTileState.QUIET) Color(spec.quietAura) else Color.Black.copy(alpha = 0.2f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(shellBrush)
            .border(1.dp, rimColor, RoundedCornerShape(24.dp))
            .padding(8.dp),
    ) {
        if (state == ThemedTileState.QUIET) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(spec.dialBezelTop), Color(spec.dialBezelBottom)),
                        ),
                    )
                    .border(1.dp, Color(spec.quietRimBright).copy(alpha = 0.65f), CircleShape)
                    .padding(5.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(spec.dialWellFill))
                        .border(0.75.dp, Color(spec.dialWellRim), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DarkMode,
                        contentDescription = label,
                        tint = Color(spec.moonIcon),
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color(spec.textQuietAccent),
                        maxLines = 1,
                    )
                }
            }
        } else {
            val icon = if (state == ThemedTileState.NORMAL) Icons.Rounded.WbSunny else Icons.Outlined.ErrorOutline
            val tint = if (state == ThemedTileState.NORMAL) Color(spec.sunIcon) else Color(spec.checkIcon)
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
                    color = if (state == ThemedTileState.NORMAL) Color(spec.textSecondary) else Color(spec.textCheck),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ThemedClassicCapsulePreview(
    spec: WidgetThemeSpec,
    isQuiet: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val shellBrush = if (isQuiet) {
        Brush.horizontalGradient(listOf(Color(spec.shellQuietStart), Color(spec.shellQuietEnd)))
    } else {
        Brush.horizontalGradient(listOf(Color(spec.shellNormalStart), Color(spec.shellNormalEnd)))
    }
    val rimColor = if (isQuiet) Color(spec.quietRim) else Color(spec.normalRim)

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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isQuiet) {
                            Brush.verticalGradient(
                                listOf(Color(spec.medallionQuietTop), Color(spec.medallionQuietBottom)),
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(Color(spec.medallionNormalTop), Color(spec.medallionNormalBottom)),
                            )
                        },
                    )
                    .border(
                        width = 1.dp,
                        color = if (isQuiet) Color(spec.medallionQuietRim) else Color(spec.normalRim),
                        shape = CircleShape,
                    ),
            ) {
                Icon(
                    imageVector = if (isQuiet) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                    contentDescription = title,
                    tint = if (isQuiet) Color(spec.medallionQuietIcon) else Color(spec.sunIcon),
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(spec.textPrimary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(spec.textMuted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isQuiet) Color(spec.switchTrackOn) else Color(spec.switchTrackOff))
                    .border(
                        width = 1.dp,
                        color = if (isQuiet) Color(spec.switchTrackOnRim) else Color(spec.switchTrackOffRim),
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
                                    listOf(Color(spec.switchThumbOnTop), Color(spec.switchThumbOnBottom)),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color(spec.switchThumbOffTop), Color(spec.switchThumbOffBottom)),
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
private fun ThemedProfilesDeckPreview(
    spec: WidgetThemeSpec,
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
        Brush.verticalGradient(listOf(Color(spec.shellQuietStart), Color(spec.shellQuietEnd)))
    } else {
        Brush.verticalGradient(listOf(Color(spec.shellNormalStart), Color(spec.shellNormalEnd)))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isQuiet) 8.dp else 3.dp,
                shape = RoundedCornerShape(26.dp),
                ambientColor = if (isQuiet) Color(spec.quietAura) else Color.Black.copy(alpha = 0.18f),
                spotColor = if (isQuiet) Color(spec.quietAura) else Color.Black.copy(alpha = 0.18f),
            )
            .clip(RoundedCornerShape(26.dp))
            .background(cardBrush)
            .border(
                width = 1.dp,
                color = if (isQuiet) Color(spec.quietRim) else Color(spec.normalRim),
                shape = RoundedCornerShape(26.dp),
            )
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    listOf(Color(spec.medallionSubtleTop), Color(spec.medallionSubtleBottom)),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(Color(spec.medallionNormalTop), Color(spec.medallionNormalBottom)),
                                )
                            },
                        )
                        .border(
                            width = 1.dp,
                            color = if (isQuiet) Color(spec.quietRimBright).copy(alpha = 0.65f) else Color(spec.normalRim),
                            shape = CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = if (isQuiet) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                        contentDescription = headerTitle,
                        tint = if (isQuiet) Color(spec.moonIcon) else Color(spec.sunIcon),
                        modifier = Modifier.size(19.dp),
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color(spec.textPrimary),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (quick30mActive) Color(spec.chipActiveFill) else Color(spec.chipIdleFill))
                        .border(
                            width = 1.dp,
                            color = if (quick30mActive) Color(spec.chipActiveRim) else Color(spec.chipIdleRim),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable(onClick = onToggleQuick30m)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = quickChipText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (quick30mActive) Color(spec.chipActiveText) else Color(spec.chipIdleText),
                        maxLines = 1,
                    )
                }
            }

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
                        Brush.verticalGradient(listOf(Color(spec.cardNormalActiveTop), Color(spec.cardNormalActiveBottom)))
                    } else {
                        Brush.verticalGradient(listOf(Color(spec.cardActiveTop), Color(spec.cardActiveBottom)))
                    }
                    val activeBorder = if (isNormalBtn) Color(spec.cardNormalActiveRim) else Color(spec.cardActiveRim)
                    val activeTint = if (isNormalBtn) Color(spec.cardNormalActiveIcon) else Color(spec.cardActiveIcon)
                    val activeTextColor = if (isNormalBtn) Color(spec.cardNormalActiveText) else Color(spec.cardActiveText)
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
                                        listOf(Color(spec.cardIdleTop), Color(spec.cardIdleBottom)),
                                    )
                                },
                            )
                            .border(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) activeBorder else Color(spec.cardIdleRim),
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
                                tint = if (active) activeTint else Color(spec.cardIdleIcon),
                                modifier = Modifier.size(23.dp),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) activeTextColor else Color(spec.cardIdleText),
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

    val options = remember(profiles, language) {
        profiles.filterNot { it.isReadOnly }
            .map { it.id to QuietieLocalization.profileName(it.id, it.name, language) }
            .ifEmpty { listOf("quiet" to QuietieLocalization.profileName("quiet", "Quiet", language)) }
    }
    var selectedProfile by remember(options) { mutableStateOf(options.first().first) }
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
                    options.forEachIndexed { idx, (id, displayName) ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { selectedProfile = id },
                        ) {
                            Text(displayName, style = MaterialTheme.typography.bodyLarge)
                            if (selectedProfile == id) {
                                Icon(Icons.Outlined.Check, contentDescription = tr("Selected", "已选中", "已選中"), tint = extra.primaryButtonBg)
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
                                Icon(Icons.Outlined.Check, contentDescription = tr("Selected", "已选", "已選"), tint = extra.primaryButtonBg)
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
            val displayName = if (tab == 2) {
                QuietieLocalization.hapticName(name, language)
            } else {
                QuietieLocalization.soundName(name, language)
            }
            val localizedDesc = when (tab) {
                0 -> QuietieLocalization.soundDescription(name, isRingtone = false, fallbackEn = desc, lang = language)
                1 -> QuietieLocalization.soundDescription(name, isRingtone = true, fallbackEn = desc, lang = language)
                else -> QuietieLocalization.hapticDescription(name, fallbackEn = desc, lang = language)
            }
            val cleanDesc = localizedDesc
                .replace(" · Free", "")
                .replace(" · 免费", "")
                .replace(" · 免費", "")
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
                            contentDescription = if (isPlaying) {
                                tr("Stop $displayName", "停止 $displayName", "停止 $displayName")
                            } else {
                                tr("Preview $displayName", "试听 $displayName", "試聽 $displayName")
                            },
                            tint = if (isPlaying) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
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

