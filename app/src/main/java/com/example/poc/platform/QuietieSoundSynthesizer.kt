package com.example.poc.platform

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

enum class QuietieAudioFamily(val label: String) {
    NATURE("Nature"),
    MINIMAL("Minimal"),
    WARM("Warm"),
    DISTINCTIVE("Distinctive"),
}

data class SynthesizedAudioSpec(
    val name: String,
    val family: QuietieAudioFamily,
    val description: String,
    val isRingtone: Boolean,
    val isFreeTier: Boolean,
    val durationSec: Double,
    val notesHz: List<Double>,
    val noteStepSec: Double,
    val decayRate: Double,
    val harmonicRatio: Double = 0.22,
)

/**
 * 100% original pure-Kotlin DSP audio synthesizer for Quietie's
 * 12 calm notification tones and 8 melodic ringtones.
 *
 * Design & provenance guarantees:
 * - Synthesized mathematically from scratch (no copied Apple/OEM/system audio).
 * - Normalized peak amplitude <= 0.65 (zero digital clipping).
 * - Gentle attack (12ms+) and exponential release tail for calm acoustic feel.
 * - Seamlessly zero-crossed endpoints for click-free playback & ringtone loops.
 */
object QuietieSoundSynthesizer {

    const val SAMPLE_RATE = 44_100
    const val UI_CUE_SAMPLE_RATE = 48_000
    private const val MAX_PEAK_AMPLITUDE = 0.62

    val notificationTones: List<SynthesizedAudioSpec> = listOf(
        // 4 Free-tier tones
        SynthesizedAudioSpec("Dew", QuietieAudioFamily.NATURE, "Soft single droplet", false, true, 0.55, listOf(659.25, 987.77), 0.11, 7.2, 0.18),
        SynthesizedAudioSpec("Bamboo", QuietieAudioFamily.NATURE, "Warm hollow wood chime", false, true, 0.60, listOf(523.25, 659.25), 0.14, 6.8, 0.25),
        SynthesizedAudioSpec("Pearl", QuietieAudioFamily.MINIMAL, "Smooth crystalline ping", false, true, 0.50, listOf(783.99), 0.15, 7.5, 0.14),
        SynthesizedAudioSpec("Amber", QuietieAudioFamily.WARM, "Gentle low bell", false, true, 0.72, listOf(440.0, 554.37), 0.16, 5.8, 0.26),
        // 8 Pro-tier tones
        SynthesizedAudioSpec("Rain", QuietieAudioFamily.NATURE, "Three soft rain drops", false, false, 0.78, listOf(587.33, 739.99, 880.0), 0.14, 7.0, 0.16),
        SynthesizedAudioSpec("Breeze", QuietieAudioFamily.NATURE, "Airy rising harmonic", false, false, 0.85, listOf(493.88, 659.25, 783.99), 0.18, 5.2, 0.20),
        SynthesizedAudioSpec("Echo", QuietieAudioFamily.MINIMAL, "Distant twin pulse", false, false, 0.80, listOf(698.46, 698.46), 0.24, 6.4, 0.15),
        SynthesizedAudioSpec("Glass", QuietieAudioFamily.MINIMAL, "Clear glass harmonic", false, false, 0.65, listOf(880.0, 1174.66), 0.13, 6.5, 0.12),
        SynthesizedAudioSpec("Drop", QuietieAudioFamily.MINIMAL, "Clean water-drop cadence", false, false, 0.45, listOf(740.0, 1046.5), 0.09, 8.8, 0.10),
        SynthesizedAudioSpec("Glow", QuietieAudioFamily.WARM, "Soft fifth chord bloom", false, false, 0.90, listOf(392.0, 587.33), 0.12, 4.8, 0.28),
        SynthesizedAudioSpec("Bloom", QuietieAudioFamily.WARM, "Gentle major triad", false, false, 0.95, listOf(523.25, 659.25, 783.99), 0.15, 4.9, 0.24),
        SynthesizedAudioSpec("Signal", QuietieAudioFamily.DISTINCTIVE, "Crisp distinct two-tone", false, false, 0.68, listOf(622.25, 932.33), 0.16, 6.2, 0.22),
    )

