package com.example.poc.platform

import android.app.Notification
import android.app.NotificationManager
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.poc.data.ManagedAppEntity
import com.example.poc.data.ManagedContactEntity
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.data.QuietieStateStore
import com.example.poc.domain.DedupDecision
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.HapticPatternSpec
import com.example.poc.domain.NotificationDedupGuard
import com.example.poc.domain.NotificationEventMetadata
import com.example.poc.permission.FunctionalVerificationEngine
import com.example.poc.permission.PermissionIntentRouter
import com.example.stagea.AlertBehavior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Android 15+ NotificationListenerService with V1.2 health monitoring & privacy guarantees.
 *
 * Strict Privacy & Safety Guarantees:
 * - For all third-party apps (WeChat, WhatsApp, etc.): reads ONLY package metadata
 *   (key, packageName, postTime, ongoing/group flags). NEVER reads, inspects, or stores
 *   notification text, title, sender message body, or tickerText.
 * - For system Dialer incoming call notifications (`CATEGORY_CALL`): matches caller display
 *   name or digits strictly in-memory against user-configured Quietie contacts so per-contact
 *   Silent/Vibrate/Ring rules work for saved contacts (which Android Telecom skips in
 *   third-party CallScreeningService). NEVER persists or logs raw notification text or numbers.
 * - NEVER cancels or reposts third-party app notifications.
 * - Separates Permission Granted (`NotificationManager.isNotificationListenerAccessGranted`)
 *   from live service binding (`onListenerConnected` / `onListenerDisconnected`).
 * - Provides rate-limited `requestRebind()` recovery to prevent uncontrolled retry loops.
 */
class QuietieNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dedupGuard = NotificationDedupGuard()
    private val audioHapticAdapter by lazy { AudioHapticPocAdapter(applicationContext) }
    private val stateStore by lazy { QuietieStateStore(applicationContext) }

    private val callLock = Any()
    private var callSessionCounter: Long = 0L

    @Volatile
    private var activeCallSessionId: Long = 0L

    @Volatile
    private var activeCallSessionStartedAtMillis: Long = 0L

    private val activeCallKeys: MutableSet<String> = mutableSetOf()
    private val answerIntentKeys: MutableSet<String> = mutableSetOf()

    @Volatile
    private var activeCallAlertJob: Job? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        _disconnectCount.value = 0
        autoRebindAttempts = 0
        serviceScope.launch {
            runCatching {
                QuietiePocCoordinator(applicationContext).refreshActiveDndPolicyIfQuiet()
            }
        }
        logLocalMetadata(
            targetLabel = "Notification Listener",
            statusBadge = "Bound",
            summary = "Listener connected live (P1 package metadata only; zero message text stored).",
        )
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        _disconnectCount.value = _disconnectCount.value + 1
        stopActiveCallAlert()
        logLocalMetadata(
            targetLabel = "Notification Listener",
            statusBadge = "Disconnected",
            summary = "Listener unbound by Android; health status updated.",
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        // Detect Quietie's own silent Level C self-test notification without logging third-party text
        if (sbn.packageName == packageName) {
            if (sbn.id == FunctionalVerificationEngine.SELF_TEST_NOTIFICATION_ID) {
                _lastSelfTestObservedAtMillis.value = System.currentTimeMillis()
                logLocalMetadata(
                    targetLabel = "Local Self-Test",
                    statusBadge = "Observed",
                    summary = "Listener observed Quietie's silent local verification event.",
                )
            }
            return
        }

        // System Dialer incoming calls are ongoing notifications and must be handled before
        // dedupGuard skips ongoing notifications so per-contact Silent/Vibrate/Ring works
        // reliably for saved contacts as well as unknown callers.
        if (IncomingCallContactMatcher.isDialerPackage(sbn.packageName)) {
            handleDialerNotification(sbn)
            return
        }

        val flags = sbn.notification?.flags ?: 0
        val metadata = NotificationEventMetadata(
            stableKey = sbn.key ?: "${sbn.packageName}:${sbn.id}",
            packageName = sbn.packageName,
            postTimeMillis = sbn.postTime,
            isOngoing = sbn.isOngoing || (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0,
            isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0,
        )

        val decision = dedupGuard.evaluate(metadata, nowMillis = System.currentTimeMillis())
        _lastObservedPackage.value = metadata.packageName

        if (decision == DedupDecision.PROCESS) {
            serviceScope.launch {
                handleQuietAppRuleIfActive(metadata.packageName)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return
        val key = sbn.key ?: "${sbn.packageName}:${sbn.id}"
        val shouldStop = synchronized(callLock) {
            val wasTracked = activeCallKeys.remove(key)
            answerIntentKeys.remove(key)
            wasTracked && activeCallKeys.isEmpty()
        }
        if (shouldStop) {
            stopActiveCallAlert()
        }
    }

    private fun handleDialerNotification(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        val stableKey = sbn.key ?: "${sbn.packageName}:${sbn.id}"
        val audioMode = getSystemService(AudioManager::class.java)?.mode ?: AudioManager.MODE_NORMAL
        val category = notification.category

        // Missed call notification means ringing ended -> stop any active call alert
        if (category == Notification.CATEGORY_MISSED_CALL) {
            stopActiveCallAlert()
            return
        }

        val extras = notification.extras
        val hasAnswerIntent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            extras?.containsKey(Notification.EXTRA_ANSWER_INTENT) == true
        val hasHangUpIntent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            extras?.containsKey(Notification.EXTRA_HANG_UP_INTENT) == true
        val hasFullScreenIntent = notification.fullScreenIntent != null
        val isInActiveCall = audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_IN_COMMUNICATION
        val isOngoingAnsweredCallStyle = hasHangUpIntent && !hasAnswerIntent

        if (isInActiveCall || isOngoingAnsweredCallStyle) {
            stopActiveCallAlert()
            return
        }

        // If a tracked incoming-call notification transitioned away from having both
        // answer intent & fullScreenIntent while not in MODE_RINGTONE, don't kill other keys,
        // only stop if all tracked keys transitioned (or handled by onNotificationRemoved).
        val isRingingSignal = hasAnswerIntent ||
            hasFullScreenIntent ||
            audioMode == AudioManager.MODE_RINGTONE ||
            category == Notification.CATEGORY_CALL

        if (!isRingingSignal) {
            return
        }

        val now = System.currentTimeMillis()
        val newSessionId: Long = synchronized(callLock) {
            activeCallKeys.add(stableKey)
            if (hasAnswerIntent || hasFullScreenIntent) {
                answerIntentKeys.add(stableKey)
            }
            // Deduplicate multi-notification bursts (e.g., Google Dialer + InCallUI posting
            // back-to-back within the same second for the same ringing call) WITHOUT overwriting
            // or canceling the active session's ringtone/vibration!
            if (activeCallSessionId != 0L && (now - activeCallSessionStartedAtMillis) < 25_000L) {
                return
            }
            callSessionCounter += 1L
            activeCallSessionId = callSessionCounter
            activeCallSessionStartedAtMillis = now
            callSessionCounter
        }

        // Extract caller candidates strictly in-memory for local contact rule matching ONLY.
        // Never persisted or written to logs.
        val inMemoryCandidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val callPerson = runCatching {
                    @Suppress("DEPRECATION")
                    extras?.getParcelable<Person>(Notification.EXTRA_CALL_PERSON)
                }.getOrNull()
                callPerson?.name?.toString()?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.takeIf { it.isNotBlank() }?.let { add(it) }
            extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.takeIf { it.isNotBlank() }?.let { add(it) }
            extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.takeIf { it.isNotBlank() }?.let { add(it) }
        }

        _lastObservedPackage.value = sbn.packageName

        serviceScope.launch {
            handleQuietIncomingCall(newSessionId, inMemoryCandidates)
        }
    }

    private suspend fun handleQuietIncomingCall(
        sessionId: Long,
        inMemoryCandidates: List<String>,
    ) {
        val liveState = runCatching { stateStore.readSnapshot() }.getOrNull()
        if (liveState?.effectiveMode != EffectiveModeState.QUIET) {
            return
        }

        val db = QuietiePocDatabase.getInstance(applicationContext)
        val activeContacts = runCatching {
            db.managedContactDao().getAllOnce().filter { !it.pausedByFreeCap }
        }.getOrDefault(emptyList())

        val matched = IncomingCallContactMatcher.findMatch(inMemoryCandidates, activeContacts)
        val quietProfile = runCatching {
            db.profileDao().getAllOnce().firstOrNull { it.id == "quiet" }
        }.getOrNull()
        val otherCallersSystemDefault = quietProfile?.otherCallersPolicy == "SYSTEM_DEFAULT"

        if (matched == null) {
            // If otherCallersPolicy == SYSTEM_DEFAULT, DND allows system ringtone natively.
            // If SILENT, DND (PEOPLE_TYPE_NONE) keeps it silent.
            logLocalMetadata(
                targetLabel = "Other caller",
                statusBadge = if (otherCallersSystemDefault) "System default" else "Silenced",
                summary = if (otherCallersSystemDefault) {
                    "Incoming call followed 'All other callers: System default'."
                } else {
                    "Incoming call silenced by Quietie DND ('All other callers: Silent')."
                },
                category = "CALL",
            )
            return
        }

        val behavior = runCatching { AlertBehavior.valueOf(matched.behaviorName) }
            .getOrDefault(AlertBehavior.DEFAULT)

        val isRepeatBreakthrough = matched.repeatCallerBreakthrough &&
            (behavior == AlertBehavior.SILENT || behavior == AlertBehavior.VIBRATE || (behavior == AlertBehavior.DEFAULT && !matched.isVip)) &&
            RepeatCallerBreakthroughTracker.recordAndCheckBreakthrough(matched.contactId)

        if (isRepeatBreakthrough) {
            val customUri = runCatching {
                db.customAudioAssetDao().getAllOnce()
                    .firstOrNull { it.kind == "RINGTONE" && it.displayName == matched.ringtoneName }
                    ?.uriString
            }.getOrNull()
            val res = audioHapticAdapter.startQuietCallRingtone(
                ringtoneLabel = matched.ringtoneName,
                customUriString = customUri,
                preQuietRingerModeLabel = liveState.preQuietRingerModeLabel,
                preQuietVolumePercent = liveState.preQuietRingVolumePercent,
                forceOverrideSound = matched.overrideSoundSettings,
                preQuietVerifiedOutsideDnd = liveState.preQuietVerifiedOutsideDnd,
            )
            if (res.started) {
                startCallRingtoneWatchdog(sessionId)
            } else {
                startCallVibrationLoop(sessionId)
            }
            logLocalMetadata(
                targetLabel = matched.displayName,
                statusBadge = if (res.started) "Repeat Call · ${matched.ringtoneName}" else "Repeat Vibrate",
                summary = "${matched.displayName}: 2nd call within 3 min broke through Quiet (${res.note}).",
                category = "CALL",
            )
            return
        }

        when (behavior) {
            AlertBehavior.SILENT -> {
                stopActiveCallAlert(clearSession = false)
                logLocalMetadata(
                    targetLabel = matched.displayName,
                    statusBadge = "Silenced",
                    summary = "${matched.displayName}: incoming call kept silent in Quiet mode.",
                    category = "CALL",
                )
            }

            AlertBehavior.VIBRATE -> {
                startCallVibrationLoop(sessionId)
                logLocalMetadata(
                    targetLabel = matched.displayName,
                    statusBadge = "Vibrated",
                    summary = "${matched.displayName}: silenced system ringtone and pulsed Quietie call vibration.",
                    category = "CALL",
                )
            }

            AlertBehavior.RING -> {
                val customUri = runCatching {
                    db.customAudioAssetDao().getAllOnce()
                        .firstOrNull { it.kind == "RINGTONE" && it.displayName == matched.ringtoneName }
                        ?.uriString
                }.getOrNull()
                val res = audioHapticAdapter.startQuietCallRingtone(
                    ringtoneLabel = matched.ringtoneName,
                    customUriString = customUri,
                    preQuietRingerModeLabel = liveState.preQuietRingerModeLabel,
                    preQuietVolumePercent = liveState.preQuietRingVolumePercent,
                    forceOverrideSound = matched.overrideSoundSettings,
                    preQuietVerifiedOutsideDnd = liveState.preQuietVerifiedOutsideDnd,
                )
                if (res.started) {
                    startCallRingtoneWatchdog(sessionId)
                    logLocalMetadata(
                        targetLabel = matched.displayName,
                        statusBadge = "Ring · ${matched.ringtoneName}",
                        summary = "${matched.displayName}: ${res.note}",
                        category = "CALL",
                    )
                } else {
                    // Phone hardware was on Vibrate/Silent without override -> vibrate so caller isn't missed
                    startCallVibrationLoop(sessionId)
                    logLocalMetadata(
                        targetLabel = matched.displayName,
                        statusBadge = "Vibrated (Fallback)",
                        summary = "${matched.displayName}: ${res.note}",
                        category = "CALL",
                    )
                }
            }

            AlertBehavior.DEFAULT -> {
                if (matched.isVip) {
                    val res = audioHapticAdapter.startQuietCallRingtone(
                        ringtoneLabel = matched.ringtoneName,
                        customUriString = null,
                        preQuietRingerModeLabel = liveState.preQuietRingerModeLabel,
                        preQuietVolumePercent = liveState.preQuietRingVolumePercent,
                        forceOverrideSound = matched.overrideSoundSettings,
                        preQuietVerifiedOutsideDnd = liveState.preQuietVerifiedOutsideDnd,
                    )
                    if (res.started) {
                        startCallRingtoneWatchdog(sessionId)
                    } else {
                        startCallVibrationLoop(sessionId)
                    }
                    logLocalMetadata(
                        targetLabel = matched.displayName,
                        statusBadge = if (res.started) "Emergency · ${matched.ringtoneName}" else "Emergency Vibrate",
                        summary = "${matched.displayName}: ${res.note}",
                        category = "CALL",
                    )
                } else {
                    logLocalMetadata(
                        targetLabel = matched.displayName,
                        statusBadge = if (otherCallersSystemDefault) "System default" else "Silenced",
                        summary = "${matched.displayName}: followed Quiet default caller policy.",
                        category = "CALL",
                    )
                }
            }
        }
    }

    private fun startCallRingtoneWatchdog(sessionId: Long) {
        activeCallAlertJob?.cancel()
        val audioManager = getSystemService(AudioManager::class.java)
        activeCallAlertJob = serviceScope.launch {
            val startedAt = System.currentTimeMillis()
            while (isActive && activeCallSessionId == sessionId) {
                delay(250L)
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed >= 28_000L) break
                val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
                if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION) {
                    break
                }
                if (elapsed >= 1_800L && !anyTrackedCallNotificationActive()) {
                    break
                }
            }
            if (activeCallSessionId == sessionId) {
                stopActiveCallAlert()
            }
        }
    }

    private fun startCallVibrationLoop(sessionId: Long) {
        activeCallAlertJob?.cancel()
        val vibrator = resolveVibrator() ?: return
        if (!runCatching { vibrator.hasVibrator() }.getOrDefault(false)) return
        val audioManager = getSystemService(AudioManager::class.java)

        // Fire first strong pulse immediately before scheduling follow-up cycles
        vibrateSingleCallPulse(vibrator)

        activeCallAlertJob = serviceScope.launch {
            runCatching {
                val startedAt = System.currentTimeMillis()
                for (cycle in 0 until 14) {
                    if (cycle > 0) {
                        if (!isActive || activeCallSessionId != sessionId) break
                        val elapsed = System.currentTimeMillis() - startedAt
                        if (elapsed >= 28_000L) break
                        val mode = audioManager?.mode ?: AudioManager.MODE_NORMAL
                        if (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION) break
                        if (elapsed >= 1_800L && !anyTrackedCallNotificationActive()) break
                        vibrateSingleCallPulse(vibrator)
                    }

                    repeat(7) {
                        delay(250L)
                        if (!isActive || activeCallSessionId != sessionId) {
                            vibrator.cancel()
                            return@launch
                        }
                        val m = audioManager?.mode ?: AudioManager.MODE_NORMAL
                        if (m == AudioManager.MODE_IN_CALL || m == AudioManager.MODE_IN_COMMUNICATION) {
                            vibrator.cancel()
                            return@launch
                        }
                        val elapsedNow = System.currentTimeMillis() - startedAt
                        if (elapsedNow >= 1_800L && !anyTrackedCallNotificationActive()) {
                            vibrator.cancel()
                            return@launch
                        }
                    }
                }
                vibrator.cancel()
            }
            if (activeCallSessionId == sessionId) {
                stopActiveCallAlert()
            }
        }
    }

    private fun vibrateSingleCallPulse(@Suppress("UNUSED_PARAMETER") vibrator: Vibrator) {
        runCatching {
            audioHapticAdapter.playQuietCallVibrationPulse()
        }
    }

    private fun anyTrackedCallNotificationActive(): Boolean {
        val tracked = synchronized(callLock) { activeCallKeys.toSet() }
        if (tracked.isEmpty()) return false
        return runCatching {
            val live = activeNotifications ?: return true
            live.any { it.key in tracked }
        }.getOrDefault(true)
    }

    private fun stopActiveCallAlert(clearSession: Boolean = true) {
        activeCallAlertJob?.cancel()
        activeCallAlertJob = null
        if (clearSession) {
            synchronized(callLock) {
                activeCallSessionId = 0L
                activeCallSessionStartedAtMillis = 0L
                activeCallKeys.clear()
                answerIntentKeys.clear()
            }
        }
        runCatching { audioHapticAdapter.stopAll() }
        runCatching { resolveVibrator()?.cancel() }
    }

    private fun resolveVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private suspend fun handleQuietAppRuleIfActive(incomingPackage: String) {
        val liveState = runCatching { stateStore.readSnapshot() }.getOrNull()
        if (liveState?.effectiveMode != EffectiveModeState.QUIET) {
            logLocalMetadata(
                targetLabel = incomingPackage,
                statusBadge = "Observed (Normal)",
                summary = "Notification observed in Normal mode for $incomingPackage (no Quiet override).",
            )
            return
        }

        val db = QuietiePocDatabase.getInstance(applicationContext)
        val activeRules = runCatching {
            db.managedAppDao().getAllOnce().filter { !it.pausedByFreeCap }
        }.getOrDefault(emptyList())

        val matched = AppRulePackageMatcher.findMatch(incomingPackage, activeRules)
        if (matched == null) {
            logLocalMetadata(
                targetLabel = incomingPackage,
                statusBadge = "Silenced (DND)",
                summary = "Unmanaged app $incomingPackage kept quiet by Quietie DND rule.",
            )
            return
        }

        when (matched.behaviorName) {
            "VIBRATE" -> {
                val pattern = HapticPatternSpec.fromDisplayName(matched.hapticName)
                val res = audioHapticAdapter.playQuietRuleHaptic(pattern)
                logLocalMetadata(
                    targetLabel = matched.displayName,
                    statusBadge = if (res.started) "Vibrated" else "Quiet",
                    summary = "${matched.displayName} ($incomingPackage): ${res.note}",
                )
            }
            "RING" -> {
                val customUri = runCatching {
                    db.customAudioAssetDao().getAllOnce()
                        .firstOrNull { it.kind == "NOTIFICATION" && it.displayName == matched.soundName }
                        ?.uriString
                }.getOrNull()
                val res = audioHapticAdapter.playQuietRuleTone(
                    toneLabel = matched.soundName,
                    customUriString = customUri,
                    preQuietRingerModeLabel = liveState.preQuietRingerModeLabel,
                    preQuietVolumePercent = liveState.preQuietRingVolumePercent,
                    preQuietVerifiedOutsideDnd = liveState.preQuietVerifiedOutsideDnd,
                )
                if (!res.started) {
                    // Only fall back to alert-strength vibration if hardware mode prevented sound
                    val pattern = HapticPatternSpec.fromDisplayName(matched.hapticName)
                    audioHapticAdapter.playQuietRuleHaptic(pattern)
                }
                logLocalMetadata(
                    targetLabel = matched.displayName,
                    statusBadge = if (res.started) "Ring · ${matched.soundName}" else "Ring Skipped",
                    summary = "${matched.displayName} ($incomingPackage): ${res.note}",
                )
            }
            else -> {
                logLocalMetadata(
                    targetLabel = matched.displayName,
                    statusBadge = "Silenced",
                    summary = "${matched.displayName} ($incomingPackage) kept silent by Quietie DND.",
                )
            }
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
        stopActiveCallAlert()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun logLocalMetadata(
        targetLabel: String,
        statusBadge: String,
        summary: String,
        category: String = "LISTENER",
    ) {
        serviceScope.launch {
            runCatching {
                val dao = QuietiePocDatabase.getInstance(applicationContext).activityLogDao()
                dao.insert(
                    PocActivityLogEntity(
                        timestampMillis = System.currentTimeMillis(),
                        category = category,
                        targetLabel = targetLabel,
                        statusBadge = statusBadge,
                        summary = summary,
                    ),
                )
                dao.trimToRetentionLimit()
            }
        }
    }

    companion object {
        private const val AUTO_REBIND_COOLDOWN_MS = 15_000L
        private const val MAX_AUTO_REBIND_ATTEMPTS = 2

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastObservedPackage = MutableStateFlow<String?>(null)
        val lastObservedPackage: StateFlow<String?> = _lastObservedPackage.asStateFlow()

        private val _lastSelfTestObservedAtMillis = MutableStateFlow(0L)
        val lastSelfTestObservedAtMillis: StateFlow<Long> = _lastSelfTestObservedAtMillis.asStateFlow()

        private val _disconnectCount = MutableStateFlow(0)
        val disconnectCount: StateFlow<Int> = _disconnectCount.asStateFlow()

        @Volatile
        private var lastAutoRebindAtMillis: Long = 0L

        @Volatile
        private var autoRebindAttempts: Int = 0

        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, QuietieNotificationListenerService::class.java)

        /**
         * Authoritative documented Android API check (V1.2 Section 10).
         */
        fun isEnabledInSettings(context: Context): Boolean {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return false
            return runCatching {
                nm.isNotificationListenerAccessGranted(componentName(context))
            }.getOrDefault(false)
        }

        /**
         * Shortest supported Notification Access intent via PermissionIntentRouter:
         * ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS + EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
         * falling back to ACTION_NOTIFICATION_LISTENER_SETTINGS only if unsupported.
         */
        fun openListenerSettingsIntent(context: Context): Intent {
            return PermissionIntentRouter(context).resolveNotificationListenerRoute().intent
                ?: Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
        }

        /**
         * Guarded automatic rebind recovery (rate-limited to prevent uncontrolled retry loops).
         */
        fun requestRebindIfNeeded(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
            if (!isEnabledInSettings(context) || _isConnected.value) return false
            if (autoRebindAttempts >= MAX_AUTO_REBIND_ATTEMPTS) return false
            if (nowMillis - lastAutoRebindAtMillis < AUTO_REBIND_COOLDOWN_MS) return false
            lastAutoRebindAtMillis = nowMillis
            autoRebindAttempts += 1
            return runCatching {
                requestRebind(componentName(context))
                true
            }.getOrDefault(false)
        }

        /**
         * Explicit user-initiated reconnect action from recovery UI / Diagnostics.
         */
        fun requestRebindManually(context: Context): Boolean {
            if (!isEnabledInSettings(context)) return false
            lastAutoRebindAtMillis = System.currentTimeMillis()
            return runCatching {
                requestRebind(componentName(context))
                true
            }.getOrDefault(false)
        }
    }
}

