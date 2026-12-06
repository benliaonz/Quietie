package com.example.poc.platform

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import com.example.poc.domain.HapticPatternSpec

data class AudioHapticHardwareInfo(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val ringerModeLabel: String,
    val notificationVolumePercent: Int,
    val ringVolumePercent: Int,
)

data class PlaybackPreviewResult(
    val started: Boolean,
    val note: String,
)

data class ImportedSafAudio(
    val uriString: String,
    val displayName: String,
    val persistedPermission: Boolean,
)

/**
 * Native Android Sound & Haptics engine (Stage B + Stage C).
 *
 * Strict Non-Destructive Audio Policy:
 * - Always respects current system stream volume & ringer mode.
 * - NEVER forces alarm stream, NEVER raises system volume, NEVER plays over silent mode.
 * - Plays Quietie's 12 original synthesized tones & 8 ringtones via AudioTrack,
 *   system defaults via RingtoneManager, and Pro SAF imports via persistable URI (zero storage perms).
 * - Cleanly stops previous preview on selection change or screen exit.
 */
class AudioHapticPocAdapter(private val context: Context) {

    private val audioManager: AudioManager? = context.getSystemService(AudioManager::class.java)
    private var activeRingtone: Ringtone? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null

    fun probeHardware(): AudioHapticHardwareInfo {
        val vibrator = resolveVibrator()
        val hasVib = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val hasAmp = if (hasVib && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)
        } else {
            false
        }

        val ringerMode = runCatching { audioManager?.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        val ringerLabel = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }

        val notifPct = streamPercent(AudioManager.STREAM_NOTIFICATION)
        val ringPct = streamPercent(AudioManager.STREAM_RING)

