package com.example.poc

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.poc.platform.QuietieWidgetThemeRenderer
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietieLocalization
import com.example.ui.theme.QuietieThemeMode
import com.example.ui.theme.quietieColorSchemeFor
import com.example.ui.theme.quietieExtraColorsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class QuietieThemeSystemTest {

    private fun srgbToLinear(channel: Float): Double {
        val c = channel.toDouble()
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun relativeLuminance(color: Color): Double {
        val r = srgbToLinear(color.red)
        val g = srgbToLinear(color.green)
        val b = srgbToLinear(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun hex(color: Color): String = String.format("#%06X", 0xFFFFFF and color.toArgb())

    private fun assertContrastAtLeast(
        theme: QuietieThemeMode,
        label: String,
        fg: Color,
        bg: Color,
        minRatio: Double = 4.5,
    ) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "${theme.name} [$label] failed WCAG contrast: ${"%.2f".format(ratio)}:1 " +
                "(fg=${hex(fg)} vs bg=${hex(bg)}, required>=${"%.2f".format(minRatio)}:1)",
            ratio >= minRatio,
        )
    }

    @Test
    fun themeCountAndEntitlementsArePreserved() {
        val modes = QuietieThemeMode.entries
        assertEquals("Quietie must keep exactly 15 themes", 15, modes.size)

        val proThemes = modes.filter { it.isPro }.toSet()
        assertEquals(
            setOf(QuietieThemeMode.SOFT_UI, QuietieThemeMode.MIDNIGHT),
            proThemes,
        )
        assertFalse(QuietieThemeMode.PEACH_LATTE.isPro)
        assertFalse(QuietieThemeMode.COBALT_MECHA.isPro)
        assertFalse(QuietieThemeMode.ZEN.isPro)
        assertFalse(QuietieThemeMode.ZEN_DARK.isPro)
    }

    @Test
    fun replacedThemesMatchRequestedCorePalettes() {
        // Moonstone (月光石 · persisted ID: MIDNIGHT)
        val moonScheme = quietieColorSchemeFor(QuietieThemeMode.MIDNIGHT)
        val moonExtra = quietieExtraColorsFor(QuietieThemeMode.MIDNIGHT)
        assertTrue(QuietieThemeMode.MIDNIGHT.isDark)
        assertEquals("#101824", hex(moonScheme.background))
        assertEquals("#1F2B3B", hex(moonScheme.surface))
        assertEquals("#344760", hex(moonExtra.puckMid))
        assertEquals("#DAECFF", hex(moonExtra.switchMoonTint))
        assertEquals("#A9CAE9", hex(moonExtra.primaryButtonBg))
        assertEquals("#EAF2FA", hex(moonScheme.onSurface))
        assertEquals("#102039", hex(moonExtra.primaryButtonText))
        // Ensure Moonstone stays cool blue-slate without green cast
        assertTrue(moonScheme.background.blue > moonScheme.background.green)
        assertTrue(moonScheme.surface.blue > moonScheme.surface.green)
        assertTrue(moonExtra.puckMid.blue > moonExtra.puckMid.green)

        // Honey Linen (蜂蜜亚麻 · persisted ID: PEACH_LATTE)
        val honeyScheme = quietieColorSchemeFor(QuietieThemeMode.PEACH_LATTE)
        val honeyExtra = quietieExtraColorsFor(QuietieThemeMode.PEACH_LATTE)
        assertFalse(QuietieThemeMode.PEACH_LATTE.isDark)
        assertEquals("#F7EAC7", hex(honeyScheme.background))
        assertEquals("#FFF9E9", hex(honeyScheme.surface))
        assertEquals("#E9C76A", hex(honeyExtra.puckMid))
        assertEquals("#704712", hex(honeyExtra.switchMoonTint))
        assertEquals("#775015", hex(honeyExtra.primaryButtonBg))
        assertEquals("#392C19", hex(honeyScheme.onSurface))
        assertEquals("#FFFFFF", hex(honeyExtra.primaryButtonText))

        // Alpine Circuit (雪山蓝 · persisted ID: COBALT_MECHA · flipped to Light)
        val alpineScheme = quietieColorSchemeFor(QuietieThemeMode.COBALT_MECHA)
        val alpineExtra = quietieExtraColorsFor(QuietieThemeMode.COBALT_MECHA)
        assertFalse("Alpine Circuit must be a light theme", QuietieThemeMode.COBALT_MECHA.isDark)
        assertEquals("#E1EDFF", hex(alpineScheme.background))
        assertEquals("#F6FAFF", hex(alpineScheme.surface))
        assertEquals("#ACCAFF", hex(alpineExtra.puckMid))
        assertEquals("#143783", hex(alpineExtra.switchMoonTint))
        assertEquals("#1146BB", hex(alpineExtra.primaryButtonBg))
        assertEquals("#122849", hex(alpineScheme.onSurface))
        assertEquals("#FFFFFF", hex(alpineExtra.primaryButtonText))
    }

    @Test
    fun allFifteenThemesAreDistinctAndMatchDarkFlag() {
        val signatures = mutableSetOf<Triple<String, String, String>>()
        for (mode in QuietieThemeMode.entries) {
            val scheme = quietieColorSchemeFor(mode)
            val extra = quietieExtraColorsFor(mode)
            val lum = relativeLuminance(scheme.background)
            if (mode.isDark) {
                assertTrue("${mode.name} marked dark but background luminance=$lum", lum < 0.12)
            } else {
                assertTrue("${mode.name} marked light but background luminance=$lum", lum > 0.55)
            }
            val sig = Triple(hex(scheme.background), hex(scheme.surface), hex(extra.puckMid))
            assertTrue("${mode.name} duplicates core palette $sig", signatures.add(sig))
        }

        // Explicitly confirm ZEN_DARK and MIDNIGHT (Moonstone) are completely separated
        assertNotEquals(
            quietieColorSchemeFor(QuietieThemeMode.ZEN_DARK),
            quietieColorSchemeFor(QuietieThemeMode.MIDNIGHT),
        )
        assertNotEquals(
            quietieExtraColorsFor(QuietieThemeMode.ZEN_DARK),
            quietieExtraColorsFor(QuietieThemeMode.MIDNIGHT),
        )
        assertNotEquals(
            QuietieWidgetThemeRenderer.specFor(QuietieThemeMode.ZEN_DARK),
            QuietieWidgetThemeRenderer.specFor(QuietieThemeMode.MIDNIGHT),
        )
    }

    @Test
    fun allFifteenThemesPassWcagContrastAndWidgetParity() {
        val report = StringBuilder()
        for (mode in QuietieThemeMode.entries) {
            val s = quietieColorSchemeFor(mode)
            val e = quietieExtraColorsFor(mode)
            val w = QuietieWidgetThemeRenderer.specFor(mode)

            assertEquals("Widget isDark mismatch for ${mode.name}", mode.isDark, w.isDark)

            assertContrastAtLeast(mode, "onBackground/background", s.onBackground, s.background)
            assertContrastAtLeast(mode, "onSurface/surface", s.onSurface, s.surface)
            assertContrastAtLeast(mode, "onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
            assertContrastAtLeast(mode, "primaryButtonText/Bg", e.primaryButtonText, e.primaryButtonBg)
            assertContrastAtLeast(mode, "pillButtonText/Bg", e.pillButtonText, e.pillButtonBg)
            assertContrastAtLeast(mode, "widgetQuietFg/Bg", e.widgetQuietFg, e.widgetQuietBg)
            assertContrastAtLeast(mode, "warningText/Bg", e.warningText, e.warningBg)
            assertContrastAtLeast(mode, "pebbleRingText/Bg", e.pebbleRingText, e.pebbleRingBg)
            assertContrastAtLeast(mode, "attentionBannerTitle/Bg", e.attentionBannerTitle, e.attentionBannerBg)
            assertContrastAtLeast(mode, "attentionActionText/Bg", e.attentionActionText, e.attentionActionBg)
            assertContrastAtLeast(mode, "widgetTextPrimary/shellMid", Color(w.textPrimary), Color(w.shellQuietMid))

            report.appendLine(
                "${mode.name}: isDark=${mode.isDark} bg=${hex(s.background)} surf=${hex(s.surface)} " +
                    "puck=${hex(e.puckMid)} cta=${"%.2f".format(contrastRatio(e.primaryButtonText, e.primaryButtonBg))} " +
                    "text=${"%.2f".format(contrastRatio(s.onSurface, s.surface))} " +
                    "sub=${"%.2f".format(contrastRatio(s.onSurfaceVariant, s.surface))} " +
                    "warn=${"%.2f".format(contrastRatio(e.warningText, e.warningBg))} " +
                    "wText=${"%.2f".format(contrastRatio(Color(w.textPrimary), Color(w.shellQuietMid)))}",
            )
        }
        println(report.toString())
    }

    @Test
    fun localizedNamesUpdatedForReplacedThemes() {
        assertEquals("Moonstone", QuietieLocalization.themeName(QuietieThemeMode.MIDNIGHT, QuietieLanguage.EN))
        assertEquals("月光石", QuietieLocalization.themeName(QuietieThemeMode.MIDNIGHT, QuietieLanguage.ZH_CN))
        assertEquals("月光石", QuietieLocalization.themeName(QuietieThemeMode.MIDNIGHT, QuietieLanguage.ZH_TW))

        assertEquals("Honey Linen", QuietieLocalization.themeName(QuietieThemeMode.PEACH_LATTE, QuietieLanguage.EN))
        assertEquals("蜂蜜亚麻", QuietieLocalization.themeName(QuietieThemeMode.PEACH_LATTE, QuietieLanguage.ZH_CN))
        assertEquals("蜂蜜亞麻", QuietieLocalization.themeName(QuietieThemeMode.PEACH_LATTE, QuietieLanguage.ZH_TW))

        assertEquals("Alpine Circuit", QuietieLocalization.themeName(QuietieThemeMode.COBALT_MECHA, QuietieLanguage.EN))
        assertEquals("雪山蓝", QuietieLocalization.themeName(QuietieThemeMode.COBALT_MECHA, QuietieLanguage.ZH_CN))
        assertEquals("雪山藍", QuietieLocalization.themeName(QuietieThemeMode.COBALT_MECHA, QuietieLanguage.ZH_TW))
    }
}
