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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
) {
    val extra = LocalQuietieColors.current
    var selected by remember { mutableStateOf(initialSelection) }
    var previewOnSelect by remember { mutableStateOf(true) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.background) {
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
                    Text("Preview on selection", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = previewOnSelect, onCheckedChange = { previewOnSelect = it })
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            val fullList = listOf("System Default" to "Use Android default") + extraImportedItems + items
            fullList.forEach { (name, desc) ->
                val isSelected = selected == name
                val dupes = duplicateLookup(name)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selected = name
                            if (previewOnSelect || !showPreviewToggle) {
                                onPreviewItem(name)
                            }
                        }
                        .padding(vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isSelected) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = extra.primaryButtonBg)
                        }
                    }
                    if (isSelected && dupes.isNotEmpty()) {
                        Text(
                            text = "Also used by ${dupes.joinToString(", ")}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.primaryButtonBg,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
            RuleSheetRow(
                label = proImportLabel,
                value = if (onImportCustomAudio != null) "Choose file ›" else "Pro ›",
                onClick = { onImportCustomAudio?.invoke() },
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(
                text = "Done",
                onClick = {
                    onSelectDone(selected)
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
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
 * Streamlined 1-step DND Access Sheet — asks only for the single required Android permission
 * and automatically completes Quiet activation as soon as the user returns from Android Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickDndAccessSheet(
    actionSummary: String,
    onOpenDndSettings: () -> Unit,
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
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(extra.switchActiveFill),
            ) {
                QuietieLogoMark(size = 26.dp, tint = extra.primaryButtonBg)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text("One quick permission.", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Turn on Quietie in Android's Do Not Disturb settings once. $actionSummary starts automatically when you return.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            QuietieCard(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = extra.primaryButtonBg,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "100% on-device · Never alters your other Android rules.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            QuietiePillButton(
                text = "Allow in Android Settings",
                onClick = onOpenDndSettings,
                modifier = Modifier.fillMaxWidth(),
                testTag = "dnd_quick_allow_button",
            )
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(
                text = "Not now",
                style = QuietieButtonStyle.OUTLINED,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                testTag = "dnd_quick_dismiss_button",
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
) {
    val extra = LocalQuietieColors.current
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
                modifier = Modifier.size(76.dp).clip(CircleShape).background(extra.switchActiveFill),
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
            Spacer(modifier = Modifier.height(14.dp))
            QuietiePillButton(text = strings.unlockPro, onClick = onUnlockPreview, modifier = Modifier.fillMaxWidth(), testTag = "bi02_unlock_pro")
            Spacer(modifier = Modifier.height(8.dp))
            QuietiePillButton(text = "Start 14-day trial (BI-01)", style = QuietieButtonStyle.SECONDARY, onClick = onOpenTrial, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onDismiss) { Text(strings.continueFree, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                TextButton(onClick = onDismiss) { Text(strings.restorePurchase, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
                    "Need help with Android DND, OEM battery settings, or widgets? Use Health Check (DG-01) to inspect live permission status, or Restore original settings (ST-03) before uninstalling."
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
