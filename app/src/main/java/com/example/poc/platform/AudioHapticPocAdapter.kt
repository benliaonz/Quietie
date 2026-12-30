package com.example.poc.platform

import android.Manifest
import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.SoundPool
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.poc.domain.HapticPatternSpec
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

data class AudioHapticHardwareInfo(
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val ringerModeLabel: String,
    val notificationVolumePercent: Int,
    val ringVolumePercent: Int,
    val mediaVolumePercent: Int = 50,
    val alarmVolumePercent: Int = 50,
)

internal data class QuietRuleToneRouting(
    val shouldPlay: Boolean,
    val useAlarmUsage: Boolean = false,
    val gain: Float = 1.0f,
    val skipReason: String? = null,
)

internal data class UiCueSoundDecision(
    val shouldPlay: Boolean,
    val useMediaUsage: Boolean = false,
    val gain: Float = 1.0f,
    val skipReason: String? = null,
)

data class PlaybackPreviewResult(
    val started: Boolean,
    val note: String,
    val durationMs: Long = 1_200L,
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
    private val notificationManager: NotificationManager? = context.getSystemService(NotificationManager::class.java)
    private var activeRingtone: Ringtone? = null
    private var activeAudioTrack: AudioTrack? = null
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    private val uiCueLock = Any()
    private val uiCuePcmCache = ConcurrentHashMap<UiTactileCue, ShortArray>()
    private val uiCueExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "QuietieUiCue").apply { isDaemon = true }
    }
    private val mediaSoundIds = ConcurrentHashMap<UiTactileCue, Int>()
    private val notifSoundIds = ConcurrentHashMap<UiTactileCue, Int>()
    private val loadedMediaSounds = ConcurrentHashMap<Int, Boolean>()
    private val loadedNotifSounds = ConcurrentHashMap<Int, Boolean>()
    @Volatile private var mediaSoundPool: SoundPool? = null
    @Volatile private var notifSoundPool: SoundPool? = null
    @Volatile private var uiCuesWarmed = false
    private var activeUiSwitchTrack: AudioTrack? = null
    private var activeUiSwitchReleaseTask: ScheduledFuture<*>? = null
    private var activeUiTickTrack: AudioTrack? = null
    private var activeUiTickReleaseTask: ScheduledFuture<*>? = null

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
        val mediaPct = streamPercent(AudioManager.STREAM_MUSIC)
        val alarmPct = streamPercent(AudioManager.STREAM_ALARM)

        return AudioHapticHardwareInfo(
            hasVibrator = hasVib,
            hasAmplitudeControl = hasAmp,
            ringerModeLabel = ringerLabel,
            notificationVolumePercent = notifPct,
            ringVolumePercent = ringPct,
            mediaVolumePercent = mediaPct,
            alarmVolumePercent = alarmPct,
        )
    }

    /**
     * Plays either an original Quietie synthesized tone/ringtone, a user-imported SAF URI,
     * or Android's System Default tone.
     *
     * For explicit user-initiated in-app auditioning (`auditionOnMedia = true`), uses USAGE_MEDIA
     * so previews remain audible even while Quiet/DND or Vibrate mode is active — while strictly
     * respecting current media volume and never raising system volume.
     */
    fun previewNotificationTone(
        toneLabel: String,
        isRingtone: Boolean = false,
        customUriString: String? = null,
        auditionOnMedia: Boolean = true,
    ): PlaybackPreviewResult {
        stopAll()
        val info = probeHardware()
        val useAlarmFallbackForPreview = auditionOnMedia &&
            info.mediaVolumePercent <= 0 &&
            info.alarmVolumePercent > 0
        val streamPct = when {
            useAlarmFallbackForPreview -> info.alarmVolumePercent
            auditionOnMedia -> info.mediaVolumePercent
            isRingtone -> info.ringVolumePercent
            else -> info.notificationVolumePercent
        }

        if (!auditionOnMedia && info.ringerModeLabel != "Normal") {
            return PlaybackPreviewResult(
                started = false,
                note = "Phone is in ${info.ringerModeLabel} mode; Quietie respects system ringer mode and did not force sound.",
            )
        }
        if (streamPct <= 0) {
            val streamName = if (auditionOnMedia) "Media & Alarm" else "System"
            return PlaybackPreviewResult(
                started = false,
                note = "$streamName volume is 0%. Turn up volume to hear previews.",
            )
        }

        val previewAttrs = if (useAlarmFallbackForPreview) {
            buildQuietRuleAudioAttributes(useAlarmUsage = true)
        } else {
            buildAudioAttributes(isRingtone, auditionOnMedia)
        }
        val previewGain = if (useAlarmFallbackForPreview) 0.65f else 1.0f

        // 1. User-imported SAF audio URI
        if (!customUriString.isNullOrBlank()) {
            return playSafUri(toneLabel, customUriString, isRingtone, streamPct, auditionOnMedia)
        }

        // 2. Quietie original synthesized library (12 tones / 8 ringtones + legacy aliases)
        // Prefer MediaPlayer + cached WAV (with 180ms speaker/BT wake lead-in) for reliable auditioning.
        val synthSpec = QuietieSoundSynthesizer.findSpec(toneLabel, isRingtone = isRingtone)
        if (synthSpec != null) {
            if (auditionOnMedia) {
                requestTransientAudioFocus(previewAttrs)
                val mpRes = playSynthesizedWavViaMediaPlayer(
                    spec = synthSpec,
                    streamPct = streamPct,
                    attributes = previewAttrs,
                    gain = previewGain,
                )
                if (mpRes.started) return mpRes
            }
            return playSynthesizedSpecWithAttributes(synthSpec, streamPct, previewAttrs, previewGain)
        }

        // 3. System default fallback via RingtoneManager
        return runCatching {
            val uri = RingtoneManager.getDefaultUri(
                if (isRingtone) RingtoneManager.TYPE_RINGTONE else RingtoneManager.TYPE_NOTIFICATION,
            ) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val ringtone = RingtoneManager.getRingtone(context, uri)
                ?: return PlaybackPreviewResult(false, "No default system tone available on this runtime.")

            ringtone.audioAttributes = previewAttrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.volume = previewGain
            }
            activeRingtone = ringtone
            ringtone.play()
            PlaybackPreviewResult(
                started = true,
                note = "Playing \"$toneLabel\" at current volume ($streamPct%).",
                durationMs = if (isRingtone) 3_200L else 1_400L,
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

    enum class UiTactileCue {
        SWITCH_TO_NORMAL,
        SWITCH_TO_QUIET,
        SOFT_TICK,
    }

    /**
     * Single source of truth for whether UI button feedback audio should play:
     * - If DND is already active (Quietie's rule or system DND) -> silent.
     * - If the system is in Silent or Vibrate mode -> silent.
     * - If notification volume is 0% -> silent.
     * - Otherwise (DND off and system ringer is Normal with volume > 0) -> play smoothly.
     *   Uses USAGE_MEDIA (gain-matched to notification volume) when media volume > 0 so that
     *   tapping Normal -> Quiet isn't clipped mid-chime when Quietie's DND rule turns on moments later.
     */
    internal fun resolveUiCueSoundDecision(
        isDndActive: Boolean,
        ringerModeLabel: String,
        notificationVolumePercent: Int,
        mediaVolumePercent: Int,
    ): UiCueSoundDecision {
        if (isDndActive) {
            return UiCueSoundDecision(
                shouldPlay = false,
                skipReason = "Do Not Disturb is active; UI button sound suppressed.",
            )
        }
        if (ringerModeLabel != "Normal") {
            return UiCueSoundDecision(
                shouldPlay = false,
                skipReason = "System is in $ringerModeLabel mode; UI button sound suppressed.",
            )
        }
        if (notificationVolumePercent <= 0) {
            return UiCueSoundDecision(
                shouldPlay = false,
                skipReason = "Notification volume is 0%; UI button sound suppressed.",
            )
        }
        if (mediaVolumePercent > 0) {
            val scaledGain = (notificationVolumePercent.toFloat() / mediaVolumePercent.toFloat())
                .coerceIn(0.25f, 1.0f)
            return UiCueSoundDecision(
                shouldPlay = true,
                useMediaUsage = true,
                gain = scaledGain,
            )
        }
        return UiCueSoundDecision(
            shouldPlay = true,
            useMediaUsage = false,
            gain = 1.0f,
        )
    }

    private fun isSystemDndActive(): Boolean {
        val nm = notificationManager ?: return false
        return runCatching {
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
    }

    /**
     * Pre-renders the 3 UI cue WAVs (48 kHz, raised-cosine envelopes) once on a background
     * daemon thread and loads them into low-latency SoundPool instances so button presses
     * play smoothly with zero AudioTrack churn or resampling jitter.
     */
    fun warmUpUiCues() {
        if (uiCuesWarmed) return
        runCatching {
            uiCueExecutor.execute {
                ensureUiSoundPoolsReady()
            }
        }
    }

    private fun ensureUiSoundPoolsReady() {
        if (uiCuesWarmed && mediaSoundPool != null && notifSoundPool != null) return
        synchronized(uiCueLock) {
            if (uiCuesWarmed && mediaSoundPool != null && notifSoundPool != null) return
            val cueDir = File(context.cacheDir, "quietie_ui_cues").apply { mkdirs() }
            val wavFiles = LinkedHashMap<UiTactileCue, File>()
            UiTactileCue.entries.forEach { cue ->
                val spec = uiCueSpec(cue)
                val pcm = uiCuePcmCache.getOrPut(cue) {
                    QuietieSoundSynthesizer.synthesizeUiCuePcm16(spec)
                }
                val wavFile = File(cueDir, "ui_cue_${cue.name.lowercase()}_48k.wav")
                runCatching {
                    val wavBytes = QuietieSoundSynthesizer.encodePcm16ToWav(
                        pcm = pcm,
                        sampleRate = QuietieSoundSynthesizer.UI_CUE_SAMPLE_RATE,
                    )
                    if (!wavFile.exists() || wavFile.length().toInt() != wavBytes.size) {
                        wavFile.writeBytes(wavBytes)
                    }
                    wavFiles[cue] = wavFile
                }
            }

            if (mediaSoundPool == null) {
                mediaSoundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .build()
                    .also { pool ->
                        pool.setOnLoadCompleteListener { _, sampleId, status ->
                            if (status == 0) loadedMediaSounds[sampleId] = true
                        }
                        wavFiles.forEach { (cue, file) ->
                            val id = runCatching { pool.load(file.absolutePath, 1) }.getOrDefault(0)
                            if (id > 0) mediaSoundIds[cue] = id
                        }
                    }
            }

            if (notifSoundPool == null) {
                notifSoundPool = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .build()
                    .also { pool ->
                        pool.setOnLoadCompleteListener { _, sampleId, status ->
                            if (status == 0) loadedNotifSounds[sampleId] = true
                        }
                        wavFiles.forEach { (cue, file) ->
                            val id = runCatching { pool.load(file.absolutePath, 1) }.getOrDefault(0)
                            if (id > 0) notifSoundIds[cue] = id
                        }
                    }
            }
            uiCuesWarmed = true
        }
    }

    private fun uiCueSpec(cue: UiTactileCue): SynthesizedAudioSpec = when (cue) {
        UiTactileCue.SWITCH_TO_NORMAL -> QuietieSoundSynthesizer.uiSwitchToNormalSpec
        UiTactileCue.SWITCH_TO_QUIET -> QuietieSoundSynthesizer.uiSwitchToQuietSpec
        UiTactileCue.SOFT_TICK -> QuietieSoundSynthesizer.uiSoftTickSpec
    }

    private fun readRingerModeLabel(): String {
        val ringerMode = runCatching { audioManager?.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        return when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Normal"
        }
    }

    /**
     * Plays a subtle tactile haptic pulse + gentle pre-loaded chime.
     * - Sound policy is evaluated strictly at tap time (before any mode toggle mutates DND).
     * - Only reads the minimum required state (DND filter, ringer mode, notif & media volume).
     * - Audio playback uses pre-loaded 48 kHz SoundPool streams for instant, zero-pop polyphony.
     */
    fun playUiCue(cue: UiTactileCue) {
        // 1. Crisp micro-haptic feedback (silent tactile response regardless of DND)
        val vibrator = resolveVibrator()
        if (vibrator != null && runCatching { vibrator.hasVibrator() }.getOrDefault(false)) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val effectId = when (cue) {
                        UiTactileCue.SOFT_TICK -> VibrationEffect.EFFECT_TICK
                        UiTactileCue.SWITCH_TO_NORMAL -> VibrationEffect.EFFECT_CLICK
                        UiTactileCue.SWITCH_TO_QUIET -> VibrationEffect.EFFECT_HEAVY_CLICK
                    }
                    vibrator.vibrate(VibrationEffect.createPredefined(effectId))
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val ms = if (cue == UiTactileCue.SOFT_TICK) 12L else 26L
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            }
        }

        // 2. Capture DND + ringer state at tap time so toggling Normal -> Quiet can't race ahead
        //    and falsely suppress or clip the cue.
        val isDndActiveAtTap = isSystemDndActive()
        if (isDndActiveAtTap) return
        val ringerLabel = readRingerModeLabel()
        if (ringerLabel != "Normal") return
        val notifPct = streamPercent(AudioManager.STREAM_NOTIFICATION)
        val mediaPct = streamPercent(AudioManager.STREAM_MUSIC)
        val decision = resolveUiCueSoundDecision(
            isDndActive = false,
            ringerModeLabel = ringerLabel,
            notificationVolumePercent = notifPct,
            mediaVolumePercent = mediaPct,
        )
        if (!decision.shouldPlay) return

        // 3. Fast-path SoundPool play (zero AudioTrack churn, smooth overlapping tails).
        val pool = if (decision.useMediaUsage) mediaSoundPool else notifSoundPool
        val soundId = if (decision.useMediaUsage) mediaSoundIds[cue] else notifSoundIds[cue]
        val loadedMap = if (decision.useMediaUsage) loadedMediaSounds else loadedNotifSounds
        if (pool != null && soundId != null && loadedMap[soundId] == true) {
            val g = decision.gain.coerceIn(0.05f, 1.0f)
            runCatching {
                val streamId = pool.play(soundId, g, g, if (cue == UiTactileCue.SOFT_TICK) 0 else 1, 0, 1.0f)
                if (streamId != 0) return
            }
        }

        // 4. First-tap fallback: warm up SoundPool and play cached 48 kHz PCM off the main thread.
        runCatching {
            uiCueExecutor.execute {
                ensureUiSoundPoolsReady()
                playCachedUiCueTrack(cue, decision)
            }
        }
    }

    private fun playCachedUiCueTrack(cue: UiTactileCue, decision: UiCueSoundDecision) {
        val spec = uiCueSpec(cue)
        val pcm = uiCuePcmCache.getOrPut(cue) {
            QuietieSoundSynthesizer.synthesizeUiCuePcm16(spec)
        }
        val attributes = AudioAttributes.Builder()
            .setUsage(
                if (decision.useMediaUsage) AudioAttributes.USAGE_MEDIA
                else AudioAttributes.USAGE_NOTIFICATION,
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val isTick = cue == UiTactileCue.SOFT_TICK
        releaseUiCueSlot(isTick)

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(QuietieSoundSynthesizer.UI_CUE_SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setVolume(decision.gain.coerceIn(0.05f, 1.0f))
            track.play()

            val durationMs = ((pcm.size.toLong() * 1000L) / QuietieSoundSynthesizer.UI_CUE_SAMPLE_RATE) + 120L
            synchronized(uiCueLock) {
                val releaseTask = uiCueExecutor.schedule(
                    { releaseSpecificUiTrack(track, isTick) },
                    durationMs,
                    TimeUnit.MILLISECONDS,
                )
                if (isTick) {
                    activeUiTickTrack = track
                    activeUiTickReleaseTask = releaseTask
                } else {
                    activeUiSwitchTrack = track
                    activeUiSwitchReleaseTask = releaseTask
                }
            }
        }
    }

    private fun releaseUiCueSlot(isTick: Boolean) {
        val (task, track) = synchronized(uiCueLock) {
            if (isTick) {
                val pair = activeUiTickReleaseTask to activeUiTickTrack
                activeUiTickReleaseTask = null
                activeUiTickTrack = null
                pair
            } else {
                val pair = activeUiSwitchReleaseTask to activeUiSwitchTrack
                activeUiSwitchReleaseTask = null
                activeUiSwitchTrack = null
                pair
            }
        }
        task?.cancel(false)
        safelyReleaseAudioTrack(track)
    }

    private fun releaseSpecificUiTrack(track: AudioTrack, isTick: Boolean) {
        val shouldRelease = synchronized(uiCueLock) {
            if (isTick && activeUiTickTrack === track) {
                activeUiTickTrack = null
                activeUiTickReleaseTask = null
                true
            } else if (!isTick && activeUiSwitchTrack === track) {
                activeUiSwitchTrack = null
                activeUiSwitchReleaseTask = null
                true
            } else {
                false
            }
        }
        if (shouldRelease) {
            safelyReleaseAudioTrack(track)
        }
    }

    private fun safelyReleaseAudioTrack(track: AudioTrack?) {
        if (track == null) return
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
            }
            track.release()
        }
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
            val totalDurationMs = timingsMs.sum().coerceIn(550L, 4_000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val useAmplitudes = amplitudes != null &&
                    amplitudes.size == timingsMs.size &&
                    vibrator.hasAmplitudeControl()
                val boostedTimings = LongArray(timingsMs.size) { idx ->
                    val raw = timingsMs[idx]
                    if (idx % 2 == 1) raw.coerceAtLeast(45L) else raw
                }
                val boostedAmps = if (useAmplitudes && amplitudes != null) {
                    IntArray(amplitudes.size) { idx ->
                        if (idx % 2 == 1) amplitudes[idx].coerceIn(150, 255) else 0
                    }
                } else {
                    null
                }
                val effect = if (boostedAmps != null) {
                    VibrationEffect.createWaveform(boostedTimings, boostedAmps, -1)
                } else {
                    VibrationEffect.createWaveform(boostedTimings, -1)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Use USAGE_ALARM so explicit user-initiated haptic auditioning remains
                    // crisp and perceptible even while Quiet mode (DND) is active.
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    vibrator.vibrate(effect)
                }
                PlaybackPreviewResult(
                    started = true,
                    note = "Played \"$label\" (${if (boostedAmps != null) "amplitude waveform" else "timing-only fallback"}).",
                    durationMs = totalDurationMs,
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timingsMs, -1)
                PlaybackPreviewResult(true, "Played \"$label\" (legacy timing waveform).", durationMs = totalDurationMs)
            }
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Haptic preview failed: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    /**
     * Executes an explicit user-configured per-app VIBRATE rule during Quiet mode.
     *
     * Dual-path dispatch for cross-OEM Android 15 reliability:
     * 1. Direct `Vibrator.vibrate(effect, USAGE_ALARM)` for instant foreground response and devices
     *    without `POST_NOTIFICATIONS` enabled.
     * 2. SystemServer `NotificationChannel` vibration dispatch (`IMPORTANCE_HIGH`, `setSound(null, USAGE_ALARM)`,
     *    `enableVibration(true)`, `setBypassDnd(true)`, `CATEGORY_ALARM`, auto-timeout ~1.1s) so that on
     *    OPPO ColorOS / Xiaomi / Android 15 devices where background third-party UID `Vibrator.vibrate()`
     *    calls are silently dropped (`IGNORED_BACKGROUND` / OEM background haptic filter), `NotificationManagerService`
     *    (System UID 1000) dispatches the exact vibration pattern reliably even when Quietie is in the background
     *    or the screen is locked.
     */
    fun playQuietRuleHaptic(pattern: HapticPatternSpec): PlaybackPreviewResult {
        val vibrator = resolveVibrator()
        if (vibrator == null || !runCatching { vibrator.hasVibrator() }.getOrDefault(false)) {
            return PlaybackPreviewResult(false, "No hardware vibrator available.")
        }
        return runCatching {
            val info = probeHardware()
            val isForeground = isProcessInForeground()
            val isPowerSave = runCatching {
                context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            }.getOrDefault(false)

            val (alertTimings, alertAmplitudes) = buildAlertStrengthWaveform(pattern)
            val useAmplitudes = alertAmplitudes.size == alertTimings.size && vibrator.hasAmplitudeControl()
            val effect = if (useAmplitudes) {
                VibrationEffect.createWaveform(alertTimings, alertAmplitudes, -1)
            } else {
                VibrationEffect.createWaveform(alertTimings, -1)
            }

            // Path 1: Direct hardware vibrator with USAGE_ALARM
            runCatching { vibrator.cancel() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }

            // Path 2: SystemServer NotificationChannel vibration dispatch (UID 1000 bypasses background UID blocks)
            val (sysDispatched, sysBypassDnd) = dispatchSystemChannelVibration(
                channelKey = pattern.name.lowercase(),
                channelDisplayName = "Quiet vibration · ${pattern.displayName}",
                alertTitle = "Quietie · ${pattern.displayName}",
                timings = alertTimings,
                effect = effect,
            )

            val pathLabel = if (sysDispatched) "Direct+SysChannel" else "DirectVibrator"
            PlaybackPreviewResult(
                started = true,
                note = "Vibrated (${pattern.displayName}) via $pathLabel [fg=$isForeground, pwrSave=$isPowerSave, ringer=${info.ringerModeLabel}, amp=$useAmplitudes, sysCh=$sysDispatched/bypass=$sysBypassDnd].",
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Quiet haptic failed: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    /**
     * Fires one strong double-pulse call vibration burst for an incoming call whose per-contact
     * Quiet rule is VIBRATE (when System Dialer is in foreground and Quietie is in background).
     */
    fun playQuietCallVibrationPulse(): PlaybackPreviewResult {
        val vibrator = resolveVibrator()
        if (vibrator == null || !runCatching { vibrator.hasVibrator() }.getOrDefault(false)) {
            return PlaybackPreviewResult(false, "No hardware vibrator available.")
        }
        return runCatching {
            val pulsePattern = longArrayOf(0L, 460L, 240L, 460L)
            val pulseAmps = intArrayOf(0, 245, 0, 245)
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(pulsePattern, pulseAmps, -1)
            } else {
                VibrationEffect.createWaveform(pulsePattern, -1)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                vibrator.vibrate(effect)
            }
            val (sysDispatched, sysBypassDnd) = dispatchSystemChannelVibration(
                channelKey = "incoming_call_pulse",
                channelDisplayName = "Quiet call vibration",
                alertTitle = "Quietie · Incoming call",
                timings = pulsePattern,
                effect = effect,
            )
            PlaybackPreviewResult(
                started = true,
                note = "Call pulse vibrated [sysCh=$sysDispatched/bypass=$sysBypassDnd].",
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Call vibration failed: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    private fun dispatchSystemChannelVibration(
        channelKey: String,
        channelDisplayName: String,
        alertTitle: String,
        timings: LongArray,
        effect: VibrationEffect,
    ): Pair<Boolean, Boolean> {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false to false
        val hasPostPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!hasPostPermission || !runCatching { nm.areNotificationsEnabled() }.getOrDefault(false)) {
            return false to false
        }

        return runCatching {
            val channelId = "quietie_quiet_vib_v2_$channelKey"
            val alarmAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            if (nm.getNotificationChannel(channelId) == null) {
                val channel = NotificationChannel(
                    channelId,
                    channelDisplayName,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Silent vibration-only alerts for your Quietie vibration rules."
                    setSound(null, alarmAttrs)
                    enableVibration(true)
                    vibrationPattern = timings
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        runCatching { vibrationEffect = effect }
                    }
                    setBypassDnd(true)
                    setShowBadge(false)
                    enableLights(false)
                }
                nm.createNotificationChannel(channel)
            }

            val liveChannel = nm.getNotificationChannel(channelId)
            val canVibrate = liveChannel != null &&
                liveChannel.importance >= NotificationManager.IMPORTANCE_DEFAULT &&
                liveChannel.shouldVibrate()
            val bypassDnd = liveChannel?.canBypassDnd() == true
            if (!canVibrate) {
                return false to bypassDnd
            }

            val totalMs = timings.sum().coerceIn(550L, 2_400L)
            runCatching { nm.cancel(QUIET_VIBRATE_NOTIFICATION_ID) }

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_quietie_logo)
                .setContentTitle(alertTitle)
                .setContentText("Quietie vibration rule")
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSilent(false)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
                .setTimeoutAfter(totalMs + 450L)
                .build()

            nm.notify(QUIET_VIBRATE_NOTIFICATION_ID, notification)
            true to bypassDnd
        }.getOrDefault(false to false)
    }

    private fun isProcessInForeground(): Boolean {
        return runCatching {
            val am = context.getSystemService(ActivityManager::class.java) ?: return false
            val myPid = Process.myPid()
            am.runningAppProcesses?.firstOrNull { it.pid == myPid }?.importance ==
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }.getOrDefault(false)
    }

    internal fun buildAlertStrengthWaveform(pattern: HapticPatternSpec): Pair<LongArray, IntArray> {
        val isSinglePulse = pattern.timingsMs.size <= 2
        val minPulseMs = if (isSinglePulse) 220L else 170L
        val boostedTimings = LongArray(pattern.timingsMs.size) { index ->
            val raw = pattern.timingsMs[index]
            when {
                index == 0 -> raw
                index % 2 == 1 -> raw.coerceAtLeast(minPulseMs)
                else -> raw.coerceAtLeast(100L)
            }
        }
        val boostedAmplitudes = IntArray(pattern.timingsMs.size) { index ->
            if (index % 2 == 1) {
                val raw = pattern.amplitudes?.getOrNull(index) ?: 225
                raw.coerceAtLeast(225).coerceAtMost(255)
            } else {
                0
            }
        }
        return boostedTimings to boostedAmplitudes
    }

    internal fun resolveQuietRuleToneRouting(
        info: AudioHapticHardwareInfo,
        quietDndActive: Boolean = true,
        preQuietRingerModeLabel: String? = null,
        preQuietVolumePercent: Int? = null,
        isIncomingCall: Boolean = false,
        forceOverrideSound: Boolean = false,
        preQuietVerifiedOutsideDnd: Boolean = true,
    ): QuietRuleToneRouting {
        val liveTargetPct = maxOf(info.notificationVolumePercent, info.ringVolumePercent)

        if (forceOverrideSound) {
            val effectivePct = maxOf(liveTargetPct, preQuietVolumePercent ?: 0, 85)
            if (info.alarmVolumePercent > 0) {
                val scaledGain = (effectivePct.toFloat() / info.alarmVolumePercent.toFloat()).coerceIn(0.75f, 1.0f)
                return QuietRuleToneRouting(shouldPlay = true, useAlarmUsage = true, gain = scaledGain)
            }
            if (info.mediaVolumePercent > 0) {
                return QuietRuleToneRouting(shouldPlay = true, useAlarmUsage = false, gain = 0.90f)
            }
            return QuietRuleToneRouting(
                shouldPlay = false,
                skipReason = "Alarm and Media volumes are 0%; cannot override sound.",
            )
        }

        if (info.ringerModeLabel == "Vibrate") {
            return QuietRuleToneRouting(
                shouldPlay = false,
                skipReason = "Phone is in Vibrate mode; tone skipped.",
            )
        }

        // Cross-OEM DND zero-volume handling:
        // On OPPO ColorOS (Android 15+), when Quietie's DND rule is active (PEOPLE_TYPE_NONE / alarms-only),
        // ColorOS reports ringerMode=Silent AND notif=0%, ring=0% for BOTH app notifications (WeChat,
        // WhatsApp, etc.) AND incoming calls — even when the phone was in Normal mode (preQuiet=Normal)
        // before Quiet started.
        // Additionally, if a preQuiet="Silent" (or null) snapshot was captured while system DND was ALREADY
        // active or during ColorOS post-disable audio-restore lag (preQuietVerifiedOutsideDnd == false),
        // treat it as DND-suppressed rather than genuine user hardware mute so explicit Ring rules still sound.
        val effectivePreQuietRinger = when {
            quietDndActive && !preQuietVerifiedOutsideDnd &&
                (preQuietRingerModeLabel == null || preQuietRingerModeLabel == "Silent") -> "Normal"
            else -> preQuietRingerModeLabel
        }

        val dndSuppressedVolume = quietDndActive &&
            liveTargetPct <= 0 &&
            info.ringerModeLabel == "Silent" &&
            effectivePreQuietRinger == "Normal"

        val targetPct = if (dndSuppressedVolume) {
            (preQuietVolumePercent?.takeIf { it > 0 } ?: 75).coerceAtLeast(60)
        } else {
            liveTargetPct
        }

        if (targetPct <= 0) {
            return QuietRuleToneRouting(
                shouldPlay = false,
                skipReason = "Notification/Ring volume is 0%; tone skipped.",
            )
        }
        if (info.ringerModeLabel == "Silent") {
            // Cross-OEM Silent disambiguation:
            // - On Pixel / Samsung, if the user manually muted the phone BEFORE entering Quiet
            //   (verified outside DND), effectivePreQuietRinger == "Silent" -> respect manual mute.
            // - On OPPO ColorOS / Xiaomi, activating Quietie's DND flips ringerMode from Normal -> Silent
            //   -> effectivePreQuietRinger == "Normal" -> play tone.
            if (!quietDndActive) {
                return QuietRuleToneRouting(
                    shouldPlay = false,
                    skipReason = "Phone is in hardware Silent mode; tone skipped.",
                )
            }
            if (effectivePreQuietRinger == "Silent") {
                return QuietRuleToneRouting(
                    shouldPlay = false,
                    skipReason = "Phone was already in hardware Silent mode before Quiet started; tone skipped.",
                )
            }
        }
        if (info.alarmVolumePercent > 0) {
            // Scale MediaPlayer gain to match the user's Notification/Ring volume
            // while using USAGE_ALARM so Android 15 DND (allowAlarms = true) and Bluetooth A2DP sleep
            // never silence an explicit per-app or per-contact RING rule.
            val scaledGain = (targetPct.toFloat() / info.alarmVolumePercent.toFloat()).coerceIn(0.60f, 1.0f)
            return QuietRuleToneRouting(
                shouldPlay = true,
                useAlarmUsage = true,
                gain = scaledGain,
            )
        }
        if (info.mediaVolumePercent > 0) {
            val scaledGain = (targetPct.toFloat() / 100f).coerceIn(0.60f, 1.0f)
            return QuietRuleToneRouting(
                shouldPlay = true,
                useAlarmUsage = false,
                gain = scaledGain,
            )
        }
        return QuietRuleToneRouting(
            shouldPlay = false,
            skipReason = "Alarm and Media volumes are 0%; turn up volume to hear Quiet alerts.",
        )
    }

    /**
     * Executes an explicit user-configured per-app RING rule during Quiet mode.
     * Uses MediaPlayer + cached synthesized WAV (with 180ms speaker wake-up lead-in) +
     * transient AudioFocus + USAGE_ALARM (permitted by Quietie's ZenPolicy allowAlarms = true)
     * so background alerts play reliably on OPPO ColorOS / Android 15 speakers even when
     * Media volume is 0%, Bluetooth is connected, or ColorOS reports ringer=Silent during DND,
     * while honoring pre-Quiet hardware Silent mode on Pixel / Samsung devices.
     */
    fun playQuietRuleTone(
        toneLabel: String,
        customUriString: String? = null,
        preQuietRingerModeLabel: String? = null,
        preQuietVolumePercent: Int? = null,
        preQuietVerifiedOutsideDnd: Boolean = true,
    ): PlaybackPreviewResult {
        stopAudioOnly()
        val info = probeHardware()
        val routing = resolveQuietRuleToneRouting(
            info = info,
            quietDndActive = true,
            preQuietRingerModeLabel = preQuietRingerModeLabel,
            preQuietVolumePercent = preQuietVolumePercent,
            isIncomingCall = false,
            preQuietVerifiedOutsideDnd = preQuietVerifiedOutsideDnd,
        )
        val diag = "ringer=${info.ringerModeLabel}, preQuiet=${preQuietRingerModeLabel ?: "unknown"}/${preQuietVolumePercent ?: -1}% (verified=$preQuietVerifiedOutsideDnd), notif=${info.notificationVolumePercent}%, ring=${info.ringVolumePercent}%, alarm=${info.alarmVolumePercent}%, media=${info.mediaVolumePercent}%"
        if (!routing.shouldPlay) {
            return PlaybackPreviewResult(false, "${routing.skipReason ?: "Quiet tone skipped."} ($diag)")
        }

        val attrs = buildQuietRuleAudioAttributes(useAlarmUsage = routing.useAlarmUsage)
        val streamPct = maxOf(
            info.notificationVolumePercent,
            info.ringVolumePercent,
            preQuietVolumePercent?.takeIf { it > 0 } ?: 0,
        ).coerceAtLeast(60)
        requestTransientAudioFocus(attrs)

        // 1. User-imported SAF audio URI via MediaPlayer
        if (!customUriString.isNullOrBlank()) {
            val safRes = playSafUriWithAttributes(toneLabel, customUriString, streamPct, attrs, routing.gain)
            if (safRes.started) return safRes.copy(note = "${safRes.note} [$diag]")
        }

        // 2. Quietie synthesized tone library via MediaPlayer + cached WAV (most reliable in background on ColorOS)
        val synthSpec = QuietieSoundSynthesizer.findSpec(toneLabel, isRingtone = false)
        if (synthSpec != null) {
            val wavRes = playSynthesizedWavViaMediaPlayer(synthSpec, streamPct, attrs, routing.gain)
            if (wavRes.started) {
                return wavRes.copy(note = "${wavRes.note} [${if (routing.useAlarmUsage) "ALARM" else "MEDIA"} · $diag]")
            }
            // Fallback to AudioTrack if cache write/MediaPlayer fails
            val trackRes = playSynthesizedSpecWithAttributes(synthSpec, streamPct, attrs, routing.gain)
            if (trackRes.started) {
                return trackRes.copy(note = "${trackRes.note} [AudioTrack fallback · $diag]")
            }
        }

        // 3. System default fallback via RingtoneManager
        return runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = RingtoneManager.getRingtone(context, uri)
                ?: return PlaybackPreviewResult(false, "No default system tone available. [$diag]")
            ringtone.audioAttributes = attrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.volume = routing.gain
            }
            activeRingtone = ringtone
            ringtone.play()
            PlaybackPreviewResult(
                started = true,
                note = "Played Quiet alert \"$toneLabel\" via Ringtone at $streamPct% [$diag].",
                durationMs = 1_400L,
            )
        }.getOrElse { err ->
            abandonAudioFocus()
            PlaybackPreviewResult(false, "Quiet tone unavailable: ${err.message ?: err.javaClass.simpleName} [$diag]")
        }
    }

    /**
     * Plays a looping per-contact ringtone (e.g., "Sunrise") during Quiet mode when Android DND
     * has silenced the system ringtone (`PEOPLE_TYPE_NONE`). Must be stopped via [stopAll] when
     * the incoming call notification disappears or the call is answered/ended.
     */
    fun startQuietCallRingtone(
        ringtoneLabel: String,
        customUriString: String? = null,
        preQuietRingerModeLabel: String? = null,
        preQuietVolumePercent: Int? = null,
        forceOverrideSound: Boolean = false,
        preQuietVerifiedOutsideDnd: Boolean = true,
    ): PlaybackPreviewResult {
        stopAudioOnly()
        val info = probeHardware()
        val routing = resolveQuietRuleToneRouting(
            info = info,
            quietDndActive = true,
            preQuietRingerModeLabel = preQuietRingerModeLabel,
            preQuietVolumePercent = preQuietVolumePercent,
            isIncomingCall = true,
            forceOverrideSound = forceOverrideSound,
            preQuietVerifiedOutsideDnd = preQuietVerifiedOutsideDnd,
        )
        val diag = "ringer=${info.ringerModeLabel}, preQuiet=${preQuietRingerModeLabel ?: "unknown"}/${preQuietVolumePercent ?: -1}% (verified=$preQuietVerifiedOutsideDnd), notif=${info.notificationVolumePercent}%, ring=${info.ringVolumePercent}%, alarm=${info.alarmVolumePercent}%, override=$forceOverrideSound"
        if (!routing.shouldPlay) {
            return PlaybackPreviewResult(false, "${routing.skipReason ?: "Quiet call ringtone skipped."} ($diag)")
        }

        val attrs = buildQuietRuleAudioAttributes(useAlarmUsage = routing.useAlarmUsage)
        val streamPct = maxOf(info.ringVolumePercent, info.notificationVolumePercent, preQuietVolumePercent ?: 0)
        requestTransientAudioFocus(attrs)

        if (!customUriString.isNullOrBlank() && isSafUriAvailable(customUriString)) {
            val res = runCatching {
                val clampedGain = routing.gain.coerceIn(0.35f, 1.0f)
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(context, Uri.parse(customUriString))
                    setVolume(clampedGain, clampedGain)
                    isLooping = true
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        if (activeMediaPlayer === mp) activeMediaPlayer = null
                        abandonAudioFocus()
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = player
                PlaybackPreviewResult(true, "Playing custom call ringtone \"$ringtoneLabel\" [$diag].")
            }.getOrNull()
            if (res != null && res.started) return res
        }

        val spec = QuietieSoundSynthesizer.findSpec(ringtoneLabel, isRingtone = true)
            ?: QuietieSoundSynthesizer.findSpec("Sunrise", isRingtone = true)
        if (spec != null) {
            val wavRes = runCatching {
                val safeKey = spec.name.lowercase().replace(Regex("[^a-z0-9]"), "_")
                val wavFile = File(context.cacheDir, "quietie_call_ring_v1_$safeKey.wav")
                if (!wavFile.exists() || wavFile.length() < 128L) {
                    wavFile.writeBytes(QuietieSoundSynthesizer.synthesizeAlertWavBytes(spec))
                }
                val clampedGain = routing.gain.coerceIn(0.35f, 1.0f)
                val player = MediaPlayer().apply {
                    setAudioAttributes(attrs)
                    setDataSource(wavFile.absolutePath)
                    setVolume(clampedGain, clampedGain)
                    isLooping = true
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        if (activeMediaPlayer === mp) activeMediaPlayer = null
                        abandonAudioFocus()
                        true
                    }
                    prepare()
                    start()
                }
                activeMediaPlayer = player
                PlaybackPreviewResult(
                    started = true,
                    note = "Playing Quiet call ringtone \"${spec.name}\" at $streamPct% [$diag].",
                )
            }.getOrNull()
            if (wavRes != null && wavRes.started) return wavRes
        }

        return runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            val ringtone = RingtoneManager.getRingtone(context, uri)
                ?: return PlaybackPreviewResult(false, "No default call ringtone available [$diag].")
            ringtone.audioAttributes = attrs
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.volume = routing.gain
                ringtone.isLooping = true
            }
            activeRingtone = ringtone
            ringtone.play()
            PlaybackPreviewResult(true, "Playing system call ringtone [$diag].")
        }.getOrElse { err ->
            abandonAudioFocus()
            PlaybackPreviewResult(false, "Quiet call ringtone failed: ${err.message ?: err.javaClass.simpleName} [$diag]")
        }
    }

    private fun playSynthesizedWavViaMediaPlayer(
        spec: SynthesizedAudioSpec,
        streamPct: Int,
        attributes: AudioAttributes,
        gain: Float,
    ): PlaybackPreviewResult {
        return runCatching {
            val safeKey = spec.name.lowercase().replace(Regex("[^a-z0-9]"), "_")
            val wavFile = File(context.cacheDir, "quietie_alert_v1_$safeKey.wav")
            if (!wavFile.exists() || wavFile.length() < 128L) {
                wavFile.writeBytes(QuietieSoundSynthesizer.synthesizeAlertWavBytes(spec))
            }
            val clampedGain = gain.coerceIn(0.25f, 1.0f)
            val player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(wavFile.absolutePath)
                setVolume(clampedGain, clampedGain)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                    abandonAudioFocus()
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                    abandonAudioFocus()
                    true
                }
                prepare()
                start()
            }
            activeMediaPlayer = player
            val durMs = runCatching { player.duration.toLong() }.getOrDefault(1_300L).coerceIn(600L, 6_000L)
            PlaybackPreviewResult(
                started = true,
                note = "Played Quiet alert \"${spec.name}\" via MediaPlayer at $streamPct% target volume (gain=${"%.2f".format(clampedGain)}).",
                durationMs = durMs,
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "MediaPlayer WAV failed: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    private fun requestTransientAudioFocus(attributes: AudioAttributes) {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                abandonAudioFocus()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attributes)
                    .setWillPauseWhenDucked(false)
                    .build()
                am.requestAudioFocus(req)
                activeFocusRequest = req
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        val req = activeFocusRequest ?: return
        activeFocusRequest = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                am.abandonAudioFocusRequest(req)
            }
        }
    }

    private fun stopAudioOnly() {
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
        releaseUiCueSlot(isTick = false)
        releaseUiCueSlot(isTick = true)
        runCatching { mediaSoundPool?.autoPause() }
        runCatching { notifSoundPool?.autoPause() }
        abandonAudioFocus()
    }

    fun stopAll() {
        stopAudioOnly()
        runCatching { resolveVibrator()?.cancel() }
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.cancel(QUIET_VIBRATE_NOTIFICATION_ID)
        }
    }

    private fun playSynthesizedSpec(
        spec: SynthesizedAudioSpec,
        streamPct: Int,
        auditionOnMedia: Boolean,
    ): PlaybackPreviewResult {
        return playSynthesizedSpecWithAttributes(
            spec = spec,
            streamPct = streamPct,
            attributes = buildAudioAttributes(spec.isRingtone, auditionOnMedia),
            gain = 1.0f,
        )
    }

    private fun playSynthesizedSpecWithAttributes(
        spec: SynthesizedAudioSpec,
        streamPct: Int,
        attributes: AudioAttributes,
        gain: Float,
    ): PlaybackPreviewResult {
        return runCatching {
            val pcm = QuietieSoundSynthesizer.synthesizePcm16(spec)
            val byteSize = pcm.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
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
            track.setVolume(gain.coerceIn(0.05f, 1.0f))
            track.play()
            activeAudioTrack = track
            PlaybackPreviewResult(
                started = true,
                note = "Playing \"${spec.name}\" (${spec.family.label}) at $streamPct% volume.",
                durationMs = (spec.durationSec * 1000.0).toLong().coerceAtLeast(450L),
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
        auditionOnMedia: Boolean,
    ): PlaybackPreviewResult {
        return playSafUriWithAttributes(
            label = label,
            uriString = uriString,
            streamPct = streamPct,
            attributes = buildAudioAttributes(isRingtone, auditionOnMedia),
            gain = 1.0f,
        )
    }

    private fun playSafUriWithAttributes(
        label: String,
        uriString: String,
        streamPct: Int,
        attributes: AudioAttributes,
        gain: Float,
    ): PlaybackPreviewResult {
        if (!isSafUriAvailable(uriString)) {
            return PlaybackPreviewResult(
                started = false,
                note = "Imported file \"$label\" is no longer available on storage; falling back to System Default.",
            )
        }
        return runCatching {
            val clampedGain = gain.coerceIn(0.05f, 1.0f)
            val player = MediaPlayer().apply {
                setAudioAttributes(attributes)
                setDataSource(context, Uri.parse(uriString))
                setVolume(clampedGain, clampedGain)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                }
                prepare()
                start()
            }
            activeMediaPlayer = player
            val durMs = runCatching { player.duration.toLong() }.getOrDefault(3_000L).coerceIn(1_000L, 12_000L)
            PlaybackPreviewResult(
                started = true,
                note = "Playing imported \"$label\" at $streamPct% volume.",
                durationMs = durMs,
            )
        }.getOrElse { err ->
            PlaybackPreviewResult(false, "Could not play imported file: ${err.message ?: err.javaClass.simpleName}")
        }
    }

    private fun buildQuietRuleAudioAttributes(useAlarmUsage: Boolean): AudioAttributes {
        return if (useAlarmUsage) {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        } else {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        }
    }

    private fun buildAudioAttributes(isRingtone: Boolean, auditionOnMedia: Boolean): AudioAttributes {
        return if (auditionOnMedia) {
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        } else {
            AudioAttributes.Builder()
                .setUsage(
                    if (isRingtone) AudioAttributes.USAGE_NOTIFICATION_RINGTONE
                    else AudioAttributes.USAGE_NOTIFICATION,
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        }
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

    companion object {
        const val QUIET_VIBRATE_NOTIFICATION_ID = 73_901
    }
}