        return AudioHapticHardwareInfo(
            hasVibrator = hasVib,
            hasAmplitudeControl = hasAmp,
            ringerModeLabel = ringerLabel,
            notificationVolumePercent = notifPct,
            ringVolumePercent = ringPct,
        )
    }

    /**
     * Plays either an original Quietie synthesized tone/ringtone, a user-imported SAF URI,
     * or Android's System Default tone — strictly honoring current system volume & ringer mode.
     */
    fun previewNotificationTone(
        toneLabel: String,
        isRingtone: Boolean = false,
        customUriString: String? = null,
    ): PlaybackPreviewResult {
        stopAll()
        val info = probeHardware()
        if (info.ringerModeLabel != "Normal") {
            return PlaybackPreviewResult(
                started = false,
                note = "Phone is in ${info.ringerModeLabel} mode; Quietie respects system ringer mode and did not force sound.",
            )
        }
        val streamPct = if (isRingtone) info.ringVolumePercent else info.notificationVolumePercent
        if (streamPct <= 0) {
            return PlaybackPreviewResult(
                started = false,
                note = "System volume is 0%; Quietie respects system volume and did not raise it.",
            )
        }

        // 1. User-imported SAF audio URI
        if (!customUriString.isNullOrBlank()) {
            return playSafUri(toneLabel, customUriString, isRingtone, streamPct)
        }

        // 2. Quietie original synthesized library (12 tones / 8 ringtones)
        val synthSpec = QuietieSoundSynthesizer.findSpec(toneLabel, isRingtone = isRingtone)
        if (synthSpec != null) {
            return playSynthesizedSpec(synthSpec, streamPct)
        }

        // 3. System default fallback via RingtoneManager
        return runCatching {
            val uri = RingtoneManager.getDefaultUri(
                if (isRingtone) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION,
            ) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val ringtone = RingtoneManager.getRingtone(context, uri)
                ?: return PlaybackPreviewResult(false, "No default system tone available on this runtime.")

            ringtone.audioAttributes = buildAudioAttributes(isRingtone)
            activeRingtone = ringtone
            ringtone.play()
            PlaybackPreviewResult(
                started = true,
                note = "Previewed \"$toneLabel\" via Android RingtoneManager at current system volume ($streamPct%).",
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Audio preview unavailable: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    /**
     * Takes persistable read permission for a SAF audio document URI and resolves its display name.
     * Zero broad storage permissions required.
     */
    fun importSafAudio(uri: Uri): ImportedSafAudio {
        val persisted = runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
            true
        }.getOrDefault(false)

        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: "Imported sound"

        return ImportedSafAudio(
            uriString = uri.toString(),
            displayName = displayName,
            persistedPermission = persisted,
        )
    }

    /**
     * Checks whether a previously imported SAF URI is still readable (lost-URI guard).
     */
    fun isSafUriAvailable(uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun previewHaptic(pattern: HapticPatternSpec): PlaybackPreviewResult {
        return previewCustomHapticTimings(pattern.displayName, pattern.timingsMs, pattern.amplitudes)
    }

    fun previewCustomHapticTimings(
        label: String,
        timingsMs: LongArray,
        amplitudes: IntArray? = null,
    ): PlaybackPreviewResult {
        val vibrator = resolveVibrator()
        if (vibrator == null || !runCatching { vibrator.hasVibrator() }.getOrDefault(false)) {
            return PlaybackPreviewResult(false, "No hardware vibrator detected on this device.")
        }

        return runCatching {
            vibrator.cancel()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val useAmplitudes = amplitudes != null &&
                    amplitudes.size == timingsMs.size &&
                    vibrator.hasAmplitudeControl()
                val effect = if (useAmplitudes) {
                    VibrationEffect.createWaveform(timingsMs, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timingsMs, -1)
                }
                vibrator.vibrate(effect)
                PlaybackPreviewResult(
                    started = true,
                    note = "Played \"$label\" (${if (useAmplitudes) "amplitude waveform" else "timing-only fallback"}).",
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timingsMs, -1)
                PlaybackPreviewResult(true, "Played \"$label\" (legacy timing waveform).")
            }
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Haptic preview failed: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    fun stopAll() {
        runCatching { activeRingtone?.stop() }
        activeRingtone = null
        runCatching {
            activeAudioTrack?.pause()
            activeAudioTrack?.flush()
            activeAudioTrack?.release()
        }
        activeAudioTrack = null
        runCatching {
            activeMediaPlayer?.stop()
            activeMediaPlayer?.release()
        }
        activeMediaPlayer = null
        runCatching { resolveVibrator()?.cancel() }
    }

    private fun playSynthesizedSpec(spec: SynthesizedAudioSpec, streamPct: Int): PlaybackPreviewResult {
        return runCatching {
            val pcm = QuietieSoundSynthesizer.synthesizePcm16(spec)
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(buildAudioAttributes(spec.isRingtone))
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(QuietieSoundSynthesizer.SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            activeAudioTrack = track
            PlaybackPreviewResult(
                started = true,
                note = "Played original \"${spec.name}\" (${spec.family.label}) at current system volume ($streamPct%).",
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Synth preview unavailable: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    private fun playSafUri(
        label: String,
        uriString: String,
        isRingtone: Boolean,
        streamPct: Int,
    ): PlaybackPreviewResult {
        if (!isSafUriAvailable(uriString)) {
            return PlaybackPreviewResult(
                started = false,
                note = "Imported file \"$label\" is no longer available on storage; falling back to System Default.",
            )
        }
        return runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(buildAudioAttributes(isRingtone))
                setDataSource(context, Uri.parse(uriString))
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                }
                prepare()
                start()
            }
            activeMediaPlayer = player
            PlaybackPreviewResult(
                started = true,
                note = "Previewed imported \"$label\" at current system volume ($streamPct%).",
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Could not play imported file: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    private fun buildAudioAttributes(isRingtone: Boolean): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(
                if (isRingtone) AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                else AudioAttributes.USAGE_NOTIFICATION,
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private fun streamPercent(streamType: Int): Int {
        val am = audioManager ?: return 0
        val max = runCatching { am.getStreamMaxVolume(streamType) }.getOrDefault(0)
        if (max <= 0) return 0
        val current = runCatching { am.getStreamVolume(streamType) }.getOrDefault(0)
        return ((current * 100f) / max).toInt().coerceIn(0, 100)
    }
}
