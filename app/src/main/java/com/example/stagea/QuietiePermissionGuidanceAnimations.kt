package com.example.stagea

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.PermissionGateRecord
import com.example.poc.permission.PermissionRouteKind
import com.example.ui.theme.LocalQuietieColors
import kotlinx.coroutines.delay

/**
 * Adaptive generic Compose illustration matching the device's ACTUAL resolved Android Settings route.
 * Never pretends to be a brand-specific screenshot.
 */
@Composable
fun AdaptivePermissionRouteGuide(
    routeKind: PermissionRouteKind,
    modifier: Modifier = Modifier,
    forceExpandedList: Boolean = false,
) {
    val caption = when (routeKind) {
        PermissionRouteKind.DIRECT_PERMISSION_TOGGLE -> tr(
            "Generic preview · Opens Quietie's switch directly",
            "通用示意 · 将直达 Quietie 专属开关页",
            "通用示意 · 將直達 Quietie 專屬開關頁",
        )
        PermissionRouteKind.PERMISSION_APP_LIST -> tr(
            "Generic preview · Actual Android screen may look slightly different",
            "通用示意 · 实际系统界面可能因机型略有差异",
            "通用示意 · 實際系統介面可能因機型略有差異",
        )
        PermissionRouteKind.APP_INFO_FALLBACK -> tr(
            "Opens App Info · Look for Do Not Disturb / Permissions",
            "将打开应用信息页 · 请查找「勿扰」或「特殊权限」",
            "將開啟應用資訊頁 · 請尋找「勿擾」或「特殊權限」",
        )
        PermissionRouteKind.UNAVAILABLE -> tr(
            "Automatic jump unavailable on this device",
            "当前设备无法自动跳转设置页",
            "目前裝置無法自動跳轉設定頁",
        )
        PermissionRouteKind.NATIVE_DIALOG -> tr(
            "System popup · Confirm in 1 tap",
            "系统原生弹窗 · 一键确认即可",
            "系統原生彈窗 · 一鍵確認即可",
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("adaptive_route_guide_${routeKind.name.lowercase()}"),
    ) {
        when {
            routeKind == PermissionRouteKind.DIRECT_PERMISSION_TOGGLE && !forceExpandedList -> {
                DirectToggleGuidanceAnimation()
            }
            routeKind == PermissionRouteKind.PERMISSION_APP_LIST || forceExpandedList -> {
                AppListThreeStepGuidanceAnimation()
            }
            routeKind == PermissionRouteKind.APP_INFO_FALLBACK || routeKind == PermissionRouteKind.UNAVAILABLE -> {
                SettingsFallbackGuidanceCard(
                    isUnavailable = routeKind == PermissionRouteKind.UNAVAILABLE,
                )
            }
            else -> {
                DirectToggleGuidanceAnimation()
            }
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

/**
 * Animated generic switch-ON schematic for devices supporting direct app-specific toggle pages.
 */
@Composable
fun DirectToggleGuidanceAnimation(
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    var toggledOn by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            toggledOn = 0
            delay(850L)
            toggledOn = 1
            delay(1650L)
        }
    }
    val isOn = toggledOn == 1
    val trackColor by animateColorAsState(
        targetValue = if (isOn) extra.statusDotGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        animationSpec = tween(320),
        label = "direct_toggle_track",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isOn) 22.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "direct_toggle_thumb",
    )
    val infinite = rememberInfiniteTransition(label = "direct_toggle_ripple")
    val rippleScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ripple_scale",
    )
    val rippleAlpha by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ripple_alpha",
    )

    val a11yDesc = tr(
        "Illustration showing toggling Quietie permission switch to On.",
        "动画示意：将 Quietie 权限开关切换为开启状态。",
        "動畫示意：將 Quietie 權限開關切換為開啟狀態。",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = a11yDesc }
            .testTag("guide_direct_toggle_animation"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(extra.primaryButtonBg.copy(alpha = 0.14f)),
                ) {
                    QuietieLogoMark(size = 20.dp, tint = extra.primaryButtonBg)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr("Allow Quietie", "允许 Quietie", "允許 Quietie"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isOn) {
                            tr("Enabled · Ready to return", "已开启 · 返回即可", "已開啟 · 返回即可")
                        } else {
                            tr("Tap switch to enable", "轻点右侧开关开启", "輕點右側開關開啟")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOn) extra.statusDotGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(56.dp, 34.dp)) {
                if (!isOn) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .scale(rippleScale)
                            .alpha(rippleAlpha)
                            .clip(CircleShape)
                            .background(extra.primaryButtonBg.copy(alpha = 0.35f)),
                    )
                }
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .size(width = 48.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(trackColor),
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = thumbOffset)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                }
            }
        }
    }
}