    val ringtones: List<SynthesizedAudioSpec> = listOf(
        // 3 Free-tier ringtones
        SynthesizedAudioSpec("Sunrise", QuietieAudioFamily.WARM, "Warm ascending pentatonic", true, true, 3.2, listOf(392.0, 440.0, 523.25, 587.33, 659.25, 523.25), 0.42, 3.1, 0.24),
        SynthesizedAudioSpec("Dawn", QuietieAudioFamily.NATURE, "Calm morning arpeggio", true, true, 3.2, listOf(329.63, 392.0, 493.88, 587.33, 493.88, 392.0), 0.44, 3.0, 0.20),
        SynthesizedAudioSpec("Orbit", QuietieAudioFamily.DISTINCTIVE, "Steady gentle orbital pulse", true, true, 3.0, listOf(440.0, 554.37, 659.25, 554.37, 440.0), 0.48, 3.4, 0.18),
        // 5 Pro-tier ringtones
        SynthesizedAudioSpec("Meadow", QuietieAudioFamily.NATURE, "Pastoral open chime loop", true, false, 3.4, listOf(349.23, 440.0, 523.25, 659.25, 523.25, 440.0), 0.45, 2.9, 0.22),
        SynthesizedAudioSpec("Horizon", QuietieAudioFamily.WARM, "Expansive tranquil chords", true, false, 3.6, listOf(293.66, 369.99, 440.0, 587.33, 440.0, 369.99), 0.48, 2.6, 0.26),
        SynthesizedAudioSpec("Pulse", QuietieAudioFamily.DISTINCTIVE, "Clear rhythmic beacon", true, false, 3.0, listOf(523.25, 659.25, 523.25, 783.99, 659.25), 0.45, 3.8, 0.20),
        SynthesizedAudioSpec("Beacon", QuietieAudioFamily.DISTINCTIVE, "Focused calm call motif", true, false, 3.2, listOf(493.88, 659.25, 739.99, 659.25, 493.88), 0.48, 3.3, 0.22),
        SynthesizedAudioSpec("Mist", QuietieAudioFamily.MINIMAL, "Airy minimal bell cycle", true, false, 3.4, listOf(587.33, 659.25, 880.0, 659.25, 587.33), 0.50, 3.0, 0.14),
    )

    val uiSwitchToNormalSpec = SynthesizedAudioSpec(
        name = "UI Normal Chime",
        family = QuietieAudioFamily.WARM,
        description = "Warm ascending sunlit chime",
        isRingtone = false,
        isFreeTier = true,
        durationSec = 0.65,
        notesHz = listOf(523.25, 659.25, 783.99, 1046.50),
        noteStepSec = 0.065,
        decayRate = 5.6,
        harmonicRatio = 0.18,
    )

    val uiSwitchToQuietSpec = SynthesizedAudioSpec(
        name = "UI Quiet Chime",
        family = QuietieAudioFamily.NATURE,
        description = "Serene settling botanical chord",
        isRingtone = false,
        isFreeTier = true,
        durationSec = 0.85,
        notesHz = listOf(659.25, 523.25, 392.00),
        noteStepSec = 0.09,
        decayRate = 4.2,
        harmonicRatio = 0.22,
    )

    val uiSoftTickSpec = SynthesizedAudioSpec(
        name = "UI Ceramic Tick",
        family = QuietieAudioFamily.MINIMAL,
        description = "Subtle porcelain tap click",
        isRingtone = false,
        isFreeTier = true,
        durationSec = 0.09,
        notesHz = listOf(880.0),
        noteStepSec = 0.0,
        decayRate = 36.0,
        harmonicRatio = 0.08,
    )

    fun findSpec(name: String, isRingtone: Boolean): SynthesizedAudioSpec? {
        val pool = if (isRingtone) ringtones else notificationTones
        pool.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        if (isRingtone) {
            val alias = when (name.trim().lowercase()) {
                "breeze loop", "dew" -> "Dawn"
                "pearl chime" -> "Mist"
                "amber horizon", "amber" -> "Horizon"
                "bloom", "rain canopy" -> "Meadow"
                else -> null
            }
            if (alias != null) {
                return ringtones.firstOrNull { it.name.equals(alias, ignoreCase = true) }
            }
        }
        return null
    }

