package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

enum class PebblePillVariant {
    RING,
    VIBRATE,
    SILENT,
    QUICK_QUIET,
}

/**
 * Recessed ceramic dish / sunken tactile track.
 * - Pass `cornerRadius = null` for the circular hero ceramic dish (`202.dp`)
 * - Pass `cornerRadius = 25.dp` for the recessed segmented tab track (`My Apps / My People / +`)
 * Renders directional top-left internal shadow, concave base gradient, and soft lower-right bounce rim.
 */
fun Modifier.recessedDish(
    cornerRadius: Dp? = null,
    showAmbientSageGlow: Boolean = false,
    ambientGlowColor: Color? = null,
    ambientGlowAlpha: Float = 0.24f,
    haloRippleProgress: Float = 0f,
    haloRingColor: Color? = null,
    attentionRingColor: Color? = null,
    attentionRingAlpha: Float = 0f,
): Modifier = composed {
    val extra = LocalQuietieColors.current
    val shape: Shape = cornerRadius?.let { RoundedCornerShape(it) } ?: CircleShape

    this
        .drawBehind {
            val resolvedGlow = ambientGlowColor ?: if (showAmbientSageGlow) extra.ambientSageGlow else Color.Transparent
            if (resolvedGlow != Color.Transparent && ambientGlowAlpha > 0.005f) {
                val glowRadius = size.minDimension * 0.96f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            resolvedGlow.copy(alpha = ambientGlowAlpha),
                            resolvedGlow.copy(alpha = ambientGlowAlpha * 0.45f),
                            Color.Transparent,
                        ),
                        center = Offset(center.x, center.y - size.height * 0.03f),
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = Offset(center.x, center.y - size.height * 0.03f),
                )
            }

            // Soft expanding luminous halo ring on mode toggle (matches video 00:08–00:09)
            if (cornerRadius == null && haloRippleProgress > 0.01f && haloRippleProgress < 0.99f) {
                val rBase = size.minDimension / 2f
                val ringColor = haloRingColor ?: extra.sageHaloRing
                val expand = rBase * (0.98f + haloRippleProgress * 0.22f)
                val ringAlpha = (1f - haloRippleProgress) * 0.55f
                drawCircle(
                    color = ringColor.copy(alpha = ringAlpha),
                    radius = expand,
                    style = Stroke(width = (10.dp.toPx() * (1f - haloRippleProgress * 0.55f)).coerceAtLeast(2f)),
                )
            }

            if (cornerRadius == null) {
                // Circular recessed ceramic dish with chamfered outer rim
                val r = size.minDimension / 2f
                // Soft outer rim bevel
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(extra.dishShadow, extra.dishHighlight),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                    radius = r,
                )
                // Inner sunken concave bowl
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            extra.dishShadow.copy(alpha = 0.95f),
                            extra.trackBg,
                            extra.dishHighlight,
                        ),
                        start = Offset(size.width * 0.14f, size.height * 0.14f),
                        end = Offset(size.width * 0.88f, size.height * 0.88f),
                    ),
                    radius = r - 3.dp.toPx(),
                )
                // Crisp outer hairline catchlight on bottom-right, soft top-left groove
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            extra.softShadow.copy(alpha = 0.35f),
                            Color.Transparent,
                            extra.specularRim.copy(alpha = 0.7f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    radius = r - 0.75.dp.toPx(),
                    style = Stroke(width = 1.5.dp.toPx()),
                )
                // Luminous warm amber attention ring inside the rim when DND permission is off
                if (attentionRingColor != null && attentionRingAlpha > 0.01f) {
                    drawCircle(
                        color = attentionRingColor.copy(alpha = (attentionRingAlpha * 0.32f).coerceIn(0f, 1f)),
                        radius = r - 7.dp.toPx(),
                        style = Stroke(width = 7.dp.toPx()),
                    )
                    drawCircle(
                        color = attentionRingColor.copy(alpha = (attentionRingAlpha * 0.92f).coerceIn(0f, 1f)),
                        radius = r - 7.5.dp.toPx(),
                        style = Stroke(width = 2.8.dp.toPx()),
                    )
                }
            } else {
                // Rounded recessed pill track
                val px = cornerRadius.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            extra.dishShadow.copy(alpha = 0.95f),
                            extra.trackBg,
                            extra.dishHighlight.copy(alpha = 0.92f),
                        ),
                    ),
                    cornerRadius = CornerRadius(px, px),
                )
                // Inner top recessed shadow & bottom light catch
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            extra.softShadow.copy(alpha = 0.32f),
                            Color.Transparent,
                            extra.specularRim.copy(alpha = 0.75f),
                        ),
                    ),
                    cornerRadius = CornerRadius(px, px),
                    style = Stroke(width = 1.25.dp.toPx()),
                )
            }
        }
        .clip(shape)
}

