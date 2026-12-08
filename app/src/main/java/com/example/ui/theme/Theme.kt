package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class QuietieThemeMode(val isDark: Boolean, val isPro: Boolean) {
    ZEN(isDark = false, isPro = false),        // Default: Warm Porcelain Light
    ZEN_DARK(isDark = true, isPro = false),    // Free Basic Dark (Obsidian Ceramic)
    SOFT_UI(isDark = false, isPro = true),     // Pro: Cool Porcelain Mist
    MIDNIGHT(isDark = true, isPro = true),     // Pro: Velvety Obsidian Ceramic
}

@Immutable
data class QuietieExtraColors(
    val frostedCardBg: Color,
    val specularRim: Color,
    val ambientShadow: Color,
    val softHighlight: Color,
    val softShadow: Color,
    val puckLight: Color,
    val puckMid: Color,
    val dishShadow: Color,
    val dishHighlight: Color,
    val ambientSageGlow: Color,
    val ambientSunGlow: Color,
    val sageHaloRing: Color,
    val statusDotGreen: Color,
    val trackBg: Color,
    val thumbBg: Color,
    val switchActiveFill: Color,
    val switchIdleFill: Color,
    val switchMoonTint: Color,
    val pebbleRingBg: Color,
    val pebbleRingRim: Color,
    val pebbleRingText: Color,
    val pebbleVibrateBg: Color,
    val pebbleVibrateText: Color,
    val pebbleSilentBg: Color,
    val pebbleSilentText: Color,
    val pebbleQuickBg: Color,
    val pillTrackBg: Color,
    val pillActiveBg: Color,
    val pillActiveIcon: Color,
    val checkboxFill: Color,
    val hairlineDivider: Color,
    val primaryButtonBg: Color,
    val primaryButtonText: Color,
    val pillButtonBg: Color,
    val pillButtonText: Color,
    val widgetQuietBg: Color,
    val widgetQuietFg: Color,
    val warningBg: Color,
    val warningText: Color,
    val attentionBannerBg: Color,
    val attentionBannerBorder: Color,
    val attentionBannerTitle: Color,
    val attentionBannerSubtitle: Color,
    val attentionActionBg: Color,
    val attentionActionText: Color,
    val attentionRingGlow: Color,
    val brandSage: Color,
    val dockActiveDot: Color,
    val isSoftRelief: Boolean,
)

val LocalQuietieColors = staticCompositionLocalOf {
    zenLightExtraColors()
}

private fun zenLightExtraColors() = QuietieExtraColors(
    frostedCardBg = ZenFrostedCard,
    specularRim = ZenSpecularRim,
    ambientShadow = ZenAmbientShadow,
    softHighlight = Color(0xF0FFFFFF),
    softShadow = Color(0x2220231C),
    puckLight = ZenPuckLight,
    puckMid = ZenPuckMid,
    dishShadow = ZenDishShadow,
    dishHighlight = ZenDishHighlight,
    ambientSageGlow = ZenSageAmbientGlow,
    ambientSunGlow = ZenSunAmbientGlow,
    sageHaloRing = ZenSageHaloRing,
    statusDotGreen = ZenStatusDotGreen,
    trackBg = ZenTrackBg,
    thumbBg = ZenThumbBg,
    switchActiveFill = ZenPuckMid,
    switchIdleFill = ZenSurfaceSubtle,
    switchMoonTint = ZenBotanicalSage,
    pebbleRingBg = ZenPebbleRingBg,
    pebbleRingRim = ZenPebbleRingRim,
    pebbleRingText = ZenOnSurface,
    pebbleVibrateBg = ZenPebbleVibrateBg,
    pebbleVibrateText = ZenOnSurface,
    pebbleSilentBg = ZenPebbleSilentBg,
    pebbleSilentText = Color.White,
    pebbleQuickBg = ZenPebbleQuickBg,
    pillTrackBg = Color(0xFFEBECE7),
    pillActiveBg = ZenPebbleRingBg,
    pillActiveIcon = ZenBotanicalSage,
    checkboxFill = ZenCheckboxFill,
    hairlineDivider = ZenOutline,
    primaryButtonBg = ZenPrimaryDeep,
    primaryButtonText = Color.White,
    pillButtonBg = Color(0xFFE4E9DF),
    pillButtonText = ZenOnSurface,
    widgetQuietBg = ZenBotanicalSage,
    widgetQuietFg = Color.White,
    warningBg = ZenWarningBg,
    warningText = ZenWarningText,
    attentionBannerBg = Color(0xFFD89A60),
    attentionBannerBorder = Color(0xFFC28246),
    attentionBannerTitle = Color(0xFF281607),
    attentionBannerSubtitle = Color(0xFF472A10),
    attentionActionBg = Color(0xFFB96B10),
    attentionActionText = Color.White,
    attentionRingGlow = Color(0xFFD68A2B),
    brandSage = ZenPrimary,
    dockActiveDot = ZenOnSurface,
    isSoftRelief = true,
)

