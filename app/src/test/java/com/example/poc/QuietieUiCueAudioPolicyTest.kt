package com.example.poc

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.poc.platform.AudioHapticPocAdapter
import com.example.poc.platform.QuietieSoundSynthesizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuietieUiCueAudioPolicyTest {

    private lateinit var context: Context
    private lateinit var adapter: AudioHapticPocAdapter

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        adapter = AudioHapticPocAdapter(context)
    }

    @Test
    fun buttonSoundIsSilentWhenDndIsAlreadyOn() {
        val decision = adapter.resolveUiCueSoundDecision(
            isDndActive = true,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 80,
            mediaVolumePercent = 80,
        )
        assertFalse(decision.shouldPlay)
    }

    @Test
    fun buttonSoundIsSilentWhenSystemIsSilentOrVibrateEvenIfDndIsOff() {
        val silent = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Silent",
            notificationVolumePercent = 80,
            mediaVolumePercent = 80,
        )
        assertFalse(silent.shouldPlay)

        val vibrate = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Vibrate",
            notificationVolumePercent = 80,
            mediaVolumePercent = 80,
        )
        assertFalse(vibrate.shouldPlay)
    }

    @Test
    fun buttonSoundIsSilentWhenNotificationVolumeIsZero() {
        val decision = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 0,
            mediaVolumePercent = 70,
        )
        assertFalse(decision.shouldPlay)
    }

    @Test
    fun buttonSoundPlaysViaMediaUsageWithMatchedGainWhenDndOffAndMediaActive() {
        val decision = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 50,
            mediaVolumePercent = 100,
        )
        assertTrue(decision.shouldPlay)
        assertTrue(decision.useMediaUsage)
        assertEquals(0.5f, decision.gain, 0.001f)

        val clampedHigh = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 80,
            mediaVolumePercent = 40,
        )
        assertTrue(clampedHigh.shouldPlay)
        assertTrue(clampedHigh.useMediaUsage)
        assertEquals(1.0f, clampedHigh.gain, 0.001f)

        val clampedLow = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 10,
            mediaVolumePercent = 100,
        )
        assertTrue(clampedLow.shouldPlay)
        assertTrue(clampedLow.useMediaUsage)
        assertEquals(0.25f, clampedLow.gain, 0.001f)
    }

    @Test
    fun buttonSoundFallsBackToNotificationUsageWhenMediaVolumeIsZero() {
        val decision = adapter.resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = "Normal",
            notificationVolumePercent = 65,
            mediaVolumePercent = 0,
        )
        assertTrue(decision.shouldPlay)
        assertFalse(decision.useMediaUsage)
        assertEquals(1.0f, decision.gain, 0.001f)
    }

    @Test
    fun synthesizedUiCueHasSilentLeadInAndTailPadding() {
        val spec = QuietieSoundSynthesizer.uiSwitchToQuietSpec
        val raw = QuietieSoundSynthesizer.synthesizePcm16(spec)
        val padded = QuietieSoundSynthesizer.synthesizeUiCuePcm16(spec)
        val expectedLead = (0.020 * QuietieSoundSynthesizer.SAMPLE_RATE).toInt()
        val expectedTail = (0.024 * QuietieSoundSynthesizer.SAMPLE_RATE).toInt()

        assertEquals(raw.size + expectedLead + expectedTail, padded.size)
        for (i in 0 until expectedLead) {
            assertEquals("Expected silent lead-in sample $i", 0, padded[i].toInt())
        }
        for (i in (padded.size - expectedTail) until padded.size) {
            assertEquals("Expected silent tail sample $i", 0, padded[i].toInt())
        }
    }
}