/**
 * Maps real Android package names (e.g., com.tencent.mm, com.whatsapp) to managed app rules,
 * including both user-picked installed package IDs and built-in seeded starter aliases.
 */
object AppRulePackageMatcher {
    private val aliasToPackages: Map<String, Set<String>> = mapOf(
        "wechat" to setOf("com.tencent.mm"),
        "whatsapp" to setOf("com.whatsapp", "com.whatsapp.w4b"),
        "gmail" to setOf("com.google.android.gm"),
        "calendar" to setOf(
            "com.google.android.calendar",
            "com.coloros.calendar",
            "com.oneplus.calendar",
            "com.android.calendar",
            "com.samsung.android.calendar",
        ),
        "telegram" to setOf("org.telegram.messenger", "org.telegram.messenger.web"),
        "instagram" to setOf("com.instagram.android"),
        "slack" to setOf("com.Slack"),
        "outlook" to setOf("com.microsoft.office.outlook"),
        "messages" to setOf(
            "com.google.android.apps.messaging",
            "com.android.mms",
            "com.coloros.mms",
            "com.samsung.android.messaging",
        ),
    )

    fun matches(incomingPackage: String, rulePackageOrAlias: String): Boolean {
        if (incomingPackage.equals(rulePackageOrAlias, ignoreCase = true)) return true
        val mapped = aliasToPackages[rulePackageOrAlias.lowercase()] ?: return false
        return mapped.any { it.equals(incomingPackage, ignoreCase = true) }
    }

