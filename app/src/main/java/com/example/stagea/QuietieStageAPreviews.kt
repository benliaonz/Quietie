package com.example.stagea

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.QuietieTheme
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.ceramicPuck
import com.example.ui.theme.frostedPorcelainCard

@Composable
private fun PreviewHomeShell(
    themeMode: QuietieThemeMode,
    effectiveState: PreviewEffectiveState,
    activeQuickDuration: String? = null,
    segment: HomeSegment = HomeSegment.APPS,
) {
    val strings = stringsFor(QuietieLanguage.EN)
    QuietieTheme(mode = themeMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                HomeTabScreen(
                    effectiveState = effectiveState,
                    activeProfileName = "Quiet",
                    activeQuickDuration = activeQuickDuration,
                    segment = segment,
                    apps = QuietiePreviewFixtures.initialApps,
                    people = QuietiePreviewFixtures.initialPeople,
                    otherAppsPolicy = OtherRulePolicy.SYSTEM_DEFAULT,
                    otherCallersPolicy = OtherRulePolicy.SILENT,
                    strings = strings,
                    onToggleMainSwitch = {},
                    onSelectSegment = {},
                    onOpenQuickQuiet = {},
                    onOpenHealthCheck = {},
                    onOpenAddApps = {},
                    onOpenAddPeople = {},
                    onInlineUpdateAppBehavior = { _, _ -> },
                    onInlineUpdatePersonBehavior = { _, _ -> },
                    onSelectApp = {},
                    onSelectPerson = {},
                    onOpenOtherRules = {},
                    onOpenStageAReview = {},
                )
            }
            QuietieFloatingBottomDock(
                activeTab = MainTab.HOME,
                strings = strings,
                onSelect = {},
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

// ============================================================================
// 1. Home Screen Previews — Zen Light & Midnight Dark (Quiet / Normal / Timed / Check)
// ============================================================================

@Preview(name = "Home · Zen Light · Quiet (HM-02)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeZenQuiet() {
    PreviewHomeShell(themeMode = QuietieThemeMode.ZEN, effectiveState = PreviewEffectiveState.QUIET)
}

@Preview(name = "Home · Midnight Dark · Quiet (HM-02)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeMidnightQuiet() {
    PreviewHomeShell(themeMode = QuietieThemeMode.MIDNIGHT, effectiveState = PreviewEffectiveState.QUIET)
}

@Preview(name = "Home · Zen Light · Normal (HM-01)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeZenNormal() {
    PreviewHomeShell(themeMode = QuietieThemeMode.ZEN, effectiveState = PreviewEffectiveState.NORMAL)
}

@Preview(name = "Home · Zen Light · Timed Quick Quiet", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeZenTimed() {
    PreviewHomeShell(
        themeMode = QuietieThemeMode.ZEN,
        effectiveState = PreviewEffectiveState.QUIET,
        activeQuickDuration = "10:30 PM",
    )
}

@Preview(name = "Home · Midnight Dark · Check (HM-04)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewHomeMidnightCheck() {
    PreviewHomeShell(themeMode = QuietieThemeMode.MIDNIGHT, effectiveState = PreviewEffectiveState.CHECK)
}

// ============================================================================
// 2. Onboarding (1–4) Preview
// ============================================================================

@Preview(name = "Onboarding · Zen Light (ON-01..06)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun PreviewOnboardingZen() {
    QuietieTheme(mode = QuietieThemeMode.ZEN) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 22.dp, vertical = 14.dp),
        ) {
            OnboardingPreviewView(
                strings = stringsFor(QuietieLanguage.EN),
                onOpenAddApps = {},
                onOpenAddPeople = {},
                onOpenNotificationRationale = {},
                onOpenWidgetManualFallback = {},
                onOpenTrialIntro = {},
                onFinishToHomeNormal = {},
                onBack = {},
            )
        }
    }
}

// ============================================================================
// 3. App Detail (APP-02), Person Detail (PE-02), and Conflict (CF-01) Card Previews
// ============================================================================

