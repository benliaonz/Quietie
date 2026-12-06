package com.example.stagea

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.PebblePillVariant
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.ceramicPuck
import com.example.ui.theme.frostedPorcelainCard
import com.example.ui.theme.recessedDish
import com.example.ui.theme.tactilePebblePill

@Composable
fun QuietieLogoMark(
    size: Dp,
    tint: Color = LocalQuietieColors.current.brandSage,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_quietie_logo),
        contentDescription = "Quietie Q monogram",
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size),
    )
}

@Composable
fun SubViewHeader(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("subview_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing?.invoke()
    }
}

/**
 * Frosted Porcelain Card (`22.dp` default radius, translucent `#FFFFFF` 88% in Zen Light
 * or `#1B1E1C` 88% in Midnight Dark, `1.dp` top specular highlight edge, soft grounded shadow).
 */
@Composable
fun QuietieCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderStroke: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .frostedPorcelainCard(
                cornerRadius = cornerRadius,
                containerOverride = containerColor,
            )
            .let {
                if (borderStroke != null) it.border(borderStroke, RoundedCornerShape(cornerRadius)) else it
            }
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(contentPadding),
    ) {
        content()
    }
}

/**
 * Soft rounded-square ceramic checkbox for selection cards (`ON-02`, `APP-02`, `PR-01`, `ST-02`, `QQ-01`).
 */
