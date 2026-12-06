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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * BRAND (p.1) — Approved Page 2 / Supplement Page 1 Q Logo + Monochrome & Small-size Review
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
                        text = "Approved Final Logo · Supplement V1.1 Page 1",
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

                    // Adaptive square, round, monochrome 24dp Tile, and small 18dp checks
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
                        text = "Adaptive · Round · Monochrome 24dp Tile · 18dp Small",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            QuietieCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Theme Palettes (V1.1 Updated CTAs)", style = MaterialTheme.typography.titleMedium)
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
 * ST-02 (p.15) — Appearance & Language dedicated screen
 */
@Composable
fun AppearanceLanguageView(
    themeMode: QuietieThemeMode,
    language: QuietieLanguage,
    onSelectTheme: (QuietieThemeMode) -> Unit,
    onSelectLanguage: (QuietieLanguage) -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var followSystemDark by remember { mutableStateOf(true) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "Appearance & language", onBack = onBack) }

        item {
            Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val themes = listOf(
                    Triple(QuietieThemeMode.ZEN, "Zen", "Free · Warm ivory & sage"),
                    Triple(QuietieThemeMode.ZEN_DARK, "Zen Dark", "Free · Basic dark mode"),
                    Triple(QuietieThemeMode.SOFT_UI, "Soft UI · Pro", "Pale blue-gray soft relief"),
                    Triple(QuietieThemeMode.MIDNIGHT, "Midnight · Pro", "Calm graphite, zero neon"),
                )
                themes.forEach { (mode, name, sub) ->
                    QuietieCard(
                        cornerRadius = 15.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        onClick = { onSelectTheme(mode) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(name, style = MaterialTheme.typography.bodyLarge)
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            QuietieCheckbox(checked = mode == themeMode)
                        }
                    }
                }
                QuietieCard(
                    cornerRadius = 15.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text("System light / dark", style = MaterialTheme.typography.bodyLarge)
                            Text("Auto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = followSystemDark, onCheckedChange = { followSystemDark = it })
                    }
                }
            }
        }

        item {
            Text("Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val langs = listOf(
                    QuietieLanguage.EN to "English",
                    QuietieLanguage.ZH_CN to "Simplified Chinese · 简体中文",
                    QuietieLanguage.ZH_TW to "Traditional Chinese · 繁體中文",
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
 * WG-01..04 & QS-01 (pp.12–13) — Widget Gallery & Quick Settings Tile Preview
 */
@Composable
fun WidgetsPreviewView(
    strings: QuietieStrings,
    onOpenConfigure: () -> Unit,
    onOpenManualFallback: () -> Unit,
    onBack: () -> Unit,
    onRequestPinWidget: () -> Unit = onOpenManualFallback,
) {
    val extra = LocalQuietieColors.current
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = strings.widgetSetup, onBack = onBack) }

        item {
            Text("1×1 Mini · Free (WG-01 / WG-02 / WG-03)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WidgetTileBox(
                    icon = Icons.Outlined.LightMode,
                    label = "Normal",
                    bg = MaterialTheme.colorScheme.surface,
                    fg = MaterialTheme.colorScheme.onSurface,
                )
                WidgetTileBox(
                    icon = Icons.Outlined.DarkMode,
                    label = "Quiet",
                    bg = extra.widgetQuietBg,
                    fg = extra.widgetQuietFg,
                )
                WidgetTileBox(
                    icon = Icons.Outlined.ErrorOutline,
                    label = "Check",
                    bg = MaterialTheme.colorScheme.surface,
                    fg = extra.warningText,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            QuietiePillButton(
                text = "Pin 1×1 widget to home screen",
                onClick = onRequestPinWidget,
                modifier = Modifier.fillMaxWidth(),
                testTag = "wg01_pin_widget",
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietiePillButton(
                    text = "Configure (WG-05)",
                    style = QuietieButtonStyle.SECONDARY,
                    onClick = onOpenConfigure,
                    modifier = Modifier.weight(1f),
                )
                QuietiePillButton(
                    text = "Manual guide (EX-02)",
                    style = QuietieButtonStyle.OUTLINED,
                    onClick = onOpenManualFallback,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Text("2×1 Classic · Pro (WG-04)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = extra.widgetQuietBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = extra.widgetQuietFg)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Quiet", style = MaterialTheme.typography.titleMedium, color = extra.widgetQuietFg)
                    }
                    Text("Tap to switch", style = MaterialTheme.typography.bodySmall, color = extra.widgetQuietFg.copy(alpha = 0.85f))
                }
            }
        }

        item {
            Text("4×2 Profiles · Pro (WG-04)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quietie · Active: Quiet", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("Normal" to false, "Quiet" to true, "Meeting" to false).forEach { (name, active) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) extra.widgetQuietBg else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) extra.widgetQuietFg else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Quick Settings Tile · Free (QS-01)", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = extra.widgetQuietBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    QuietieLogoMark(size = 24.dp, tint = extra.widgetQuietFg)
                    Column {
                        Text("Quietie · Quiet", style = MaterialTheme.typography.titleSmall, color = extra.widgetQuietFg)
                        Text(
                            text = "Native Quick Settings sync · No app launch on routine toggle (Stage B/C)",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.widgetQuietFg.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTileBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bg: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier.size(90.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
        }
    }
}

/**
 * WG-05 (p.13) — Widget One-Time Configuration ("Your quiet button.")
 */
@Composable
fun WidgetConfigureView(
    profiles: List<PreviewProfile>,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    var selectedProfile by remember { mutableStateOf("Quiet") }
    var duration by remember { mutableStateOf("Until I turn it off") }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = "Your quiet button.", onBack = onBack) }

        item {
            Text("Activate", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    val options = profiles.filterNot { it.isReadOnly }.map { it.name } + listOf("Meeting · Pro")
                    options.distinct().forEachIndexed { idx, name ->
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
            Text("Stay quiet for", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    val durations = listOf("Until I turn it off", "30 minutes", "1 hour", "2 hours")
                    durations.forEachIndexed { idx, d ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { duration = d },
                        ) {
                            Text(d, style = MaterialTheme.typography.bodyLarge)
                            if (duration == d) {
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
                text = "Save widget",
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                testTag = "wg05_save_widget",
            )
        }
    }
}

/**
 * AU-01 / AU-02 / HP-01 Hub (p.11) from Settings -> Sounds & haptics
 */
@Composable
fun SoundsHubView(
    strings: QuietieStrings,
    onOpenSoundPicker: () -> Unit,
    onOpenRingtonePicker: () -> Unit,
    onOpenHapticPicker: () -> Unit,
    onBack: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    val extra = LocalQuietieColors.current

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SubViewHeader(title = strings.soundsAndHaptics, onBack = onBack) }
        item {
            Text(
                text = "12 original synthesized calm tones, 8 ringtones, 8 haptics, plus SAF audio import. Shared sound identity across profiles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf("Tones (12)", "Ringtones (8)", "Haptics (8)").forEachIndexed { idx, label ->
                    val active = tab == idx
                    Surface(
                        onClick = { tab = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
        item {
            QuietiePillButton(
                text = when (tab) {
                    0 -> "Open Notification Sound Picker (AU-01)"
                    1 -> "Open Call Ringtone Picker (AU-02)"
                    else -> "Open Vibration Pattern Picker (HP-01)"
                },
                style = QuietieButtonStyle.SECONDARY,
                onClick = {
                    when (tab) {
                        0 -> onOpenSoundPicker()
                        1 -> onOpenRingtonePicker()
                        else -> onOpenHapticPicker()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val list = when (tab) {
            0 -> QuietiePreviewFixtures.notificationTones
            1 -> QuietiePreviewFixtures.ringtones
            else -> QuietiePreviewFixtures.haptics
        }
        items(list) { (name, desc) ->
            QuietieCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                    Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
