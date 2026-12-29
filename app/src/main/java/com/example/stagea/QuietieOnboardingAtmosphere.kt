package com.example.stagea

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalQuietieColors

/**
 * Option A ("晨雾光晕 · 柔和玻璃禅意"):
 * Full-bleed edge-to-edge radial morning-mist glow that adapts seamlessly
 * across all 10 Quietie themes (light, dark, and pastel).
 */
@Composable
fun OnboardingMorningMistBackdrop(
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.35f
    val mistCore = extra.brandSage

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.50f, size.height * 0.17f)
        val radius = size.width * 0.92f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to mistCore.copy(alpha = if (isDark) 0.28f else 0.30f),
                    0.42f to mistCore.copy(alpha = if (isDark) 0.12f else 0.14f),
                    0.78f to mistCore.copy(alpha = if (isDark) 0.03f else 0.04f),
                    1.00f to Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
        )
    }
}

/**
 * Flagship Main-Tab Ambient Top Mist:
 * Whisper-soft theme-synced radial atmospheric glow along the top edge of
 * Home, Profiles, Schedule, and Settings across all 10 light/dark themes.
 */
@Composable
fun FlagshipMainAmbientBackdrop(
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.35f
    val mistCore = extra.brandSage

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.50f, size.height * 0.04f)
        val radius = size.width * 0.96f
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.00f to mistCore.copy(alpha = if (isDark) 0.24f else 0.22f),
                    0.40f to mistCore.copy(alpha = if (isDark) 0.09f else 0.09f),
                    0.78f to mistCore.copy(alpha = if (isDark) 0.02f else 0.02f),
                    1.00f to Color.Transparent,
                ),
                center = center,
                radius = radius,
            ),
        )
    }
}

/**
 * Flagship Editorial Tab Header (Quiet Luxury Option A):
 * Whisper-quiet top-left Q monogram + wide-tracked muted eyebrow locked to the exact
 * same top-left baseline as the Home brand mark, paired with a restrained 20sp title.
 */
@Composable
fun FlagshipTabHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    Column(modifier = modifier.padding(top = 6.dp, bottom = 6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 2.dp),
        ) {
            QuietieLogoMark(
                size = 14.dp,
                tint = extra.brandSage.copy(alpha = 0.78f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = eyebrow.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                ),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.56f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.25).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
            modifier = Modifier.padding(start = 2.dp),
        )
    }
}

/**
 * Option A ultra-light minimal top bar (refined):
 * Full-width whisper-thin animated progress hairline cleanly at the top edge,
 * with floating frosted circular Back button and optional trailing pill beneath it.
 */
@Composable
fun OnboardingMinimalTopBar(
    currentStep: Int,
    totalSteps: Int,
    showBackButton: Boolean,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val surface = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val targetFraction = (currentStep.toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(0.10f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "onboarding_progress_fraction",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
    ) {
        // Dedicated full-width whisper-thin progress hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.24f else 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(extra.primaryButtonBg),
            )
        }

        if (showBackButton || trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                if (showBackButton) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = surface.copy(alpha = if (isDark) 0.72f else 0.84f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.92f),
                            ),
                            shadowElevation = if (isDark) 0.dp else 2.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("subview_back_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = tr("Back", "返回", "返回"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                if (trailing != null) {
                    Box(
                        contentAlignment = Alignment.CenterEnd,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        trailing()
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Unified editorial header for all 7 onboarding steps:
 * Harmonized 24sp title + 14.5sp readable subtitle (1.65× ratio, zero cliff drops).
 */
@Composable
fun OnboardingStepHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isHeroTitle: Boolean = false,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = if (isHeroTitle) 25.sp else 24.sp,
                lineHeight = if (isHeroTitle) 33.sp else 31.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Option A Frosted Porcelain Glass card with luminous highlight border.
 */
@Composable
fun FrostedZenCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val fillColor = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.80f else 0.84f)
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }
    val shape = RoundedCornerShape(cornerRadius)

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = fillColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (isDark) 0.dp else 3.dp,
            modifier = modifier,
        ) {
            Box(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    } else {
        Surface(
            shape = shape,
            color = fillColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = if (isDark) 0.dp else 3.dp,
            modifier = modifier,
        ) {
            Box(modifier = Modifier.padding(contentPadding)) {
                content()
            }
        }
    }
}

/**
 * Option A Hero: Luminous concentric morning-mist rings cradling the new Q1-C logo mark.
 */
@Composable
fun LuminousLogoMistHero(
    size: Dp = 176.dp,
    logoSize: Dp = 62.dp,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val surface = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val mist = extra.brandSage

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f

            // Soft inner atmospheric glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mist.copy(alpha = if (isDark) 0.30f else 0.28f),
                        mist.copy(alpha = if (isDark) 0.08f else 0.08f),
                        Color.Transparent,
                    ),
                    center = c,
                    radius = maxR,
                ),
                radius = maxR,
                center = c,
            )

            // 3 delicate translucent concentric mist rings
            val ringFractions = listOf(0.56f, 0.76f, 0.96f)
            val ringAlphas = listOf(0.42f, 0.26f, 0.14f)
            ringFractions.indices.forEach { idx ->
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = ringAlphas[idx] * 0.55f)
                    else Color.White.copy(alpha = ringAlphas[idx] + 0.26f),
                    radius = maxR * ringFractions[idx],
                    center = c,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }

        // Luminous frosted orb holding our crisp Q1-C logo mark
        Surface(
            shape = CircleShape,
            color = surface.copy(alpha = if (isDark) 0.86f else 0.90f),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.95f),
            ),
            shadowElevation = if (isDark) 0.dp else 6.dp,
            modifier = Modifier.size(logoSize + 36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                QuietieLogoMark(
                    size = logoSize,
                    tint = extra.primaryButtonBg,
                )
            }
        }
    }
}