/**
 * Animated generic 3-step loop for permission app-list destinations:
 * Step 0: Find Quietie -> Step 1: Tap Quietie row -> Step 2: Turn switch ON.
 */
@Composable
fun AppListThreeStepGuidanceAnimation(
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            step = 0
            delay(1300L)
            step = 1
            delay(1200L)
            step = 2
            delay(1600L)
        }
    }

    val isSwitchOn = step == 2
    val switchColor by animateColorAsState(
        targetValue = if (isSwitchOn) extra.statusDotGreen else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
        animationSpec = tween(280),
        label = "list_switch_color",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (isSwitchOn) 18.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "list_switch_thumb",
    )

    val a11yDesc = tr(
        "Three-step illustration: find Quietie in the list, tap it, and turn the permission switch on.",
        "三步动画示意：在列表中找到 Quietie、轻点进入、打开权限开关。",
        "三步動畫示意：在清單中找到 Quietie、輕點進入、開啟權限開關。",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = a11yDesc }
            .testTag("guide_app_list_animation"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            // Compact step pill indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    tr("1. Find", "1. 找到", "1. 找到"),
                    tr("2. Tap", "2. 轻点", "2. 輕點"),
                    tr("3. Turn ON", "3. 开启", "3. 開啟"),
                ).forEachIndexed { idx, label ->
                    val active = step == idx
                    Surface(
                        shape = CircleShape,
                        color = if (active) {
                            extra.primaryButtonBg.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.5.sp,
                            ),
                            color = if (active) extra.primaryButtonBg else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        )
                    }
                }
            }

            // Mock placeholder row above
            GenericSkeletonAppRow(alpha = 0.35f)

            // Highlighted Quietie row
            val rowHighlight by animateColorAsState(
                targetValue = when (step) {
                    0 -> extra.primaryButtonBg.copy(alpha = 0.12f)
                    1 -> extra.primaryButtonBg.copy(alpha = 0.22f)
                    else -> extra.statusDotGreen.copy(alpha = 0.14f)
                },
                animationSpec = tween(260),
                label = "quietie_row_bg",
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = rowHighlight,
                border = BorderStroke(
                    width = if (step >= 0) 1.25.dp else 0.dp,
                    color = if (isSwitchOn) extra.statusDotGreen.copy(alpha = 0.55f) else extra.primaryButtonBg.copy(alpha = 0.5f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(extra.primaryButtonBg.copy(alpha = 0.18f)),
                        ) {
                            QuietieLogoMark(size = 16.dp, tint = extra.primaryButtonBg)
                        }
                        Text(
                            text = "Quietie",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "row_step_indicator",
                    ) { s ->
                        when (s) {
                            0 -> Text(
                                text = tr("Here", "这里", "這裡"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = extra.primaryButtonBg,
                            )
                            1 -> Icon(
                                imageVector = Icons.Outlined.TouchApp,
                                contentDescription = null,
                                tint = extra.primaryButtonBg,
                                modifier = Modifier.size(20.dp),
                            )
                            else -> Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 24.dp)
                                    .clip(CircleShape)
                                    .background(switchColor),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = thumbOffset)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.White),
                                )
                            }
                        }
                    }
                }
            }

            // Mock placeholder row below
            GenericSkeletonAppRow(alpha = 0.25f)
        }
    }
}