    fun findMatch(incomingPackage: String, rules: List<ManagedAppEntity>): ManagedAppEntity? {
        return rules.firstOrNull { matches(incomingPackage, it.packageName) }
    }
}

/**
 * Pure, in-memory matcher for system Dialer incoming call notifications against
 * user-configured [ManagedContactEntity] rules.
 *
 * Strictly in-memory: callers pass ephemeral candidate strings from incoming call
 * notifications and never log or persist raw caller text or numbers.
 */
object IncomingCallContactMatcher {
    private val dialerPackages: Set<String> = setOf(
        "com.google.android.dialer",
        "com.android.incallui",
        "com.oplus.incallui",
        "com.coloros.incallui",
        "com.oneplus.incallui",
        "com.samsung.android.incallui",
        "com.samsung.android.dialer",
        "com.android.dialer",
        "com.android.server.telecom",
        "com.miui.incallui",
        "com.huawei.contacts",
    )

    fun isDialerPackage(packageName: String): Boolean {
        val lower = packageName.lowercase()
        return lower in dialerPackages ||
            lower.endsWith(".incallui") ||
            lower.endsWith(".dialer")
    }

    fun findMatch(
        candidates: List<String>,
        contacts: List<ManagedContactEntity>,
    ): ManagedContactEntity? {
        val cleaned = candidates
            .map { normalizeWhitespace(it) }
            .filter { it.isNotEmpty() }
        if (cleaned.isEmpty() || contacts.isEmpty()) return null

        // Pass 1: exact case-insensitive displayName OR preserved systemContactName match
        for (contact in contacts) {
            val candidateNames = listOf(contact.displayName, contact.systemContactName)
                .map { normalizeWhitespace(it) }
                .filter { it.isNotEmpty() }
                .distinct()
            if (candidateNames.any { targetName -> cleaned.any { it.equals(targetName, ignoreCase = true) } }) {
                return contact
            }
        }

        // Pass 2: normalized phone number match (primary OR secondary phone number)
        for (contact in contacts) {
            val phones = listOf(contact.phoneNumber, contact.secondaryPhoneNumber).filter { it.isNotBlank() }
            if (phones.any { saved -> cleaned.any { QuietieCallScreeningService.phoneNumbersMatch(it, saved) } }) {
                return contact
            }
        }

        // Pass 3: displayName or systemContactName contained inside a formatted dialer header
        for (contact in contacts) {
            val candidateNames = listOf(contact.displayName, contact.systemContactName)
                .map { normalizeWhitespace(it) }
                .filter { it.length >= 3 }
                .distinct()
            if (candidateNames.any { targetName -> cleaned.any { it.contains(targetName, ignoreCase = true) } }) {
                return contact
            }
        }

        return null
    }

    private fun normalizeWhitespace(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ")
}

/**
 * In-memory sliding 3-minute window for Repeat Caller breakthrough.
 * Stores only contactId -> epochMillis in RAM (zero call-log persistence).
 */
object RepeatCallerBreakthroughTracker {
    const val WINDOW_MS = 3 * 60 * 1000L
    private val lastCallTimestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()

    fun peekIsRepeatWithinWindow(
        contactId: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val prev = lastCallTimestamps[contactId] ?: return false
        return (nowMillis - prev) in 1L..WINDOW_MS
    }

    fun recordAndCheckBreakthrough(
        contactId: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): Boolean {
        val prev = lastCallTimestamps.put(contactId, nowMillis)
        return prev != null && (nowMillis - prev) in 1L..WINDOW_MS
    }

    fun clearForTesting() {
        lastCallTimestamps.clear()
    }
}

