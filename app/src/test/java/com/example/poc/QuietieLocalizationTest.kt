package com.example.poc

import com.example.poc.domain.CapabilityStatus
import com.example.poc.domain.PocCapabilityItem
import com.example.poc.domain.VerificationSource
import com.example.poc.permission.DeviceCompatibilityAdvisor
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FeatureReadiness
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.PermissionState
import com.example.poc.permission.PermissionVerificationGate
import com.example.poc.permission.PermissionVerificationInputs
import com.example.stagea.QuietieLanguage
import com.example.stagea.QuietieLocalization
import com.example.stagea.QuietiePreviewFixtures
import com.example.stagea.stringsFor
import com.example.stagea.tr
import com.example.ui.theme.QuietieThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietieLocalizationTest {

    private fun containsCjk(text: String): Boolean =
        text.any { ch -> Character.UnicodeScript.of(ch.code) == Character.UnicodeScript.HAN }

    @Test
    fun allBuiltInProfilesDurationsAndThemesTranslateToChinese() {
        for (lang in listOf(QuietieLanguage.ZH_CN, QuietieLanguage.ZH_TW)) {
            assertTrue(containsCjk(QuietieLocalization.profileName("normal", "Normal", lang)))
            assertTrue(containsCjk(QuietieLocalization.profileName("quiet", "Quiet", lang)))
            assertTrue(containsCjk(QuietieLocalization.profileSubtitle("normal", "Phone defaults", lang)))
            assertTrue(containsCjk(QuietieLocalization.profileSubtitle("quiet", "Keep what matters", lang)))

            val durations = listOf("15 minutes", "30 minutes", "1 hour", "2 hours", "Until turned off")
            durations.forEach { d ->
                val localized = QuietieLocalization.durationLabel(d, lang)
                assertTrue("Expected Chinese duration for $d, got $localized", containsCjk(localized))
            }

            QuietieThemeMode.entries.forEach { theme ->
                val localized = QuietieLocalization.themeName(theme, lang)
                assertTrue("Expected Chinese theme name for $theme, got $localized", containsCjk(localized))
            }
        }
    }

    @Test
    fun allTonesRingtonesAndHapticsTranslateWhilePreservingEnglish() {
        val tones = QuietiePreviewFixtures.notificationTones
        val ringtones = QuietiePreviewFixtures.ringtones
        val haptics = QuietiePreviewFixtures.haptics

        assertEquals("Dew", QuietieLocalization.soundName("Dew", QuietieLanguage.EN))
        assertEquals("Double Tap", QuietieLocalization.hapticName("Double Tap", QuietieLanguage.EN))

        for (lang in listOf(QuietieLanguage.ZH_CN, QuietieLanguage.ZH_TW)) {
            assertTrue(containsCjk(QuietieLocalization.soundName("System Default", lang)))
            tones.forEach { (name, description) ->
                val loc = QuietieLocalization.soundName(name, lang)
                assertTrue("Expected Chinese tone for $name, got $loc", containsCjk(loc))
                val desc = QuietieLocalization.soundDescription(name, isRingtone = false, fallbackEn = description, lang = lang)
                assertTrue("Expected Chinese desc for $name, got $desc", containsCjk(desc))
            }
            ringtones.forEach { (name, description) ->
                val loc = QuietieLocalization.soundName(name, lang)
                assertTrue("Expected Chinese ringtone for $name, got $loc", containsCjk(loc))
                val desc = QuietieLocalization.soundDescription(name, isRingtone = true, fallbackEn = description, lang = lang)
                assertTrue("Expected Chinese desc for $name, got $desc", containsCjk(desc))
            }
            haptics.forEach { (name, description) ->
                val loc = QuietieLocalization.hapticName(name, lang)
                assertTrue("Expected Chinese haptic for $name, got $loc", containsCjk(loc))
                val desc = QuietieLocalization.hapticDescription(name, fallbackEn = description, lang = lang)
                assertTrue("Expected Chinese haptic desc for $name, got $desc", containsCjk(desc))
            }
        }
    }

    @Test
    fun allPermissionStatesReadinessAndOemGuidesTranslateToChinese() {
        val report = PermissionVerificationGate.evaluate(
            PermissionVerificationInputs(
                dndGranted = false,
                dndPreviouslyGranted = false,
                dndRuleExists = false,
                dndRuleUserDisabled = false,
                dndFunctionalVerified = false,
                dndFunctionalFailed = false,
                listenerGranted = false,
                listenerConnected = false,
                callScreeningRoleHeld = false,
                usageAccessGranted = false,
            ),
        )

        for (lang in listOf(QuietieLanguage.ZH_CN, QuietieLanguage.ZH_TW)) {
            PermissionState.entries.forEach { state ->
                assertTrue(
                    "Expected Chinese label for $state",
                    containsCjk(QuietieLocalization.permissionState(state, lang)),
                )
            }
            FeatureReadiness.entries.forEach { r ->
                assertTrue(
                    "Expected Chinese readiness for $r",
                    containsCjk(QuietieLocalization.featureReadiness(r, lang)),
                )
            }
            DeviceOemFamily.entries.forEach { oem ->
                val guide = QuietieLocalization.oemGuidance(
                    permission = ManagedPermission.DND_CORE,
                    base = DeviceCompatibilityAdvisor.guidanceFor(ManagedPermission.DND_CORE, oem),
                    showBackgroundTip = true,
                    lang = lang,
                )
                assertTrue(containsCjk(guide.headline))
                assertTrue(guide.steps.all { step -> containsCjk(step) })
            }
            val dndCopy = QuietieLocalization.permissionRecord(report.record(ManagedPermission.DND_CORE), lang)
            assertTrue(containsCjk(dndCopy.summary))
            assertTrue(containsCjk(dndCopy.levelADetail))
            assertTrue(containsCjk(dndCopy.levelBDetail))
            assertTrue(containsCjk(dndCopy.levelCDetail))
        }
    }

    @Test
    fun stringsForChineseDoNotLeakEnglishSloganOrStageLabels() {
        for (lang in listOf(QuietieLanguage.ZH_CN, QuietieLanguage.ZH_TW)) {
            val s = stringsFor(lang)
            assertTrue(containsCjk(s.slogan))
            assertTrue(containsCjk(s.stateNormal))
            assertTrue(containsCjk(s.stateQuiet))
            assertFalse(s.confirmingDndSubtitle.contains("Stage B"))
            assertNotEquals("Normal", s.stateNormal)
            assertNotEquals("Quiet", s.stateQuiet)
        }
    }

    @Test
    fun runtimeStatusNotesAndCapabilitiesLocalizeCleanly() {
        val cap = PocCapabilityItem(
            id = "poc_dnd_zen_rule",
            title = "System DND / AutomaticZenRule",
            summary = "Granted",
            status = CapabilityStatus.SUPPORTED,
            verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
            fallbackProposal = "Guide user to DND settings",
            actionLabel = "Granted",
        )
        val (titleCn, summaryCn) = QuietieLocalization.capabilityItem(cap, QuietieLanguage.ZH_CN)
        assertTrue(containsCjk(titleCn))
        assertTrue(containsCjk(summaryCn))

        assertTrue(containsCjk(QuietieLocalization.statusNote("Ready · Local only", QuietieLanguage.ZH_CN)))
        assertTrue(containsCjk(QuietieLocalization.activityTime("22:30:10 · AUDIO", QuietieLanguage.ZH_CN)))
        assertTrue(containsCjk(QuietieLocalization.activitySummary("Home Switch: Blocked false Quiet activation", QuietieLanguage.ZH_CN)))
        assertEquals("简体", QuietieLanguage.ZH_CN.tr("EN", "简体", "繁體"))
        assertEquals("繁體", QuietieLanguage.ZH_TW.tr("EN", "简体", "繁體"))
    }

    @Test
    fun systemLocaleMapsToInitialOnboardingLanguage() {
        assertEquals("ZH_CN", com.example.poc.data.defaultLanguageCodeForSystemLocale(java.util.Locale.SIMPLIFIED_CHINESE))
        assertEquals("ZH_TW", com.example.poc.data.defaultLanguageCodeForSystemLocale(java.util.Locale.TRADITIONAL_CHINESE))
        assertEquals("ZH_TW", com.example.poc.data.defaultLanguageCodeForSystemLocale(java.util.Locale("zh", "HK")))
        assertEquals("EN", com.example.poc.data.defaultLanguageCodeForSystemLocale(java.util.Locale.US))
    }
}