private fun midnightDarkExtraColors() = QuietieExtraColors(
    frostedCardBg = MidnightFrostedCard,
    specularRim = MidnightSpecularRim,
    ambientShadow = MidnightAmbientShadow,
    softHighlight = Color(0x28FFFFFF),
    softShadow = Color(0x70000000),
    puckLight = MidnightPuckLight,
    puckMid = MidnightPuckMid,
    dishShadow = MidnightDishShadow,
    dishHighlight = MidnightDishHighlight,
    ambientSageGlow = MidnightSageGlow,
    ambientSunGlow = Color(0xFFE09F42),
    sageHaloRing = Color(0xFF47634D),
    statusDotGreen = Color(0xFF56B870),
    trackBg = MidnightTrackBg,
    thumbBg = MidnightThumbBg,
    switchActiveFill = MidnightPuckMid,
    switchIdleFill = MidnightSurface,
    switchMoonTint = MidnightPrimary,
    pebbleRingBg = MidnightPebbleRingBg,
    pebbleRingRim = MidnightPebbleRingRim,
    pebbleRingText = Color(0xFFE6EFE8),
    pebbleVibrateBg = MidnightPebbleVibrateBg,
    pebbleVibrateText = MidnightOnSurface,
    pebbleSilentBg = MidnightPebbleSilentBg,
    pebbleSilentText = MidnightOnSurface,
    pebbleQuickBg = MidnightPebbleQuickBg,
    pillTrackBg = Color(0xFF1D221F),
    pillActiveBg = MidnightPebbleRingBg,
    pillActiveIcon = MidnightPrimary,
    checkboxFill = MidnightCheckboxFill,
    hairlineDivider = MidnightOutline,
    primaryButtonBg = MidnightPrimaryButton,
    primaryButtonText = Color.White,
    pillButtonBg = MidnightContainer,
    pillButtonText = MidnightOnSurface,
    widgetQuietBg = Color(0xFF2B3C31),
    widgetQuietFg = Color(0xFFEEF4F0),
    warningBg = MidnightWarningBg,
    warningText = MidnightWarningText,
    attentionBannerBg = Color(0xFF4B351D),
    attentionBannerBorder = Color(0xFF9C6C34),
    attentionBannerTitle = Color(0xFFFFE9CC),
    attentionBannerSubtitle = Color(0xFFE8C89E),
    attentionActionBg = Color(0xFFD98B2B),
    attentionActionText = Color(0xFF1F1205),
    attentionRingGlow = Color(0xFFE69D3D),
    brandSage = MidnightPrimary,
    dockActiveDot = MidnightPrimary,
    isSoftRelief = true,
)

private fun softUiExtraColors() = QuietieExtraColors(
    frostedCardBg = SoftUiFrostedCard,
    specularRim = Color(0xE6FFFFFF),
    ambientShadow = Color(0x202A3C4D),
    softHighlight = Color(0xF5FFFFFF),
    softShadow = Color(0x28354C61),
    puckLight = SoftUiPuckLight,
    puckMid = SoftUiPuckMid,
    dishShadow = SoftUiDishShadow,
    dishHighlight = SoftUiDishHighlight,
    ambientSageGlow = SoftUiAccentLight,
    ambientSunGlow = Color(0xFFEFA84A),
    sageHaloRing = Color(0xFFC1D4E3),
    statusDotGreen = ZenStatusDotGreen,
    trackBg = SoftUiTrackBg,
    thumbBg = SoftUiThumbBg,
    switchActiveFill = SoftUiPuckMid,
    switchIdleFill = SoftUiSurface,
    switchMoonTint = SoftUiPrimary,
    pebbleRingBg = SoftUiContainer,
    pebbleRingRim = Color(0xFFECF3F9),
    pebbleRingText = SoftUiOnSurface,
    pebbleVibrateBg = Color(0xFFF6F9FC),
    pebbleVibrateText = SoftUiOnSurface,
    pebbleSilentBg = Color(0xFF6E7E8C),
    pebbleSilentText = Color.White,
    pebbleQuickBg = Color(0xFFE2E9F0),
    pillTrackBg = Color(0xFFDEE7F0),
    pillActiveBg = SoftUiContainer,
    pillActiveIcon = SoftUiPrimary,
    checkboxFill = SoftUiContainer,
    hairlineDivider = SoftUiOutline,
    primaryButtonBg = SoftUiPrimary,
    primaryButtonText = Color.White,
    pillButtonBg = SoftUiContainer,
    pillButtonText = SoftUiOnSurface,
    widgetQuietBg = SoftUiPrimary,
    widgetQuietFg = Color.White,
    warningBg = SoftUiWarningBg,
    warningText = SoftUiWarningText,
    attentionBannerBg = Color(0xFFD89B63),
    attentionBannerBorder = Color(0xFFC08149),
    attentionBannerTitle = Color(0xFF281607),
    attentionBannerSubtitle = Color(0xFF472A10),
    attentionActionBg = Color(0xFFB96B10),
    attentionActionText = Color.White,
    attentionRingGlow = Color(0xFFD68A2B),
    brandSage = SoftUiAccentLight,
    dockActiveDot = SoftUiPrimary,
    isSoftRelief = true,
)