    /**
     * Generates 16-bit mono PCM samples for [spec] with gentle attack/release and zero clipping.
     */
    fun synthesizePcm16(spec: SynthesizedAudioSpec): ShortArray {
        val totalSamples = (spec.durationSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1024)
        val buffer = DoubleArray(totalSamples)
        val attackSec = 0.014

        spec.notesHz.forEachIndexed { idx, freq ->
            val startSample = (idx * spec.noteStepSec * SAMPLE_RATE).roundToInt()
            if (startSample >= totalSamples) return@forEachIndexed
            val remaining = totalSamples - startSample
            for (i in 0 until remaining) {
                val t = i.toDouble() / SAMPLE_RATE
                val attackEnv = if (t < attackSec) (t / attackSec) else 1.0
                val decayEnv = exp(-spec.decayRate * t)
                val env = attackEnv * decayEnv
                if (env < 0.0005 && t > attackSec) break

                val fundamental = sin(2.0 * PI * freq * t)
                val overtone2 = sin(2.0 * PI * (freq * 2.0) * t) * spec.harmonicRatio
                val overtone3 = sin(2.0 * PI * (freq * 3.0) * t) * (spec.harmonicRatio * 0.35)
                buffer[startSample + i] += (fundamental + overtone2 + overtone3) * env
            }
        }

        // Smooth master fade-in (10ms) and fade-out (30ms) to guarantee zero clicks
        val fadeInSamples = (0.010 * SAMPLE_RATE).roundToInt().coerceAtMost(totalSamples / 4)
        val fadeOutSamples = (0.030 * SAMPLE_RATE).roundToInt().coerceAtMost(totalSamples / 4)
        for (i in 0 until fadeInSamples) {
            buffer[i] *= i.toDouble() / fadeInSamples
        }
        for (i in 0 until fadeOutSamples) {
            val idx = totalSamples - 1 - i
            buffer[idx] *= i.toDouble() / fadeOutSamples
        }

        // Peak-normalize to MAX_PEAK_AMPLITUDE to guarantee zero clipping
        var maxAbs = 0.0
        for (v in buffer) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val gain = if (maxAbs > 1e-6) (MAX_PEAK_AMPLITUDE / maxAbs) else 0.0

        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val scaled = (buffer[i] * gain * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = scaled.toShort()
        }
        return pcm
    }

