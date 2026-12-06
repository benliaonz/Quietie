package com.example.poc

import com.example.poc.domain.EntitlementStatus
import com.example.poc.domain.ProfileCrudValidator
import com.example.poc.domain.ProfileValidationResult
import com.example.poc.domain.QuietieEntitlementEngine
import com.example.poc.platform.QuietieSoundSynthesizer
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietieStageCEngineTest {

    @Test
    fun entitlementTrialLifecycleShowsGentleReminderDay11To13AndExpiresSafely() {
        val start = 1_000_000L
        val day5 = start + 5L * QuietieEntitlementEngine.MILLIS_PER_DAY
        val day11 = start + 11L * QuietieEntitlementEngine.MILLIS_PER_DAY
        val day15 = start + 15L * QuietieEntitlementEngine.MILLIS_PER_DAY

        // Day 5: active, no reminder yet
        val evalDay5 = QuietieEntitlementEngine.evaluate(
            storedStatus = EntitlementStatus.TRIAL_ACTIVE,
            trialStartedAtMillis = start,
            reminderDismissed = false,
            nowMillis = day5,
            activeAppsCount = 5,
            activePeopleCount = 4,
        )
        assertEquals(EntitlementStatus.TRIAL_ACTIVE, evalDay5.status)
        assertTrue(evalDay5.hasProAccess)
        assertFalse(evalDay5.showGentleExpiryReminder)
        assertFalse(evalDay5.requiresFreeCapSelection)

        // Day 11: active, gentle reminder shown once
        val evalDay11 = QuietieEntitlementEngine.evaluate(
            storedStatus = EntitlementStatus.TRIAL_ACTIVE,
            trialStartedAtMillis = start,
            reminderDismissed = false,
            nowMillis = day11,
            activeAppsCount = 5,
            activePeopleCount = 4,
        )
        assertTrue(evalDay11.hasProAccess)
        assertTrue(evalDay11.showGentleExpiryReminder)

        // Day 11 dismissed: reminder suppressed
        val evalDay11Dismissed = QuietieEntitlementEngine.evaluate(
            storedStatus = EntitlementStatus.TRIAL_ACTIVE,
            trialStartedAtMillis = start,
            reminderDismissed = true,
            nowMillis = day11,
            activeAppsCount = 5,
            activePeopleCount = 4,
        )
        assertFalse(evalDay11Dismissed.showGentleExpiryReminder)

        // Day 15: expired; prompts safe 3+3 selection because user has 5 apps & 4 people
        val evalDay15 = QuietieEntitlementEngine.evaluate(
            storedStatus = EntitlementStatus.TRIAL_ACTIVE,
            trialStartedAtMillis = start,
            reminderDismissed = false,
            nowMillis = day15,
            activeAppsCount = 5,
            activePeopleCount = 4,
        )
        assertEquals(EntitlementStatus.TRIAL_EXPIRED, evalDay15.status)
        assertFalse(evalDay15.hasProAccess)
        assertTrue(evalDay15.requiresFreeCapSelection)

        // Pro owned overrides trial expiry cleanly
        val evalPro = QuietieEntitlementEngine.evaluate(
            storedStatus = EntitlementStatus.PRO_OWNED,
            trialStartedAtMillis = start,
            reminderDismissed = false,
            nowMillis = day15,
            activeAppsCount = 12,
            activePeopleCount = 8,
        )
        assertEquals(EntitlementStatus.PRO_OWNED, evalPro.status)
        assertTrue(evalPro.hasProAccess)
        assertFalse(evalPro.requiresFreeCapSelection)
    }

    @Test
    fun profileCrudValidatorRejectsEmptyDuplicatesAndProtectsBuiltInProfiles() {
        val existing = listOf("Normal", "Quiet", "Meeting")

        assertTrue(ProfileCrudValidator.validateNewName("   ", existing) is ProfileValidationResult.Rejected)
        assertTrue(ProfileCrudValidator.validateNewName("quiet", existing) is ProfileValidationResult.Rejected)
        assertTrue(ProfileCrudValidator.validateNewName("Meeting", existing) is ProfileValidationResult.Rejected)

        val valid = ProfileCrudValidator.validateNewName("  Reading  ", existing)
        assertTrue(valid is ProfileValidationResult.Valid)
        assertEquals("Reading", (valid as ProfileValidationResult.Valid).normalizedName)

        assertFalse(ProfileCrudValidator.canDeleteProfile("normal", isBuiltIn = true))
        assertFalse(ProfileCrudValidator.canDeleteProfile("quiet", isBuiltIn = true))
        assertTrue(ProfileCrudValidator.canDeleteProfile("custom_123", isBuiltIn = false))
    }

    @Test
    fun originalSoundSynthesizerGenerates12TonesAnd8RingtonesWithoutClipping() {
        assertEquals(12, QuietieSoundSynthesizer.notificationTones.size)
        assertEquals(8, QuietieSoundSynthesizer.ringtones.size)
        assertEquals(4, QuietieSoundSynthesizer.notificationTones.count { it.isFreeTier })
        assertEquals(3, QuietieSoundSynthesizer.ringtones.count { it.isFreeTier })

        // Verify unique names across libraries
        assertEquals(12, QuietieSoundSynthesizer.notificationTones.map { it.name.lowercase() }.toSet().size)
        assertEquals(8, QuietieSoundSynthesizer.ringtones.map { it.name.lowercase() }.toSet().size)

        // Verify generated PCM waveforms are non-silent, normalized (< 70% full scale), and start/end cleanly at 0
        (QuietieSoundSynthesizer.notificationTones + QuietieSoundSynthesizer.ringtones).forEach { spec ->
            assertNotNull(QuietieSoundSynthesizer.findSpec(spec.name, spec.isRingtone))
            val pcm = QuietieSoundSynthesizer.synthesizePcm16(spec)
            assertTrue("Waveform for ${spec.name} should not be empty", pcm.size >= 1024)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Waveform for ${spec.name} must be audible", peak > 5_000)
            assertTrue("Waveform for ${spec.name} must not clip", peak <= 22_000)
            assertEquals("Zero-start click guard failed for ${spec.name}", 0, pcm.first().toInt())
            assertTrue("Zero-end tail guard failed for ${spec.name}", abs(pcm.last().toInt()) <= 20)
        }
    }
}