/**
 * Floating warm porcelain ceramic puck (hero switch, elevated segmented thumb, circular `+` button).
 * Illuminated by soft top-left diffused natural light with a grounded bottom-right contact shadow
 * and delicate specular chamfer rim.
 */
fun Modifier.ceramicPuck(
    cornerRadius: Dp? = null,
    pressed: Boolean = false,
    fillOverride: Color? = null,
): Modifier = composed {
    val extra = LocalQuietieColors.current
    val shape: Shape = cornerRadius?.let { RoundedCornerShape(it) } ?: CircleShape
    val shadowOffset = if (pressed) 2.dp else 6.dp
    val shadowAlpha = if (pressed) 0.55f else 1f

    this
        .drawBehind {
            val baseLight = fillOverride ?: extra.puckLight
            val baseMid = fillOverride ?: extra.puckMid
            val shadowPx = shadowOffset.toPx()

            if (cornerRadius == null) {
                val r = size.minDimension / 2f
                // Soft layered grounded contact shadow (no muddy black outline)
                drawCircle(
                    color = extra.softShadow.copy(alpha = extra.softShadow.alpha * 0.55f * shadowAlpha),
                    radius = r * 1.03f,
                    center = Offset(center.x + shadowPx * 0.6f, center.y + shadowPx * 1.05f),
                )
                drawCircle(
                    color = extra.softShadow.copy(alpha = extra.softShadow.alpha * 0.95f * shadowAlpha),
                    radius = r * 0.98f,
                    center = Offset(center.x + shadowPx * 0.35f, center.y + shadowPx * 0.65f),
                )
                // Diffused top-left specular glow
                drawCircle(
                    color = extra.softHighlight.copy(alpha = extra.softHighlight.alpha * 0.45f),
                    radius = r * 0.99f,
                    center = Offset(center.x - 2.dp.toPx(), center.y - 2.dp.toPx()),
                )
                // Main chamfered porcelain body
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(baseLight, baseMid),
                        start = Offset(size.width * 0.12f, size.height * 0.08f),
                        end = Offset(size.width * 0.88f, size.height * 0.92f),
                    ),
                    radius = r,
                )
                // Smooth top-left ceramic chamfer highlight rim
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            extra.specularRim,
                            extra.specularRim.copy(alpha = 0.15f),
                            extra.softShadow.copy(alpha = 0.25f),
                        ),
                        start = Offset(size.width * 0.1f, size.height * 0.05f),
                        end = Offset(size.width * 0.9f, size.height * 0.95f),
                    ),
                    radius = r - 1.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx()),
                )
            } else {
                val px = cornerRadius.toPx()
                // Grounded pill shadow
                drawRoundRect(
                    color = extra.softShadow.copy(alpha = extra.softShadow.alpha * 0.85f * shadowAlpha),
                    topLeft = Offset(shadowPx * 0.25f, shadowPx * 0.45f),
                    size = size,
                    cornerRadius = CornerRadius(px, px),
                )
                // Porcelain pill body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            fillOverride ?: extra.thumbBg,
                            fillOverride ?: extra.puckMid,
                        ),
                    ),
                    cornerRadius = CornerRadius(px, px),
                )
                // Crisp top specular rim
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            extra.specularRim,
                            Color.Transparent,
                        ),
                    ),
                    cornerRadius = CornerRadius(px, px),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
        .clip(shape)
}