private val ZenColorScheme = lightColorScheme(
    primary = ZenPrimaryDeep,
    onPrimary = Color.White,
    primaryContainer = ZenSageContainer,
    onPrimaryContainer = ZenOnSurface,
    secondary = ZenPrimary,
    onSecondary = Color.White,
    secondaryContainer = ZenSurfaceSubtle,
    onSecondaryContainer = ZenOnSurface,
    background = ZenBackground,
    onBackground = ZenOnSurface,
    surface = ZenSurface,
    onSurface = ZenOnSurface,
    surfaceVariant = ZenSurfaceSubtle,
    onSurfaceVariant = ZenOnSurfaceVariant,
    outline = ZenOutline,
    outlineVariant = ZenOutline,
)

private val SoftUiColorScheme = lightColorScheme(
    primary = SoftUiPrimary,
    onPrimary = Color.White,
    primaryContainer = SoftUiContainer,
    onPrimaryContainer = SoftUiOnSurface,
    secondary = SoftUiAccentLight,
    onSecondary = SoftUiOnSurface,
    secondaryContainer = SoftUiSurface,
    onSecondaryContainer = SoftUiOnSurface,
    background = SoftUiBackground,
    onBackground = SoftUiOnSurface,
    surface = SoftUiSurface,
    onSurface = SoftUiOnSurface,
    surfaceVariant = SoftUiTrackBg,
    onSurfaceVariant = SoftUiOnSurfaceVariant,
    outline = SoftUiOutline,
    outlineVariant = SoftUiOutline,
)

private val MidnightColorScheme = darkColorScheme(
    primary = MidnightPrimaryButton,
    onPrimary = MidnightOnPrimary,
    primaryContainer = MidnightContainer,
    onPrimaryContainer = MidnightOnSurface,
    secondary = MidnightPrimary,
    onSecondary = Color(0xFF112018),
    secondaryContainer = MidnightSurfaceSubtle,
    onSecondaryContainer = MidnightOnSurface,
    background = MidnightBackground,
    onBackground = MidnightOnSurface,
    surface = MidnightSurface,
    onSurface = MidnightOnSurface,
    surfaceVariant = MidnightSurfaceSubtle,
    onSurfaceVariant = MidnightOnSurfaceVariant,
    outline = MidnightOutline,
    outlineVariant = MidnightOutline,
)

@Composable
fun QuietieTheme(
    mode: QuietieThemeMode = QuietieThemeMode.ZEN,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (mode) {
        QuietieThemeMode.ZEN -> ZenColorScheme
        QuietieThemeMode.SOFT_UI -> SoftUiColorScheme
        QuietieThemeMode.ZEN_DARK, QuietieThemeMode.MIDNIGHT -> MidnightColorScheme
    }

    val extra = when (mode) {
        QuietieThemeMode.ZEN -> zenLightExtraColors()
        QuietieThemeMode.SOFT_UI -> softUiExtraColors()
        QuietieThemeMode.ZEN_DARK, QuietieThemeMode.MIDNIGHT -> midnightDarkExtraColors()
    }

    CompositionLocalProvider(LocalQuietieColors provides extra) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuietieTypography,
            shapes = QuietieShapes,
            content = content,
        )
    }
}
