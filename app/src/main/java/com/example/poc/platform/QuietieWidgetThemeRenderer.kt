package com.example.poc.platform

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.ui.theme.QuietieThemeMode

/**
 * Unified visual token palette for all 3 Quietie Home Screen Widgets (1x1, 2x1, 4x2)
 * and the in-app Widget Gallery previews.
 *
 * Every integer color is a standard Android ARGB int (`0xAARRGGBB`) so it can be used
 * directly by both `android.graphics.Canvas` (for RemoteViews bitmaps) and Jetpack Compose
 * (`Color(spec.shellQuietStart)`).
 */
data class WidgetThemeSpec(
    val isDark: Boolean,
    // Outer shell gradients (Quiet / Normal / Check)
    val shellQuietStart: Int,
    val shellQuietMid: Int,
    val shellQuietEnd: Int,
    val shellNormalStart: Int,
    val shellNormalEnd: Int,
    val shellCheckStart: Int,
    val shellCheckEnd: Int,
    // Borders & ambient aura
    val quietRim: Int,
    val quietRimBright: Int,
    val quietAura: Int,
    val normalRim: Int,
    val checkRim: Int,
    // 1x1 Recessed Dial Ring (Quiet state)
    val dialBezelTop: Int,
    val dialBezelBottom: Int,
    val dialWellFill: Int,
    val dialWellRim: Int,
    // Circular medallions (2x1 primary medallion, 4x2 subtle header medallion, normal/check)
    val medallionQuietTop: Int,
    val medallionQuietBottom: Int,
    val medallionQuietRim: Int,
    val medallionQuietIcon: Int,
    val medallionSubtleTop: Int,
    val medallionSubtleBottom: Int,
    val medallionNormalTop: Int,
    val medallionNormalBottom: Int,
    val medallionCheckTop: Int,
    val medallionCheckBottom: Int,
    // Icons
    val moonIcon: Int,
    val sunIcon: Int,
    val checkIcon: Int,
    // 2x1 Pill Switch
    val switchTrackOn: Int,
    val switchTrackOnRim: Int,
    val switchThumbOnTop: Int,
    val switchThumbOnBottom: Int,
    val switchTrackOff: Int,
    val switchTrackOffRim: Int,
    val switchThumbOffTop: Int,
    val switchThumbOffBottom: Int,
    // 4x2 Quick 30m Chip
    val chipIdleFill: Int,
    val chipIdleRim: Int,
    val chipIdleText: Int,
    val chipActiveFill: Int,
    val chipActiveRim: Int,
    val chipActiveText: Int,
    // 4x2 Mode Cards (Quiet/Custom Active, Normal Active, Inactive)
    val cardActiveTop: Int,
    val cardActiveBottom: Int,
    val cardActiveRim: Int,
    val cardActiveText: Int,
    val cardActiveIcon: Int,
    val cardNormalActiveTop: Int,
    val cardNormalActiveBottom: Int,
    val cardNormalActiveRim: Int,
    val cardNormalActiveText: Int,
    val cardNormalActiveIcon: Int,
    val cardIdleTop: Int,
    val cardIdleBottom: Int,
    val cardIdleRim: Int,
    val cardIdleText: Int,
    val cardIdleIcon: Int,
    // Text hierarchy
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val textQuietAccent: Int,
    val textCheck: Int,
)

/**
 * Generates crisp, anti-aliased themed bitmaps for Android RemoteViews widgets while staying
 * comfortably below Android's 1MB Binder IPC budget per widget.
 */
object QuietieWidgetThemeRenderer {