@Composable
private fun GenericSkeletonAppRow(alpha: Float) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .alpha(alpha),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
        )
        Box(
            modifier = Modifier
                .height(10.dp)
                .width(104.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
        )
    }
}

@Composable
fun SettingsFallbackGuidanceCard(
    isUnavailable: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = extra.warningBg.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, extra.warningText.copy(alpha = 0.22f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("guide_settings_fallback_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = extra.warningText,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isUnavailable) {
                        tr("Manual Settings path", "请手动打开系统设置", "請手動開啟系統設定")
                    } else {
                        tr("Opened App Info fallback", "通用应用信息路径", "通用應用資訊路徑")
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = extra.warningText,
                )
            }
            Text(
                text = tr(
                    "Open Android Settings → Apps → Special app access → Do Not Disturb access → Quietie → Allow.",
                    "请前往：系统设置 → 应用 → 特殊应用权限 → 勿扰权限 → Quietie → 开启允许。",
                    "請前往：系統設定 → 應用 → 特殊應用權限 → 勿擾權限 → Quietie → 開啟允許。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * Calm green spring-animated checkmark celebration with subtle halo ring & optional haptic tick.
 */
@Composable
fun PermissionVerifiedCelebration(
    size: Dp = 88.dp,
    playHaptic: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(0.55f) }
    val ringScale = remember { Animatable(0.75f) }

    LaunchedEffect(Unit) {
        if (playHaptic) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        }
        ringScale.animateTo(
            targetValue = 1.15f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing),
        )
    }
    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val a11yDesc = tr("Permission verified successfully", "权限验证成功", "權限驗證成功")
    val green = extra.statusDotGreen

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = a11yDesc }
            .testTag("permission_verified_celebration"),
    ) {
        Canvas(modifier = Modifier.size(size).scale(ringScale.value)) {
            drawCircle(
                color = green.copy(alpha = 0.22f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }
        Surface(
            shape = CircleShape,
            color = green.copy(alpha = 0.16f),
            border = BorderStroke(1.5.dp, green.copy(alpha = 0.55f)),
            modifier = Modifier
                .size(size * 0.72f)
                .scale(scale.value),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = green,
                    modifier = Modifier.size(size * 0.36f),
                )
            }
        }
    }
}

/**
 * Progressive failure recovery card:
 * - retryCount == 1: concise gentle hint
 * - retryCount == 2: richer step-by-step guidance cue
 * - retryCount >= 3 or launch/OEM failure: compact diagnostics summary + recovery actions
 */
