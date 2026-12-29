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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.BuildConfig
import com.example.poc.permission.PermissionGateReport
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.PebblePillVariant
import com.example.ui.theme.QuietieMonoFontFamily
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.tactilePebblePill
import java.time.LocalTime

/**
 * HM-01 (Normal), HM-02 (Quiet/Apps), HM-03 (Quiet/People), HM-04 (Check/Limited)
 * Flagship Edition Home Screen:
 * - Centered Q1-C monogram + sculpted SemiBold wordmark
 * - 60-tick horological QuietieCentralSwitch with breathing luminous arc
 * - Quick Quiet pill with JetBrains Mono active duration
 * - RecessedSegmentedBar with tabular-mono inline count chips
 * - Frosted/Smoked glass rule list card with subtle inset hairlines & strictly uniform dead-centered pure-text rule pills
 * - Non-overlapping bottom edge scroll fade (no floating pill covering the 4th row)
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val rowDividerColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f)
    val footerDividerColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.24f else 0.20f)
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
    val canScrollDown by remember {
        derivedStateOf { listState.canScrollForward }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 4.dp, bottom = 128.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Whisper-quiet Top-Left Signature (Option A): understated Swiss-watch brand mark
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = onOpenStageAReview,
                            )
                            .padding(start = 2.dp, end = 10.dp, top = 2.dp, bottom = 2.dp)
                            .testTag("home_q_monogram"),
                    ) {
                        QuietieLogoMark(
                            size = 16.dp,
                            tint = extra.brandSage.copy(alpha = 0.78f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Quietie",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.9.sp,
                            ),
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                        )
                    }
                }
            }

            // 60-tick Horological Central Switch + Quick Quiet pill + Contextual banners
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 0.dp, bottom = 8.dp),
                ) {
                    QuietieCentralSwitch(
                        state = effectiveState,
                        activeProfileName = activeProfileName,
                        strings = strings,
                        onToggle = onToggleMainSwitch,
                        needsDndAttention = needsDndAttention,
                        activeQuickDuration = if (effectiveState == PreviewEffectiveState.QUIET) activeQuickDuration else null,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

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
                                label = strings.quickQuiet,
                                activeDuration = if (effectiveState == PreviewEffectiveState.QUIET) activeQuickDuration else null,
                                onClick = onOpenQuickQuiet,
                            )
                        }
                    }

                    // Warm Amber Highlight Card whenever core DND access or Quietie's rule needs attention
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
                    val lang = LocalQuietieLanguage.current
                    val conflictNote = QuietieLocalization.conflictNote(permissionGateReport, lang)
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

            // Recessed Segmented Track with tabular-mono inline count badges + circular `+` puck
            item {
                RecessedSegmentedBar(
                    segment = segment,
                    appsLabel = strings.myApps,
                    peopleLabel = strings.myPeople,
                    appsCount = apps.size,
                    peopleCount = people.size,
                    onSelectSegment = onSelectSegment,
                    onAddClick = {
                        if (segment == HomeSegment.APPS) onOpenAddApps() else onOpenAddPeople()
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Frosted / Smoked Glass Rule List Card with hairline dividers & sleek inset footer
            item {
                QuietieCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
                        Column {
                            if (activeSegment == HomeSegment.APPS) {
                                val sortedApps = apps.sortedByDescending { it.pinned }
                                if (sortedApps.isEmpty()) {
                                    Text(
                                        text = strings.noAppsYet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 2.dp),
                                    )
                                } else {
                                    sortedApps.forEachIndexed { index, app ->
                                        key(app.id) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 56.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onSelectApp(app) }
                                                    .padding(vertical = 6.dp)
                                                    .testTag("app_row_${app.id}"),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    DimensionalAppIcon(app = app)
                                                    Spacer(modifier = Modifier.width(14.dp))
                                                    Column(modifier = Modifier.padding(end = 10.dp)) {
                                                        Text(
                                                            text = app.name,
                                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                                fontWeight = FontWeight.Medium,
                                                                fontSize = 15.5.sp,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onBackground,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        if (app.pausedByFreeCap) {
                                                            Text(
                                                                text = tr("Saved, paused", "已保存 · 暂停生效", "已儲存 · 暫停生效"),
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
                                            if (index < sortedApps.lastIndex) {
                                                HorizontalDivider(
                                                    color = rowDividerColor,
                                                    thickness = 0.75.dp,
                                                    modifier = Modifier.padding(start = 56.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                val needsNotificationAccess = apps.any {
                                    !it.pausedByFreeCap && (it.behavior == AlertBehavior.VIBRATE || it.behavior == AlertBehavior.RING)
                                }
                                if (needsNotificationAccess && !notificationAccessReady) {
                                    Spacer(modifier = Modifier.height(8.dp))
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
                                    Spacer(modifier = Modifier.height(8.dp))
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

                                HorizontalDivider(
                                    color = footerDividerColor,
                                    thickness = 0.75.dp,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )

                                // Sleek inset footer policy row
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onOpenOtherRules)
                                        .padding(horizontal = 2.dp, vertical = 4.dp)
                                        .testTag("all_other_apps_row"),
                                ) {
                                    Text(
                                        text = strings.allOtherApps,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (otherAppsPolicy == OtherRulePolicy.SILENT) {
                                                strings.behaviorSilent
                                            } else {
                                                strings.systemDefault
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            } else {
                                if (people.isEmpty()) {
                                    Text(
                                        text = strings.noContactsYet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 2.dp),
                                    )
                                } else {
                                    people.forEachIndexed { index, person ->
                                        key(person.id) {
                                            val showOverrideStar = person.behavior == AlertBehavior.RING &&
                                                person.overrideSoundSettings &&
                                                person.priorityLevel >= 0.72f
                                            val lang = LocalQuietieLanguage.current
                                            val subtitleText = personSubtitleLabel(person, strings, lang)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 60.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onSelectPerson(person) }
                                                    .padding(vertical = 6.dp)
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
                                                    Column(modifier = Modifier.padding(end = 10.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(
                                                                text = person.name,
                                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                                    fontSize = 15.5.sp,
                                                                    fontWeight = FontWeight.Medium,
                                                                ),
                                                                color = MaterialTheme.colorScheme.onBackground,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            if (showOverrideStar) {
                                                                Spacer(modifier = Modifier.width(5.dp))
                                                                Icon(
                                                                    imageVector = Icons.Filled.Star,
                                                                    contentDescription = tr("Max priority", "最高优先级", "最高優先級"),
                                                                    tint = extra.brandSage,
                                                                    modifier = Modifier.size(14.dp),
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.height(1.dp))
                                                        val formattedSubtitle = if (person.pausedByFreeCap) {
                                                            tr("Saved, paused", "已保存 · 暂停生效", "已儲存 · 暫停生效")
                                                        } else if (person.relationshipTag.isNotBlank()) {
                                                            val tagLabel = localizedRelationshipTag(person.relationshipTag, lang)
                                                            "$tagLabel · $subtitleText"
                                                        } else {
                                                            subtitleText
                                                        }
                                                        Text(
                                                            text = formattedSubtitle,
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Normal,
                                                            ),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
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
                                            if (index < people.lastIndex) {
                                                HorizontalDivider(
                                                    color = rowDividerColor,
                                                    thickness = 0.75.dp,
                                                    modifier = Modifier.padding(start = 58.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                val needsCallScreening = people.any {
                                    !it.pausedByFreeCap && (it.behavior == AlertBehavior.VIBRATE || it.behavior == AlertBehavior.SILENT)
                                }
                                if (needsCallScreening && !callScreeningRoleHeld) {
                                    Spacer(modifier = Modifier.height(8.dp))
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

                                HorizontalDivider(
                                    color = footerDividerColor,
                                    thickness = 0.75.dp,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = onOpenOtherRules)
                                        .padding(horizontal = 2.dp, vertical = 4.dp)
                                        .testTag("all_other_callers_row"),
                                ) {
                                    Text(
                                        text = strings.allOtherCalls,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = if (otherCallersPolicy == OtherRulePolicy.SILENT) {
                                                strings.behaviorSilent
                                            } else {
                                                strings.systemDefault
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Whisper-soft bottom gradient scrim only (no overlapping floating pill)
        AnimatedVisibility(
            visible = canScrollDown,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 72.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.background.copy(alpha = 0.86f),
                            ),
                        ),
                    ),
            )
        }
    }
}

private fun personSubtitleLabel(
    person: PreviewPersonRule,
    strings: QuietieStrings,
    language: QuietieLanguage = QuietieLanguage.EN,
): String {
    return when (person.behavior) {
        AlertBehavior.SILENT -> strings.behaviorSilent
        AlertBehavior.VIBRATE -> strings.behaviorVibrate
        AlertBehavior.DEFAULT -> strings.behaviorDefault
        AlertBehavior.RING -> {
            if (person.overrideSoundSettings && person.priorityLevel >= 0.72f) {
                language.tr("Override · Max", "强提醒 · 最高", "強提醒 · 最高")
            } else {
                val localizedTone = QuietieLocalization.soundName(person.ringtoneName, language)
                "${strings.behaviorRing} · $localizedTone"
            }
        }
    }
}

@Composable
private fun QuickQuietPill(
    label: String,
    activeDuration: String?,
    onClick: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .tactilePebblePill(variant = PebblePillVariant.QUICK_QUIET)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("quick_quiet_button"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
        )
        if (activeDuration != null) {
            Text(
                text = " · ",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = extra.brandSage,
            )
            Text(
                text = activeDuration,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = QuietieMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                ),
                color = extra.brandSage,
            )
        }
        Spacer(modifier = Modifier.width(3.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            modifier = Modifier.size(15.dp),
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
 * PR-01 — Flagship Profiles Overview:
 * - Tracked accent eyebrow + SemiBold heading
 * - Circular Sun/Moon/Sparkle medallions, glowing accent-rimmed active card, custom luxury radio ring
 * - Live telemetry micro-badges (`N apps · M people`) & `● Active` pill on Quiet/custom profiles
 * - Sleek frosted `+ Create custom profile` action card & centered footnote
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
    appsCount: Int = 0,
    peopleCount: Int = 0,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FlagshipTabHeader(
                eyebrow = strings.tabProfiles,
                title = strings.chooseProfile,
            )
        }

        items(profiles, key = { it.id }) { profile ->
            val lang = LocalQuietieLanguage.current
            val isActive = (profile.id == "normal" && effectiveState == PreviewEffectiveState.NORMAL) ||
                (profile.id == activeProfileId && effectiveState == PreviewEffectiveState.QUIET)
            val isNormal = profile.id == "normal"
            val isQuiet = profile.id == "quiet"

            val medallionIcon = when {
                isNormal -> Icons.Outlined.LightMode
                isQuiet -> Icons.Outlined.DarkMode
                else -> Icons.Outlined.AutoAwesome
            }
            val medallionBg = when {
                isActive -> extra.brandSage.copy(alpha = if (isDark) 0.24f else 0.18f)
                isNormal -> extra.ambientSunGlow.copy(alpha = if (isDark) 0.16f else 0.22f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.80f)
            }
            val medallionTint = when {
                isActive -> extra.brandSage
                isNormal -> if (isDark) extra.ambientSunGlow else MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val activeBorder = if (isActive) {
                BorderStroke(
                    width = 1.25.dp,
                    color = extra.brandSage.copy(alpha = if (isDark) 0.65f else 0.56f),
                )
            } else {
                null
            }
            val cardTint = if (isActive) {
                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.92f else 0.96f)
            } else {
                null
            }

            QuietieCard(
                cornerRadius = 22.dp,
                containerColor = cardTint,
                borderStroke = activeBorder,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                onClick = { onSelectProfile(profile) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_row_${profile.id}"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(medallionBg)
                                    .border(
                                        width = 0.8.dp,
                                        color = if (isActive) {
                                            extra.brandSage.copy(alpha = 0.42f)
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.20f)
                                        },
                                        shape = CircleShape,
                                    ),
                            ) {
                                Icon(
                                    imageVector = medallionIcon,
                                    contentDescription = null,
                                    tint = medallionTint,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Text(
                                    text = QuietieLocalization.profileName(profile.id, profile.name, lang),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = QuietieLocalization.profileSubtitle(profile.id, profile.subtitle, lang),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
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
                                        contentDescription = tr("Delete", "删除", "刪除"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            FlagshipRadioRing(selected = isActive)
                        }
                    }

                    // Live telemetry & Active badge footer for Quiet / custom profiles or active Normal
                    if (!isNormal || isActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 58.dp),
                        ) {
                            if (isActive) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = extra.brandSage.copy(alpha = if (isDark) 0.22f else 0.16f),
                                    border = BorderStroke(0.75.dp, extra.brandSage.copy(alpha = 0.40f)),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(extra.brandSage),
                                        )
                                        Text(
                                            text = tr("Active", "生效中", "生效中"),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = extra.brandSage,
                                        )
                                    }
                                }
                            }
                            if (!isNormal) {
                                val telemetry = tr(
                                    "$appsCount apps · $peopleCount people",
                                    "$appsCount 个应用 · $peopleCount 位联系人",
                                    "$appsCount 個應用 · $peopleCount 位聯絡人",
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.65f),
                                ) {
                                    Text(
                                        text = telemetry,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = QuietieMonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sleek frosted `+ Create custom profile` action card
        item {
            Spacer(modifier = Modifier.height(2.dp))
            QuietieCard(
                cornerRadius = 20.dp,
                borderStroke = BorderStroke(
                    width = 1.dp,
                    color = extra.brandSage.copy(alpha = if (isDark) 0.26f else 0.24f),
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                onClick = onCreateProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 58.dp)
                    .testTag("pr01_create_profile"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(extra.brandSage.copy(alpha = if (isDark) 0.20f else 0.16f)),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = extra.brandSage,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = strings.createProfile,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tr(
                    "Custom profiles are optional. ${strings.normalReadOnlyNote}",
                    "自定义模式为可选项。${strings.normalReadOnlyNote}",
                    "自訂模式為可選項。${strings.normalReadOnlyNote}",
                ),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
            )
        }
    }
}

@Composable
private fun FlagshipRadioRing(
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val ringColor = if (selected) extra.brandSage else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.dp else 1.5.dp,
                color = ringColor,
                shape = CircleShape,
            ),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(extra.brandSage),
            )
        }
    }
}

/**
 * SC-01 (Empty State Sanctuary) & EX-03 (Active Schedule List)
 * Flagship Edition Schedule Screen with 24-hour Circadian Horizon Ribbon.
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FlagshipTabHeader(
                eyebrow = strings.tabSchedule,
                title = strings.automaticQuiet,
            )
        }

        if (manualOverrideUntil != null) {
            item {
                val lang = LocalQuietieLanguage.current
                val localizedUntil = QuietieLocalization.durationLabel(manualOverrideUntil, lang)
                QuietieCard(
                    cornerRadius = 20.dp,
                    containerColor = extra.pebbleRingBg.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr(
                                "Manual Quiet active until $localizedUntil",
                                "手动安静已生效 · 持续 $localizedUntil",
                                "手動安靜已生效 · 持續 $localizedUntil",
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(
                                "At expiry, Quietie checks which schedule applies now.",
                                "到期后，Quietie 将自动恢复当前时段对应的定时计划。",
                                "到期後，Quietie 將自動恢復目前時段對應的排程。",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        QuietiePillButton(
                            text = tr("End manual quiet", "结束手动安静", "結束手動安靜"),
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
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // 24-hour Circadian Horizon preview ribbon at top of sanctuary card
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = tr("24H QUIET HORIZON", "24 小时静享时间轴", "24 小時靜享時間軸"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            )
                            Text(
                                text = tr("PREVIEW", "示例预览", "範例預覽"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = QuietieMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = extra.brandSage.copy(alpha = 0.85f),
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        CircadianHorizonRibbon(
                            schedules = emptyList(),
                            isPreview = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f),
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(vertical = 20.dp),
                        )

                        // Concentric crescent-sanctuary emblem
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(84.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(extra.brandSage.copy(alpha = if (isDark) 0.12f else 0.10f))
                                    .border(
                                        width = 1.dp,
                                        color = extra.brandSage.copy(alpha = if (isDark) 0.24f else 0.20f),
                                        shape = CircleShape,
                                    ),
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(extra.brandSage.copy(alpha = if (isDark) 0.22f else 0.16f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = null,
                                    tint = extra.brandSage,
                                    modifier = Modifier.size(27.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = tr("No schedules yet", "暂无定时计划", "暫無排程"),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Set automatic quiet hours for sleep or focus. Manual Quiet always wins while active.",
                                "为睡眠或专注设置自动安静时段。手动安静开启期间始终优先生效。",
                                "為睡眠或專注設定自動安靜時段。手動安靜開啟期間始終優先生效。",
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )

                        Spacer(modifier = Modifier.height(22.dp))
                        QuietiePillButton(
                            text = tr("Add schedule", "添加定时计划", "新增排程"),
                            onClick = onAddSchedule,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "sc01_add_schedule",
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Crisp single-line tabular-mono Bedtime preset chip
                        Surface(
                            onClick = onAddSampleSchedule,
                            shape = RoundedCornerShape(50),
                            color = extra.brandSage.copy(alpha = if (isDark) 0.16f else 0.12f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = extra.brandSage.copy(alpha = if (isDark) 0.36f else 0.28f),
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("sc01_try_bedtime_chip"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = tr("✦ Try Bedtime · ", "✦ 试试睡眠 · ", "✦ 試試睡眠 · "),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = extra.brandSage,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "22:30 – 07:00",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = QuietieMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = extra.brandSage,
                                    maxLines = 1,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(onClick = onOpenHelp) {
                            Text(
                                text = tr("Learn more ›", "了解更多 ›", "了解更多 ›"),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        } else {
            // Live 24-hour Circadian Horizon Card above saved schedules
            item {
                val activeCount = schedules.count { it.enabled }
                QuietieCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = tr("24H QUIET HORIZON", "24 小时静享时间轴", "24 小時靜享時間軸"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                            )
                            Text(
                                text = tr("$activeCount active", "$activeCount 项已启用", "$activeCount 項已啟用"),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = QuietieMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = extra.brandSage,
                            )
                        }
                        CircadianHorizonRibbon(
                            schedules = schedules,
                            isPreview = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            items(schedules, key = { it.id }) { sch ->
                val lang = LocalQuietieLanguage.current
                val nextDayTag = tr(" (+1d)", "（次日）", "（次日）")
                val localizedProfile = QuietieLocalization.profileName(sch.profileName.lowercase(), sch.profileName, lang)
                val span = "${sch.startTime} – ${sch.endTime}" + if (sch.overnight) nextDayTag else ""
                QuietieCard(
                    cornerRadius = 20.dp,
                    borderStroke = if (sch.enabled) {
                        BorderStroke(1.dp, extra.brandSage.copy(alpha = if (isDark) 0.40f else 0.32f))
                    } else {
                        null
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        ) {
                            Text(
                                text = QuietieLocalization.scheduleName(sch.id, sch.name, lang),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = localizedProfile,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = if (sch.enabled) extra.brandSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                                Text(
                                    text = span,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = QuietieMonoFontFamily,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(checked = sch.enabled, onCheckedChange = { onToggleSchedule(sch.id) })
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(2.dp))
                QuietiePillButton(
                    text = tr("Add schedule", "添加定时计划", "新增排程"),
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
 * 24-hour Circadian Horizon Ribbon:
 * Displays scheduled quiet bands (or a soft Bedtime preview when empty),
 * a luminous live `now` indicator dot, and tabular-mono hour ticks (00 · 06 · 12 · 18 · 00).
 */