    fun specFor(mode: QuietieThemeMode): WidgetThemeSpec = when (mode) {
        QuietieThemeMode.ZEN -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF4F6F0.toInt(),
            shellQuietMid = 0xFFECEFE8.toInt(),
            shellQuietEnd = 0xFFE3E8DE.toInt(),
            shellNormalStart = 0xFFFBFBF9.toInt(),
            shellNormalEnd = 0xFFF0EFEA.toInt(),
            shellCheckStart = 0xFFFBF4E6.toInt(),
            shellCheckEnd = 0xFFF3E4C6.toInt(),
            quietRim = 0xFF9EB595.toInt(),
            quietRimBright = 0xFF7D9A72.toInt(),
            quietAura = 0xFF819E74.toInt(),
            normalRim = 0xFFD5D7CF.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFD2DDD0.toInt(),
            dialWellFill = 0xFFE9F0E6.toInt(),
            dialWellRim = 0xFF9BB494.toInt(),
            medallionQuietTop = 0xFF567050.toInt(),
            medallionQuietBottom = 0xFF3B4F37.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF5F8F4.toInt(),
            medallionSubtleTop = 0xFFE2ECDE.toInt(),
            medallionSubtleBottom = 0xFFCDE0C8.toInt(),
            medallionNormalTop = 0xFFF5F4EE.toInt(),
            medallionNormalBottom = 0xFFE5E3DA.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF3B4F37.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF6B8863.toInt(),
            switchTrackOnRim = 0xFF4F6B48.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFEAF0E7.toInt(),
            switchTrackOff = 0xFFDADCD5.toInt(),
            switchTrackOffRim = 0xFFC4C7BE.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFECEDE8.toInt(),
            chipIdleFill = 0xFFE4E9E0.toInt(),
            chipIdleRim = 0xFFC5D2BF.toInt(),
            chipIdleText = 0xFF3A4937.toInt(),
            chipActiveFill = 0xFF3B4F37.toInt(),
            chipActiveRim = 0xFF587252.toInt(),
            chipActiveText = 0xFFF4F8F3.toInt(),
            cardActiveTop = 0xFF4D6648.toInt(),
            cardActiveBottom = 0xFF3B4F37.toInt(),
            cardActiveRim = 0xFF7B9B74.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDEEDD9.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFF3EFE4.toInt(),
            cardNormalActiveRim = 0xFFD99A44.toInt(),
            cardNormalActiveText = 0xFF2B2418.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFFBFCF9.toInt(),
            cardIdleBottom = 0xFFEDF0EA.toInt(),
            cardIdleRim = 0xFFD4DBD0.toInt(),
            cardIdleText = 0xFF4B5549.toInt(),
            cardIdleIcon = 0xFF5D6B5B.toInt(),
            textPrimary = 0xFF1A1B19.toInt(),
            textSecondary = 0xFF454B43.toInt(),
            textMuted = 0xFF636A61.toInt(),
            textQuietAccent = 0xFF334730.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.SOFT_UI -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF2F6FA.toInt(),
            shellQuietMid = 0xFFE7EEF6.toInt(),
            shellQuietEnd = 0xFFDCE6F0.toInt(),
            shellNormalStart = 0xFFF7FAFD.toInt(),
            shellNormalEnd = 0xFFE9EFF5.toInt(),
            shellCheckStart = 0xFFFBF4E8.toInt(),
            shellCheckEnd = 0xFFF3E4CA.toInt(),
            quietRim = 0xFF9AB2C6.toInt(),
            quietRimBright = 0xFF7A97AF.toInt(),
            quietAura = 0xFF8AA4B8.toInt(),
            normalRim = 0xFFCAD6E2.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFC5D5E4.toInt(),
            dialWellFill = 0xFFE5EEF6.toInt(),
            dialWellRim = 0xFF93ADC2.toInt(),
            medallionQuietTop = 0xFF608098.toInt(),
            medallionQuietBottom = 0xFF4A667B.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF5F9FC.toInt(),
            medallionSubtleTop = 0xFFDDE9F3.toInt(),
            medallionSubtleBottom = 0xFFC8DAEA.toInt(),
            medallionNormalTop = 0xFFF4F7FB.toInt(),
            medallionNormalBottom = 0xFFE0E8F0.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF4A667B.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF6A8AA2.toInt(),
            switchTrackOnRim = 0xFF4E6C82.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFE6EFF7.toInt(),
            switchTrackOff = 0xFFD2DCE6.toInt(),
            switchTrackOffRim = 0xFFBCC9D6.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFE9EFF5.toInt(),
            chipIdleFill = 0xFFDDE7F0.toInt(),
            chipIdleRim = 0xFFBACAD9.toInt(),
            chipIdleText = 0xFF354B5D.toInt(),
            chipActiveFill = 0xFF4A667B.toInt(),
            chipActiveRim = 0xFF6A89A0.toInt(),
            chipActiveText = 0xFFF4F9FC.toInt(),
            cardActiveTop = 0xFF5D7B91.toInt(),
            cardActiveBottom = 0xFF466175.toInt(),
            cardActiveRim = 0xFF8AA8BE.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDFECF5.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFF3EFE6.toInt(),
            cardNormalActiveRim = 0xFFD99A44.toInt(),
            cardNormalActiveText = 0xFF28221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFFAFDFE.toInt(),
            cardIdleBottom = 0xFFEAF1F7.toInt(),
            cardIdleRim = 0xFFCCD8E4.toInt(),
            cardIdleText = 0xFF415566.toInt(),
            cardIdleIcon = 0xFF536A7D.toInt(),
            textPrimary = 0xFF1D2C38.toInt(),
            textSecondary = 0xFF455969.toInt(),
            textMuted = 0xFF5E7384.toInt(),
            textQuietAccent = 0xFF3A5468.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.ZEN_DARK, QuietieThemeMode.MIDNIGHT -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF1E2B21.toInt(),
            shellQuietMid = 0xFF161F18.toInt(),
            shellQuietEnd = 0xFF101512.toInt(),
            shellNormalStart = 0xFF1B201D.toInt(),
            shellNormalEnd = 0xFF111512.toInt(),
            shellCheckStart = 0xFF241B12.toInt(),
            shellCheckEnd = 0xFF16120E.toInt(),
            quietRim = 0xFF5D7A60.toInt(),
            quietRimBright = 0xFFB2D3AE.toInt(),
            quietAura = 0xFF9AC29C.toInt(),
            normalRim = 0x33FFFFFF.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF526854.toInt(),
            dialBezelBottom = 0xFF1A221C.toInt(),
            dialWellFill = 0xFF141C16.toInt(),
            dialWellRim = 0x55B2D3AE.toInt(),
            medallionQuietTop = 0xFFBDD8B8.toInt(),
            medallionQuietBottom = 0xFF90B48C.toInt(),
            medallionQuietRim = 0x60FFFFFF.toInt(),
            medallionQuietIcon = 0xFF151F17.toInt(),
            medallionSubtleTop = 0xFF3C5240.toInt(),
            medallionSubtleBottom = 0xFF233226.toInt(),
            medallionNormalTop = 0xFF292F2B.toInt(),
            medallionNormalBottom = 0xFF171B18.toInt(),
            medallionCheckTop = 0xFF3D2E1B.toInt(),
            medallionCheckBottom = 0xFF261C11.toInt(),
            moonIcon = 0xFFB9D7B3.toInt(),
            sunIcon = 0xFFF4E5CA.toInt(),
            checkIcon = 0xFFF0B96A.toInt(),
            switchTrackOn = 0xFF49614C.toInt(),
            switchTrackOnRim = 0x80B2D3AE.toInt(),
            switchThumbOnTop = 0xFFCEE3C9.toInt(),
            switchThumbOnBottom = 0xFF95B891.toInt(),
            switchTrackOff = 0xFF202522.toInt(),
            switchTrackOffRim = 0x33FFFFFF.toInt(),
            switchThumbOffTop = 0xFF717873.toInt(),
            switchThumbOffBottom = 0xFF525854.toInt(),
            chipIdleFill = 0xFF222924.toInt(),
            chipIdleRim = 0x33FFFFFF.toInt(),
            chipIdleText = 0xFFC8D2C9.toInt(),
            chipActiveFill = 0xFF2D4331.toInt(),
            chipActiveRim = 0xB3B2D3AE.toInt(),
            chipActiveText = 0xFFD8ECD5.toInt(),
            cardActiveTop = 0xFF3A523E.toInt(),
            cardActiveBottom = 0xFF243527.toInt(),
            cardActiveRim = 0xFFB2D3AE.toInt(),
            cardActiveText = 0xFFF5F8F4.toInt(),
            cardActiveIcon = 0xFFC5E0BF.toInt(),
            cardNormalActiveTop = 0xFF343832.toInt(),
            cardNormalActiveBottom = 0xFF212420.toInt(),
            cardNormalActiveRim = 0xFFDDD4C0.toInt(),
            cardNormalActiveText = 0xFFF5F3EC.toInt(),
            cardNormalActiveIcon = 0xFFF4E5CA.toInt(),
            cardIdleTop = 0xFF1E2420.toInt(),
            cardIdleBottom = 0xFF141916.toInt(),
            cardIdleRim = 0x29FFFFFF.toInt(),
            cardIdleText = 0xFFB8C1BA.toInt(),
            cardIdleIcon = 0xFFC4CEC5.toInt(),
            textPrimary = 0xFFF4F6F3.toInt(),
            textSecondary = 0xFFC4CEC5.toInt(),
            textMuted = 0xFF97A399.toInt(),
            textQuietAccent = 0xFFC2D8BE.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.SAKURA_MILK -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFFFF7F9.toInt(),
            shellQuietMid = 0xFFFCEBEF.toInt(),
            shellQuietEnd = 0xFFF7DEE5.toInt(),
            shellNormalStart = 0xFFFFFAFB.toInt(),
            shellNormalEnd = 0xFFF8ECF0.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFFE3A4B6.toInt(),
            quietRimBright = 0xFFD37D96.toInt(),
            quietAura = 0xFFE29EB1.toInt(),
            normalRim = 0xFFEBD2D9.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFF0C6D2.toInt(),
            dialWellFill = 0xFFFBE7EC.toInt(),
            dialWellRim = 0xFFE09EB0.toInt(),
            medallionQuietTop = 0xFFCA6C86.toInt(),
            medallionQuietBottom = 0xFFB3536E.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFF7F9.toInt(),
            medallionSubtleTop = 0xFFFBE1E8.toInt(),
            medallionSubtleBottom = 0xFFF2C8D4.toInt(),
            medallionNormalTop = 0xFFFFF6F8.toInt(),
            medallionNormalBottom = 0xFFF2E0E6.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFFB3536E.toInt(),
            sunIcon = 0xFFD98424.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFFD0758F.toInt(),
            switchTrackOnRim = 0xFFB3536E.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFFCE9EE.toInt(),
            switchTrackOff = 0xFFECD5DC.toInt(),
            switchTrackOffRim = 0xFFDABCC5.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFF9ECF0.toInt(),
            chipIdleFill = 0xFFF6DFE6.toInt(),
            chipIdleRim = 0xFFE4B9C6.toInt(),
            chipIdleText = 0xFF6B3647.toInt(),
            chipActiveFill = 0xFFB3536E.toInt(),
            chipActiveRim = 0xFFD17790.toInt(),
            chipActiveText = 0xFFFFF8FA.toInt(),
            cardActiveTop = 0xFFC96883.toInt(),
            cardActiveBottom = 0xFFB04E69.toInt(),
            cardActiveRim = 0xFFE9A3B7.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFFFE5EC.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFDF2E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF3B241C.toInt(),
            cardNormalActiveIcon = 0xFFD98424.toInt(),
            cardIdleTop = 0xFFFFFAFB.toInt(),
            cardIdleBottom = 0xFFF9EBF0.toInt(),
            cardIdleRim = 0xFFEBD0D8.toInt(),
            cardIdleText = 0xFF664852.toInt(),
            cardIdleIcon = 0xFF8C5D6C.toInt(),
            textPrimary = 0xFF2D1F24.toInt(),
            textSecondary = 0xFF644751.toInt(),
            textMuted = 0xFF82636D.toInt(),
            textQuietAccent = 0xFFA24560.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.LAVENDER_CLOUD -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF9F7FE.toInt(),
            shellQuietMid = 0xFFF0EBF9.toInt(),
            shellQuietEnd = 0xFFE5DDF6.toInt(),
            shellNormalStart = 0xFFFAF9FE.toInt(),
            shellNormalEnd = 0xFFEEEAF7.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFFB8A7E2.toInt(),
            quietRimBright = 0xFF8F7AC9.toInt(),
            quietAura = 0xFFA794DB.toInt(),
            normalRim = 0xFFDDD6EE.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFD3C7EE.toInt(),
            dialWellFill = 0xFFEDE7FA.toInt(),
            dialWellRim = 0xFFB3A1DE.toInt(),
            medallionQuietTop = 0xFF826CC0.toInt(),
            medallionQuietBottom = 0xFF6954A3.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF9F7FF.toInt(),
            medallionSubtleTop = 0xFFE8E1F9.toInt(),
            medallionSubtleBottom = 0xFFD5C9F2.toInt(),
            medallionNormalTop = 0xFFF7F5FC.toInt(),
            medallionNormalBottom = 0xFFE6E0F2.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF6954A3.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF8A75C5.toInt(),
            switchTrackOnRim = 0xFF6954A3.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFF0ECFA.toInt(),
            switchTrackOff = 0xFFDFD8EE.toInt(),
            switchTrackOffRim = 0xFFC9BFE0.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFF2EFFA.toInt(),
            chipIdleFill = 0xFFE8E1F7.toInt(),
            chipIdleRim = 0xFFC9BCE8.toInt(),
            chipIdleText = 0xFF493A75.toInt(),
            chipActiveFill = 0xFF6954A3.toInt(),
            chipActiveRim = 0xFF8C78C4.toInt(),
            chipActiveText = 0xFFF9F7FF.toInt(),
            cardActiveTop = 0xFF7D67BA.toInt(),
            cardActiveBottom = 0xFF6550A0.toInt(),
            cardActiveRim = 0xFFB5A3E6.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFECE6FF.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFBF2E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF2B221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFFAF9FE.toInt(),
            cardIdleBottom = 0xFFEEEAF9.toInt(),
            cardIdleRim = 0xFFDCD5EE.toInt(),
            cardIdleText = 0xFF4F4869.toInt(),
            cardIdleIcon = 0xFF6B608E.toInt(),
            textPrimary = 0xFF221E30.toInt(),
            textSecondary = 0xFF514B66.toInt(),
            textMuted = 0xFF6E6784.toInt(),
            textQuietAccent = 0xFF5B4696.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.MINT_CREAM -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF4FCF9.toInt(),
            shellQuietMid = 0xFFE5F6F0.toInt(),
            shellQuietEnd = 0xFFD6EFE6.toInt(),
            shellNormalStart = 0xFFF6FCFA.toInt(),
            shellNormalEnd = 0xFFE7F3EE.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFF8ACBB9.toInt(),
            quietRimBright = 0xFF4BA691.toInt(),
            quietAura = 0xFF7BC4B4.toInt(),
            normalRim = 0xFFC8E2D9.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFBAE2D5.toInt(),
            dialWellFill = 0xFFE3F5EE.toInt(),
            dialWellRim = 0xFF85C8B7.toInt(),
            medallionQuietTop = 0xFF3E9885.toInt(),
            medallionQuietBottom = 0xFF2A7B6B.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF3FCF9.toInt(),
            medallionSubtleTop = 0xFFD9F3EA.toInt(),
            medallionSubtleBottom = 0xFFBDE6D8.toInt(),
            medallionNormalTop = 0xFFF2FAF7.toInt(),
            medallionNormalBottom = 0xFFDCEEE7.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF2A7B6B.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF4BA491.toInt(),
            switchTrackOnRim = 0xFF2A7B6B.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFE4F6F0.toInt(),
            switchTrackOff = 0xFFCEE6DE.toInt(),
            switchTrackOffRim = 0xFFB3D4C9.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFEAF6F2.toInt(),
            chipIdleFill = 0xFFDAF0E8.toInt(),
            chipIdleRim = 0xFFABD6C8.toInt(),
            chipIdleText = 0xFF1E594D.toInt(),
            chipActiveFill = 0xFF2A7B6B.toInt(),
            chipActiveRim = 0xFF4BA692.toInt(),
            chipActiveText = 0xFFF4FCF9.toInt(),
            cardActiveTop = 0xFF3B9280.toInt(),
            cardActiveBottom = 0xFF287767.toInt(),
            cardActiveRim = 0xFF85CDBE.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDDF7EE.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFBF3E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF2B221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFF7FCFA.toInt(),
            cardIdleBottom = 0xFFE6F4EF.toInt(),
            cardIdleRim = 0xFFCBE4DC.toInt(),
            cardIdleText = 0xFF3A5B53.toInt(),
            cardIdleIcon = 0xFF487368.toInt(),
            textPrimary = 0xFF192925.toInt(),
            textSecondary = 0xFF405E57.toInt(),
            textMuted = 0xFF5A7770.toInt(),
            textQuietAccent = 0xFF236B5C.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.PEACH_LATTE -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFFFFAF6.toInt(),
            shellQuietMid = 0xFFFCEEE4.toInt(),
            shellQuietEnd = 0xFFF8E1D0.toInt(),
            shellNormalStart = 0xFFFFFBF8.toInt(),
            shellNormalEnd = 0xFFF7ECE4.toInt(),
            shellCheckStart = 0xFFFDF5E5.toInt(),
            shellCheckEnd = 0xFFF5E2BE.toInt(),
            quietRim = 0xFFE7AF94.toInt(),
            quietRimBright = 0xFFD88464.toInt(),
            quietAura = 0xFFE8A489.toInt(),
            normalRim = 0xFFEBD6C8.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFF2C8AE.toInt(),
            dialWellFill = 0xFFFCECE0.toInt(),
            dialWellRim = 0xFFE5A68A.toInt(),
            medallionQuietTop = 0xFFD97C5E.toInt(),
            medallionQuietBottom = 0xFFC46648.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFAF7.toInt(),
            medallionSubtleTop = 0xFFFBE6D8.toInt(),
            medallionSubtleBottom = 0xFFF3CEB8.toInt(),
            medallionNormalTop = 0xFFFFF7F2.toInt(),
            medallionNormalBottom = 0xFFF2E2D7.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFFC46648.toInt(),
            sunIcon = 0xFFD98420.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFFD98062.toInt(),
            switchTrackOnRim = 0xFFC46648.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFFCECE2.toInt(),
            switchTrackOff = 0xFFEEDAD0.toInt(),
            switchTrackOffRim = 0xFFDCC2B4.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFF9EFE8.toInt(),
            chipIdleFill = 0xFFF7E4D8.toInt(),
            chipIdleRim = 0xFFE6C2AD.toInt(),
            chipIdleText = 0xFF7B3E2A.toInt(),
            chipActiveFill = 0xFFC46648.toInt(),
            chipActiveRim = 0xFFDF876B.toInt(),
            chipActiveText = 0xFFFFFAF7.toInt(),
            cardActiveTop = 0xFFD6785B.toInt(),
            cardActiveBottom = 0xFFBF6144.toInt(),
            cardActiveRim = 0xFFEDA890.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFFFEAE0.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFBF1E4.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF332219.toInt(),
            cardNormalActiveIcon = 0xFFD98420.toInt(),
            cardIdleTop = 0xFFFFFBF8.toInt(),
            cardIdleBottom = 0xFFF8EDE5.toInt(),
            cardIdleRim = 0xFFEBD4C6.toInt(),
            cardIdleText = 0xFF664F44.toInt(),
            cardIdleIcon = 0xFF8C695A.toInt(),
            textPrimary = 0xFF2E221C.toInt(),
            textSecondary = 0xFF664E43.toInt(),
            textMuted = 0xFF846B60.toInt(),
            textQuietAccent = 0xFFB0563A.toInt(),
            textCheck = 0xFF8C530D.toInt(),
        )

