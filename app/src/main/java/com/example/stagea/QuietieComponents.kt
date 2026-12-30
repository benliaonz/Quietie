package com.example.stagea

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PersonOutline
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.ContentScale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import com.example.R
import com.example.poc.platform.ContactAvatarStore
import com.example.ui.theme.LocalQuietieColors
import com.example.ui.theme.PebblePillVariant
import com.example.ui.theme.QuietieMonoFontFamily
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.ZenSunCoreDeep
import com.example.ui.theme.ZenSunCoreLight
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
    showBackButton: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("subview_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = tr("Back", "返回", "返回"),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.15).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.90f),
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
                contentDescription = tr("Selected", "已选中", "已選中"),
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
        shape = RoundedCornerShape(26.dp),
        color = bg,
        border = border,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.5.sp,
                    letterSpacing = 0.1.sp,
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Recessed Ceramic Dish (`206.dp`) + Floating Chamfered Warm Porcelain Hero Switch (`168.dp`),
 * animated radial golden-amber sunlit aura (Normal) ↔ luminous sage aura & ripple ring (Quiet),
 * spring depression physics, and smooth Sun ↔ Botanical Crescent Moon morph matching the video.
 */
@Composable
fun QuietieCentralSwitch(
    state: PreviewEffectiveState,
    activeProfileName: String,
    strings: QuietieStrings,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    needsDndAttention: Boolean = false,
    activeQuickDuration: String? = null,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.935f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "puck_press_scale",
    )

    // Expanding luminous halo ripple whenever the user toggles mode
    val haloRipple = remember { Animatable(0f) }
    var hasInitializedState by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        if (hasInitializedState) {
            haloRipple.snapTo(0.02f)
            haloRipple.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            )
        } else {
            hasInitializedState = true
        }
    }

    val showAmberAttention = needsDndAttention
    val infiniteTransition = rememberInfiniteTransition(label = "dial_ambient_motion")
    val pulseFactor by infiniteTransition.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "amber_pulse_alpha",
    )
    // Slow meditative 4.5s breathing glow for active Quiet precision bezel
    val quietBreath by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "quiet_dial_breath",
    )
    val attentionRingAlpha by animateFloatAsState(
        targetValue = if (showAmberAttention) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "attention_ring_alpha",
    )

    val ambientGlowColor by animateColorAsState(
        targetValue = when {
            showAmberAttention -> extra.attentionRingGlow
            state == PreviewEffectiveState.NORMAL -> extra.ambientSunGlow
            state == PreviewEffectiveState.QUIET || state == PreviewEffectiveState.ACTIVATING -> extra.ambientSageGlow
            else -> extra.warningText
        },
        animationSpec = tween(durationMillis = 420),
        label = "dish_glow_color",
    )
    val ambientGlowAlpha by animateFloatAsState(
        targetValue = when {
            showAmberAttention -> 0.40f
            state == PreviewEffectiveState.NORMAL -> 0.34f
            state == PreviewEffectiveState.QUIET || state == PreviewEffectiveState.ACTIVATING -> 0.30f
            else -> 0.22f
        },
        animationSpec = tween(durationMillis = 420),
        label = "dish_glow_alpha",
    )
    val haloRingColor by animateColorAsState(
        targetValue = when {
            showAmberAttention -> extra.attentionRingGlow
            state == PreviewEffectiveState.NORMAL -> extra.ambientSunGlow
            else -> extra.sageHaloRing
        },
        animationSpec = tween(durationMillis = 360),
        label = "halo_ring_color",
    )

    val puckTint by animateColorAsState(
        targetValue = when (state) {
            PreviewEffectiveState.QUIET -> extra.puckMid
            PreviewEffectiveState.LIMITED, PreviewEffectiveState.CHECK -> extra.warningBg
            else -> extra.puckLight
        },
        animationSpec = tween(durationMillis = 280),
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
        PreviewEffectiveState.NORMAL -> strings.quietActiveSub
        PreviewEffectiveState.ACTIVATING -> strings.activatingSub
        PreviewEffectiveState.QUIET -> strings.quietActiveSub
        PreviewEffectiveState.LIMITED -> strings.limitedSub
        PreviewEffectiveState.CHECK -> strings.checkSub
    }

    val isQuietActive = state == PreviewEffectiveState.QUIET || state == PreviewEffectiveState.ACTIVATING
    val tickBaseColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val arcAccent = extra.brandSage

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        // Outer recessed ceramic dish (184.dp) with 60 precision horological micro-ticks & luminous arc
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(184.dp)
                .recessedDish(
                    cornerRadius = null,
                    ambientGlowColor = ambientGlowColor,
                    ambientGlowAlpha = if (showAmberAttention) ambientGlowAlpha * pulseFactor else ambientGlowAlpha,
                    haloRippleProgress = haloRipple.value,
                    haloRingColor = haloRingColor,
                    attentionRingColor = extra.attentionRingGlow,
                    attentionRingAlpha = attentionRingAlpha * pulseFactor,
                ),
        ) {
            // 60 hairline horological watch-dial ticks + softly glowing progress/breathing arc
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension / 2f
                val outerTickR = maxR * 0.905f
                val minorInnerR = maxR * 0.855f
                val majorInnerR = maxR * 0.822f

                for (i in 0 until 60) {
                    val isCardinal = i % 5 == 0
                    val angleRad = (i * 6.0 - 90.0) * PI / 180.0
                    val dx = cos(angleRad).toFloat()
                    val dy = sin(angleRad).toFloat()
                    val innerR = if (isCardinal) majorInnerR else minorInnerR
                    val alpha = when {
                        isQuietActive && isCardinal -> if (isDark) 0.34f else 0.32f
                        isQuietActive -> if (isDark) 0.16f else 0.16f
                        isCardinal -> if (isDark) 0.22f else 0.22f
                        else -> if (isDark) 0.10f else 0.10f
                    }
                    drawLine(
                        color = tickBaseColor.copy(alpha = alpha),
                        start = Offset(cx + dx * innerR, cy + dy * innerR),
                        end = Offset(cx + dx * outerTickR, cy + dy * outerTickR),
                        strokeWidth = if (isCardinal) 1.25.dp.toPx() else 0.85.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Luminous precision arc along the watch bezel when Quiet is active
                if (isQuietActive && !showAmberAttention) {
                    val arcR = maxR * 0.915f
                    val arcTopLeft = Offset(cx - arcR, cy - arcR)
                    val arcSize = Size(arcR * 2f, arcR * 2f)
                    val sweep = if (activeQuickDuration != null) 215f else 195f
                    val secondaryArc = extra.dialSecondaryGlow ?: arcAccent
                    // Soft outer glow stroke (dual-tone neon bloom when secondary glow is active)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                arcAccent.copy(alpha = 0.24f * quietBreath),
                                arcAccent.copy(alpha = 0.28f * quietBreath),
                                secondaryArc.copy(alpha = 0.28f * quietBreath),
                                secondaryArc.copy(alpha = 0.20f * quietBreath),
                            ),
                            center = Offset(cx, cy),
                        ),
                        startAngle = -88f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Crisp luminous inner filament
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                arcAccent.copy(alpha = 0.22f),
                                arcAccent.copy(alpha = 0.95f * quietBreath),
                                secondaryArc.copy(alpha = 0.96f),
                                secondaryArc.copy(alpha = 0.28f),
                            ),
                            center = Offset(cx, cy),
                        ),
                        startAngle = -88f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }

            // Floating 134.dp chamfered warm porcelain / smoked ceramic hero puck
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(134.dp)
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
                AnimatedContent(
                    targetState = state,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)))
                            .togetherWith(fadeOut(tween(170)) + scaleOut(targetScale = 0.78f, animationSpec = tween(170)))
                    },
                    label = "hero_symbol_morph",
                ) { target ->
                    when (target) {
                        PreviewEffectiveState.NORMAL -> RadiantGoldenSunIcon(
                            sunGlow = extra.ambientSunGlow,
                            modifier = Modifier.size(68.dp),
                        )
                        PreviewEffectiveState.QUIET -> Icon(
                            imageVector = Icons.Filled.DarkMode,
                            contentDescription = null,
                            tint = extra.switchMoonTint,
                            modifier = Modifier.size(48.dp),
                        )
                        PreviewEffectiveState.ACTIVATING -> Icon(
                            imageVector = Icons.Outlined.Sync,
                            contentDescription = null,
                            tint = extra.switchMoonTint,
                            modifier = Modifier.size(42.dp),
                        )
                        PreviewEffectiveState.LIMITED -> Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = extra.warningText,
                            modifier = Modifier.size(42.dp),
                        )
                        PreviewEffectiveState.CHECK -> Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = extra.warningText,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        AnimatedContent(
            targetState = label,
            transitionSpec = {
                fadeIn(tween(220)).togetherWith(fadeOut(tween(150)))
            },
            label = "hero_label_crossfade",
        ) { currentLabel ->
            Text(
                text = currentLabel,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 29.sp,
                    letterSpacing = (-0.5).sp,
                ),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Radiant luminous golden 3D-style Sun drawn crisply on Compose Canvas,
 * matching the warm sunlit Normal state in the reference video (00:02–00:03).
 */
@Composable
private fun RadiantGoldenSunIcon(
    sunGlow: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val coreRadius = size.minDimension * 0.24f
        val brightHighlight = androidx.compose.ui.graphics.lerp(sunGlow, Color.White, 0.58f)
        val midCore = androidx.compose.ui.graphics.lerp(sunGlow, Color.White, 0.22f)
        val deepCore = androidx.compose.ui.graphics.lerp(sunGlow, Color(0xFFB55D08), 0.28f)

        // Soft warm sunlit bloom right behind the sun core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    midCore.copy(alpha = 0.55f),
                    deepCore.copy(alpha = 0.20f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = size.minDimension * 0.52f,
            ),
            radius = size.minDimension * 0.52f,
            center = Offset(cx, cy),
        )

        // 8 softly tapered golden sun rays
        val rayInner = coreRadius * 1.38f
        val rayOuter = coreRadius * 1.88f
        val rayStroke = size.minDimension * 0.072f
        for (i in 0 until 8) {
            val angleRad = (i * 45.0) * PI / 180.0
            val dx = cos(angleRad).toFloat()
            val dy = sin(angleRad).toFloat()
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(midCore, deepCore),
                    start = Offset(cx + dx * rayInner, cy + dy * rayInner),
                    end = Offset(cx + dx * rayOuter, cy + dy * rayOuter),
                ),
                start = Offset(cx + dx * rayInner, cy + dy * rayInner),
                end = Offset(cx + dx * rayOuter, cy + dy * rayOuter),
                strokeWidth = rayStroke,
                cap = StrokeCap.Round,
            )
        }

        // Luminous warm golden sun sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(brightHighlight, midCore, deepCore),
                center = Offset(cx - coreRadius * 0.25f, cy - coreRadius * 0.25f),
                radius = coreRadius * 1.35f,
            ),
            radius = coreRadius,
            center = Offset(cx, cy),
        )
    }
}