/**
 * Translucent Frosted Porcelain Card (`22.dp` radius by default; `28.dp` for floating dock).
 * Combines 88% porcelain frost fill, soft grounded ambient shadow, and crisp 1.dp top specular highlight edge.
 */
fun Modifier.frostedPorcelainCard(
    cornerRadius: Dp = 22.dp,
    containerOverride: Color? = null,
): Modifier = composed {
    val extra = LocalQuietieColors.current
    val shape = RoundedCornerShape(cornerRadius)

    this
        .drawBehind {
            val px = cornerRadius.toPx()
            val fill = containerOverride ?: extra.frostedCardBg

            // Soft multi-layer ambient shadow
            drawRoundRect(
                color = extra.ambientShadow.copy(alpha = extra.ambientShadow.alpha * 0.55f),
                topLeft = Offset(0f, 8.dp.toPx()),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(px, px),
            )
            drawRoundRect(
                color = extra.ambientShadow.copy(alpha = extra.ambientShadow.alpha * 0.85f),
                topLeft = Offset(0f, 3.dp.toPx()),
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(px, px),
            )

            // Frosted translucent porcelain body
            drawRoundRect(
                color = fill,
                cornerRadius = CornerRadius(px, px),
            )
        }
        .clip(shape)
        .drawWithContent {
            drawContent()
            // 1.dp top specular highlight edge catching diffused overhead light
            val px = cornerRadius.toPx()
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        extra.specularRim,
                        extra.specularRim.copy(alpha = 0.22f),
                        Color.Transparent,
                    ),
                ),
                cornerRadius = CornerRadius(px, px),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
}

/**
 * Tactile soft-pebble pill surface used on Home app/person rules (`Ring · Dew`, `Vibrate`, `Silent`)
 * and the hero `Quick Quiet >` pill.
 */
fun Modifier.tactilePebblePill(
    variant: PebblePillVariant,
    muted: Boolean = false,
): Modifier = composed {
    val extra = LocalQuietieColors.current
    val shape = RoundedCornerShape(50)

    this
        .drawBehind {
            val radius = size.height / 2f
            val alphaMult = if (muted) 0.58f else 1f
            val baseColor = when (variant) {
                PebblePillVariant.RING -> extra.pebbleRingBg
                PebblePillVariant.VIBRATE -> extra.pebbleVibrateBg
                PebblePillVariant.SILENT -> extra.pebbleSilentBg
                PebblePillVariant.QUICK_QUIET -> extra.pebbleQuickBg
            }.copy(alpha = alphaMult)

            val rimColor = when (variant) {
                PebblePillVariant.RING -> extra.pebbleRingRim
                PebblePillVariant.VIBRATE -> extra.specularRim
                PebblePillVariant.SILENT -> Color.White.copy(alpha = 0.24f)
                PebblePillVariant.QUICK_QUIET -> extra.specularRim.copy(alpha = 0.8f)
            }

            // Gentle grounded contact shadow (pronounced on Vibrate / Ring pebbles, ultra-soft on Quick Quiet)
            val shadowStrength = if (variant == PebblePillVariant.QUICK_QUIET) 0.4f else 0.9f
            drawRoundRect(
                color = extra.ambientShadow.copy(alpha = extra.ambientShadow.alpha * shadowStrength * alphaMult),
                topLeft = Offset(0f, 2.5.dp.toPx()),
                size = size,
                cornerRadius = CornerRadius(radius, radius),
            )

            // Tactile curved pebble body
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = (baseColor.alpha * 1.0f).coerceAtMost(1f)),
                        baseColor,
                    ),
                ),
                cornerRadius = CornerRadius(radius, radius),
            )

            // Crisp top specular highlight rim
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(rimColor, Color.Transparent),
                ),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
        .clip(shape)
}