        QuietieThemeMode.VELVET_ROSE -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF302029.toInt(),
            shellQuietMid = 0xFF22171E.toInt(),
            shellQuietEnd = 0xFF161015.toInt(),
            shellNormalStart = 0xFF241B21.toInt(),
            shellNormalEnd = 0xFF161115.toInt(),
            shellCheckStart = 0xFF291D16.toInt(),
            shellCheckEnd = 0xFF19130F.toInt(),
            quietRim = 0xFF8B556C.toInt(),
            quietRimBright = 0xFFF2B6C8.toInt(),
            quietAura = 0xFFE398B0.toInt(),
            normalRim = 0x36F2B6C8.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF7B4A5F.toInt(),
            dialBezelBottom = 0xFF291A22.toInt(),
            dialWellFill = 0xFF1F141B.toInt(),
            dialWellRim = 0x66F2B6C8.toInt(),
            medallionQuietTop = 0xFFF7C9D7.toInt(),
            medallionQuietBottom = 0xFFD995AA.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFF27141C.toInt(),
            medallionSubtleTop = 0xFF563444.toInt(),
            medallionSubtleBottom = 0xFF34202A.toInt(),
            medallionNormalTop = 0xFF34262E.toInt(),
            medallionNormalBottom = 0xFF1F161C.toInt(),
            medallionCheckTop = 0xFF422F1C.toInt(),
            medallionCheckBottom = 0xFF291D12.toInt(),
            moonIcon = 0xFFF2B6C8.toInt(),
            sunIcon = 0xFFF6E2C6.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF764559.toInt(),
            switchTrackOnRim = 0x88F2B6C8.toInt(),
            switchThumbOnTop = 0xFFFAD3DF.toInt(),
            switchThumbOnBottom = 0xFFDF9EB2.toInt(),
            switchTrackOff = 0xFF2A2026.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF836F78.toInt(),
            switchThumbOffBottom = 0xFF615159.toInt(),
            chipIdleFill = 0xFF2B2027.toInt(),
            chipIdleRim = 0x40F2B6C8.toInt(),
            chipIdleText = 0xFFDEC8D0.toInt(),
            chipActiveFill = 0xFF543141.toInt(),
            chipActiveRim = 0xCCF2B6C8.toInt(),
            chipActiveText = 0xFFFCE2EA.toInt(),
            cardActiveTop = 0xFF5D3648.toInt(),
            cardActiveBottom = 0xFF3D232F.toInt(),
            cardActiveRim = 0xFFF2B6C8.toInt(),
            cardActiveText = 0xFFFFF4F7.toInt(),
            cardActiveIcon = 0xFFF7C9D7.toInt(),
            cardNormalActiveTop = 0xFF3C3334.toInt(),
            cardNormalActiveBottom = 0xFF282122.toInt(),
            cardNormalActiveRim = 0xFFE5D2C0.toInt(),
            cardNormalActiveText = 0xFFF9F3EE.toInt(),
            cardNormalActiveIcon = 0xFFF6E2C6.toInt(),
            cardIdleTop = 0xFF281E25.toInt(),
            cardIdleBottom = 0xFF1B1419.toInt(),
            cardIdleRim = 0x2DF2B6C8.toInt(),
            cardIdleText = 0xFFCBB5BE.toInt(),
            cardIdleIcon = 0xFFD7C0CA.toInt(),
            textPrimary = 0xFFF8EFF2.toInt(),
            textSecondary = 0xFFD9C3CB.toInt(),
            textMuted = 0xFFB098A1.toInt(),
            textQuietAccent = 0xFFF5C1D1.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.STARRY_LILAC -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF23203A.toInt(),
            shellQuietMid = 0xFF19172C.toInt(),
            shellQuietEnd = 0xFF11111D.toInt(),
            shellNormalStart = 0xFF1E1D2F.toInt(),
            shellNormalEnd = 0xFF12121E.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFF6B5FA3.toInt(),
            quietRimBright = 0xFFCFC1FA.toInt(),
            quietAura = 0xFFA997E8.toInt(),
            normalRim = 0x36CFC1FA.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF5D538F.toInt(),
            dialBezelBottom = 0xFF201D36.toInt(),
            dialWellFill = 0xFF171629.toInt(),
            dialWellRim = 0x66CFC1FA.toInt(),
            medallionQuietTop = 0xFFDED3FC.toInt(),
            medallionQuietBottom = 0xFFA997E6.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFF19152E.toInt(),
            medallionSubtleTop = 0xFF423B6B.toInt(),
            medallionSubtleBottom = 0xFF292445.toInt(),
            medallionNormalTop = 0xFF2A2840.toInt(),
            medallionNormalBottom = 0xFF191829.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFFCFC1FA.toInt(),
            sunIcon = 0xFFF6E4C6.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF574D8C.toInt(),
            switchTrackOnRim = 0x88CFC1FA.toInt(),
            switchThumbOnTop = 0xFFE4DCFD.toInt(),
            switchThumbOnBottom = 0xFFB5A4ED.toInt(),
            switchTrackOff = 0xFF232236.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF72708B.toInt(),
            switchThumbOffBottom = 0xFF535169.toInt(),
            chipIdleFill = 0xFF242338.toInt(),
            chipIdleRim = 0x40CFC1FA.toInt(),
            chipIdleText = 0xFFD0CCE3.toInt(),
            chipActiveFill = 0xFF3E3668.toInt(),
            chipActiveRim = 0xCCCFC1FA.toInt(),
            chipActiveText = 0xFFECE6FF.toInt(),
            cardActiveTop = 0xFF483F78.toInt(),
            cardActiveBottom = 0xFF302954.toInt(),
            cardActiveRim = 0xFFCFC1FA.toInt(),
            cardActiveText = 0xFFF6F5FF.toInt(),
            cardActiveIcon = 0xFFDFD5FC.toInt(),
            cardNormalActiveTop = 0xFF333140.toInt(),
            cardNormalActiveBottom = 0xFF21202B.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFF6E4C6.toInt(),
            cardIdleTop = 0xFF212035.toInt(),
            cardIdleBottom = 0xFF171626.toInt(),
            cardIdleRim = 0x2DCFC1FA.toInt(),
            cardIdleText = 0xFFBCB9D1.toInt(),
            cardIdleIcon = 0xFFCAC6DE.toInt(),
            textPrimary = 0xFFF1F0FA.toInt(),
            textSecondary = 0xFFC8C5DC.toInt(),
            textMuted = 0xFF9B98B5.toInt(),
            textQuietAccent = 0xFFD8CEFC.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.CYBER_NEON -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF102438.toInt(),
            shellQuietMid = 0xFF0B1626.toInt(),
            shellQuietEnd = 0xFF080A12.toInt(),
            shellNormalStart = 0xFF141B2E.toInt(),
            shellNormalEnd = 0xFF090C16.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFF00B8D4.toInt(),
            quietRimBright = 0xFF00F0FF.toInt(),
            quietAura = 0xFF00F0FF.toInt(),
            normalRim = 0x3A00F0FF.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF00D4E6.toInt(),
            dialBezelBottom = 0xFF141E36.toInt(),
            dialWellFill = 0xFF0C1526.toInt(),
            dialWellRim = 0x8000F0FF.toInt(),
            medallionQuietTop = 0xFF00F0FF.toInt(),
            medallionQuietBottom = 0xFF00A8C6.toInt(),
            medallionQuietRim = 0x70FFFFFF.toInt(),
            medallionQuietIcon = 0xFF04131B.toInt(),
            medallionSubtleTop = 0xFF10374A.toInt(),
            medallionSubtleBottom = 0xFF0A2130.toInt(),
            medallionNormalTop = 0xFF1C263E.toInt(),
            medallionNormalBottom = 0xFF101626.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFF00F0FF.toInt(),
            sunIcon = 0xFFFFCA62.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF0D4E63.toInt(),
            switchTrackOnRim = 0x9900F0FF.toInt(),
            switchThumbOnTop = 0xFF7AF9FF.toInt(),
            switchThumbOnBottom = 0xFF00D4E6.toInt(),
            switchTrackOff = 0xFF161F33.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF6A7D99.toInt(),
            switchThumbOffBottom = 0xFF4B5B73.toInt(),
            chipIdleFill = 0xFF141D30.toInt(),
            chipIdleRim = 0x4500F0FF.toInt(),
            chipIdleText = 0xFFC2DDF2.toInt(),
            chipActiveFill = 0xFF0D3647.toInt(),
            chipActiveRim = 0xCC00F0FF.toInt(),
            chipActiveText = 0xFFE6FDFF.toInt(),
            cardActiveTop = 0xFF113F54.toInt(),
            cardActiveBottom = 0xFF0A2636.toInt(),
            cardActiveRim = 0xFF00F0FF.toInt(),
            cardActiveText = 0xFFECF8FF.toInt(),
            cardActiveIcon = 0xFF66F6FF.toInt(),
            cardNormalActiveTop = 0xFF242D42.toInt(),
            cardNormalActiveBottom = 0xFF161D2C.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFFFCA62.toInt(),
            cardIdleTop = 0xFF141C2E.toInt(),
            cardIdleBottom = 0xFF0D1321.toInt(),
            cardIdleRim = 0x3000F0FF.toInt(),
            cardIdleText = 0xFFA2BDD6.toInt(),
            cardIdleIcon = 0xFFB4CEE6.toInt(),
            textPrimary = 0xFFECF8FF.toInt(),
            textSecondary = 0xFFB0CBE0.toInt(),
            textMuted = 0xFF819DB8.toInt(),
            textQuietAccent = 0xFF4AF5FF.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.TITANIUM_STEALTH -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF231D1B.toInt(),
            shellQuietMid = 0xFF171A21.toInt(),
            shellQuietEnd = 0xFF0D1015.toInt(),
            shellNormalStart = 0xFF1C2129.toInt(),
            shellNormalEnd = 0xFF0E1117.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFFD9531E.toInt(),
            quietRimBright = 0xFFFF6422.toInt(),
            quietAura = 0xFFFF6422.toInt(),
            normalRim = 0x3ADCE4F0.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFFFF7838.toInt(),
            dialBezelBottom = 0xFF232933.toInt(),
            dialWellFill = 0xFF14181F.toInt(),
            dialWellRim = 0x70FF6422.toInt(),
            medallionQuietTop = 0xFFFF7A3D.toInt(),
            medallionQuietBottom = 0xFFD94A0F.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFFFF.toInt(),
            medallionSubtleTop = 0xFF42281D.toInt(),
            medallionSubtleBottom = 0xFF291A14.toInt(),
            medallionNormalTop = 0xFF2A313C.toInt(),
            medallionNormalBottom = 0xFF1A1F26.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFFFF6422.toInt(),
            sunIcon = 0xFFFFC970.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF6B2B12.toInt(),
            switchTrackOnRim = 0x99FF6422.toInt(),
            switchThumbOnTop = 0xFFFF9666.toInt(),
            switchThumbOnBottom = 0xFFE85214.toInt(),
            switchTrackOff = 0xFF202630.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF7B8494.toInt(),
            switchThumbOffBottom = 0xFF59616E.toInt(),
            chipIdleFill = 0xFF1D222B.toInt(),
            chipIdleRim = 0x40DCE4F0.toInt(),
            chipIdleText = 0xFFD0D6E0.toInt(),
            chipActiveFill = 0xFF452315.toInt(),
            chipActiveRim = 0xCCFF6422.toInt(),
            chipActiveText = 0xFFFFEAE0.toInt(),
            cardActiveTop = 0xFF522816.toInt(),
            cardActiveBottom = 0xFF33190E.toInt(),
            cardActiveRim = 0xFFFF6422.toInt(),
            cardActiveText = 0xFFF7F8FA.toInt(),
            cardActiveIcon = 0xFFFF9A6C.toInt(),
            cardNormalActiveTop = 0xFF2E3440.toInt(),
            cardNormalActiveBottom = 0xFF1E232B.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFFFC970.toInt(),
            cardIdleTop = 0xFF1C212A.toInt(),
            cardIdleBottom = 0xFF13171E.toInt(),
            cardIdleRim = 0x2DDCE4F0.toInt(),
            cardIdleText = 0xFFB8C0CC.toInt(),
            cardIdleIcon = 0xFFC7CFD9.toInt(),
            textPrimary = 0xFFF2F4F8.toInt(),
            textSecondary = 0xFFC2C8D4.toInt(),
            textMuted = 0xFF939BA8.toInt(),
            textQuietAccent = 0xFFFF824D.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.MATRIX_TERMINAL -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF0E261B.toInt(),
            shellQuietMid = 0xFF0A1912.toInt(),
            shellQuietEnd = 0xFF060C09.toInt(),
            shellNormalStart = 0xFF11211A.toInt(),
            shellNormalEnd = 0xFF070E0B.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFF00B85C.toInt(),
            quietRimBright = 0xFF00E676.toInt(),
            quietAura = 0xFF00E676.toInt(),
            normalRim = 0x3800E676.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF00D66C.toInt(),
            dialBezelBottom = 0xFF10261C.toInt(),
            dialWellFill = 0xFF0A1711.toInt(),
            dialWellRim = 0x7A00E676.toInt(),
            medallionQuietTop = 0xFF33F094.toInt(),
            medallionQuietBottom = 0xFF00B85C.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFF04140B.toInt(),
            medallionSubtleTop = 0xFF123B27.toInt(),
            medallionSubtleBottom = 0xFF0B2619.toInt(),
            medallionNormalTop = 0xFF1B2E24.toInt(),
            medallionNormalBottom = 0xFF101C16.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFF00E676.toInt(),
            sunIcon = 0xFFF5CC78.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF0D4D2C.toInt(),
            switchTrackOnRim = 0x9900E676.toInt(),
            switchThumbOnTop = 0xFF69F0AE.toInt(),
            switchThumbOnBottom = 0xFF00C853.toInt(),
            switchTrackOff = 0xFF14241C.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF688777.toInt(),
            switchThumbOffBottom = 0xFF496356.toInt(),
            chipIdleFill = 0xFF12211A.toInt(),
            chipIdleRim = 0x4200E676.toInt(),
            chipIdleText = 0xFFC2E8D4.toInt(),
            chipActiveFill = 0xFF0D3822.toInt(),
            chipActiveRim = 0xCC00E676.toInt(),
            chipActiveText = 0xFFE6FFF1.toInt(),
            cardActiveTop = 0xFF104228.toInt(),
            cardActiveBottom = 0xFF0A2919.toInt(),
            cardActiveRim = 0xFF00E676.toInt(),
            cardActiveText = 0xFFE8FFF1.toInt(),
            cardActiveIcon = 0xFF69F0AE.toInt(),
            cardNormalActiveTop = 0xFF213029.toInt(),
            cardNormalActiveBottom = 0xFF141F1A.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFF5CC78.toInt(),
            cardIdleTop = 0xFF12211A.toInt(),
            cardIdleBottom = 0xFF0B1611.toInt(),
            cardIdleRim = 0x2E00E676.toInt(),
            cardIdleText = 0xFFA2C9B5.toInt(),
            cardIdleIcon = 0xFFB4D9C6.toInt(),
            textPrimary = 0xFFE8FFF1.toInt(),
            textSecondary = 0xFFACD4BF.toInt(),
            textMuted = 0xFF7CA690.toInt(),
            textQuietAccent = 0xFF42F59B.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.COBALT_MECHA -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF122447.toInt(),
            shellQuietMid = 0xFF0C1830.toInt(),
            shellQuietEnd = 0xFF070D1B.toInt(),
            shellNormalStart = 0xFF14203B.toInt(),
            shellNormalEnd = 0xFF090F20.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFF2563EB.toInt(),
            quietRimBright = 0xFF4BA3FF.toInt(),
            quietAura = 0xFF38BDF8.toInt(),
            normalRim = 0x3A4BA3FF.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF4BA3FF.toInt(),
            dialBezelBottom = 0xFF14254A.toInt(),
            dialWellFill = 0xFF0C172E.toInt(),
            dialWellRim = 0x7A4BA3FF.toInt(),
            medallionQuietTop = 0xFF60B5FF.toInt(),
            medallionQuietBottom = 0xFF2563EB.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFFFF.toInt(),
            medallionSubtleTop = 0xFF1A3970.toInt(),
            medallionSubtleBottom = 0xFF10254A.toInt(),
            medallionNormalTop = 0xFF1F2F4F.toInt(),
            medallionNormalBottom = 0xFF121D33.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFF4BA3FF.toInt(),
            sunIcon = 0xFFF6CC78.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF1A438A.toInt(),
            switchTrackOnRim = 0x994BA3FF.toInt(),
            switchThumbOnTop = 0xFF8CC8FF.toInt(),
            switchThumbOnBottom = 0xFF3B82F6.toInt(),
            switchTrackOff = 0xFF172440.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF6D82A8.toInt(),
            switchThumbOffBottom = 0xFF4E6080.toInt(),
            chipIdleFill = 0xFF152340.toInt(),
            chipIdleRim = 0x424BA3FF.toInt(),
            chipIdleText = 0xFFC7DCF5.toInt(),
            chipActiveFill = 0xFF153670.toInt(),
            chipActiveRim = 0xCC4BA3FF.toInt(),
            chipActiveText = 0xFFEDF5FF.toInt(),
            cardActiveTop = 0xFF1A428A.toInt(),
            cardActiveBottom = 0xFF102A59.toInt(),
            cardActiveRim = 0xFF4BA3FF.toInt(),
            cardActiveText = 0xFFEDF5FF.toInt(),
            cardActiveIcon = 0xFF85C4FF.toInt(),
            cardNormalActiveTop = 0xFF24314D.toInt(),
            cardNormalActiveBottom = 0xFF172033.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFF6CC78.toInt(),
            cardIdleTop = 0xFF14213B.toInt(),
            cardIdleBottom = 0xFF0D1629.toInt(),
            cardIdleRim = 0x2E4BA3FF.toInt(),
            cardIdleText = 0xFFA6BFE0.toInt(),
            cardIdleIcon = 0xFFB7CEEC.toInt(),
            textPrimary = 0xFFEDF5FF.toInt(),
            textSecondary = 0xFFB5CBE8.toInt(),
            textMuted = 0xFF87A0C4.toInt(),
            textQuietAccent = 0xFF6BB7FF.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        QuietieThemeMode.CRIMSON_OVERDRIVE -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF2E121B.toInt(),
            shellQuietMid = 0xFF1D0D13.toInt(),
            shellQuietEnd = 0xFF0E090B.toInt(),
            shellNormalStart = 0xFF24161B.toInt(),
            shellNormalEnd = 0xFF110A0D.toInt(),
            shellCheckStart = 0xFF261E16.toInt(),
            shellCheckEnd = 0xFF171310.toInt(),
            quietRim = 0xFFE11D48.toInt(),
            quietRimBright = 0xFFFF3B5C.toInt(),
            quietAura = 0xFFFF3B5C.toInt(),
            normalRim = 0x3AFF3B5C.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFFFF4D6D.toInt(),
            dialBezelBottom = 0xFF2E151E.toInt(),
            dialWellFill = 0xFF1A0E13.toInt(),
            dialWellRim = 0x7AFF3B5C.toInt(),
            medallionQuietTop = 0xFFFF5978.toInt(),
            medallionQuietBottom = 0xFFD91E41.toInt(),
            medallionQuietRim = 0x66FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFFFF.toInt(),
            medallionSubtleTop = 0xFF4D1A28.toInt(),
            medallionSubtleBottom = 0xFF30101A.toInt(),
            medallionNormalTop = 0xFF332027.toInt(),
            medallionNormalBottom = 0xFF1F1418.toInt(),
            medallionCheckTop = 0xFF40301C.toInt(),
            medallionCheckBottom = 0xFF281E12.toInt(),
            moonIcon = 0xFFFF3B5C.toInt(),
            sunIcon = 0xFFF7CA78.toInt(),
            checkIcon = 0xFFF2BC72.toInt(),
            switchTrackOn = 0xFF70142A.toInt(),
            switchTrackOnRim = 0x99FF3B5C.toInt(),
            switchThumbOnTop = 0xFFFF859D.toInt(),
            switchThumbOnBottom = 0xFFE11D48.toInt(),
            switchTrackOff = 0xFF26181D.toInt(),
            switchTrackOffRim = 0x36FFFFFF.toInt(),
            switchThumbOffTop = 0xFF8C707A.toInt(),
            switchThumbOffBottom = 0xFF665058.toInt(),
            chipIdleFill = 0xFF24161B.toInt(),
            chipIdleRim = 0x42FF3B5C.toInt(),
            chipIdleText = 0xFFE6C8D0.toInt(),
            chipActiveFill = 0xFF4F1525.toInt(),
            chipActiveRim = 0xCCFF3B5C.toInt(),
            chipActiveText = 0xFFFFEBF0.toInt(),
            cardActiveTop = 0xFF5C172B.toInt(),
            cardActiveBottom = 0xFF3B0E1B.toInt(),
            cardActiveRim = 0xFFFF3B5C.toInt(),
            cardActiveText = 0xFFFAF0F2.toInt(),
            cardActiveIcon = 0xFFFF8CA2.toInt(),
            cardNormalActiveTop = 0xFF38282D.toInt(),
            cardNormalActiveBottom = 0xFF241A1D.toInt(),
            cardNormalActiveRim = 0xFFE3D7C4.toInt(),
            cardNormalActiveText = 0xFFF7F4EE.toInt(),
            cardNormalActiveIcon = 0xFFF7CA78.toInt(),
            cardIdleTop = 0xFF24161C.toInt(),
            cardIdleBottom = 0xFF170F12.toInt(),
            cardIdleRim = 0x2EFF3B5C.toInt(),
            cardIdleText = 0xFFCDB0B8.toInt(),
            cardIdleIcon = 0xFFDDC0C8.toInt(),
            textPrimary = 0xFFFAF0F2.toInt(),
            textSecondary = 0xFFD9BCC4.toInt(),
            textMuted = 0xFFB09099.toInt(),
            textQuietAccent = 0xFFFF6682.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )
    }

    /** 1x1 Mini Dial background bitmap (184x184 ARGB_8888 ≈ 135 KB). */
    fun renderMiniBackground(spec: WidgetThemeSpec, mode: MiniVisualMode): Bitmap {
        val w = 184
        val h = 184
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val radius = 44f

        // Outer shell fill
        paint.style = Paint.Style.FILL
        paint.shader = when (mode) {
            MiniVisualMode.QUIET -> RadialGradient(
                w * 0.5f, h * 0.45f, w * 0.65f,
                intArrayOf(spec.shellQuietStart, spec.shellQuietMid, spec.shellQuietEnd),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.CHECK -> LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                spec.shellCheckStart, spec.shellCheckEnd,
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.NORMAL -> LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                spec.shellNormalStart, spec.shellNormalEnd,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRoundRect(rect, radius, radius, paint)

        // Outer rim border
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        paint.color = when (mode) {
            MiniVisualMode.QUIET -> spec.quietRim
            MiniVisualMode.CHECK -> spec.checkRim
            MiniVisualMode.NORMAL -> spec.normalRim
        }
        c.drawRoundRect(rect, radius, radius, paint)

        // Concentric sculpted dial bezel + recessed well in Quiet mode
        if (mode == MiniVisualMode.QUIET) {
            val cx = w * 0.5f
            val cy = h * 0.5f
            val outerR = w * 0.415f
            paint.style = Paint.Style.FILL
            paint.shader = LinearGradient(
                cx - outerR, cy - outerR, cx + outerR, cy + outerR,
                spec.dialBezelTop, spec.dialBezelBottom,
                Shader.TileMode.CLAMP,
            )
            c.drawCircle(cx, cy, outerR, paint)

            paint.shader = null
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = spec.quietRimBright
            c.drawCircle(cx, cy, outerR, paint)

            val innerR = outerR - 10f
            paint.style = Paint.Style.FILL
            paint.color = spec.dialWellFill
            c.drawCircle(cx, cy, innerR, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2f
            paint.color = spec.dialWellRim
            c.drawCircle(cx, cy, innerR, paint)
        }

        return bmp
    }

    /** 2x1 Classic Capsule shell bitmap (320x112 ARGB_8888 ≈ 143 KB). */
    fun renderClassicCapsule(spec: WidgetThemeSpec, mode: MiniVisualMode): Bitmap {
        val w = 320
        val h = 112
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val radius = h * 0.5f

        paint.style = Paint.Style.FILL
        paint.shader = when (mode) {
            MiniVisualMode.QUIET -> LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                spec.shellQuietStart, spec.shellQuietEnd,
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.CHECK -> LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                spec.shellCheckStart, spec.shellCheckEnd,
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.NORMAL -> LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                spec.shellNormalStart, spec.shellNormalEnd,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRoundRect(rect, radius, radius, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.8f
        paint.color = when (mode) {
            MiniVisualMode.QUIET -> spec.quietRim
            MiniVisualMode.CHECK -> spec.checkRim
            MiniVisualMode.NORMAL -> spec.normalRim
        }
        c.drawRoundRect(rect, radius, radius, paint)
        return bmp
    }

    /** Circular sculpted medallion bitmap (80x80 ≈ 25 KB or 64x64 ≈ 16 KB). */
    fun renderMedallion(
        sizePx: Int,
        topColor: Int,
        bottomColor: Int,
        rimColor: Int,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = sizePx * 0.5f
        val cy = sizePx * 0.5f
        val r = sizePx * 0.5f - 2f

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, sizePx.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.4f
        paint.color = rimColor
        c.drawCircle(cx, cy, r, paint)
        return bmp
    }

    /** 2x1 Tactile pill switch (track + thumb baked cleanly into 96x56 ≈ 21 KB). */
    fun renderPillSwitch(spec: WidgetThemeSpec, checked: Boolean): Bitmap {
        val w = 96
        val h = 56
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val trackRect = RectF(2f, 2f, w - 2f, h - 2f)
        val trackR = h * 0.5f

        paint.style = Paint.Style.FILL
        paint.color = if (checked) spec.switchTrackOn else spec.switchTrackOff
        c.drawRoundRect(trackRect, trackR, trackR, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.4f
        paint.color = if (checked) spec.switchTrackOnRim else spec.switchTrackOffRim
        c.drawRoundRect(trackRect, trackR, trackR, paint)

        val thumbR = (h - 16f) * 0.5f
        val thumbCx = if (checked) w - 8f - thumbR else 8f + thumbR
        val thumbCy = h * 0.5f
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            thumbCx, thumbCy - thumbR, thumbCx, thumbCy + thumbR,
            if (checked) spec.switchThumbOnTop else spec.switchThumbOffTop,
            if (checked) spec.switchThumbOnBottom else spec.switchThumbOffBottom,
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(thumbCx, thumbCy, thumbR, paint)
        return bmp
    }

    /** 4x2 Control Deck outer shell bitmap (300x160 ≈ 192 KB). */
    fun renderDeckShell(spec: WidgetThemeSpec, mode: MiniVisualMode): Bitmap {
        val w = 300
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val radius = 32f

        paint.style = Paint.Style.FILL
        paint.shader = when (mode) {
            MiniVisualMode.QUIET -> LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                spec.shellQuietStart, spec.shellQuietEnd,
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.CHECK -> LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                spec.shellCheckStart, spec.shellCheckEnd,
                Shader.TileMode.CLAMP,
            )
            MiniVisualMode.NORMAL -> LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                spec.shellNormalStart, spec.shellNormalEnd,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRoundRect(rect, radius, radius, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.6f
        paint.color = when (mode) {
            MiniVisualMode.QUIET -> spec.quietRim
            MiniVisualMode.CHECK -> spec.checkRim
            MiniVisualMode.NORMAL -> spec.normalRim
        }
        c.drawRoundRect(rect, radius, radius, paint)
        return bmp
    }

    /** 4x2 Top-right Quick 30m pill chip (128x44 ≈ 22 KB). */
    fun renderQuickChip(spec: WidgetThemeSpec, active: Boolean): Bitmap {
        val w = 128
        val h = 44
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(2f, 2f, w - 2f, h - 2f)
        val r = h * 0.5f

        paint.style = Paint.Style.FILL
        paint.color = if (active) spec.chipActiveFill else spec.chipIdleFill
        c.drawRoundRect(rect, r, r, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2.2f
        paint.color = if (active) spec.chipActiveRim else spec.chipIdleRim
        c.drawRoundRect(rect, r, r, paint)
        return bmp
    }

    /** 4x2 Mode selector card bitmap (96x88 ≈ 33 KB). */
    fun renderModeCard(
        topColor: Int,
        bottomColor: Int,
        rimColor: Int,
        emphasized: Boolean,
    ): Bitmap {
        val w = 96
        val h = 88
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = if (emphasized) 3f else 2f
        val inset = stroke * 0.5f + 1f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val r = 20f

        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), topColor, bottomColor, Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, r, r, paint)

        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.color = rimColor
        c.drawRoundRect(rect, r, r, paint)
        return bmp
    }
}

enum class MiniVisualMode { QUIET, NORMAL, CHECK }
