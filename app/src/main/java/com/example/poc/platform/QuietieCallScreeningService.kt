package com.example.poc.platform

import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.data.QuietieStateStore
import com.example.poc.domain.EffectiveModeState
import com.example.stagea.AlertBehavior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Google Play–compliant CallScreeningService (requires ROLE_CALL_SCREENING; zero READ_CALL_LOG).
 *
 * Enforces Quietie's per-contact incoming call rules while Quiet mode is active:
 * - RING / Emergency: allows ringtone normally (`setSilenceCall(false)`).
 * - VIBRATE: silences the system ringtone (`setSilenceCall(true)`) and plays a clean pulsing
 *   haptic cadence while the call is ringing, stopping immediately when answered or ended.
 * - SILENT: silences the call completely without rejecting it (`setSilenceCall(true)`).
 * - Unmatched callers: follows Quiet profile's `All other callers` rule (`SILENT` vs `SYSTEM_DEFAULT`).
 */
@RequiresApi(Build.VERSION_CODES.Q)
class QuietieCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val incomingRaw = callDetails.handle?.schemeSpecificPart.orEmpty()
        serviceScope.launch {
            val response = evaluateIncomingCall(incomingRaw)
            respondToCall(callDetails, response)
        }
    }

    private suspend fun evaluateIncomingCall(incomingRaw: String): CallResponse {
        val stateStore = QuietieStateStore(applicationContext)
        val liveState = stateStore.readSnapshot()
        val dndActive = DndZenRuleAdapter(applicationContext).isSystemDndActive()
        val isQuietActive = liveState.effectiveMode == EffectiveModeState.QUIET ||
            liveState.effectiveMode == EffectiveModeState.LIMITED ||
            dndActive

        // Never interfere when Quietie is in Normal mode and DND is off
        if (!isQuietActive) {
            return CallResponse.Builder().build()
        }

        val db = QuietiePocDatabase.getInstance(applicationContext)
        val activeContacts = runCatching {
            db.managedContactDao().getAllOnce().filter { !it.pausedByFreeCap }
        }.getOrDefault(emptyList())

        val matched = activeContacts.firstOrNull { contact ->
            phoneNumbersMatch(incomingRaw, contact.phoneNumber) ||
                (contact.secondaryPhoneNumber.isNotBlank() && phoneNumbersMatch(incomingRaw, contact.secondaryPhoneNumber))
        }

        if (matched != null) {
            val behavior = runCatching { AlertBehavior.valueOf(matched.behaviorName) }
                .getOrDefault(AlertBehavior.DEFAULT)

            val repeatBreakthrough = matched.repeatCallerBreakthrough &&
                (behavior == AlertBehavior.SILENT || behavior == AlertBehavior.VIBRATE || (behavior == AlertBehavior.DEFAULT && !matched.isVip)) &&
                RepeatCallerBreakthroughTracker.peekIsRepeatWithinWindow(matched.contactId)

            if (repeatBreakthrough) {
                logCallDecision(db, matched.displayName, "Repeat Call", "2nd call within 3 min broke through Quiet mode.")
                return CallResponse.Builder()
                    .setDisallowCall(false)
                    .setSilenceCall(false)
                    .build()
            }

            return when (behavior) {
                AlertBehavior.VIBRATE -> {
                    logCallDecision(db, matched.displayName, "Vibrate", "Silenced ringtone and triggered Vibrate-only pulse.")
                    if (!QuietieNotificationListenerService.isConnected.value) {
                        startRingingVibrationPulse()
                    }
                    CallResponse.Builder()
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .setSilenceCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                }

                AlertBehavior.SILENT -> {
                    logCallDecision(db, matched.displayName, "Silent", "Silenced incoming call without rejecting.")
                    CallResponse.Builder()
                        .setDisallowCall(false)
                        .setRejectCall(false)
                        .setSilenceCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(false)
                        .build()
                }

                AlertBehavior.RING -> {
                    logCallDecision(db, matched.displayName, "Ring", "Allowed incoming call to ring normally.")
                    CallResponse.Builder()
                        .setDisallowCall(false)
                        .setSilenceCall(false)
                        .build()
                }

                AlertBehavior.DEFAULT -> {
                    if (matched.isVip) {
                        logCallDecision(db, matched.displayName, "Emergency", "Allowed emergency contact call.")
                        CallResponse.Builder().setSilenceCall(false).build()
                    } else {
                        evaluateOtherCallersFallback(db, matched.displayName)
                    }
                }
            }
        }

        return evaluateOtherCallersFallback(db, "Other caller")
    }

    private suspend fun evaluateOtherCallersFallback(
        db: QuietiePocDatabase,
        targetLabel: String,
    ): CallResponse {
        val quietProfile = runCatching { db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" } }.getOrNull()
        val silenceOthers = quietProfile?.otherCallersPolicy != "SYSTEM_DEFAULT"
        return if (silenceOthers) {
            logCallDecision(db, targetLabel, "Silent", "Applied 'All other callers: Silent' policy.")
            CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSilenceCall(true)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build()
        } else {
            logCallDecision(db, targetLabel, "Default", "Applied 'All other callers: System default' policy.")
            CallResponse.Builder().setSilenceCall(false).build()
        }
    }

    /**
     * Pulses a clean tactile vibration while Android is ringing (AudioManager.MODE_RINGTONE),
     * automatically canceling as soon as the call is answered, declined, or times out.
     */
    private fun startRingingVibrationPulse() {
        val vibrator = resolveVibrator() ?: return
        if (!runCatching { vibrator.hasVibrator() }.getOrDefault(false)) return
        val audioManager = getSystemService(AudioManager::class.java)

        serviceScope.launch {
            runCatching {
                // Wait briefly for telecom to enter MODE_RINGTONE
                delay(250L)
                val pulsePattern = longArrayOf(0L, 420L, 260L, 420L)
                val pulseAmps = intArrayOf(0, 210, 0, 210)
                val maxCycles = 12 // ~20s upper safety cap
                for (cycle in 0 until maxCycles) {
                    val mode = audioManager?.mode ?: AudioManager.MODE_RINGTONE
                    if (cycle > 0 && mode != AudioManager.MODE_RINGTONE) {
                        vibrator.cancel()
                        break
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val effect = if (vibrator.hasAmplitudeControl()) {
                            VibrationEffect.createWaveform(pulsePattern, pulseAmps, -1)
                        } else {
                            VibrationEffect.createWaveform(pulsePattern, -1)
                        }
                        val attrs = android.os.VibrationAttributes.Builder()
                            .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                            .build()
                        vibrator.vibrate(effect, attrs)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val effect = if (vibrator.hasAmplitudeControl()) {
                            VibrationEffect.createWaveform(pulsePattern, pulseAmps, -1)
                        } else {
                            VibrationEffect.createWaveform(pulsePattern, -1)
                        }
                        vibrator.vibrate(effect)
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(pulsePattern, -1)
                    }
                    // Poll during pause so answering stops vibration quickly
                    repeat(5) {
                        delay(350L)
                        val m = audioManager?.mode ?: AudioManager.MODE_NORMAL
                        if (m == AudioManager.MODE_IN_CALL || m == AudioManager.MODE_IN_COMMUNICATION || (cycle > 0 && m == AudioManager.MODE_NORMAL)) {
                            vibrator.cancel()
                            return@launch
                        }
                    }
                }
                vibrator.cancel()
            }
        }
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private suspend fun logCallDecision(
        db: QuietiePocDatabase,
        targetLabel: String,
        badge: String,
        summary: String,
    ) {
        runCatching {
            val dao = db.activityLogDao()
            dao.insert(
                PocActivityLogEntity(
                    timestampMillis = System.currentTimeMillis(),
                    category = "CALL",
                    targetLabel = targetLabel,
                    statusBadge = badge,
                    summary = summary,
                ),
            )
            dao.trimToRetentionLimit()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        /**
         * Matches two phone numbers robustly across country codes, spaces, dashes, and parentheses
         * by comparing normalized digits (exact match or trailing 8+ digits).
         */
        fun phoneNumbersMatch(incoming: String, saved: String): Boolean {
            val a = normalizeDigits(incoming)
            val b = normalizeDigits(saved)
            if (a.length < 6 || b.length < 6) return false
            if (a == b) return true
            val tailLen = minOf(a.length, b.length).coerceAtMost(9)
            return tailLen >= 7 && a.takeLast(tailLen) == b.takeLast(tailLen)
        }

        fun normalizeDigits(raw: String): String = raw.filter { it.isDigit() }
    }
}
