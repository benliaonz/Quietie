package com.example.poc.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.poc.domain.CapabilityStatus
import com.example.poc.domain.PocCapabilityItem
import com.example.poc.domain.VerificationSource

data class DeviceEnvironmentSnapshot(
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val dndGranted: Boolean,
    val interruptionFilterLabel: String,
    val listenerEnabledInSettings: Boolean,
    val listenerBoundLive: Boolean,
    val readContactsGranted: Boolean,
    val usageAccessGranted: Boolean,
    val callScreeningRoleHeld: Boolean,
    val pinWidgetSupported: Boolean,
    val launcherAppCount: Int,
    val hardwareAudioHaptics: AudioHapticHardwareInfo,
    val appNotificationsEnabled: Boolean = true,
)

/**
 * Probes live Android capabilities and produces honest Stage B status badges
 * (`SUPPORTED`, `LIMITED`, `UNSUPPORTED`, `UNKNOWN`) without fabricating device outcomes.
 */
class PocCapabilityProbe(
    private val context: Context,
    private val dndAdapter: DndZenRuleAdapter,
    private val audioHapticAdapter: AudioHapticPocAdapter,
    private val appsContactsAdapter: InstalledAppsAndContactsAdapter,
) {

    fun snapshotEnvironment(): DeviceEnvironmentSnapshot {
        val postGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        val notifEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(true)
        return DeviceEnvironmentSnapshot(
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty().ifBlank { "Unknown" },
            model = Build.MODEL.orEmpty().ifBlank { "Unknown" },
            dndGranted = dndAdapter.isPolicyAccessGranted(),
            interruptionFilterLabel = dndAdapter.currentInterruptionFilterLabel(),
            listenerEnabledInSettings = QuietieNotificationListenerService.isEnabledInSettings(context),
            listenerBoundLive = QuietieNotificationListenerService.isConnected.value,
            readContactsGranted = appsContactsAdapter.isReadContactsGranted(),
            usageAccessGranted = appsContactsAdapter.isUsageAccessGranted(),
            callScreeningRoleHeld = appsContactsAdapter.isCallScreeningRoleHeld(),
            pinWidgetSupported = QuietieMiniWidgetProvider.isRequestPinSupported(context),
            launcherAppCount = appsContactsAdapter.queryLauncherApps().size,
            hardwareAudioHaptics = audioHapticAdapter.probeHardware(),
            appNotificationsEnabled = postGranted && notifEnabled,
        )
    }

    fun buildCapabilityReport(env: DeviceEnvironmentSnapshot = snapshotEnvironment()): List<PocCapabilityItem> {
        val dndStatus = when {
            env.dndGranted && env.sdkInt >= Build.VERSION_CODES.Q -> CapabilityStatus.SUPPORTED
            env.dndGranted -> CapabilityStatus.LIMITED
            else -> CapabilityStatus.LIMITED
        }
        val listenerStatus = when {
            env.listenerBoundLive -> CapabilityStatus.LIMITED
            env.listenerEnabledInSettings -> CapabilityStatus.LIMITED
            else -> CapabilityStatus.LIMITED
        }
        val hapticStatus = when {
            env.hardwareAudioHaptics.hasVibrator && env.hardwareAudioHaptics.hasAmplitudeControl -> CapabilityStatus.SUPPORTED
            env.hardwareAudioHaptics.hasVibrator -> CapabilityStatus.LIMITED
            else -> CapabilityStatus.UNSUPPORTED
        }
        val widgetPinStatus = if (env.pinWidgetSupported) CapabilityStatus.SUPPORTED else CapabilityStatus.LIMITED

        return listOf(
            PocCapabilityItem(
                id = "poc_dnd_zen_rule",
                title = "DND / AutomaticZenRule (API ${env.sdkInt})",
                status = dndStatus,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = if (env.dndGranted) {
                    "Policy access granted · Filter: ${env.interruptionFilterLabel}. Quietie manages only its own AutomaticZenRule."
                } else {
                    "Policy access not granted yet. Tap to open Android Do Not Disturb settings."
                },
                fallbackProposal = "If DND access is revoked or OEM restricts Zen rules, show Check/Limited and open Health Check.",
                actionLabel = if (env.dndGranted) "Granted" else "Grant ›",
            ),
            PocCapabilityItem(
                id = "poc_notification_listener",
                title = "Notification Listener (P1 Metadata)",
                status = listenerStatus,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = when {
                    env.listenerBoundLive -> "Connected live · Package metadata only, zero message text stored. Note: Android cannot suppress another app's native notification channel sound without cancel/repost (double-sound risk)."
                    env.listenerEnabledInSettings -> "Enabled in Settings, awaiting OS bind. Package metadata only."
                    else -> "Not enabled. Required for app notification observation (zero content stored)."
                },
                fallbackProposal = "Do NOT cancel/repost third-party notifications. Guide users to Android notification channel sound settings where double-sound occurs.",
                actionLabel = if (env.listenerEnabledInSettings) "Enabled" else "Open ›",
            ),
            PocCapabilityItem(
                id = "poc_contacts_calls",
                title = "Contacts, Caller Control & Vibrate-Only Calls",
                status = if (env.callScreeningRoleHeld) CapabilityStatus.SUPPORTED else CapabilityStatus.LIMITED,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = if (env.callScreeningRoleHeld) {
                    "Call Screening role active · Per-contact Ring, Vibrate-only, and Silent rules apply to incoming calls during Quiet."
                } else {
                    "Zero-permission phone contact picker ready. Enable Caller Control (ROLE_CALL_SCREENING) so Vibrate and Silent rules apply to incoming calls."
                },
                fallbackProposal = "Without Call Screening role, Android DND only allows starred callers or silences all callers.",
                actionLabel = if (env.callScreeningRoleHeld) "Active" else "Enable ›",
            ),
            PocCapabilityItem(
                id = "poc_per_contact_vibration_messaging",
                title = "Per-Contact Vibration & SMS/WhatsApp/WeChat Sender Rules",
                status = CapabilityStatus.UNSUPPORTED,
                verificationSource = VerificationSource.JVM_VERIFIED,
                summary = "Public Android SDKs do not provide reliable per-contact call vibration or third-party per-sender alert overrides.",
                fallbackProposal = "Keep strictly read-only / unavailable in PE-03; never ship unverified interactive toggles.",
                actionLabel = "Read-only",
            ),
            PocCapabilityItem(
                id = "poc_sound_haptics",
                title = "Local Sound & 8 Haptic Patterns",
                status = hapticStatus,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = "Ringer: ${env.hardwareAudioHaptics.ringerModeLabel} · Notif vol ${env.hardwareAudioHaptics.notificationVolumePercent}% · Vibrator: ${env.hardwareAudioHaptics.hasVibrator} · Amplitude control: ${env.hardwareAudioHaptics.hasAmplitudeControl}.",
                fallbackProposal = "Respect system volume & ringer mode strictly; fall back to timing-only waveforms when amplitude control is absent.",
                actionLabel = "Test ›",
            ),
            PocCapabilityItem(
                id = "poc_widget_qs_tile",
                title = "1×1 Widget & Quick Settings Tile",
                status = widgetPinStatus,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = "Pin prompt API: ${if (env.pinWidgetSupported) "Supported by launcher" else "Not supported (EX-02 manual guide active)"}. Quick Settings Tile registered.",
                fallbackProposal = "When launcher blocks requestPinAppWidget, immediately show EX-02 4-step manual guide. Physical OEM launcher persistence requires device testing.",
                actionLabel = if (env.pinWidgetSupported) "Pin 1×1 ›" else "Guide ›",
            ),
            PocCapabilityItem(
                id = "poc_installed_apps_discovery",
                title = "Visible Launcher Apps Discovery",
                status = CapabilityStatus.SUPPORTED,
                verificationSource = VerificationSource.DEVICE_PROBE_LIVE,
                summary = "Found ${env.launcherAppCount} visible launcher apps using Play-compliant <queries> (zero QUERY_ALL_PACKAGES). Optional Usage Access: ${if (env.usageAccessGranted) "Granted" else "Off"}.",
                fallbackProposal = "Deterministic local app list works without Usage Access; optional Usage Access improves ordering only if user opts in.",
                actionLabel = "${env.launcherAppCount} apps",
            ),
            PocCapabilityItem(
                id = "poc_schedule_restore",
                title = "Schedule, Manual Override & Compare-Before-Restore",
                status = CapabilityStatus.LIMITED,
                verificationSource = VerificationSource.JVM_VERIFIED,
                summary = "Overnight schedules, overlap detection, manual-wins override, and compare-before-restore verified in JVM/Robolectric. Uses inexact AlarmManager (Doze delay possible; avoids SCHEDULE_EXACT_ALARM).",
                fallbackProposal = "Reconcile on boot/time/timezone changes and app foreground; warn about OEM battery optimization in Health Check.",
                actionLabel = "Restore ›",
            ),
        )
    }
}
