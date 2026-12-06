package com.example.stagea

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.PebblePillVariant
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.tactilePebblePill

/**
 * HM-01 (Normal), HM-02 (Quiet/Apps), HM-03 (Quiet/People), HM-04 (Check/Limited)
 * Final Warm Porcelain & Minimal Monogram Home Screen:
 * - Minimalist top-left sage Q monogram ONLY (no redundant Quietie text beside it)
 * - Recessed ceramic dish (204dp) + floating warm porcelain hero puck (168dp) + radial sage glow
 * - Subtle tactile pill `Quick Quiet >`
 * - Tactile recessed segmented track (`My Apps` / `My People` / circular `+` puck)
 * - Translucent Frosted Porcelain Card (22dp radius, 1dp top specular rim, zero harsh dividers)
 * - Dimensional app icons + soft-pebble tactile pills (`Ring · Dew`, `Vibrate`, `Silent`, `Default`)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeTabScreen(
    effectiveState: PreviewEffectiveState,
    activeProfileName: String,
    activeQuickDuration: String?,
    segment: HomeSegment,
    apps: List<PreviewAppRule>,
    people: List<PreviewPersonRule>,
    otherAppsPolicy: OtherRulePolicy,
    otherCallersPolicy: OtherRulePolicy,
    strings: QuietieStrings,
    onToggleMainSwitch: () -> Unit,
    onSelectSegment: (HomeSegment) -> Unit,
    onOpenQuickQuiet: () -> Unit,
    onOpenHealthCheck: () -> Unit,
    onOpenAddApps: () -> Unit,
    onOpenAddPeople: () -> Unit,
    onInlineUpdateAppBehavior: (String, AlertBehavior) -> Unit,
    onInlineUpdatePersonBehavior: (String, AlertBehavior) -> Unit,
    onSelectApp: (PreviewAppRule) -> Unit,
    onSelectPerson: (PreviewPersonRule) -> Unit,
    onOpenOtherRules: () -> Unit,
    onOpenStageAReview: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    val isMutedList = effectiveState == PreviewEffectiveState.NORMAL ||
        effectiveState == PreviewEffectiveState.CHECK ||
        effectiveState == PreviewEffectiveState.LIMITED

    LazyColumn(
        contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Minimalist Top Header: ONLY the clean open circular sage `Q` monogram on top left
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
            ) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onOpenStageAReview,
                        )
                        .testTag("home_q_monogram"),
                ) {
                    QuietieLogoMark(size = 38.dp, tint = extra.brandSage)
                }

                if (activeQuickDuration != null && effectiveState == PreviewEffectiveState.QUIET) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .tactilePebblePill(variant = PebblePillVariant.QUICK_QUIET)
                            .clickable(onClick = onOpenQuickQuiet)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = "Until $activeQuickDuration",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Recessed Ceramic Dish + Floating Porcelain Hero Switch + Subtle `Quick Quiet >` Pill
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 22.dp),
            ) {
                QuietieCentralSwitch(
                    state = effectiveState,
                    activeProfileName = activeProfileName,
                    strings = strings,
                    onToggle = onToggleMainSwitch,
                )
                Spacer(modifier = Modifier.height(14.dp))

                when (effectiveState) {
                    PreviewEffectiveState.CHECK, PreviewEffectiveState.LIMITED -> {
                        Surface(
                            onClick = onOpenHealthCheck,
                            shape = RoundedCornerShape(50),
                            color = extra.warningBg,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 36.dp)
                                .testTag("hm04_check_banner"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "Check access before activating ›",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = extra.warningText,
                                )
                            }
                        }
                    }

                    PreviewEffectiveState.NORMAL -> {
                        Text(
                            text = strings.savedInactiveBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        QuickQuietPill(
                            text = "${strings.quickQuiet}  ›",
                            onClick = onOpenQuickQuiet,
                        )
                    }

                    else -> {
                        QuickQuietPill(
                            text = if (activeQuickDuration != null) {
                                "${strings.quickQuiet} · $activeQuickDuration  ›"
                            } else {
                                "${strings.quickQuiet}  ›"
                            },
                            onClick = onOpenQuickQuiet,
                        )
                    }
                }
            }
        }

        // Tactile Recessed Segmented Track (`My Apps` / `My People` / circular `+` button)
        item {
            RecessedSegmentedBar(
                segment = segment,
                appsLabel = strings.myApps,
                peopleLabel = strings.myPeople,
                onSelectSegment = onSelectSegment,
                onAddClick = {
                    if (segment == HomeSegment.APPS) onOpenAddApps() else onOpenAddPeople()
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Translucent Frosted Porcelain Card (`22.dp` radius, 1dp top specular rim, zero harsh dividers)
        item {
            QuietieCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (segment == HomeSegment.APPS) {
                        val sortedApps = apps.sortedByDescending { it.pinned }
                        sortedApps.forEach { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectApp(app) }
                                    .padding(vertical = 2.dp)
                                    .testTag("app_row_${app.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    DimensionalAppIcon(app = app)
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.padding(end = 8.dp)) {
                                        Text(
                                            text = app.name,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 16.sp,
                                            ),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        if (app.pausedByFreeCap) {
                                            Text(
                                                text = "Saved, paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                TactileRulePebble(
                                    itemName = app.name,
                                    behavior = app.behavior,
                                    soundName = app.soundName,
                                    muted = isMutedList,
                                    strings = strings,
                                    onCycleBehavior = {
                                        onInlineUpdateAppBehavior(app.id, nextAlertBehavior(app.behavior))
                                    },
                                )
                            }
                        }

                        // Subtle unmanaged apps policy row (no harsh divider)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenOtherRules)
                                .padding(top = 4.dp)
                                .testTag("all_other_apps_row"),
                        ) {
                            Text(
                                text = strings.allOtherApps,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${if (otherAppsPolicy == OtherRulePolicy.SILENT) strings.behaviorSilent else strings.systemDefault} ›",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        people.forEach { person ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectPerson(person) }
                                    .padding(vertical = 2.dp)
                                    .testTag("person_row_${person.id}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(extra.pebbleRingBg),
                                    ) {
                                        Text(
                                            text = person.initial,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                            color = extra.pebbleRingText,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.padding(end = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = person.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                            if (person.isVip) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Icon(
                                                    imageVector = Icons.Outlined.Star,
                                                    contentDescription = "VIP",
                                                    tint = extra.brandSage,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                            }
                                        }
                                        if (person.pausedByFreeCap) {
                                            Text(
                                                text = "Saved, paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                TactileRulePebble(
                                    itemName = person.name,
                                    behavior = person.behavior,
                                    soundName = person.ringtoneName,
                                    muted = isMutedList,
                                    strings = strings,
                                    onCycleBehavior = {
                                        onInlineUpdatePersonBehavior(person.id, nextAlertBehavior(person.behavior))
                                    },
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenOtherRules)
                                .padding(top = 4.dp)
                                .testTag("all_other_callers_row"),
                        ) {
                            Text(
                                text = "All other callers",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${if (otherCallersPolicy == OtherRulePolicy.SILENT) strings.behaviorSilent else strings.systemDefault} ›",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickQuietPill(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .tactilePebblePill(variant = PebblePillVariant.QUICK_QUIET)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("quick_quiet_button"),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 13.5.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
        )
    }
}

private fun nextAlertBehavior(current: AlertBehavior): AlertBehavior = when (current) {
    AlertBehavior.RING -> AlertBehavior.VIBRATE
    AlertBehavior.VIBRATE -> AlertBehavior.SILENT
    AlertBehavior.SILENT -> AlertBehavior.DEFAULT
    AlertBehavior.DEFAULT -> AlertBehavior.RING
}

/**
 * PR-01 (p.9) — Profiles Overview using frosted porcelain floating cards (Normal & Quiet only by default)
 */
