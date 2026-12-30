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
            shellQuietStart = 0xFFFFFDF9.toInt(),
            shellQuietMid = 0xFFF4F1E8.toInt(),
            shellQuietEnd = 0xFFE6E8DE.toInt(),
            shellNormalStart = 0xFFFFFDF9.toInt(),
            shellNormalEnd = 0xFFEBE7DC.toInt(),
            shellCheckStart = 0xFFFBF4E6.toInt(),
            shellCheckEnd = 0xFFF3E4C6.toInt(),
            quietRim = 0xFF9EB595.toInt(),
            quietRimBright = 0xFF7D9A70.toInt(),
            quietAura = 0xFF7D9A70.toInt(),
            normalRim = 0xFFDEDAC9.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFFCECBBF.toInt(),
            dialWellFill = 0xFFE6E8DE.toInt(),
            dialWellRim = 0xFF9BB494.toInt(),
            medallionQuietTop = 0xFF536B4D.toInt(),
            medallionQuietBottom = 0xFF364B32.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF5F8F4.toInt(),
            medallionSubtleTop = 0xFFE2ECDE.toInt(),
            medallionSubtleBottom = 0xFFDCE4D4.toInt(),
            medallionNormalTop = 0xFFF7F5EE.toInt(),
            medallionNormalBottom = 0xFFE6E3D8.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF364B32.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF6B8863.toInt(),
            switchTrackOnRim = 0xFF4B6445.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFEAF0E7.toInt(),
            switchTrackOff = 0xFFDCD8CC.toInt(),
            switchTrackOffRim = 0xFFC4C1B6.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFEFEDE6.toInt(),
            chipIdleFill = 0xFFE9E6DC.toInt(),
            chipIdleRim = 0xFFC9D1C0.toInt(),
            chipIdleText = 0xFF364B32.toInt(),
            chipActiveFill = 0xFF364B32.toInt(),
            chipActiveRim = 0xFF567050.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF4B6445.toInt(),
            cardActiveBottom = 0xFF364B32.toInt(),
            cardActiveRim = 0xFF7D9A70.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDEEDD9.toInt(),
            cardNormalActiveTop = 0xFFFFFDF9.toInt(),
            cardNormalActiveBottom = 0xFFF3EFE4.toInt(),
            cardNormalActiveRim = 0xFFD99A44.toInt(),
            cardNormalActiveText = 0xFF2B2418.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFFFFDF9.toInt(),
            cardIdleBottom = 0xFFEBE7DC.toInt(),
            cardIdleRim = 0xFFDEDAC9.toInt(),
            cardIdleText = 0xFF494F45.toInt(),
            cardIdleIcon = 0xFF565B52.toInt(),
            textPrimary = 0xFF1B1C18.toInt(),
            textSecondary = 0xFF454B41.toInt(),
            textMuted = 0xFF565B52.toInt(),
            textQuietAccent = 0xFF364B32.toInt(),
            textCheck = 0xFF7D4A0A.toInt(),
        )

        QuietieThemeMode.SOFT_UI -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF1F5F9.toInt(),
            shellQuietMid = 0xFFE4E9F0.toInt(),
            shellQuietEnd = 0xFFD2DFEA.toInt(),
            shellNormalStart = 0xFFF6F9FC.toInt(),
            shellNormalEnd = 0xFFDAE2EC.toInt(),
            shellCheckStart = 0xFFFBF4E8.toInt(),
            shellCheckEnd = 0xFFF3E4CA.toInt(),
            quietRim = 0xFF96AFC3.toInt(),
            quietRimBright = 0xFF7D9CB2.toInt(),
            quietAura = 0xFF7D9CB2.toInt(),
            normalRim = 0xFFCBD6E1.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFAFCFF.toInt(),
            dialBezelBottom = 0xFFBECBD8.toInt(),
            dialWellFill = 0xFFDBE4EE.toInt(),
            dialWellRim = 0xFF8FA7BA.toInt(),
            medallionQuietTop = 0xFF557389.toInt(),
            medallionQuietBottom = 0xFF3F5B70.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF5F9FC.toInt(),
            medallionSubtleTop = 0xFFE0EAF3.toInt(),
            medallionSubtleBottom = 0xFFD2DFEA.toInt(),
            medallionNormalTop = 0xFFF5F8FC.toInt(),
            medallionNormalBottom = 0xFFE0E8F0.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF3F5B70.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF608098.toInt(),
            switchTrackOnRim = 0xFF3F5B70.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFE6EFF7.toInt(),
            switchTrackOff = 0xFFD2DCE6.toInt(),
            switchTrackOffRim = 0xFFBECBD8.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFE9EFF5.toInt(),
            chipIdleFill = 0xFFDDE5EE.toInt(),
            chipIdleRim = 0xFFBACAD9.toInt(),
            chipIdleText = 0xFF2E4455.toInt(),
            chipActiveFill = 0xFF3F5B70.toInt(),
            chipActiveRim = 0xFF5D7B91.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF557389.toInt(),
            cardActiveBottom = 0xFF3F5B70.toInt(),
            cardActiveRim = 0xFF7D9CB2.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDFECF5.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFF3EFE6.toInt(),
            cardNormalActiveRim = 0xFFD99A44.toInt(),
            cardNormalActiveText = 0xFF28221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFF6F9FC.toInt(),
            cardIdleBottom = 0xFFE4E9F0.toInt(),
            cardIdleRim = 0xFFCBD6E1.toInt(),
            cardIdleText = 0xFF3F5566.toInt(),
            cardIdleIcon = 0xFF4D6272.toInt(),
            textPrimary = 0xFF1A2833.toInt(),
            textSecondary = 0xFF3F5566.toInt(),
            textMuted = 0xFF4D6272.toInt(),
            textQuietAccent = 0xFF355064.toInt(),
            textCheck = 0xFF7D4A0A.toInt(),
        )

        QuietieThemeMode.ZEN_DARK -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF1F2A21.toInt(),
            shellQuietMid = 0xFF172019.toInt(),
            shellQuietEnd = 0xFF121713.toInt(),
            shellNormalStart = 0xFF1C231D.toInt(),
            shellNormalEnd = 0xFF121713.toInt(),
            shellCheckStart = 0xFF261E14.toInt(),
            shellCheckEnd = 0xFF17130E.toInt(),
            quietRim = 0xFF5D7A60.toInt(),
            quietRimBright = 0xFFA3C9A5.toInt(),
            quietAura = 0xFF8AB88D.toInt(),
            normalRim = 0x33A3C9A5.toInt(),
            checkRim = 0x99E5AD5C.toInt(),
            dialBezelTop = 0xFF4F6B52.toInt(),
            dialBezelBottom = 0xFF1A221C.toInt(),
            dialWellFill = 0xFF151C16.toInt(),
            dialWellRim = 0x5AA3C9A5.toInt(),
            medallionQuietTop = 0xFFB8D6B9.toInt(),
            medallionQuietBottom = 0xFF8AB58D.toInt(),
            medallionQuietRim = 0x60FFFFFF.toInt(),
            medallionQuietIcon = 0xFF121A14.toInt(),
            medallionSubtleTop = 0xFF3A523E.toInt(),
            medallionSubtleBottom = 0xFF223025.toInt(),
            medallionNormalTop = 0xFF29312B.toInt(),
            medallionNormalBottom = 0xFF181E19.toInt(),
            medallionCheckTop = 0xFF3D2E1B.toInt(),
            medallionCheckBottom = 0xFF261C11.toInt(),
            moonIcon = 0xFFA3C9A5.toInt(),
            sunIcon = 0xFFF2E2C4.toInt(),
            checkIcon = 0xFFF0B96A.toInt(),
            switchTrackOn = 0xFF3A6142.toInt(),
            switchTrackOnRim = 0x88A3C9A5.toInt(),
            switchThumbOnTop = 0xFFCBE3CC.toInt(),
            switchThumbOnBottom = 0xFF8EB891.toInt(),
            switchTrackOff = 0xFF202821.toInt(),
            switchTrackOffRim = 0x33FFFFFF.toInt(),
            switchThumbOffTop = 0xFF727C74.toInt(),
            switchThumbOffBottom = 0xFF525A54.toInt(),
            chipIdleFill = 0xFF212A22.toInt(),
            chipIdleRim = 0x33A3C9A5.toInt(),
            chipIdleText = 0xFFC8D5C9.toInt(),
            chipActiveFill = 0xFF2E4733.toInt(),
            chipActiveRim = 0xB3A3C9A5.toInt(),
            chipActiveText = 0xFFE3F2E4.toInt(),
            cardActiveTop = 0xFF3A6142.toInt(),
            cardActiveBottom = 0xFF253F2B.toInt(),
            cardActiveRim = 0xFFA3C9A5.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFC8E3C9.toInt(),
            cardNormalActiveTop = 0xFF343832.toInt(),
            cardNormalActiveBottom = 0xFF212420.toInt(),
            cardNormalActiveRim = 0xFFDDD4C0.toInt(),
            cardNormalActiveText = 0xFFF5F3EC.toInt(),
            cardNormalActiveIcon = 0xFFF2E2C4.toInt(),
            cardIdleTop = 0xFF1F2720.toInt(),
            cardIdleBottom = 0xFF151B16.toInt(),
            cardIdleRim = 0x29A3C9A5.toInt(),
            cardIdleText = 0xFFB6C2B7.toInt(),
            cardIdleIcon = 0xFFC2CFC3.toInt(),
            textPrimary = 0xFFECF2EC.toInt(),
            textSecondary = 0xFFC0CCC1.toInt(),
            textMuted = 0xFF96A698.toInt(),
            textQuietAccent = 0xFFB7DAB9.toInt(),
            textCheck = 0xFFF5D19B.toInt(),
        )

        // Moonstone (月光石 · Pro Dark · persisted ID: MIDNIGHT)
        QuietieThemeMode.MIDNIGHT -> WidgetThemeSpec(
            isDark = true,
            shellQuietStart = 0xFF243347.toInt(),
            shellQuietMid = 0xFF192434.toInt(),
            shellQuietEnd = 0xFF101824.toInt(),
            shellNormalStart = 0xFF1F2B3B.toInt(),
            shellNormalEnd = 0xFF101824.toInt(),
            shellCheckStart = 0xFF29221A.toInt(),
            shellCheckEnd = 0xFF17130F.toInt(),
            quietRim = 0xFF6684A6.toInt(),
            quietRimBright = 0xFFDAECFF.toInt(),
            quietAura = 0xFFA9CAE9.toInt(),
            normalRim = 0x38DAECFF.toInt(),
            checkRim = 0x99EAB35C.toInt(),
            dialBezelTop = 0xFF6281A6.toInt(),
            dialBezelBottom = 0xFF1F2B3B.toInt(),
            dialWellFill = 0xFF16202E.toInt(),
            dialWellRim = 0x66DAECFF.toInt(),
            medallionQuietTop = 0xFFDAECFF.toInt(),
            medallionQuietBottom = 0xFFA9CAE9.toInt(),
            medallionQuietRim = 0x70FFFFFF.toInt(),
            medallionQuietIcon = 0xFF102039.toInt(),
            medallionSubtleTop = 0xFF3E5573.toInt(),
            medallionSubtleBottom = 0xFF25354A.toInt(),
            medallionNormalTop = 0xFF2C3B50.toInt(),
            medallionNormalBottom = 0xFF1A2433.toInt(),
            medallionCheckTop = 0xFF3E3120.toInt(),
            medallionCheckBottom = 0xFF261E14.toInt(),
            moonIcon = 0xFFDAECFF.toInt(),
            sunIcon = 0xFFF3DEBA.toInt(),
            checkIcon = 0xFFF0C06C.toInt(),
            switchTrackOn = 0xFF476385.toInt(),
            switchTrackOnRim = 0x99A9CAE9.toInt(),
            switchThumbOnTop = 0xFFE6F3FF.toInt(),
            switchThumbOnBottom = 0xFFA9CAE9.toInt(),
            switchTrackOff = 0xFF1E2A3A.toInt(),
            switchTrackOffRim = 0x36DAECFF.toInt(),
            switchThumbOffTop = 0xFF788CA6.toInt(),
            switchThumbOffBottom = 0xFF53657D.toInt(),
            chipIdleFill = 0xFF202D3E.toInt(),
            chipIdleRim = 0x40A9CAE9.toInt(),
            chipIdleText = 0xFFCBD9EB.toInt(),
            chipActiveFill = 0xFFA9CAE9.toInt(),
            chipActiveRim = 0xCCDAECFF.toInt(),
            chipActiveText = 0xFF102039.toInt(),
            cardActiveTop = 0xFF3B5270.toInt(),
            cardActiveBottom = 0xFF26384F.toInt(),
            cardActiveRim = 0xFFA9CAE9.toInt(),
            cardActiveText = 0xFFEAF2FA.toInt(),
            cardActiveIcon = 0xFFDAECFF.toInt(),
            cardNormalActiveTop = 0xFF2D3A4C.toInt(),
            cardNormalActiveBottom = 0xFF1E2736.toInt(),
            cardNormalActiveRim = 0xFFE0D6C4.toInt(),
            cardNormalActiveText = 0xFFF5F3EE.toInt(),
            cardNormalActiveIcon = 0xFFF3DEBA.toInt(),
            cardIdleTop = 0xFF1F2B3B.toInt(),
            cardIdleBottom = 0xFF151F2C.toInt(),
            cardIdleRim = 0x2BDAECFF.toInt(),
            cardIdleText = 0xFFB5C6DB.toInt(),
            cardIdleIcon = 0xFFC5D5E8.toInt(),
            textPrimary = 0xFFEAF2FA.toInt(),
            textSecondary = 0xFFBFD0E3.toInt(),
            textMuted = 0xFF93A8C2.toInt(),
            textQuietAccent = 0xFFDAECFF.toInt(),
            textCheck = 0xFFF5D49B.toInt(),
        )

        QuietieThemeMode.SAKURA_MILK -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFFFF7F9.toInt(),
            shellQuietMid = 0xFFFAE9EE.toInt(),
            shellQuietEnd = 0xFFF2CED9.toInt(),
            shellNormalStart = 0xFFFFFAFB.toInt(),
            shellNormalEnd = 0xFFF3DCE3.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFFE08FA6.toInt(),
            quietRimBright = 0xFFA8405D.toInt(),
            quietAura = 0xFFE08FA6.toInt(),
            normalRim = 0xFFE6C5CF.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFFF9FA.toInt(),
            dialBezelBottom = 0xFFDDAEB9.toInt(),
            dialWellFill = 0xFFF2C6D3.toInt(),
            dialWellRim = 0xFFD4879D.toInt(),
            medallionQuietTop = 0xFFC25877.toInt(),
            medallionQuietBottom = 0xFFA8405D.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFF7F9.toInt(),
            medallionSubtleTop = 0xFFFBE1E8.toInt(),
            medallionSubtleBottom = 0xFFF2CED9.toInt(),
            medallionNormalTop = 0xFFFFF6F8.toInt(),
            medallionNormalBottom = 0xFFF2E0E6.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFFA8405D.toInt(),
            sunIcon = 0xFFD98424.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFFC76682.toInt(),
            switchTrackOnRim = 0xFFA8405D.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFFAE9EE.toInt(),
            switchTrackOff = 0xFFEDD0D9.toInt(),
            switchTrackOffRim = 0xFFDABCC5.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFF9ECF0.toInt(),
            chipIdleFill = 0xFFF3DCE3.toInt(),
            chipIdleRim = 0xFFE0B4C2.toInt(),
            chipIdleText = 0xFF5F2F3F.toInt(),
            chipActiveFill = 0xFFA8405D.toInt(),
            chipActiveRim = 0xFFC96581.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFFC25877.toInt(),
            cardActiveBottom = 0xFFA8405D.toInt(),
            cardActiveRim = 0xFFE08FA6.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFFFE5EC.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFDF2E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF3B241C.toInt(),
            cardNormalActiveIcon = 0xFFD98424.toInt(),
            cardIdleTop = 0xFFFFF7F9.toInt(),
            cardIdleBottom = 0xFFF3DCE3.toInt(),
            cardIdleRim = 0xFFE6C5CF.toInt(),
            cardIdleText = 0xFF5A3D47.toInt(),
            cardIdleIcon = 0xFF6B4D57.toInt(),
            textPrimary = 0xFF2F1B22.toInt(),
            textSecondary = 0xFF593B45.toInt(),
            textMuted = 0xFF6B4D57.toInt(),
            textQuietAccent = 0xFF943450.toInt(),
            textCheck = 0xFF7D4A0A.toInt(),
        )

        QuietieThemeMode.LAVENDER_CLOUD -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF9F7FF.toInt(),
            shellQuietMid = 0xFFECE7FA.toInt(),
            shellQuietEnd = 0xFFD8CEF2.toInt(),
            shellNormalStart = 0xFFFCFAFF.toInt(),
            shellNormalEnd = 0xFFE1DAF5.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFF9F8AD9.toInt(),
            quietRimBright = 0xFF5A4499.toInt(),
            quietAura = 0xFF9F8AD9.toInt(),
            normalRim = 0xFFD4CAE8.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFFCFAFF.toInt(),
            dialBezelBottom = 0xFFBEB0DF.toInt(),
            dialWellFill = 0xFFD4C6F2.toInt(),
            dialWellRim = 0xFF9682CC.toInt(),
            medallionQuietTop = 0xFF735BB6.toInt(),
            medallionQuietBottom = 0xFF5A4499.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF9F7FF.toInt(),
            medallionSubtleTop = 0xFFE8E1F9.toInt(),
            medallionSubtleBottom = 0xFFD8CEF2.toInt(),
            medallionNormalTop = 0xFFF7F5FC.toInt(),
            medallionNormalBottom = 0xFFE1DAF5.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF5A4499.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF7B65B8.toInt(),
            switchTrackOnRim = 0xFF5A4499.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFECE7FA.toInt(),
            switchTrackOff = 0xFFDDD5F0.toInt(),
            switchTrackOffRim = 0xFFC5BBE0.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFF2EFFA.toInt(),
            chipIdleFill = 0xFFE1DAF5.toInt(),
            chipIdleRim = 0xFFC4B6E5.toInt(),
            chipIdleText = 0xFF423175.toInt(),
            chipActiveFill = 0xFF5A4499.toInt(),
            chipActiveRim = 0xFF7D67BA.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF735BB6.toInt(),
            cardActiveBottom = 0xFF5A4499.toInt(),
            cardActiveRim = 0xFF9F8AD9.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFECE6FF.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFBF2E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF2B221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFF9F7FF.toInt(),
            cardIdleBottom = 0xFFE1DAF5.toInt(),
            cardIdleRim = 0xFFD4CAE8.toInt(),
            cardIdleText = 0xFF463D5E.toInt(),
            cardIdleIcon = 0xFF584E73.toInt(),
            textPrimary = 0xFF201933.toInt(),
            textSecondary = 0xFF463D5E.toInt(),
            textMuted = 0xFF584E73.toInt(),
            textQuietAccent = 0xFF4F3B89.toInt(),
            textCheck = 0xFF7D4A0A.toInt(),
        )

        QuietieThemeMode.MINT_CREAM -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF3FBF8.toInt(),
            shellQuietMid = 0xFFDCF2EA.toInt(),
            shellQuietEnd = 0xFFBAE2D4.toInt(),
            shellNormalStart = 0xFFF7FEFC.toInt(),
            shellNormalEnd = 0xFFCCEAE0.toInt(),
            shellCheckStart = 0xFFFDF5E8.toInt(),
            shellCheckEnd = 0xFFF6E4C9.toInt(),
            quietRim = 0xFF66BFA9.toInt(),
            quietRimBright = 0xFF1E6B5C.toInt(),
            quietAura = 0xFF66BFA9.toInt(),
            normalRim = 0xFFBBDCD1.toInt(),
            checkRim = 0xFFD99A44.toInt(),
            dialBezelTop = 0xFFF7FEFC.toInt(),
            dialBezelBottom = 0xFF94C9B8.toInt(),
            dialWellFill = 0xFFAEE2D1.toInt(),
            dialWellRim = 0xFF58B09A.toInt(),
            medallionQuietTop = 0xFF2C8574.toInt(),
            medallionQuietBottom = 0xFF1E6B5C.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFF3FBF8.toInt(),
            medallionSubtleTop = 0xFFD5F0E6.toInt(),
            medallionSubtleBottom = 0xFFBAE2D4.toInt(),
            medallionNormalTop = 0xFFF3FBF8.toInt(),
            medallionNormalBottom = 0xFFCCEAE0.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEFCE96.toInt(),
            moonIcon = 0xFF1E6B5C.toInt(),
            sunIcon = 0xFFD68620.toInt(),
            checkIcon = 0xFFB86C14.toInt(),
            switchTrackOn = 0xFF399280.toInt(),
            switchTrackOnRim = 0xFF1E6B5C.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFDCF2EA.toInt(),
            switchTrackOff = 0xFFC5E6DA.toInt(),
            switchTrackOffRim = 0xFFA6CEC0.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFE8F7F2.toInt(),
            chipIdleFill = 0xFFCCEAE0.toInt(),
            chipIdleRim = 0xFF9FCFC0.toInt(),
            chipIdleText = 0xFF165246.toInt(),
            chipActiveFill = 0xFF1E6B5C.toInt(),
            chipActiveRim = 0xFF388E7D.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF2C8574.toInt(),
            cardActiveBottom = 0xFF1E6B5C.toInt(),
            cardActiveRim = 0xFF66BFA9.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDDF7EE.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFFBF3E8.toInt(),
            cardNormalActiveRim = 0xFFE09F4D.toInt(),
            cardNormalActiveText = 0xFF2B221A.toInt(),
            cardNormalActiveIcon = 0xFFD68620.toInt(),
            cardIdleTop = 0xFFF3FBF8.toInt(),
            cardIdleBottom = 0xFFCCEAE0.toInt(),
            cardIdleRim = 0xFFBBDCD1.toInt(),
            cardIdleText = 0xFF2A4A43.toInt(),
            cardIdleIcon = 0xFF3E6159.toInt(),
            textPrimary = 0xFF132924.toInt(),
            textSecondary = 0xFF2D4F47.toInt(),
            textMuted = 0xFF3E6159.toInt(),
            textQuietAccent = 0xFF185B4E.toInt(),
            textCheck = 0xFF7D4A0A.toInt(),
        )

        // Honey Linen (蜂蜜亚麻 · Free Light · persisted ID: PEACH_LATTE)
        QuietieThemeMode.PEACH_LATTE -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFFFF9E9.toInt(),
            shellQuietMid = 0xFFF7EAC7.toInt(),
            shellQuietEnd = 0xFFECDAAB.toInt(),
            shellNormalStart = 0xFFFFFCF2.toInt(),
            shellNormalEnd = 0xFFF4E7C3.toInt(),
            shellCheckStart = 0xFFFDF2DA.toInt(),
            shellCheckEnd = 0xFFF2D8A6.toInt(),
            quietRim = 0xFFC9A652.toInt(),
            quietRimBright = 0xFF9E7422.toInt(),
            quietAura = 0xFFE9C76A.toInt(),
            normalRim = 0xFFE1CFA1.toInt(),
            checkRim = 0xFFC48124.toInt(),
            dialBezelTop = 0xFFFFF6DC.toInt(),
            dialBezelBottom = 0xFFD9B65B.toInt(),
            dialWellFill = 0xFFE9C76A.toInt(),
            dialWellRim = 0xFFB3882B.toInt(),
            medallionQuietTop = 0xFF9A691E.toInt(),
            medallionQuietBottom = 0xFF775015.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFAF0.toInt(),
            medallionSubtleTop = 0xFFF6E6BC.toInt(),
            medallionSubtleBottom = 0xFFEAD18E.toInt(),
            medallionNormalTop = 0xFFFFF9E9.toInt(),
            medallionNormalBottom = 0xFFEFE0B7.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEDCA8E.toInt(),
            moonIcon = 0xFF704712.toInt(),
            sunIcon = 0xFFB97416.toInt(),
            checkIcon = 0xFF995B0E.toInt(),
            switchTrackOn = 0xFF9B7028.toInt(),
            switchTrackOnRim = 0xFF775015.toInt(),
            switchThumbOnTop = 0xFFFFFCF2.toInt(),
            switchThumbOnBottom = 0xFFF5E5B8.toInt(),
            switchTrackOff = 0xFFE4D3A6.toInt(),
            switchTrackOffRim = 0xFFCEB880.toInt(),
            switchThumbOffTop = 0xFFFFFCF5.toInt(),
            switchThumbOffBottom = 0xFFF5EAC9.toInt(),
            chipIdleFill = 0xFFEFE0B7.toInt(),
            chipIdleRim = 0xFFD4BC80.toInt(),
            chipIdleText = 0xFF523A14.toInt(),
            chipActiveFill = 0xFF775015.toInt(),
            chipActiveRim = 0xFF9E6E22.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF8C601B.toInt(),
            cardActiveBottom = 0xFF704712.toInt(),
            cardActiveRim = 0xFFD4B055.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFFBEBC4.toInt(),
            cardNormalActiveTop = 0xFFFFFCF2.toInt(),
            cardNormalActiveBottom = 0xFFF7E9C4.toInt(),
            cardNormalActiveRim = 0xFFC98B2B.toInt(),
            cardNormalActiveText = 0xFF392C19.toInt(),
            cardNormalActiveIcon = 0xFFB97416.toInt(),
            cardIdleTop = 0xFFFFFBF0.toInt(),
            cardIdleBottom = 0xFFF5E8C4.toInt(),
            cardIdleRim = 0xFFE1CFA1.toInt(),
            cardIdleText = 0xFF5C4729.toInt(),
            cardIdleIcon = 0xFF75572A.toInt(),
            textPrimary = 0xFF392C19.toInt(),
            textSecondary = 0xFF594528.toInt(),
            textMuted = 0xFF6B5330.toInt(),
            textQuietAccent = 0xFF664010.toInt(),
            textCheck = 0xFF784509.toInt(),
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
            medallionQuietTop = 0xFFD94E18.toInt(),
            medallionQuietBottom = 0xFFB83B08.toInt(),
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

        // Alpine Circuit (雪山蓝 · Free Light Tech · persisted ID: COBALT_MECHA)
        QuietieThemeMode.COBALT_MECHA -> WidgetThemeSpec(
            isDark = false,
            shellQuietStart = 0xFFF6FAFF.toInt(),
            shellQuietMid = 0xFFE1EDFF.toInt(),
            shellQuietEnd = 0xFFCFDCFC.toInt(),
            shellNormalStart = 0xFFF9FCFF.toInt(),
            shellNormalEnd = 0xFFE3EEFF.toInt(),
            shellCheckStart = 0xFFFBF3E4.toInt(),
            shellCheckEnd = 0xFFF2DFBE.toInt(),
            quietRim = 0xFF7CA7F2.toInt(),
            quietRimBright = 0xFF2563EB.toInt(),
            quietAura = 0xFF3B82F6.toInt(),
            normalRim = 0xFFBFD4F5.toInt(),
            checkRim = 0xFFD18E34.toInt(),
            dialBezelTop = 0xFFFFFFFF.toInt(),
            dialBezelBottom = 0xFF91B7F7.toInt(),
            dialWellFill = 0xFFACCAFF.toInt(),
            dialWellRim = 0xFF5388EB.toInt(),
            medallionQuietTop = 0xFF2563EB.toInt(),
            medallionQuietBottom = 0xFF1146BB.toInt(),
            medallionQuietRim = 0x80FFFFFF.toInt(),
            medallionQuietIcon = 0xFFFFFFFF.toInt(),
            medallionSubtleTop = 0xFFDCEAFF.toInt(),
            medallionSubtleBottom = 0xFFBED6FE.toInt(),
            medallionNormalTop = 0xFFF6FAFF.toInt(),
            medallionNormalBottom = 0xFFDCE8FC.toInt(),
            medallionCheckTop = 0xFFF9E4BF.toInt(),
            medallionCheckBottom = 0xFFEDCA8E.toInt(),
            moonIcon = 0xFF143783.toInt(),
            sunIcon = 0xFFD98718.toInt(),
            checkIcon = 0xFFA6610C.toInt(),
            switchTrackOn = 0xFF2563EB.toInt(),
            switchTrackOnRim = 0xFF1146BB.toInt(),
            switchThumbOnTop = 0xFFFFFFFF.toInt(),
            switchThumbOnBottom = 0xFFE1EDFF.toInt(),
            switchTrackOff = 0xFFCBDDF7.toInt(),
            switchTrackOffRim = 0xFFACC6EE.toInt(),
            switchThumbOffTop = 0xFFFFFFFF.toInt(),
            switchThumbOffBottom = 0xFFE8F1FF.toInt(),
            chipIdleFill = 0xFFD8E7FD.toInt(),
            chipIdleRim = 0xFFABC7F2.toInt(),
            chipIdleText = 0xFF163566.toInt(),
            chipActiveFill = 0xFF1146BB.toInt(),
            chipActiveRim = 0xFF3B73E8.toInt(),
            chipActiveText = 0xFFFFFFFF.toInt(),
            cardActiveTop = 0xFF1D56D1.toInt(),
            cardActiveBottom = 0xFF1146BB.toInt(),
            cardActiveRim = 0xFF7CA7F2.toInt(),
            cardActiveText = 0xFFFFFFFF.toInt(),
            cardActiveIcon = 0xFFDCEAFF.toInt(),
            cardNormalActiveTop = 0xFFFFFFFF.toInt(),
            cardNormalActiveBottom = 0xFFEFF4FC.toInt(),
            cardNormalActiveRim = 0xFFD99536.toInt(),
            cardNormalActiveText = 0xFF122849.toInt(),
            cardNormalActiveIcon = 0xFFD98718.toInt(),
            cardIdleTop = 0xFFF8FBFF.toInt(),
            cardIdleBottom = 0xFFE5EFFD.toInt(),
            cardIdleRim = 0xFFBFD4F5.toInt(),
            cardIdleText = 0xFF2D4870.toInt(),
            cardIdleIcon = 0xFF3E5E8F.toInt(),
            textPrimary = 0xFF122849.toInt(),
            textSecondary = 0xFF314C75.toInt(),
            textMuted = 0xFF47638C.toInt(),
            textQuietAccent = 0xFF1146BB.toInt(),
            textCheck = 0xFF8C530A.toInt(),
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
            medallionQuietTop = 0xFFE12D4E.toInt(),
            medallionQuietBottom = 0xFFC2183A.toInt(),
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