@Composable
fun QuietieCheckbox(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val shape = RoundedCornerShape(7.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(24.dp)
            .clip(shape)
            .background(if (checked) extra.checkboxFill else Color.Transparent)
            .border(
                width = 1.25.dp,
                color = if (checked) extra.primaryButtonBg.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline,
                shape = shape,
            ),
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = extra.primaryButtonBg,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

enum class QuietieButtonStyle {
    PRIMARY,
    SECONDARY,
    OUTLINED,
}

@Composable
fun QuietiePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: QuietieButtonStyle = QuietieButtonStyle.PRIMARY,
    enabled: Boolean = true,
    testTag: String? = null,
) {
    val extra = LocalQuietieColors.current
    val bg = when (style) {
        QuietieButtonStyle.PRIMARY -> extra.primaryButtonBg
        QuietieButtonStyle.SECONDARY -> extra.pillButtonBg
        QuietieButtonStyle.OUTLINED -> Color.Transparent
    }.let { if (enabled) it else it.copy(alpha = 0.45f) }

    val fg = when (style) {
        QuietieButtonStyle.PRIMARY -> extra.primaryButtonText
        QuietieButtonStyle.SECONDARY -> extra.pillButtonText
        QuietieButtonStyle.OUTLINED -> MaterialTheme.colorScheme.onSurface
    }.let { if (enabled) it else it.copy(alpha = 0.6f) }

    val border = if (style == QuietieButtonStyle.OUTLINED) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    } else {
        null
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(25.dp),
        color = bg,
        border = border,
        modifier = modifier
            .defaultMinSize(minHeight = 50.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 13.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Recessed Ceramic Dish (`202.dp`) + Floating Chamfered Warm Porcelain Hero Switch (`168.dp`),
 * radial sage ambient glow behind the dish, crisp dark botanical crescent (`#3B4F37`) / moonlit sage (`#95B59B`),
 * `Quiet`, `Keep what matters.`, and tactile pill `Quick Quiet >`.
 */
@Composable
fun QuietieCentralSwitch(
    state: PreviewEffectiveState,
    activeProfileName: String,
    strings: QuietieStrings,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "puck_press_scale",
    )

    val puckTint by animateColorAsState(
        targetValue = when (state) {
            PreviewEffectiveState.QUIET -> extra.puckMid
            PreviewEffectiveState.LIMITED, PreviewEffectiveState.CHECK -> extra.warningBg
            else -> extra.puckLight
        },
        animationSpec = tween(durationMillis = 240),
        label = "puck_tint",
    )

    val label = when (state) {
        PreviewEffectiveState.NORMAL -> strings.stateNormal
        PreviewEffectiveState.ACTIVATING -> strings.stateActivating
        PreviewEffectiveState.QUIET -> activeProfileName
        PreviewEffectiveState.LIMITED -> strings.stateLimited
        PreviewEffectiveState.CHECK -> strings.stateCheck
    }
    val sub = when (state) {
        PreviewEffectiveState.NORMAL -> strings.normalBaselineSub
        PreviewEffectiveState.ACTIVATING -> strings.activatingSub
        PreviewEffectiveState.QUIET -> strings.quietActiveSub
        PreviewEffectiveState.LIMITED -> strings.limitedSub
        PreviewEffectiveState.CHECK -> strings.checkSub
    }
    val icon: ImageVector = when (state) {
        PreviewEffectiveState.NORMAL -> Icons.Outlined.LightMode
        PreviewEffectiveState.ACTIVATING -> Icons.Outlined.Sync
        PreviewEffectiveState.QUIET -> Icons.Filled.DarkMode
        PreviewEffectiveState.LIMITED -> Icons.Outlined.Info
        PreviewEffectiveState.CHECK -> Icons.Outlined.ErrorOutline
    }
    val iconTint = when (state) {
        PreviewEffectiveState.LIMITED, PreviewEffectiveState.CHECK -> extra.warningText
        PreviewEffectiveState.QUIET -> extra.switchMoonTint
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        // Outer recessed ceramic dish with subtle radial sage ambient glow
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(204.dp)
                .recessedDish(
                    cornerRadius = null,
                    showAmbientSageGlow = state == PreviewEffectiveState.QUIET || state == PreviewEffectiveState.ACTIVATING,
                ),
        ) {
            // Floating 168.dp chamfered warm porcelain hero puck
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(168.dp)
                    .scale(scale)
                    .ceramicPuck(
                        cornerRadius = null,
                        pressed = isPressed,
                        fillOverride = if (state == PreviewEffectiveState.QUIET) null else puckTint,
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Switch,
                        onClick = onToggle,
                    )
                    .semantics {
                        contentDescription = "$label — ${strings.tapToSwitch}"
                    }
                    .testTag("central_quiet_switch"),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(if (state == PreviewEffectiveState.QUIET) 56.dp else 44.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp,
                letterSpacing = (-0.5).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Tactile Recessed Segmented Track (`My Apps` elevated porcelain thumb / `My People` / circular `+` puck)
 * replicating the attached Warm Porcelain Final Render.
 */
@Composable
fun RecessedSegmentedBar(
    segment: HomeSegment,
    appsLabel: String,
    peopleLabel: String,
    onSelectSegment: (HomeSegment) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .recessedDish(cornerRadius = 25.dp)
            .padding(4.dp),
    ) {
        // My Apps thumb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .let {
                    if (segment == HomeSegment.APPS) it.ceramicPuck(cornerRadius = 21.dp) else it.clip(RoundedCornerShape(21.dp))
                }
                .clickable(role = Role.Tab) { onSelectSegment(HomeSegment.APPS) }
                .semantics { selected = segment == HomeSegment.APPS }
                .testTag("segment_my_apps"),
        ) {
            Text(
                text = appsLabel,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (segment == HomeSegment.APPS) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 15.sp,
                ),
                color = if (segment == HomeSegment.APPS) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // My People thumb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .let {
                    if (segment == HomeSegment.PEOPLE) it.ceramicPuck(cornerRadius = 21.dp) else it.clip(RoundedCornerShape(21.dp))
                }
                .clickable(role = Role.Tab) { onSelectSegment(HomeSegment.PEOPLE) }
                .semantics { selected = segment == HomeSegment.PEOPLE }
                .testTag("segment_my_people"),
        ) {
            Text(
                text = peopleLabel,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (segment == HomeSegment.PEOPLE) FontWeight.Medium else FontWeight.Normal,
                    fontSize = 15.sp,
                ),
                color = if (segment == HomeSegment.PEOPLE) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Nested circular `+` porcelain puck inside the right edge of the track
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .ceramicPuck(cornerRadius = null)
                .clickable(onClick = onAddClick)
                .semantics {
                    contentDescription = if (segment == HomeSegment.APPS) "Add apps" else "Add people"
                }
                .testTag("add_item_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Tactile Soft-Pebble Rule Pill shown on every Home App/Person row:
 * - RING: Muted sage pebble (`Ring · Dew`)
 * - VIBRATE: Elevated warm porcelain white pebble (`Vibrate`)
 * - SILENT: Muted warm stone pebble (`Silent`)
 * - DEFAULT: Clean borderless text (`Default`)
 */
@Composable
fun TactileRulePebble(
    itemName: String,
    behavior: AlertBehavior,
    soundName: String?,
    muted: Boolean,
    strings: QuietieStrings,
    onCycleBehavior: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current

    if (behavior == AlertBehavior.DEFAULT) {
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = modifier
                .defaultMinSize(minWidth = 76.dp, minHeight = 40.dp)
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onCycleBehavior)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .semantics { contentDescription = "$itemName, ${strings.behaviorDefault}" }
                .testTag("pebble_${itemName.lowercase()}_default"),
        ) {
            Text(
                text = strings.behaviorDefault,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = if (muted) 0.55f else 0.9f),
            )
        }
        return
    }

    val variant = when (behavior) {
        AlertBehavior.RING -> PebblePillVariant.RING
        AlertBehavior.VIBRATE -> PebblePillVariant.VIBRATE
        AlertBehavior.SILENT -> PebblePillVariant.SILENT
        AlertBehavior.DEFAULT -> PebblePillVariant.QUICK_QUIET
    }
    val textColor = when (behavior) {
        AlertBehavior.RING -> extra.pebbleRingText
        AlertBehavior.VIBRATE -> extra.pebbleVibrateText
        AlertBehavior.SILENT -> extra.pebbleSilentText
        AlertBehavior.DEFAULT -> MaterialTheme.colorScheme.onBackground
    }.copy(alpha = if (muted) 0.65f else 1f)

    val label = when (behavior) {
        AlertBehavior.RING -> if (!soundName.isNullOrBlank() && soundName != "System Default") {
            "${strings.behaviorRing} · $soundName"
        } else {
            strings.behaviorRing
        }
        AlertBehavior.VIBRATE -> strings.behaviorVibrate
        AlertBehavior.SILENT -> strings.behaviorSilent
        AlertBehavior.DEFAULT -> strings.behaviorDefault
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minWidth = 96.dp, minHeight = 36.dp)
            .tactilePebblePill(variant = variant, muted = muted)
            .clickable(onClick = onCycleBehavior)
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .semantics { contentDescription = "$itemName, $label" }
            .testTag("pebble_${itemName.lowercase()}_${behavior.name.lowercase()}"),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            ),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Dimensional rounded-square app icons crafted with smooth Compose Canvas gradients
 * so the Home frosted porcelain card looks crisp and recognizable in Stage A previews.
 */
@Composable
fun DimensionalAppIcon(
    app: PreviewAppRule,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp)),
    ) {
        when (app.id) {
            "whatsapp" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF4BE37A), Color(0xFF1BB852))),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                    // Speech bubble ring
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.48f
                    val r = size.minDimension * 0.28f
                    drawCircle(
                        color = Color.White,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.4.dp.toPx()),
                    )
                    // Bubble tail
                    val tail = Path().apply {
                        moveTo(cx - r * 0.65f, cy + r * 0.65f)
                        lineTo(cx - r * 1.05f, cy + r * 1.15f)
                        lineTo(cx - r * 0.15f, cy + r * 0.92f)
                        close()
                    }
                    drawPath(tail, color = Color.White)
                    // Phone handset arc inside
                    drawArc(
                        color = Color.White,
                        startAngle = 25f,
                        sweepAngle = 125f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f),
                        size = Size(r * 0.9f, r * 0.9f),
                        style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            "wechat" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF2ED968), Color(0xFF07B952))),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                    // Back bubble
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(size.width * 0.18f, size.height * 0.22f),
                        size = Size(size.width * 0.44f, size.height * 0.36f),
                    )
                    // Front bubble
                    drawOval(
                        color = Color(0xFFEFFFF4),
                        topLeft = Offset(size.width * 0.40f, size.height * 0.42f),
                        size = Size(size.width * 0.42f, size.height * 0.34f),
                    )
                    // Two tiny eyes
                    drawCircle(Color(0xFF07B952), 1.6.dp.toPx(), Offset(size.width * 0.34f, size.height * 0.37f))
                    drawCircle(Color(0xFF07B952), 1.6.dp.toPx(), Offset(size.width * 0.46f, size.height * 0.37f))
                }
            }

            "gmail" -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = Color.White,
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                    val mLeft = size.width * 0.22f
                    val mRight = size.width * 0.78f
                    val mTop = size.height * 0.30f
                    val mBottom = size.height * 0.72f
                    val strokeW = 3.2.dp.toPx()
                    // Left blue post
                    drawLine(Color(0xFF4285F4), Offset(mLeft, mTop), Offset(mLeft, mBottom), strokeW, StrokeCap.Round)
                    // Right green post
                    drawLine(Color(0xFF34A853), Offset(mRight, mTop), Offset(mRight, mBottom), strokeW, StrokeCap.Round)
                    // Top-right amber shoulder
                    drawLine(Color(0xFFFBBC05), Offset(mRight, mTop), Offset(size.width * 0.5f, size.height * 0.54f), strokeW, StrokeCap.Round)
                    // Red V chevron
                    val vPath = Path().apply {
                        moveTo(mLeft, mTop)
                        lineTo(size.width * 0.5f, size.height * 0.54f)
                        lineTo(mRight, mTop)
                    }
                    drawPath(vPath, Color(0xFFEA4335), style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }

            "calendar" -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val b = 5.dp.toPx()
                        // Blue top/left frame
                        drawRect(Color(0xFF4285F4), Offset.Zero, Size(size.width * 0.75f, b))
                        drawRect(Color(0xFF4285F4), Offset.Zero, Size(b, size.height * 0.75f))
                        // Amber right bar
                        drawRect(Color(0xFFFBBC05), Offset(size.width - b, 0f), Size(b, size.height * 0.75f))
                        // Green bottom bar
                        drawRect(Color(0xFF34A853), Offset(0f, size.height - b), Size(size.width * 0.75f, b))
                        // Red corner accent
                        drawRect(Color(0xFFEA4335), Offset(size.width - b, size.height - b), Size(b, b))
                    }
                    Text(
                        text = "4",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                        color = Color(0xFF1A73E8),
                    )
                }
            }

            else -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(app.tint.copy(alpha = 0.24f), app.tint.copy(alpha = 0.12f)),
                            ),
                        ),
                ) {
                    Text(
                        text = app.monogram,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = app.tint,
                    )
                }
            }
        }
    }
}