@Composable
fun ProfilesTabScreen(
    effectiveState: PreviewEffectiveState,
    activeProfileId: String,
    profiles: List<PreviewProfile>,
    strings: QuietieStrings,
    onSelectProfile: (PreviewProfile) -> Unit,
    onCreateProfile: () -> Unit,
    onDeleteCustomProfile: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = strings.tabProfiles,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.chooseProfile,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val isActive = (profile.id == "normal" && effectiveState == PreviewEffectiveState.NORMAL) ||
                (profile.id == activeProfileId && effectiveState == PreviewEffectiveState.QUIET)
            QuietieCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                onClick = { onSelectProfile(profile) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_row_${profile.id}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = profile.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!profile.isBuiltIn) {
                            IconButton(
                                onClick = { onDeleteCustomProfile(profile.id) },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        QuietieCheckbox(checked = isActive)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            QuietiePillButton(
                text = "Create profile",
                style = QuietieButtonStyle.SECONDARY,
                onClick = onCreateProfile,
                modifier = Modifier.fillMaxWidth(),
                testTag = "pr01_create_profile",
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Custom profiles are optional. ${strings.normalReadOnlyNote}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * SC-01 (p.9 Empty State) & EX-03 (p.21 Active Schedule List)
 */
@Composable
fun ScheduleTabScreen(
    schedules: List<PreviewSchedule>,
    manualOverrideUntil: String?,
    strings: QuietieStrings,
    onAddSchedule: () -> Unit,
    onToggleSchedule: (String) -> Unit,
    onEndManualQuiet: () -> Unit,
    onAddSampleSchedule: () -> Unit,
    onOpenHelp: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = strings.tabSchedule,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.automaticQuiet,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        if (manualOverrideUntil != null) {
            item {
                QuietieCard(
                    cornerRadius = 20.dp,
                    containerColor = extra.pebbleRingBg.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Manual Quiet active until $manualOverrideUntil",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "At expiry, Quietie checks which schedule applies now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        QuietiePillButton(
                            text = "End manual quiet",
                            style = QuietieButtonStyle.OUTLINED,
                            onClick = onEndManualQuiet,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "ex03_end_manual_quiet",
                        )
                    }
                }
            }
        }

        if (schedules.isEmpty()) {
            item {
                QuietieCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 28.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(extra.switchIdleFill),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No schedules yet.", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set quiet hours for sleep or meetings. Manual Quiet always wins while active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        QuietiePillButton(
                            text = "Add schedule",
                            onClick = onAddSchedule,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "sc01_add_schedule",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = onOpenHelp) {
                                Text("Learn more", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = onAddSampleSchedule) {
                                Text("Preview EX-03 list", color = extra.primaryButtonBg)
                            }
                        }
                    }
                }
            }
        } else {
            items(schedules, key = { it.id }) { sch ->
                QuietieCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sch.name,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            )
                            val span = "${sch.startTime}–${sch.endTime}" + if (sch.overnight) " (+1d)" else ""
                            Text(
                                text = "${sch.profileName} · $span",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = sch.enabled, onCheckedChange = { onToggleSchedule(sch.id) })
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                QuietiePillButton(
                    text = "Add schedule",
                    style = QuietieButtonStyle.SECONDARY,
                    onClick = onAddSchedule,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ex03_add_schedule",
                )
            }
        }
    }
}