/**
 * 6 curated luxury tonal gradients for contacts without a photo (or when user picks a monogram tone).
 */
data class ContactAvatarTone(
    val key: String,
    val labelEn: String,
    val labelZhCn: String,
    val labelZhTw: String,
    val topColor: Color,
    val bottomColor: Color,
    val textColor: Color = Color.White,
)

object ContactAvatarPalette {
    val tones: List<ContactAvatarTone> = listOf(
        ContactAvatarTone("rose", "Rose", "玫瑰", "玫瑰", Color(0xFFD08398), Color(0xFF7D3F54)),
        ContactAvatarTone("sage", "Sage", "青雾", "青霧", Color(0xFF8EAB92), Color(0xFF4B6851)),
        ContactAvatarTone("amber", "Amber", "琥珀", "琥珀", Color(0xFFDBA459), Color(0xFF8F5C24)),
        ContactAvatarTone("lilac", "Lilac", "星芋", "星芋", Color(0xFFA991D4), Color(0xFF5D4987)),
        ContactAvatarTone("slate", "Slate", "蓝灰", "藍灰", Color(0xFF7E9DB5), Color(0xFF3E5970)),
        ContactAvatarTone("terracotta", "Clay", "陶土", "陶土", Color(0xFFCE846B), Color(0xFF7F4735)),
    )

