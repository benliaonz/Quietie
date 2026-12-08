package com.example.stagea

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionState
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.PebblePillVariant
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.tactilePebblePill
import kotlinx.coroutines.launch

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
    dndGranted: Boolean = true,
    onRequestDndAccess: () -> Unit = onOpenHealthCheck,
    onRepairDndRule: () -> Unit = onRequestDndAccess,
    callScreeningRoleHeld: Boolean = true,
    onRequestCallScreeningRole: () -> Unit = {},
    notificationAccessReady: Boolean = true,
    onRequestNotificationAccess: () -> Unit = {},
    appNotificationsEnabled: Boolean = true,
    onRequestAppNotifications: () -> Unit = {},
    permissionGateReport: PermissionGateReport? = null,
    onboardingPaused: Boolean = false,
    onResumeOnboarding: () -> Unit = {},
) {
    val extra = LocalQuietieColors.current
    val isMutedList = effectiveState == PreviewEffectiveState.CHECK ||
        effectiveState == PreviewEffectiveState.LIMITED
    val dndUserDisabled = permissionGateReport?.dndUserDisabledDetected == true
    val dndRevoked = permissionGateReport?.hasRevokedMandatoryPermission == true
    val needsDndAttention = !dndGranted || dndUserDisabled || effectiveState == PreviewEffectiveState.CHECK
    val dndBannerTitle = when {
        dndUserDisabled && dndGranted -> strings.dndRulePausedTitle
        dndRevoked -> strings.dndRevokedTitle
        else -> strings.dndOffTitle
    }
    val dndBannerSubtitle = when {
        dndUserDisabled && dndGranted -> strings.dndRulePausedSubtitle
        dndRevoked -> strings.dndRevokedSubtitle
        else -> strings.dndOffSubtitle
    }
    val dndBannerAction: () -> Unit = if (dndUserDisabled && dndGranted) {
        onRepairDndRule
    } else {
        onRequestDndAccess
    }
    val dndBannerButtonLabel = if (dndUserDisabled && dndGranted) {
        strings.repairAction
    } else {
        strings.allowAction
    }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val canScrollDown by remember {
        derivedStateOf { listState.canScrollForward }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 2.dp, bottom = 156.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Centered Top Header matching video: Open circular sage `Q` monogram + crisp `Quietie` wordmark
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = onOpenStageAReview,
                            )
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .testTag("home_q_monogram"),
                    ) {
                        QuietieLogoMark(size = 28.dp, tint = extra.brandSage)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Quietie",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            // Compact Recessed Ceramic Dish (174dp) + Amber Attention Ring (Option C) + `Quick Quiet >`
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 0.dp, bottom = 6.dp),
                ) {
                    QuietieCentralSwitch(
                        state = effectiveState,
                        activeProfileName = activeProfileName,
                        strings = strings,
                        onToggle = onToggleMainSwitch,
                        needsDndAttention = needsDndAttention,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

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
                                        text = strings.checkAccessBeforeActivating,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = extra.warningText,
                                    )
                                }
                            }
                        }

                        else -> {
                            QuickQuietPill(
                                text = if (activeQuickDuration != null && effectiveState == PreviewEffectiveState.QUIET) {
                                    "${strings.quickQuiet} · $activeQuickDuration  ›"
                                } else {
                                    "${strings.quickQuiet}  ›"
                                },
                                onClick = onOpenQuickQuiet,
                            )
                        }
                    }

                    // Warm Amber Highlight Card (Option A) whenever core DND access or Quietie's rule needs attention
                    AnimatedVisibility(
                        visible = needsDndAttention,
                        enter = fadeIn(tween(240)) + expandVertically(tween(240)),
                        exit = fadeOut(tween(200)) + shrinkVertically(tween(200)),
                    ) {
                        Surface(
                            onClick = dndBannerAction,
                            shape = RoundedCornerShape(18.dp),
                            color = extra.attentionBannerBg,
                            border = BorderStroke(1.dp, extra.attentionBannerBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp)
                                .defaultMinSize(minHeight = 56.dp)
                                .testTag("home_enable_dnd_pill"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GppMaybe,
                                        contentDescription = null,
                                        tint = extra.attentionBannerTitle,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = dndBannerTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.5.sp,
                                            ),
                                            color = extra.attentionBannerTitle,
                                        )
                                        Text(
                                            text = dndBannerSubtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                            color = extra.attentionBannerSubtitle,
                                        )
                                    }
                                }
                                Surface(
                                    onClick = dndBannerAction,
                                    shape = RoundedCornerShape(50),
                                    color = extra.attentionActionBg,
                                    modifier = Modifier.defaultMinSize(minWidth = 66.dp, minHeight = 36.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    ) {
                                        Text(
                                            text = dndBannerButtonLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                            ),
                                            color = extra.attentionActionText,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Calm Resume Setup banner if user paused first-time onboarding
                    if (onboardingPaused) {
                        Spacer(modifier = Modifier.height(8.dp))
                        SetupPausedBanner(onResumeSetup = onResumeOnboarding, strings = strings)
                    }

                    // Calm coexistence notice when another Android Mode / DND rule is active alongside Quietie
                    val conflictNote = permissionGateReport?.dndRuleConflictNote
                    if (conflictNote != null && dndGranted && !dndUserDisabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth().testTag("home_external_dnd_note"),
                        ) {
                            Text(
                                text = conflictNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Tactile Recessed Segmented Track (`My Apps (N)` / `My People (N)` / circular `+` puck on far right)
            item {
                RecessedSegmentedBar(
                    segment = segment,
                    appsLabel = "${strings.myApps} (${apps.size})",
                    peopleLabel = "${strings.myPeople} (${people.size})",
                    onSelectSegment = onSelectSegment,
                    onAddClick = {
                        if (segment == HomeSegment.APPS) onOpenAddApps() else onOpenAddPeople()
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Translucent Frosted Porcelain Card (`22.dp` radius, 1dp top specular rim, smooth Apps/People crossfade)
            item {
                QuietieCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AnimatedContent(
                        targetState = segment,
                        transitionSpec = {
                            val toRight = targetState == HomeSegment.PEOPLE
                            val slideIn = slideInHorizontally(tween(240)) { w -> if (toRight) w / 10 else -w / 10 }
                            val slideOut = slideOutHorizontally(tween(180)) { w -> if (toRight) -w / 10 else w / 10 }
                            (fadeIn(tween(220)) + slideIn) togetherWith (fadeOut(tween(160)) + slideOut)
                        },
                        label = "home_segment_list",
                    ) { activeSegment ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (activeSegment == HomeSegment.APPS) {
                            val sortedApps = apps.sortedByDescending { it.pinned }
                            if (sortedApps.isEmpty()) {
                                Text(
                                    text = strings.noAppsYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                sortedApps.forEach { app ->
                                    key(app.id) {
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
                                }
                            }

                            val needsNotificationAccess = apps.any {
                                !it.pausedByFreeCap && (it.behavior == AlertBehavior.VIBRATE || it.behavior == AlertBehavior.RING)
                            }
                            if (needsNotificationAccess && !notificationAccessReady) {
                                Surface(
                                    onClick = onRequestNotificationAccess,
                                    shape = RoundedCornerShape(14.dp),
                                    color = extra.pebbleRingBg.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("home_enable_notification_access_pill"),
                                ) {
                                    Text(
                                        text = strings.enableNotificationAccessHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = extra.pebbleRingText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                            if (!appNotificationsEnabled) {
                                Surface(
                                    onClick = onRequestAppNotifications,
                                    shape = RoundedCornerShape(14.dp),
                                    color = extra.attentionBannerBg,
                                    border = BorderStroke(1.dp, extra.attentionBannerBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("home_enable_app_notifications_pill"),
                                ) {
                                    Text(
                                        text = strings.enableAppNotificationsHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = extra.warningText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }

                            // Subtle unmanaged apps policy row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenOtherRules)
                                    .padding(top = 2.dp)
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
                            if (people.isEmpty()) {
                                Text(
                                    text = strings.noContactsYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            } else {
                                people.forEach { person ->
                                    key(person.id) {
                                        val showOverrideStar = person.behavior == AlertBehavior.RING &&
                                            person.overrideSoundSettings &&
                                            person.priorityLevel >= 0.72f
                                        val subtitleText = personSubtitleLabel(person, strings)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 56.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onSelectPerson(person) }
                                                .padding(vertical = 2.dp)
                                                .testTag("person_row_${person.id}"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                ContactAvatar(
                                                    person = person,
                                                    size = 44.dp,
                                                    showStatusDot = person.hasActiveIndicator || person.isVip,
                                                )
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.padding(end = 8.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            text = person.name,
                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                fontSize = 16.sp,
                                                                fontWeight = FontWeight.Normal,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onBackground,
                                                        )
                                                        if (showOverrideStar) {
                                                            Spacer(modifier = Modifier.width(5.dp))
                                                            Icon(
                                                                imageVector = Icons.Filled.Star,
                                                                contentDescription = "Max priority",
                                                                tint = extra.brandSage,
                                                                modifier = Modifier.size(14.dp),
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(1.dp))
                                                    Text(
                                                        text = if (person.pausedByFreeCap) "Saved, paused" else subtitleText,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Normal,
                                                        ),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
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
                                }
                            }

                            val needsCallScreening = people.any {
                                !it.pausedByFreeCap && (it.behavior == AlertBehavior.VIBRATE || it.behavior == AlertBehavior.SILENT)
                            }
                            if (needsCallScreening && !callScreeningRoleHeld) {
                                Surface(
                                    onClick = onRequestCallScreeningRole,
                                    shape = RoundedCornerShape(14.dp),
                                    color = extra.pebbleRingBg.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                        .testTag("home_enable_call_screening_pill"),
                                ) {
                                    Text(
                                        text = strings.enableCallerControlHint,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = extra.pebbleRingText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenOtherRules)
                                    .padding(top = 2.dp)
                                    .testTag("all_other_callers_row"),
                            ) {
                                Text(
                                    text = strings.allOtherCalls,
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

        // Subtle bottom fade + compact right-aligned "More below ⌄" cue so it never covers left-aligned app names
        AnimatedVisibility(
            visible = canScrollDown,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 70.dp),
        ) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                            ),
                        ),
                    )
                    .padding(top = 14.dp, bottom = 6.dp, end = 16.dp),
            ) {
                Surface(
                    onClick = {
                        coroutineScope.launch {
                            val lastIndex = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                            listState.animateScrollToItem(lastIndex, scrollOffset = 600)
                        }
                    },
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 28.dp)
                        .testTag("home_more_below_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = strings.moreBelowLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun personSubtitleLabel(person: PreviewPersonRule, strings: QuietieStrings): String {
    return when (person.behavior) {
        AlertBehavior.SILENT -> strings.behaviorSilent
        AlertBehavior.VIBRATE -> strings.behaviorVibrate
        AlertBehavior.DEFAULT -> strings.behaviorDefault
        AlertBehavior.RING -> {
            if (person.overrideSoundSettings && person.priorityLevel >= 0.72f) {
                "Override · Max"
            } else {
                "${strings.behaviorRing} · ${person.ringtoneName}"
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
    authorTestingAvailable: Boolean = false,
    authorModeUnlocked: Boolean = false,
    onOpenAuthorGate: () -> Unit = {},
    onOpenAuthorPanel: () -> Unit = {},
) {
    var versionTapCount by remember { mutableIntStateOf(0) }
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

    val rows = buildList {
        add(Triple(strings.appearance, "$themeName ›") { onNavigateSub(SettingsSubRoute.APPEARANCE_LANGUAGE) })
        add(Triple(strings.language, "${language.displayName} ›") { onNavigateSub(SettingsSubRoute.APPEARANCE_LANGUAGE) })
        add(Triple(strings.soundsAndHaptics, "›") { onNavigateSub(SettingsSubRoute.SOUNDS_HUB) })
        add(Triple(strings.widgetSetup, "›") { onNavigateSub(SettingsSubRoute.WIDGETS) })
        add(Triple(strings.permissionsDiagnostics, "›") { onNavigateSub(SettingsSubRoute.HEALTH_CHECK) })
        add(Triple("Privacy", "›", onOpenPrivacy))
        add(Triple("Help & support", "›", onOpenHelp))
        add(Triple(strings.quietiePro, proBadge, onOpenPro))
        if (authorTestingAvailable && authorModeUnlocked) {
            add(Triple("Author Testing · Paid / Free", "${entitlement.name} ›", onOpenAuthorPanel))
        }
        add(Triple(strings.restoreSettings, "›") { onNavigateSub(SettingsSubRoute.RESTORE_SETTINGS) })
    }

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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                if (authorTestingAvailable && authorModeUnlocked) {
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
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = authorTestingAvailable) {
                            if (authorModeUnlocked) {
                                onOpenAuthorPanel()
                            } else {
                                versionTapCount += 1
                                if (versionTapCount >= 7) {
                                    versionTapCount = 0
                                    onOpenAuthorGate()
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("settings_version_footer"),
                ) {
                    Text(
                        text = if (authorTestingAvailable && authorModeUnlocked) {
                            "Quietie v1.0 · Author Mode Active"
                        } else {
                            "Quietie v1.0 · Local-first"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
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