@Composable
private fun CircadianHorizonRibbon(
    schedules: List<PreviewSchedule>,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val trackColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    }
    val bandColor = extra.brandSage.copy(alpha = if (isPreview) (if (isDark) 0.42f else 0.34f) else (if (isDark) 0.78f else 0.68f))
    val nowFraction = remember {
        val now = LocalTime.now()
        ((now.hour * 60 + now.minute).toFloat() / 1440f).coerceIn(0f, 1f)
    }
    val activeRanges = remember(schedules, isPreview) {
        if (isPreview) {
            listOf(22 * 60 + 30 to 24 * 60, 0 to 7 * 60)
        } else {
            buildList {
                schedules.filter { it.enabled }.forEach { sch ->
                    val startMin = parseMinutesOfDay(sch.startTime) ?: return@forEach
                    val endMin = parseMinutesOfDay(sch.endTime) ?: return@forEach
                    if (endMin > startMin) {
                        add(startMin to endMin)
                    } else if (endMin < startMin) {
                        add(startMin to 1440)
                        add(0 to endMin)
                    }
                }
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val trackH = 8.dp.toPx()
            val trackTop = (size.height - trackH) / 2f
            val corner = CornerRadius(trackH / 2f, trackH / 2f)

            // Recessed 24h bar track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, trackTop),
                size = Size(size.width, trackH),
                cornerRadius = corner,
            )

            // Quiet time bands
            activeRanges.forEach { (startMin, endMin) ->
                val startX = (startMin / 1440f) * size.width
                val widthPx = ((endMin - startMin) / 1440f) * size.width
                if (widthPx > 1f) {
                    drawRoundRect(
                        color = bandColor,
                        topLeft = Offset(startX, trackTop),
                        size = Size(widthPx, trackH),
                        cornerRadius = corner,
                    )
                }
            }

            // Quarter-day micro ticks (06, 12, 18)
            val tickColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f)
            listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
                val x = size.width * frac
                drawLine(
                    color = tickColor,
                    start = Offset(x, trackTop + 1.5.dp.toPx()),
                    end = Offset(x, trackTop + trackH - 1.5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            // Luminous live `now` dot with halo
            val nowX = (nowFraction * size.width).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
            val centerY = size.height / 2f
            drawCircle(
                color = extra.brandSage.copy(alpha = if (isDark) 0.42f else 0.34f),
                radius = 6.5.dp.toPx(),
                center = Offset(nowX, centerY),
            )
            drawCircle(
                color = if (isDark) Color.White else extra.brandSage,
                radius = 3.2.dp.toPx(),
                center = Offset(nowX, centerY),
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf("00", "06", "12", "18", "00").forEach { tick ->
                Text(
                    text = tick,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = QuietieMonoFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                )
            }
        }
    }
}

private fun parseMinutesOfDay(hhmm: String): Int? {
    val parts = hhmm.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

/**
 * ST-01 — Flagship Grouped Glass Settings:
 * - Tracked accent eyebrow + SemiBold heading
 * - 3 Apple-caliber grouped smoked-glass / frosted-porcelain cards (EXPERIENCE, CONTROLS & ACCESS, ACCOUNT)
 * - Leading icons, hairline inset dividers, live glowing theme swatch dot on Appearance, tinted Pro pill badge
 * - Clean non-wrapping rows across all 3 languages + discreet 7-tap Author Mode footer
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
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    var versionTapCount by remember { mutableIntStateOf(0) }
    val isZhCn = language == QuietieLanguage.ZH_CN
    val isZhTw = language == QuietieLanguage.ZH_TW
    val themeName = when (themeMode) {
        QuietieThemeMode.ZEN -> if (isZhCn) "禅意浅色" else if (isZhTw) "禪意淺色" else "Zen Light"
        QuietieThemeMode.ZEN_DARK -> if (isZhCn) "禅意深色" else if (isZhTw) "禪意深色" else "Zen Dark"
        QuietieThemeMode.SOFT_UI -> if (isZhCn) "柔光浮雕" else if (isZhTw) "柔光浮雕" else "Soft UI"
        QuietieThemeMode.MIDNIGHT -> if (isZhCn) "午夜石墨" else if (isZhTw) "午夜石墨" else "Midnight"
        QuietieThemeMode.SAKURA_MILK -> if (isZhCn) "樱花初雪" else if (isZhTw) "櫻花初雪" else "Sakura Milk"
        QuietieThemeMode.LAVENDER_CLOUD -> if (isZhCn) "微风薰衣草" else if (isZhTw) "微風薰衣草" else "Lavender Cloud"
        QuietieThemeMode.MINT_CREAM -> if (isZhCn) "海盐薄荷" else if (isZhTw) "海鹽薄荷" else "Mint Cream"
        QuietieThemeMode.PEACH_LATTE -> if (isZhCn) "蜜桃奶杏" else if (isZhTw) "蜜桃奶杏" else "Peach Latte"
        QuietieThemeMode.VELVET_ROSE -> if (isZhCn) "丝绒玫瑰" else if (isZhTw) "絲絨玫瑰" else "Velvet Rose"
        QuietieThemeMode.STARRY_LILAC -> if (isZhCn) "星空香芋" else if (isZhTw) "星空香芋" else "Starry Lilac"
        QuietieThemeMode.CYBER_NEON -> if (isZhCn) "赛博霓虹" else if (isZhTw) "賽博霓虹" else "Cyber Neon"
        QuietieThemeMode.TITANIUM_STEALTH -> if (isZhCn) "钛金暗影" else if (isZhTw) "鈦金暗影" else "Titanium Stealth"
        QuietieThemeMode.MATRIX_TERMINAL -> if (isZhCn) "矩阵绿光" else if (isZhTw) "矩陣綠光" else "Matrix Terminal"
        QuietieThemeMode.COBALT_MECHA -> if (isZhCn) "钴蓝机甲" else if (isZhTw) "鈷藍機甲" else "Cobalt Mecha"
        QuietieThemeMode.CRIMSON_OVERDRIVE -> if (isZhCn) "赤焰超频" else if (isZhTw) "赤焰超頻" else "Crimson Overdrive"
    }
    val proBadge = QuietieLocalization.proBadge(entitlement, language)

    val experienceRows = listOf(
        SettingsRowSpec(
            icon = Icons.Outlined.Palette,
            label = strings.appearance,
            trailingText = themeName,
            swatchColor = extra.brandSage,
            onClick = { onNavigateSub(SettingsSubRoute.APPEARANCE) },
        ),
        SettingsRowSpec(
            icon = Icons.Outlined.Language,
            label = strings.language,
            trailingText = language.displayName,
            onClick = { onNavigateSub(SettingsSubRoute.LANGUAGE) },
        ),
        SettingsRowSpec(
            icon = Icons.Outlined.GraphicEq,
            label = strings.soundsAndHaptics,
            onClick = { onNavigateSub(SettingsSubRoute.SOUNDS_HUB) },
        ),
    )

    val controlsRows = listOf(
        SettingsRowSpec(
            icon = Icons.Outlined.Widgets,
            label = strings.widgetSetup,
            onClick = { onNavigateSub(SettingsSubRoute.WIDGETS) },
        ),
        SettingsRowSpec(
            icon = Icons.Outlined.VerifiedUser,
            label = strings.permissionsDiagnostics,
            onClick = { onNavigateSub(SettingsSubRoute.HEALTH_CHECK) },
        ),
        SettingsRowSpec(
            icon = Icons.Outlined.Lock,
            label = language.tr("Privacy", "隐私保护", "隱私保護"),
            onClick = onOpenPrivacy,
        ),
        SettingsRowSpec(
            icon = Icons.Outlined.HelpOutline,
            label = language.tr("Help & support", "帮助与支持", "說明與支援"),
            onClick = onOpenHelp,
        ),
    )

    val accountRows = buildList {
        add(
            SettingsRowSpec(
                icon = Icons.Outlined.WorkspacePremium,
                label = strings.quietiePro,
                badgeText = proBadge,
                badgeAccent = entitlement != EntitlementPreviewMode.FREE,
                onClick = onOpenPro,
            ),
        )
        if (authorTestingAvailable && authorModeUnlocked) {
            add(
                SettingsRowSpec(
                    icon = Icons.Outlined.Science,
                    label = language.tr("Author Testing", "作者测试模式", "作者測試模式"),
                    badgeText = QuietieLocalization.entitlementName(entitlement, language),
                    badgeAccent = false,
                    onClick = onOpenAuthorPanel,
                ),
            )
        }
        add(
            SettingsRowSpec(
                icon = Icons.Outlined.RestartAlt,
                label = strings.restoreSettings,
                onClick = { onNavigateSub(SettingsSubRoute.RESTORE_SETTINGS) },
            ),
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            FlagshipTabHeader(
                eyebrow = strings.tabSettings,
                title = strings.preferences,
            )
        }

        item {
            SettingsGroupedSection(
                title = language.tr("EXPERIENCE", "体验与外观", "體驗與外觀"),
                rows = experienceRows,
                isDark = isDark,
            )
        }

        item {
            SettingsGroupedSection(
                title = language.tr("CONTROLS & ACCESS", "控制与权限", "控制與權限"),
                rows = controlsRows,
                isDark = isDark,
            )
        }

        item {
            SettingsGroupedSection(
                title = language.tr("ACCOUNT", "账户与维护", "帳戶與維護"),
                rows = accountRows,
                isDark = isDark,
            )
        }

        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                if (authorTestingAvailable && authorModeUnlocked) {
                    TextButton(
                        onClick = onOpenStageAReview,
                        modifier = Modifier.testTag("settings_stage_a_review_button"),
                    ) {
                        Text(
                            text = language.tr("Design review tools ›", "设计预览调试工具 ›", "設計預覽除錯工具 ›"),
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
                    val versionLabel = "Quietie v${BuildConfig.VERSION_NAME}"
                    Text(
                        text = if (authorTestingAvailable && authorModeUnlocked) {
                            language.tr("$versionLabel · Author Mode Active", "$versionLabel · 作者调试模式已开启", "$versionLabel · 作者除錯模式已開啟")
                        } else {
                            language.tr("$versionLabel · Local-first", "$versionLabel · 纯本地运行", "$versionLabel · 純本機運作")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = QuietieMonoFontFamily,
                            fontSize = 11.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    )
                }
            }
        }
    }
}

private data class SettingsRowSpec(
    val icon: ImageVector,
    val label: String,
    val trailingText: String? = null,
    val swatchColor: Color? = null,
    val badgeText: String? = null,
    val badgeAccent: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
private fun SettingsGroupedSection(
    title: String,
    rows: List<SettingsRowSpec>,
    isDark: Boolean,
) {
    val extra = LocalQuietieColors.current
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.76f),
            modifier = Modifier.padding(start = 6.dp),
        )
        QuietieCard(
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { index, spec ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clickable(onClick = spec.onClick)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(extra.brandSage.copy(alpha = if (isDark) 0.14f else 0.11f)),
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = extra.brandSage,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Text(
                                text = spec.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (spec.swatchColor != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(spec.swatchColor.copy(alpha = 0.24f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(spec.swatchColor),
                                    )
                                }
                            }
                            if (spec.trailingText != null) {
                                Text(
                                    text = spec.trailingText,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (spec.badgeText != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (spec.badgeAccent) {
                                        extra.brandSage.copy(alpha = if (isDark) 0.22f else 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.75f)
                                    },
                                    border = if (spec.badgeAccent) {
                                        BorderStroke(0.75.dp, extra.brandSage.copy(alpha = 0.42f))
                                    } else {
                                        null
                                    },
                                ) {
                                    Text(
                                        text = spec.badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = if (spec.badgeAccent) {
                                            extra.brandSage
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (index < rows.lastIndex) {
                        HorizontalDivider(
                            color = dividerColor,
                            thickness = 0.75.dp,
                            modifier = Modifier.padding(start = 58.dp, end = 16.dp),
                        )
                    }
                }
            }
        }
    }
}