    fun resolve(key: String?): ContactAvatarTone? = tones.firstOrNull { it.key == key }
}

/**
 * Circular portrait avatar for My People rows, Contact Detail sheet, and Avatar Studio:
 * 1. Renders locally persisted real Contact Photo or Android Photo Picker photo (`person.avatarPath`)
 * 2. Falls back to bundled demo portraits for fixture IDs when no custom tone is chosen
 * 3. Renders a curated two-stop gradient monogram badge (`person.avatarTintKey` or theme-matched tint)
 */
@Composable
fun ContactAvatar(
    person: PreviewPersonRule,
    size: Dp = 42.dp,
    showStatusDot: Boolean = person.hasActiveIndicator,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val ringColor = if (isDark) {
        extra.brandSage.copy(alpha = 0.65f)
    } else {
        Color.White.copy(alpha = 0.88f)
    }

    val localBitmap = remember(person.avatarPath) {
        ContactAvatarStore.loadCachedBitmap(person.avatarPath)
    }
    val bundledAvatarRes = remember(person.id, person.name, person.avatarTintKey) {
        if (person.avatarTintKey != null) {
            null
        } else {
            when (person.id.lowercase()) {
                "emma" -> R.drawable.img_avatar_emma_1796589876551
                "liam" -> R.drawable.img_avatar_liam_1796589878450
                "sophia" -> R.drawable.img_avatar_sophia_1796589877621
                "noah" -> R.drawable.img_avatar_noah_1796589878621
                else -> when (person.name.lowercase()) {
                    "emma" -> R.drawable.img_avatar_emma_1796589876551
                    "liam" -> R.drawable.img_avatar_liam_1796589878450
                    "sophia" -> R.drawable.img_avatar_sophia_1796589877621
                    "noah" -> R.drawable.img_avatar_noah_1796589878621
                    else -> null
                }
            }
        }
    }
    val monogramTone = remember(person.avatarTintKey) {
        ContactAvatarPalette.resolve(person.avatarTintKey)
    }

    Box(modifier = modifier.size(size)) {
        when {
            localBitmap != null -> {
                Image(
                    bitmap = localBitmap.asImageBitmap(),
                    contentDescription = person.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(1.35.dp, ringColor, CircleShape),
                )
            }

            bundledAvatarRes != null -> {
                Image(
                    painter = painterResource(id = bundledAvatarRes),
                    contentDescription = person.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(1.25.dp, ringColor, CircleShape),
                )
            }

            else -> {
                val bgBrush = if (monogramTone != null) {
                    Brush.linearGradient(listOf(monogramTone.topColor, monogramTone.bottomColor))
                } else {
                    Brush.linearGradient(
                        listOf(
                            extra.pebbleRingBg,
                            extra.pebbleRingBg.copy(alpha = if (isDark) 0.72f else 0.85f),
                        ),
                    )
                }
                val initialColor = monogramTone?.textColor ?: extra.pebbleRingText
                val fontSp = (size.value * 0.40f).coerceIn(15f, 34f).sp
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(bgBrush)
                        .border(1.dp, ringColor.copy(alpha = 0.55f), CircleShape),
                ) {
                    Text(
                        text = person.initial.ifBlank { person.name.firstOrNull()?.uppercase() ?: "?" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = fontSp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = initialColor,
                    )
                }
            }
        }

        if (showStatusDot) {
            val dotSize = (size * 0.26f).coerceIn(10.dp, 16.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(extra.statusDotGreen)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}

/**
 * Tactile Recessed Segmented Track (`My Apps` / `My People` / circular `+` puck)
 * with a smoothly sliding elevated warm porcelain thumb (video 00:02–00:03).
 */
@Composable
fun RecessedSegmentedBar(
    segment: HomeSegment,
    appsLabel: String,
    peopleLabel: String,
    onSelectSegment: (HomeSegment) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    appsCount: Int? = null,
    peopleCount: Int? = null,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val addInteraction = remember { MutableInteractionSource() }
    val addPressed by addInteraction.collectIsPressedAsState()
    val addScale by animateFloatAsState(
        targetValue = if (addPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "add_puck_scale",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .recessedDish(cornerRadius = 24.dp)
            .padding(4.dp),
    ) {
        // Sliding porcelain/smoked-glass thumb inside the 2-tab area
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            val halfWidth = maxWidth / 2f
            val thumbOffset by animateDpAsState(
                targetValue = if (segment == HomeSegment.APPS) 0.dp else halfWidth,
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = 440f,
                ),
                label = "segment_thumb_slide",
            )

            // Gliding elevated ceramic/smoked thumb
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(halfWidth)
                    .fillMaxHeight()
                    .ceramicPuck(cornerRadius = 20.dp),
            )

            Row(modifier = Modifier.fillMaxSize()) {
                SegmentTabPill(
                    label = appsLabel,
                    count = appsCount,
                    selected = segment == HomeSegment.APPS,
                    isDark = isDark,
                    accent = extra.brandSage,
                    onClick = { onSelectSegment(HomeSegment.APPS) },
                    testTag = "segment_my_apps",
                    modifier = Modifier.weight(1f),
                )
                SegmentTabPill(
                    label = peopleLabel,
                    count = peopleCount,
                    selected = segment == HomeSegment.PEOPLE,
                    isDark = isDark,
                    accent = extra.brandSage,
                    onClick = { onSelectSegment(HomeSegment.PEOPLE) },
                    testTag = "segment_my_people",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Nested circular `+` puck inside the right edge of the track
        val addContentDescription = if (segment == HomeSegment.APPS) {
            tr("Add apps", "添加应用", "新增應用")
        } else {
            tr("Add people", "添加联系人", "新增聯絡人")
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .scale(addScale)
                .ceramicPuck(cornerRadius = null, pressed = addPressed)
                .clickable(
                    interactionSource = addInteraction,
                    indication = null,
                    onClick = onAddClick,
                )
                .semantics { contentDescription = addContentDescription }
                .testTag("add_item_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun SegmentTabPill(
    label: String,
    count: Int?,
    selected: Boolean,
    isDark: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = 8.dp)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 14.sp,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (count != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) {
                            accent.copy(alpha = if (isDark) 0.28f else 0.18f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.16f else 0.14f)
                        },
                    )
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = QuietieMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (selected) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * Flagship Uniform Rule Pill (`108.dp × 34.dp` strict fixed dimensions across ALL 4 states):
 * Pure, clean typography 100% mathematically centered horizontally & vertically inside every pill,
 * with a serene smoked-glass / porcelain tonal ladder from Ring → Vibrate → Silent → Default.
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "pebble_press_scale",
    )

    val lang = LocalQuietieLanguage.current
    val label = when (behavior) {
        AlertBehavior.RING -> if (!soundName.isNullOrBlank() && soundName != "System Default") {
            "${strings.behaviorRing} · ${QuietieLocalization.soundName(soundName, lang)}"
        } else {
            strings.behaviorRing
        }
        AlertBehavior.VIBRATE -> strings.behaviorVibrate
        AlertBehavior.SILENT -> strings.behaviorSilent
        AlertBehavior.DEFAULT -> strings.behaviorDefault
    }

    val pillFill = when (behavior) {
        AlertBehavior.RING -> extra.pebbleRingBg.copy(alpha = if (muted) 0.55f else 1f)
        AlertBehavior.VIBRATE -> if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (muted) 0.45f else 0.80f)
        } else {
            extra.pebbleVibrateBg.copy(alpha = if (muted) 0.60f else 0.95f)
        }
        AlertBehavior.SILENT -> if (isDark) {
            MaterialTheme.colorScheme.background.copy(alpha = if (muted) 0.45f else 0.72f)
        } else {
            extra.pebbleSilentBg.copy(alpha = if (muted) 0.55f else 0.90f)
        }
        AlertBehavior.DEFAULT -> if (isDark) {
            Color.White.copy(alpha = 0.03f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.50f)
        }
    }

    val pillBorder = when (behavior) {
        AlertBehavior.RING -> extra.brandSage.copy(alpha = if (isDark) 0.55f else 0.34f)
        AlertBehavior.VIBRATE -> if (isDark) Color.White.copy(alpha = 0.18f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
        AlertBehavior.SILENT -> if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
        AlertBehavior.DEFAULT -> MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.32f else 0.30f)
    }

    val textColor = when (behavior) {
        AlertBehavior.RING -> extra.pebbleRingText
        AlertBehavior.VIBRATE -> if (isDark) MaterialTheme.colorScheme.onSurface else extra.pebbleVibrateText
        AlertBehavior.SILENT -> extra.pebbleSilentText
        AlertBehavior.DEFAULT -> MaterialTheme.colorScheme.onSurfaceVariant
    }.copy(alpha = if (muted) 0.60f else 1f)

    Surface(
        onClick = onCycleBehavior,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = pillFill,
        border = BorderStroke(1.dp, pillBorder),
        modifier = modifier
            .scale(pressScale)
            .width(108.dp)
            .height(34.dp)
            .semantics { contentDescription = "$itemName, $label" }
            .testTag("pebble_${itemName.lowercase()}_${behavior.name.lowercase()}"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
        ) {
            AnimatedContent(
                targetState = label,
                transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(100))) },
                contentAlignment = Alignment.Center,
                label = "pebble_label_anim",
            ) { currentText ->
                Text(
                    text = currentText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (behavior == AlertBehavior.RING) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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
    val realIcon = rememberInstalledAppIcon(app.id)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp)),
    ) {
        if (realIcon != null) {
            Image(
                bitmap = realIcon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            return@Box
        }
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
        Triple(AlertBehavior.RING, Icons.Outlined.NotificationsActive, tr("Ring", "响铃", "響鈴")),
        Triple(AlertBehavior.VIBRATE, Icons.Outlined.Vibration, tr("Vibrate", "震动", "震動")),
        Triple(AlertBehavior.SILENT, Icons.Outlined.NotificationsOff, tr("Silent", "静音", "靜音")),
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
 * Flagship Floating Liquid Smoked-Glass Bottom Dock:
 * Smooth spring-sliding active pill capsule gliding horizontally across all 4 tabs
 * (`Home / Profiles / Schedule / Settings`) with subtle luminous accent rim & 48dp targets.
 */
@Composable
fun QuietieFloatingBottomDock(
    activeTab: MainTab,
    strings: QuietieStrings,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.35f
    val items = listOf(
        Triple(MainTab.HOME, strings.tabHome, Icons.Filled.Home to Icons.Outlined.Home),
        Triple(MainTab.PROFILES, strings.tabProfiles, Icons.Filled.Person to Icons.Outlined.PersonOutline),
        Triple(MainTab.SCHEDULE, strings.tabSchedule, Icons.Filled.CalendarToday to Icons.Outlined.CalendarToday),
        Triple(MainTab.SETTINGS, strings.tabSettings, Icons.Filled.Settings to Icons.Outlined.Settings),
    )
    val activeIndex = items.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        bgColor.copy(alpha = 0.84f),
                        bgColor.copy(alpha = 0.98f),
                        bgColor,
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .frostedPorcelainCard(cornerRadius = 31.dp)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            val slotWidth = maxWidth / items.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 420f,
                ),
                label = "dock_active_pill_slide",
            )

            // Spring-sliding luminous liquid-glass active capsule
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset + 4.dp)
                    .width((slotWidth - 8.dp).coerceAtLeast(44.dp))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                extra.brandSage.copy(alpha = if (isDark) 0.32f else 0.24f),
                                extra.brandSage.copy(alpha = if (isDark) 0.14f else 0.12f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        color = extra.brandSage.copy(alpha = if (isDark) 0.42f else 0.28f),
                        shape = CircleShape,
                    ),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
            ) {
                items.forEach { (tab, label, iconPair) ->
                    val isSelected = tab == activeTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (isDark) extra.dockActiveDot else extra.primaryButtonBg
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                        },
                        animationSpec = tween(220),
                        label = "dock_icon_tint",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                            ) { onSelect(tab) }
                            .semantics {
                                selected = isSelected
                                contentDescription = label
                            }
                            .testTag("nav_${tab.name.lowercase()}"),
                    ) {
                        Icon(
                            imageVector = if (isSelected) iconPair.first else iconPair.second,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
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
                text = language.tr(
                    "Design preview controls. Inspect themes, Home states, onboarding, and billing flows.",
                    "设计预览调试面板，用于快速查看全部主题、首页状态、新手引导与订阅弹窗流程。",
                    "設計預覽除錯面板，用於快速檢視全部主題、首頁狀態、新手引導與訂閱彈窗流程。",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = language.tr("Theme", "外观主题", "外觀主題"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val themes = QuietieThemeMode.entries.map { mode ->
                        mode to QuietieLocalization.themeName(mode, language)
                    }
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
                Text(strings.language, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                Text(
                    text = language.tr("Home Switch State", "首页开关状态预览", "首頁開關狀態預覽"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                Text(
                    text = language.tr("Preview Flows", "界面流程预览", "介面流程預覽"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                        Text(
                            text = language.tr("Onboarding flow", "新手引导流程", "新手引導流程"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                        Text(
                            text = language.tr("Brand Logo & Swatches", "品牌 Q 标识与色板", "品牌 Q 標誌與色板"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                QuietieCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    onClick = onCycleEntitlement,
                    modifier = Modifier.fillMaxWidth().testTag("cycle_tier_preview"),
                ) {
                    val tierLabel = QuietieLocalization.entitlementName(entitlement, language)
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = language.tr("Entitlement tier", "当前权益档位", "目前權益檔位"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
                        Text(
                            text = language.tr("Trial expiry cap flow", "试用结束选留规则流程", "試用結束選留規則流程"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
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