/**
 * Option A Panel 2 Hero: Translucent frosted botanical shield cradling a crisp minimal phone silhouette.
 */
@Composable
fun DndShieldMistHero(
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
) {
    val extra = LocalQuietieColors.current
    val surface = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val sage = extra.brandSage

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val r = this.size.minDimension / 2f

            // Ambient sage halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sage.copy(alpha = if (isDark) 0.30f else 0.28f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )

            // Frosted botanical shield path
            val sw = this.size.width * 0.62f
            val sh = this.size.height * 0.72f
            val shieldPath = Path().apply {
                moveTo(cx, cy - sh * 0.50f)
                cubicTo(
                    cx + sw * 0.26f, cy - sh * 0.38f,
                    cx + sw * 0.46f, cy - sh * 0.35f,
                    cx + sw * 0.50f, cy - sh * 0.28f,
                )
                cubicTo(
                    cx + sw * 0.50f, cy + sh * 0.14f,
                    cx + sw * 0.28f, cy + sh * 0.38f,
                    cx, cy + sh * 0.50f,
                )
                cubicTo(
                    cx - sw * 0.28f, cy + sh * 0.38f,
                    cx - sw * 0.50f, cy + sh * 0.14f,
                    cx - sw * 0.50f, cy - sh * 0.28f,
                )
                cubicTo(
                    cx - sw * 0.46f, cy - sh * 0.35f,
                    cx - sw * 0.26f, cy - sh * 0.38f,
                    cx, cy - sh * 0.50f,
                )
                close()
            }

            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        sage.copy(alpha = if (isDark) 0.34f else 0.30f),
                        surface.copy(alpha = if (isDark) 0.55f else 0.76f),
                    ),
                    startY = cy - sh * 0.5f,
                    endY = cy + sh * 0.5f,
                ),
            )
            drawPath(
                path = shieldPath,
                color = sage.copy(alpha = if (isDark) 0.72f else 0.58f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Crisp minimal frosted phone silhouette nestled inside shield
            val pw = sw * 0.42f
            val ph = sh * 0.58f
            val phoneTopLeft = Offset(cx - pw / 2f, cy - ph * 0.48f)
            drawRoundRect(
                color = surface.copy(alpha = if (isDark) 0.84f else 0.92f),
                topLeft = phoneTopLeft,
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
            )
            drawRoundRect(
                color = sage.copy(alpha = if (isDark) 0.75f else 0.65f),
                topLeft = phoneTopLeft,
                size = Size(pw, ph),
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx()),
            )
            // Subtle speaker bar at top of phone
            drawLine(
                color = sage.copy(alpha = 0.55f),
                start = Offset(cx - pw * 0.18f, phoneTopLeft.y + 7.dp.toPx()),
                end = Offset(cx + pw * 0.18f, phoneTopLeft.y + 7.dp.toPx()),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Option A Panel 1: Airy circular frosted-glass promise badge for Welcome screen.
 */
@Composable
fun FrostedPromiseBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val surface = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = surface.copy(alpha = if (isDark) 0.78f else 0.88f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.95f),
            ),
            shadowElevation = if (isDark) 0.dp else 3.dp,
            modifier = Modifier.size(50.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = extra.primaryButtonBg,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.80f),
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

/**
 * Option A Panel 2: Sleek frosted porcelain 3-step timeline card with soft sage numbered
 * bubbles linked by a delicate vertical hairline.
 */
@Composable
fun FrostedNumberedStepsCard(
    steps: List<String>,
    modifier: Modifier = Modifier,
) {
    val extra = LocalQuietieColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val bubbleBg = if (isDark) extra.pillButtonBg else extra.brandSage.copy(alpha = 0.82f)
    val bubbleFg = if (isDark) extra.pillButtonText else Color.White

    FrostedZenCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            steps.forEachIndexed { index, stepText ->
                val isLast = index == steps.lastIndex
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(26.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(bubbleBg),
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = bubbleFg,
                            )
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .padding(vertical = 3.dp)
                                    .width(1.5.dp)
                                    .height(14.dp)
                                    .clip(CircleShape)
                                    .background(extra.brandSage.copy(alpha = 0.34f)),
                            )
                        }
                    }
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Normal,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 2.dp, bottom = if (isLast) 0.dp else 10.dp),
                    )
                }
            }
        }
    }
}

/**
 * Option A anchored bottom action dock so primary CTAs always rest calmly in the thumb zone.
 */
@Composable
fun OnboardingBottomDock(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 10.dp, bottom = 10.dp),
        content = content,
    )
}