/**
 * ST-01 (p.15) — 9 Frosted Porcelain Floating Rows + Discreet Stage A Review Trigger
 */
@Composable
fun SettingsTabScreen(
    themeMode: QuietieThemeMode,
    language: QuietieLanguage,
    entitlement: EntitlementPreviewMode,
    strings: QuietieStrings,
    onNavigateSub: (SettingsSubRoute) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenStageAReview: () -> Unit,
) {
    val themeName = when (themeMode) {
        QuietieThemeMode.ZEN -> "Zen Light"
        QuietieThemeMode.ZEN_DARK -> "Basic Dark"
        QuietieThemeMode.SOFT_UI -> "Soft UI"
        QuietieThemeMode.MIDNIGHT -> "Midnight"
    }
    val proBadge = when (entitlement) {
        EntitlementPreviewMode.FREE -> "$4.99 ›"
        EntitlementPreviewMode.TRIAL_ACTIVE -> "14d Trial ›"
        EntitlementPreviewMode.TRIAL_EXPIRED -> "Trial ended ›"
        EntitlementPreviewMode.PRO_OWNED -> "Unlocked ›"
    }

    val rows = listOf(
        Triple(strings.appearance, "$themeName ›") { onNavigateSub(SettingsSubRoute.APPEARANCE_LANGUAGE) },
        Triple(strings.language, "${language.displayName} ›") { onNavigateSub(SettingsSubRoute.APPEARANCE_LANGUAGE) },
        Triple(strings.soundsAndHaptics, "›") { onNavigateSub(SettingsSubRoute.SOUNDS_HUB) },
        Triple(strings.widgetSetup, "›") { onNavigateSub(SettingsSubRoute.WIDGETS) },
        Triple(strings.permissionsDiagnostics, "›") { onNavigateSub(SettingsSubRoute.HEALTH_CHECK) },
        Triple("Privacy", "›", onOpenPrivacy),
        Triple("Help & support", "›", onOpenHelp),
        Triple(strings.quietiePro, proBadge, onOpenPro),
        Triple(strings.restoreSettings, "›") { onNavigateSub(SettingsSubRoute.RESTORE_SETTINGS) },
    )

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                Text(
                    text = strings.tabSettings,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.preferences,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        items(rows) { (label, trailing, action) ->
            SettingsFloatingCardRow(label = label, trailing = trailing, onClick = action)
        }

        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
            ) {
                TextButton(
                    onClick = onOpenStageAReview,
                    modifier = Modifier.testTag("settings_stage_a_review_button"),
                ) {
                    Text(
                        text = "Stage A design review tools ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsFloatingCardRow(
    label: String,
    trailing: String,
    onClick: () -> Unit,
) {
    QuietieCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