@Preview(name = "App & Person Detail · Warm Porcelain (APP-02 / PE-02)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
fun PreviewDetailCardsZen() {
    QuietieTheme(mode = QuietieThemeMode.ZEN) {
        val extra = LocalQuietieColors.current
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(22.dp),
        ) {
            Text("WhatsApp · APP-02", style = MaterialTheme.typography.titleLarge)
            listOf(
                Triple("Ring", "Sound, optional vibration", true),
                Triple("Vibrate", "No sound", false),
                Triple("Silent", "Keep notification", false),
                Triple("System default", "Do not override", false),
            ).forEach { (title, desc, selected) ->
                QuietieCard(
                    cornerRadius = 18.dp,
                    containerColor = if (selected) extra.checkboxFill else null,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        QuietieCheckbox(checked = selected)
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Emma · PE-02 (VIP)", style = MaterialTheme.typography.titleLarge)
            QuietieCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(extra.pebbleRingBg),
                        ) {
                            Text("E", style = MaterialTheme.typography.titleMedium, color = extra.pebbleRingText)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Always Reach Me", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(Icons.Outlined.Star, contentDescription = null, tint = extra.brandSage, modifier = Modifier.size(16.dp))
                            }
                            Text("Priority phone calls · Sunrise", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    QuietieCheckbox(checked = true)
                }
            }
        }
    }
}

@Preview(name = "Conflict Sheet · Warm Porcelain (CF-01 / BS-01)", showBackground = true, widthDp = 390, heightDp = 500)
@Composable
fun PreviewConflictSheetZen() {
    QuietieTheme(mode = QuietieThemeMode.ZEN) {
        val extra = LocalQuietieColors.current
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(24.dp),
        ) {
            Text("Two rules overlap.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            QuietieCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("WhatsApp · App rule", style = MaterialTheme.typography.bodyMedium)
                    Text("Silent", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            QuietieCard(cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Emma · Personal rule", style = MaterialTheme.typography.bodyMedium)
                    Text("Ring", style = MaterialTheme.typography.labelMedium, color = extra.primaryButtonBg)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Let Emma through?", style = MaterialTheme.typography.headlineMedium)
            QuietiePillButton(text = "Allow Emma", onClick = {}, modifier = Modifier.fillMaxWidth())
            QuietiePillButton(text = "Keep WhatsApp silent", style = QuietieButtonStyle.SECONDARY, onClick = {}, modifier = Modifier.fillMaxWidth())
            Text(
                text = "Applies to this profile only. Sender-level filtering requires Stage B verification.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ============================================================================
// 4. Glance-Style 1×1 & 2×1 Widget Previews (WG-01..04 · Light & Dark)
// ============================================================================

@Preview(name = "Widgets 1×1 & 2×1 · Zen Light & Midnight Dark", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
fun PreviewGlanceWidgets() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
        QuietieTheme(mode = QuietieThemeMode.ZEN) {
            WidgetPreviewBlock(title = "Zen Light · 1×1 (Free) & 2×1 (Pro)")
        }
        QuietieTheme(mode = QuietieThemeMode.MIDNIGHT) {
            WidgetPreviewBlock(title = "Midnight Dark · 1×1 (Free) & 2×1 (Pro)")
        }
    }
}

@Composable
private fun WidgetPreviewBlock(title: String) {
    val extra = LocalQuietieColors.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // 1×1 Normal
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .size(86.dp)
                    .frostedPorcelainCard(cornerRadius = 22.dp),
            ) {
                Icon(Icons.Outlined.LightMode, contentDescription = "Normal", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Normal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            // 1×1 Quiet
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .size(86.dp)
                    .ceramicPuck(cornerRadius = 22.dp, fillOverride = extra.widgetQuietBg),
            ) {
                Icon(Icons.Filled.DarkMode, contentDescription = "Quiet", tint = extra.widgetQuietFg, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Quiet", style = MaterialTheme.typography.labelMedium, color = extra.widgetQuietFg)
            }
            // 1×1 Check
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = extra.warningBg,
                modifier = Modifier.size(86.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Outlined.ErrorOutline, contentDescription = "Check", tint = extra.warningText, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Check", style = MaterialTheme.typography.labelMedium, color = extra.warningText)
                }
            }
        }
        // 2×1 Classic Widget
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .ceramicPuck(cornerRadius = 22.dp, fillOverride = extra.widgetQuietBg)
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = extra.widgetQuietFg, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Quiet", style = MaterialTheme.typography.titleMedium, color = extra.widgetQuietFg)
            }
            Text("Tap to switch", style = MaterialTheme.typography.labelMedium, color = extra.widgetQuietFg.copy(alpha = 0.85f))
        }
    }
}