    /**
     * Synthesizes a silky-smooth UI cue at Android's native 48 kHz mixer rate:
     * - Raised-cosine attack (18ms) eliminates linear-ramp onset edges.
     * - Raised-cosine tail fade-out (45ms) guarantees zero end pop.
     * - Brief silent lead-in (28ms) and tail (32ms) wake idle speaker paths cleanly
     *   without perceptible tap latency.
     * - Gentle peak normalization (0.55) keeps taps warm and unhurried.
     */
    fun synthesizeUiCuePcm16(spec: SynthesizedAudioSpec): ShortArray {
        val sr = UI_CUE_SAMPLE_RATE
        val coreSamples = (spec.durationSec * sr).roundToInt().coerceAtLeast(1024)
        val buffer = DoubleArray(coreSamples)
        val attackSec = if (spec.durationSec < 0.2) 0.008 else 0.018

        spec.notesHz.forEachIndexed { idx, freq ->
            val startSample = (idx * spec.noteStepSec * sr).roundToInt()
            if (startSample >= coreSamples) return@forEachIndexed
            val remaining = coreSamples - startSample
            for (i in 0 until remaining) {
                val t = i.toDouble() / sr
                val attackEnv = if (t < attackSec) {
                    0.5 * (1.0 - cos(PI * t / attackSec))
                } else {
                    1.0
                }
                val decayEnv = exp(-spec.decayRate * t)
                val env = attackEnv * decayEnv
                if (env < 0.0004 && t > attackSec) break

                val fundamental = sin(2.0 * PI * freq * t)
                val overtone2 = sin(2.0 * PI * (freq * 2.0) * t) * spec.harmonicRatio
                val overtone3 = sin(2.0 * PI * (freq * 3.0) * t) * (spec.harmonicRatio * 0.30)
                buffer[startSample + i] += (fundamental + overtone2 + overtone3) * env
            }
        }

        val fadeInSamples = (0.008 * sr).roundToInt().coerceAtMost(coreSamples / 4)
        val fadeOutSamples = (0.045 * sr).roundToInt().coerceAtMost(coreSamples / 3)
        for (i in 0 until fadeInSamples) {
            val w = 0.5 * (1.0 - cos(PI * i.toDouble() / fadeInSamples))
            buffer[i] *= w
        }
        for (i in 0 until fadeOutSamples) {
            val idx = coreSamples - 1 - i
            val w = 0.5 * (1.0 - cos(PI * i.toDouble() / fadeOutSamples))
            buffer[idx] *= w
        }

        var maxAbs = 0.0
        for (v in buffer) {
            val a = kotlin.math.abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val targetPeak = 0.55
        val gain = if (maxAbs > 1e-6) (targetPeak / maxAbs) else 0.0

        val leadInSamples = (0.028 * sr).roundToInt()
        val tailSamples = (0.032 * sr).roundToInt()
        val padded = ShortArray(leadInSamples + coreSamples + tailSamples)
        for (i in 0 until coreSamples) {
            val scaled = (buffer[i] * gain * Short.MAX_VALUE).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            padded[leadInSamples + i] = scaled.toShort()
        }
        return padded
    }

    /**
     * Generates a complete 16-bit mono PCM WAV byte array optimized for real-world Android 15
     * background notification alerts:
     * - 180ms silent lead-in wakes idle phone speaker amplifiers / audio DSPs cleanly.
     * - Clean 0.90 peak normalization (zero clipping) so chimes are clearly audible on a desk.
     * - Short tones (< 0.8s, e.g., "Dew") repeat once after a 140ms breath so they are unmistakable.
     */
    fun synthesizeAlertWavBytes(spec: SynthesizedAudioSpec): ByteArray {
        val basePcm = synthesizePcm16(spec)
        // Scale up safely from preview peak (0.62) to crisp alert peak (~0.90) without clipping
        val boost = 0.90 / MAX_PEAK_AMPLITUDE
        val boosted = ShortArray(basePcm.size) { i ->
            (basePcm[i] * boost).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }

        val leadInSamples = (0.180 * SAMPLE_RATE).roundToInt()
        val gapSamples = (0.140 * SAMPLE_RATE).roundToInt()
        val tailSamples = (0.080 * SAMPLE_RATE).roundToInt()
        val repeatOnce = !spec.isRingtone && spec.durationSec < 0.80

        val totalSamples = if (repeatOnce) {
            leadInSamples + boosted.size + gapSamples + boosted.size + tailSamples
        } else {
            leadInSamples + boosted.size + tailSamples
        }
        val combined = ShortArray(totalSamples)
        System.arraycopy(boosted, 0, combined, leadInSamples, boosted.size)
        if (repeatOnce) {
            System.arraycopy(boosted, 0, combined, leadInSamples + boosted.size + gapSamples, boosted.size)
        }
        return encodePcm16ToWav(combined, SAMPLE_RATE)
    }

    fun encodePcm16ToWav(pcm: ShortArray, sampleRate: Int): ByteArray {
        val dataBytes = pcm.size * 2
        val totalFileBytes = 44 + dataBytes
        val out = ByteArray(totalFileBytes)
        fun writeAscii(offset: Int, text: String) {
            for (i in text.indices) out[offset + i] = text[i].code.toByte()
        }
        fun writeIntLE(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            out[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            out[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }
        fun writeShortLE(offset: Int, value: Int) {
            out[offset] = (value and 0xFF).toByte()
            out[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        writeAscii(0, "RIFF")
        writeIntLE(4, 36 + dataBytes)
        writeAscii(8, "WAVE")
        writeAscii(12, "fmt ")
        writeIntLE(16, 16) // PCM chunk size
        writeShortLE(20, 1) // PCM format
        writeShortLE(22, 1) // Mono
        writeIntLE(24, sampleRate)
        writeIntLE(28, sampleRate * 2) // Byte rate
        writeShortLE(32, 2) // Block align
        writeShortLE(34, 16) // Bits per sample
        writeAscii(36, "data")
        writeIntLE(40, dataBytes)

        var pos = 44
        for (sample in pcm) {
            val s = sample.toInt()
            out[pos] = (s and 0xFF).toByte()
            out[pos + 1] = ((s ushr 8) and 0xFF).toByte()
            pos += 2
        }
        return out
    }
}
