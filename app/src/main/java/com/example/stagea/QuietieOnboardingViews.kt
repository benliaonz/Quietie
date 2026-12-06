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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalQuietieColors

/**
 * Full Supplement V1.1 Onboarding Flow (pp.2–4):
 * 0: ON-01 (1/4 Welcome)
 * 1: ON-02 (2/4 Choose your apps)
 * 2: ON-03 (3/4 Choose your people)
 * 3: ON-04A (4/4 Make it yours — Rule review)
 * 4: ON-04B (4/4 Make it work — Permissions + PER-01)
 * 5: ON-04C (Ready for quiet? — Guided Test)
 * 6: ON-05 (One tap. That is all. — 1×1 Widget + EX-02 fallback)
 * 7: ON-06 (Normal / You are ready. + Optional BI-01 Trial)
 */
@Composable
fun OnboardingPreviewView(
    strings: QuietieStrings,
    onOpenAddApps: () -> Unit,
    onOpenAddPeople: () -> Unit,
    onOpenNotificationRationale: () -> Unit,
    onOpenWidgetManualFallback: () -> Unit,
    onOpenTrialIntro: () -> Unit,
    onFinishToHomeNormal: () -> Unit,
    onBack: () -> Unit,
    dndGranted: Boolean = false,
    notificationAccessGranted: Boolean = false,
    onOpenDndSettings: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    var step by remember { mutableIntStateOf(0) }
    var selectedApps by remember { mutableStateOf(setOf("WhatsApp", "Gmail", "Calendar")) }
    var selectedPeople by remember { mutableStateOf(setOf("Emma", "Mum")) }
    var soundTested by remember { mutableStateOf(false) }
    var vibrationTested by remember { mutableStateOf(false) }

    val progressQuarter = when (step) {
        0 -> 1
        1 -> 2
        2 -> 3
        else -> 4
    }
    val stepIds = listOf("ON-01", "ON-02", "ON-03", "ON-04A", "ON-04B", "ON-04C", "ON-05", "ON-06")

    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SubViewHeader(
                title = "${strings.onboardingPreview} · ${stepIds[step]}",
                onBack = { if (step > 0) step -= 1 else onBack() },
            )
        }

        // 1/4 .. 4/4 progress indicator (p.2–3)
        if (step <= 4) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "$progressQuarter / 4",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stepIds[step],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        (1..4).forEach { q ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (q <= progressQuarter) extra.primaryButtonBg
                                        else MaterialTheme.colorScheme.outline,
                                    ),
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            ) {
                when (step) {
                    // ON-01 (p.2 & Approved Concept Image 3)
                    0 -> {
                        Spacer(modifier = Modifier.height(18.dp))
                        QuietieLogoMark(size = 112.dp, tint = extra.brandSage)
                        Spacer(modifier = Modifier.height(26.dp))
                        Text(
                            text = "Quiet on your terms.",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Stay connected to what matters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        Text(
                            text = "Private by design.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        QuietiePillButton(
                            text = "Get started",
                            onClick = { step = 1 },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "on01_get_started",
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(onClick = onFinishToHomeNormal) {
                            Text("Set up later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                        // ON-02 (p.2)
                        1 -> {
                            Text(
                                text = "Choose your apps.",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Suggested apps",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("WhatsApp", "Gmail", "Calendar", "WeChat", "Instagram").forEach { name ->
                                    val chosen = name in selectedApps
                                    QuietieCard(
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                        onClick = {
                                            selectedApps = if (chosen) selectedApps - name else selectedApps + name
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(name, style = MaterialTheme.typography.bodyLarge)
                                            QuietieCheckbox(checked = chosen)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(onClick = onOpenAddApps),
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp), tint = extra.primaryButtonBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Search or add other apps",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = extra.primaryButtonBg,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            QuietiePillButton(
                                text = "Continue · ${selectedApps.size} apps",
                                onClick = { step = 2 },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on02_continue",
                            )
                            TextButton(onClick = { step = 2 }) {
                                Text("Set up later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // ON-03 (p.2)
                        2 -> {
                            Text(
                                text = "Choose your people.",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Priority callers can reach you in Quiet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Emma", "Mum", "Dad").forEach { name ->
                                    val chosen = name in selectedPeople
                                    QuietieCard(
                                        cornerRadius = 14.dp,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
                                        onClick = {
                                            selectedPeople = if (chosen) selectedPeople - name else selectedPeople + name
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(name, style = MaterialTheme.typography.bodyLarge)
                                                    if (chosen) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Icon(Icons.Outlined.Star, contentDescription = "VIP", tint = extra.brandSage, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                                Text(
                                                    text = "Priority calls",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            QuietieCheckbox(checked = chosen)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(onClick = onOpenAddPeople),
                            ) {
                                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp), tint = extra.primaryButtonBg)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Choose from contacts",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = extra.primaryButtonBg,
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            QuietiePillButton(
                                text = "Continue",
                                onClick = { step = 3 },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on03_continue",
                            )
                            TextButton(onClick = { step = 3 }) {
                                Text("Skip for now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // ON-04A (p.3)
                        3 -> {
                            Text(
                                text = "Make it yours.",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Review your Quiet rules before granting access.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            SummaryRow("My Apps", if (selectedApps.isEmpty()) "None yet" else selectedApps.joinToString(", "))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            SummaryRow("My People (VIP)", if (selectedPeople.isEmpty()) "None yet" else selectedPeople.joinToString(", "))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            SummaryRow("Other apps", "System default")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            SummaryRow("Other callers", "Silent")
                            Spacer(modifier = Modifier.height(18.dp))
                            QuietiePillButton(
                                text = "Confirm rules",
                                onClick = { step = 4 },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04a_confirm",
                            )
                        }

                        // ON-04B (p.3)
                        4 -> {
                            Text(
                                text = "Make it work.",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Only Do Not Disturb access is needed. Everything else stays optional.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            PermissionCardRow(
                                title = "Do Not Disturb access · Required",
                                subtitle = "Applies Quietie's own Zen rule without altering other rules.",
                                badge = if (dndGranted) "Allowed ✓" else "Allow ›",
                                onClick = onOpenDndSettings,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            PermissionCardRow(
                                title = "Notification recognition · Optional",
                                subtitle = "Recognises alerts on-device with zero message text stored.",
                                badge = if (notificationAccessGranted) "Allowed ✓" else "Optional ›",
                                onClick = onOpenNotificationRationale,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            QuietiePillButton(
                                text = if (dndGranted) "Continue" else "Allow Do Not Disturb",
                                onClick = { if (dndGranted) step = 5 else onOpenDndSettings() },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04b_continue",
                            )
                            TextButton(onClick = { step = 5 }) {
                                Text("Set up later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // ON-04C (p.4)
                        5 -> {
                            Text(
                                text = "Ready for quiet?",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            GuidedTestContent(
                                soundTested = soundTested,
                                vibrationTested = vibrationTested,
                                onPlaySound = { soundTested = true },
                                onPlayVibration = { vibrationTested = true },
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            QuietiePillButton(
                                text = "Finish setup",
                                onClick = { step = 6 },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on04c_finish",
                            )
                            TextButton(onClick = { step = 6 }) {
                                Text("Skip tests", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // ON-05 (p.4)
                        6 -> {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = extra.widgetQuietBg,
                                modifier = Modifier.size(96.dp),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = extra.widgetQuietFg, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Quiet", style = MaterialTheme.typography.labelLarge, color = extra.widgetQuietFg)
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("One tap. That is all.", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add the free 1×1 Quiet button to your home screen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            QuietiePillButton(
                                text = "Add home screen widget",
                                onClick = onOpenWidgetManualFallback,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on05_add_widget",
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = { step = 7 }) {
                                Text("Maybe later", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "If your launcher does not support pinning, manual instructions (EX-02) appear automatically.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // ON-06 (p.4)
                        else -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Icon(Icons.Outlined.LightMode, contentDescription = "Normal", modifier = Modifier.size(34.dp))
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Normal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("You are ready.", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Quietie starts in Normal and never activates Quiet automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            QuietiePillButton(
                                text = "Go to Home",
                                onClick = onFinishToHomeNormal,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on06_go_home",
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            QuietiePillButton(
                                text = "Try Pro for 14 days",
                                style = QuietieButtonStyle.SECONDARY,
                                onClick = onOpenTrialIntro,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "on06_try_pro",
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Trial is optional. No card or automatic charge.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                }
            }
        }
    }
}

@Composable
fun GuidedTestContent(
    soundTested: Boolean,
    vibrationTested: Boolean,
    onPlaySound: () -> Unit,
    onPlayVibration: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        GuidedTestRow(
            title = "Notification sound",
            subtitle = if (soundTested) "Played locally" else "Local preview",
            actionLabel = "Play",
            onClick = onPlaySound,
        )
        GuidedTestRow(
            title = "Vibration",
            subtitle = if (vibrationTested) "Played locally" else "Local preview",
            actionLabel = "Play",
            onClick = onPlayVibration,
        )
        GuidedTestRow(
            title = "Priority call",
            subtitle = "Real cellular call needed on device",
            actionLabel = "Test",
            onClick = {},
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = extra.warningBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Call test: not tested · Quietie never marks real call delivery as passed without an actual call.",
                style = MaterialTheme.typography.labelSmall,
                color = extra.warningText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun GuidedTestRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(10.dp),
                color = extra.pillButtonBg,
                modifier = Modifier.defaultMinSize(minHeight = 36.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium, color = extra.pillButtonText)
                }
            }
        }
    }
}

@Composable
private fun OnboardingModeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    highlighted: Boolean = false,
) {
    val extra = LocalQuietieColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) extra.switchActiveFill else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 6.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun PermissionCardRow(
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(badge, style = MaterialTheme.typography.labelMedium, color = LocalQuietieColors.current.primaryButtonBg)
        }
    }
}