/**
 * Compact 3-icon segmented control retained for Contact Detail (`PE-02`) modal sheet.
 */
@Composable
fun InlineAlertSegmentedControl(
    itemName: String,
    current: AlertBehavior,
    muted: Boolean,
    onSelect: (AlertBehavior) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val options = listOf(
        Triple(AlertBehavior.RING, Icons.Outlined.NotificationsActive, "Ring"),
        Triple(AlertBehavior.VIBRATE, Icons.Outlined.Vibration, "Vibrate"),
        Triple(AlertBehavior.SILENT, Icons.Outlined.NotificationsOff, "Silent"),
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .recessedDish(cornerRadius = 18.dp)
            .padding(3.dp),
    ) {
        options.forEach { (mode, icon, label) ->
            val isSelected = current == mode
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 42.dp, minHeight = 36.dp)
                    .let {
                        if (isSelected) it.ceramicPuck(cornerRadius = 15.dp) else it.clip(RoundedCornerShape(15.dp))
                    }
                    .clickable(role = Role.RadioButton) { onSelect(mode) }
                    .semantics {
                        selected = isSelected
                        contentDescription = "$itemName, $label"
                    }
                    .testTag("inline_${itemName.lowercase()}_${mode.name.lowercase()}"),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected && !muted) extra.pillActiveIcon else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Floating Frosted Bottom Dock matching the attached Warm Porcelain Final Render:
 * Compact 4-tab navigation (`Home / Profiles / Schedule / Settings`, 48dp touch targets)
 * inside a floating frosted porcelain capsule (`28.dp` radius) with a subtle `4.dp` active dot indicator.
 */
@Composable
fun QuietieFloatingBottomDock(
    activeTab: MainTab,
    strings: QuietieStrings,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .frostedPorcelainCard(cornerRadius = 31.dp)
                .padding(horizontal = 12.dp),
        ) {
            val items = listOf(
                Triple(MainTab.HOME, strings.tabHome, Icons.Outlined.Home),
                Triple(MainTab.PROFILES, strings.tabProfiles, Icons.Outlined.Layers),
                Triple(MainTab.SCHEDULE, strings.tabSchedule, Icons.Outlined.CalendarToday),
                Triple(MainTab.SETTINGS, strings.tabSettings, Icons.Outlined.Settings),
            )
            items.forEach { (tab, label, icon) ->
                val isSelected = tab == activeTab
                val tint = if (isSelected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics {
                            selected = isSelected
                            contentDescription = label
                        }
                        .testTag("nav_${tab.name.lowercase()}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(23.dp),
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) extra.dockActiveDot else Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Discreet Stage A Design Review Sheet — opened via long-pressing the top-left `Q` monogram
 * on Home or tapping the bottom footer link inside Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageAReviewSheet(
    themeMode: QuietieThemeMode,
    language: QuietieLanguage,
    effectiveState: PreviewEffectiveState,
    entitlement: EntitlementPreviewMode,
    strings: QuietieStrings,
    onSelectTheme: (QuietieThemeMode) -> Unit,
    onSelectLanguage: (QuietieLanguage) -> Unit,
    onSelectState: (PreviewEffectiveState) -> Unit,
    onCycleEntitlement: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenBrandLogo: () -> Unit,
    onOpenTrialExpiry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val extra = LocalQuietieColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Text(
                text = strings.stageABadge,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Warm Porcelain & Minimal Monogram Stage A review controls. Inspect Light/Dark themes, all 5 Home states, Onboarding (ON-01..06), Widgets, and BI-03 without cluttering the app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themes = listOf(
                        QuietieThemeMode.ZEN to "Zen Light",
                        QuietieThemeMode.MIDNIGHT to "Midnight Dark",
                        QuietieThemeMode.SOFT_UI to "Soft UI",
                        QuietieThemeMode.ZEN_DARK to "Basic Dark",
                    )
                    items(themes) { (mode, label) ->
                        ReviewChip(
                            label = label,
                            selected = mode == themeMode,
                            onClick = { onSelectTheme(mode) },
                            testTag = "theme_${mode.name.lowercase()}",
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietieLanguage.entries.forEach { lang ->
                        ReviewChip(
                            label = lang.displayName,
                            selected = lang == language,
                            onClick = { onSelectLanguage(lang) },
                            testTag = "lang_${lang.name.lowercase()}",
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Home Switch State (HM-01..04)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val states = listOf(
                        PreviewEffectiveState.QUIET to strings.stateQuiet,
                        PreviewEffectiveState.NORMAL to strings.stateNormal,
                        PreviewEffectiveState.ACTIVATING to strings.stateActivating,
                        PreviewEffectiveState.LIMITED to strings.stateLimited,
                        PreviewEffectiveState.CHECK to strings.stateCheck,
                    )
                    items(states) { (st, lbl) ->
                        ReviewChip(
                            label = lbl,
                            selected = st == effectiveState,
                            onClick = { onSelectState(st) },
                            testTag = "review_state_${st.name.lowercase()}",
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stage A Preview Flows", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = {
                        onDismiss()
                        onOpenOnboarding()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("open_onboarding_preview"),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Onboarding flow (ON-01..06)", style = MaterialTheme.typography.bodyMedium)
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = {
                        onDismiss()
                        onOpenBrandLogo()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("open_brand_preview"),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Approved Q Logo & Swatches", style = MaterialTheme.typography.bodyMedium)
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = onCycleEntitlement,
                    modifier = Modifier.fillMaxWidth().testTag("cycle_tier_preview"),
                ) {
                    val tierLabel = when (entitlement) {
                        EntitlementPreviewMode.FREE -> "Free"
                        EntitlementPreviewMode.TRIAL_ACTIVE -> "14d Trial"
                        EntitlementPreviewMode.TRIAL_EXPIRED -> "Trial Expired"
                        EntitlementPreviewMode.PRO_OWNED -> "Pro Unlocked"
                    }
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Entitlement tier", style = MaterialTheme.typography.bodyMedium)
                        Text(tierLabel, style = MaterialTheme.typography.labelLarge, color = extra.primaryButtonBg)
                    }
                }
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = {
                        onDismiss()
                        onOpenTrialExpiry()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("open_bi03_preview"),
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Trial expiry cap flow (BI-03)", style = MaterialTheme.typography.bodyMedium)
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            QuietiePillButton(
                text = strings.done,
                style = QuietieButtonStyle.SECONDARY,
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ReviewChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val extra = LocalQuietieColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) extra.primaryButtonBg else MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) extra.primaryButtonText else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

fun AlertBehavior.localizedLabel(strings: QuietieStrings): String = when (this) {
    AlertBehavior.RING -> strings.behaviorRing
    AlertBehavior.VIBRATE -> strings.behaviorVibrate
    AlertBehavior.SILENT -> strings.behaviorSilent
    AlertBehavior.DEFAULT -> strings.behaviorDefault
}
