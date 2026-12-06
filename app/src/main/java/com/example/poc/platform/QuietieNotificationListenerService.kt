package com.example.poc.platform

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.domain.DedupDecision
import com.example.poc.domain.NotificationDedupGuard
import com.example.poc.domain.NotificationEventMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Stage B POC NotificationListenerService.
 *
 * Strict Privacy & Safety Guarantees:
 * - Reads ONLY package metadata (key, packageName, postTime, ongoing/group flags).
 * - NEVER reads, inspects, or stores notification text, title, sender message body, or tickerText.
 * - NEVER cancels or reposts third-party app notifications.
 * - Deduplicates rapid updates and ignores ongoing/group summary events before logging local P1 metadata.
 */
class QuietieNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dedupGuard = NotificationDedupGuard()

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        logLocalMetadata(
            targetLabel = "Notification Listener",
            statusBadge = "Bound",
            summary = "Listener connected (P1 package metadata only; no message text stored).",
        )
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        logLocalMetadata(
            targetLabel = "Notification Listener",
            statusBadge = "Disconnected",
            summary = "Listener unbound by Android; health status updated.",
        )
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        // Ignore Quietie's own package
        if (sbn.packageName == packageName) return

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
            logLocalMetadata(
                targetLabel = metadata.packageName,
                statusBadge = "Observed (P1)",
                summary = "Notification event observed for ${metadata.packageName} (content unread; no cancel/repost).",
            )
        }
    }

    override fun onDestroy() {
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun logLocalMetadata(targetLabel: String, statusBadge: String, summary: String) {
        serviceScope.launch {
            runCatching {
                val dao = QuietiePocDatabase.getInstance(applicationContext).activityLogDao()
                dao.insert(
                    PocActivityLogEntity(
                        timestampMillis = System.currentTimeMillis(),
                        category = "LISTENER",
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
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _lastObservedPackage = MutableStateFlow<String?>(null)
        val lastObservedPackage: StateFlow<String?> = _lastObservedPackage.asStateFlow()

        fun isEnabledInSettings(context: Context): Boolean {
            val flat = runCatching {
                Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            }.getOrNull().orEmpty()
            val expected = ComponentName(context, QuietieNotificationListenerService::class.java)
            return flat.split(":").any { token ->
                val parsed = ComponentName.unflattenFromString(token)
                parsed == expected || token.contains(QuietieNotificationListenerService::class.java.name)
            }
        }

        fun openListenerSettingsIntent(): Intent {
            return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