@Composable
fun ProgressiveFailureRecoveryCard(
    record: PermissionGateRecord,
    oemFamily: DeviceOemFamily,
    onRetry: () -> Unit,
    onOpenDiagnostics: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val isPersistentFailure = record.retryCount >= 3 ||
        record.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED ||
        record.failureCategory == FailureCategory.UNSUPPORTED_DESTINATION
    val isSecondFailure = record.retryCount == 2
    val isRevoked = record.failureCategory == FailureCategory.PERMISSION_REVOKED
    val isSyncDelayed = record.failureCategory == FailureCategory.SYNC_DELAYED

    val headline = when {
        isSyncDelayed -> tr(
            "Still syncing with Android…",
            "正在等待系统同步权限状态…",
            "正在等待系統同步權限狀態…",
        )
        isRevoked -> tr(
            "Access was turned off externally",
            "系统权限已在外部被关闭",
            "系統權限已在外部被關閉",
        )
        record.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED -> tr(
            "Could not open Settings automatically",
            "未能自动跳转到系统设置",
            "未能自動跳轉到系統設定",
        )
        isPersistentFailure -> tr(
            "Still unable to verify — here are diagnostics",
            "多次未检测到授权，已为你生成诊断信息",
            "多次未偵測到授權，已為你產生診斷資訊",
        )
        isSecondFailure -> tr(
            "Need a closer look? Follow the 3 steps above",
            "仍未生效？请按上方 3 步动画仔细确认",
            "仍未生效？請按上方 3 步動畫仔細確認",
        )
        else -> tr(
            "Not enabled yet — tap Quietie and switch ON",
            "尚未检测到开启，进入后找到 Quietie 并打开开关",
            "尚未偵測到開啟，進入後找到 Quietie 並開啟開關",
        )
    }

    val body = when {
        isSyncDelayed -> tr(
            "Some phones take a moment to update after toggling. Quietie will verify automatically.",
            "部分机型在切换开关后存在短暂延迟，Quietie 会自动复检。",
            "部分機型在切換開關後存在短暫延遲，Quietie 會自動複檢。",
        )
        isRevoked -> tr(
            "Your apps and priority contacts are safely preserved. Re-enable access to resume Quiet mode.",
            "你的应用与重要联系人规则均已安全保留，重新开启即可恢复。",
            "你的應用與重要聯絡人規則均已安全保留，重新開啟即可恢復。",
        )
        record.failureCategory == FailureCategory.SETTINGS_LAUNCH_FAILED -> tr(
            "Your system blocked direct navigation. Follow the manual path card above, then tap Retry to re-check.",
            "系统拦截了自动跳转。请按上方手动路径完成设置，然后点击重试核验。",
            "系統攔截了自動跳轉。請按上方手動路徑完成設定，然後點擊重試核驗。",
        )
        isPersistentFailure -> tr(
            "Device: ${oemFamily.displayName} · Route: ${record.routeKind?.name ?: "AUTO"} · Retries: ${record.retryCount} · OS check: ${record.layers.levelAPermission.label}",
            "设备：${oemFamily.displayName} · 路径：${record.routeKind?.name ?: "AUTO"} · 重试：${record.retryCount} 次 · 系统授权：${record.layers.levelAPermission.label}",
            "裝置：${oemFamily.displayName} · 路徑：${record.routeKind?.name ?: "AUTO"} · 重試：${record.retryCount} 次 · 系統授權：${record.layers.levelAPermission.label}",
        )
        isSecondFailure -> tr(
            "Check that you turned on the switch specifically for Quietie (not another app), then return here.",
            "请确认打开的是「Quietie」对应的开关，返回后将自动完成核验。",
            "請確認開啟的是「Quietie」對應的開關，返回後將自動完成核驗。",
        )
        else -> tr(
            "No worries — you can try again right away, or exit for now and your progress will be saved.",
            "没关系，你可以随时重试，或先退出引导（进度会自动保留）。",
            "沒關係，你可以隨時重試，或先退出引導（進度會自動保留）。",
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = extra.warningBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, extra.warningText.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("progressive_failure_recovery_card"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = extra.warningText,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = extra.warningText,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (isPersistentFailure) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Re-check now", "重新检测", "重新偵測"))
                    }
                    if (onOpenDiagnostics != null) {
                        TextButton(
                            onClick = onOpenDiagnostics,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(tr("Diagnostics", "查看诊断", "檢視診斷"))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Debug-only banner rendered when an Author Testing permission simulation is active.
 */
@Composable
fun SimulationActiveBanner(
    label: String,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extra.warningBg,
        border = BorderStroke(1.dp, extra.warningText.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("debug_simulation_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Science,
                    contentDescription = null,
                    tint = extra.warningText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = tr("SIMULATION: $label", "模拟模式：$label", "模擬模式：$label"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = extra.warningText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onReset,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    text = tr("Reset", "恢复真实", "還原真實"),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = extra.warningText,
                )
            }
        }
    }
}
