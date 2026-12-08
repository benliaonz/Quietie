package com.example.poc.permission

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.poc.platform.DndZenRuleAdapter
import com.example.poc.platform.QuietieNotificationListenerService
import kotlinx.coroutines.delay

data class FunctionalCheckResult(
    val passed: Boolean,
    val ownedRuleId: String?,
    val userDisabledRule: Boolean = false,
    val headline: String,
    val detail: String,
    val permission: ManagedPermission = ManagedPermission.DND_CORE,
)

/**
 * Level C Functional Verification Engine (V1.2 Section 12).
 *
 * Performs disclosed, reversible checks of Quietie's own capabilities without fabricating
 * real third-party notification or cellular call proof.
 */
class FunctionalVerificationEngine(
    private val context: Context,
    private val dndAdapter: DndZenRuleAdapter,
) {

    /**
     * Safely verifies Quietie's own AutomaticZenRule by registering/updating it,
     * activating STATE_TRUE, confirming Android's live rule state, and restoring the
     * caller's previous Quiet/Normal state cleanly.
     */
    suspend fun runSafeDndRoundTripCheck(
        existingOwnedRuleId: String?,
        keepQuietActiveAfterCheck: Boolean,
        allowRepairDisabledRule: Boolean = false,
    ): FunctionalCheckResult {
        if (!dndAdapter.isPolicyAccessGranted()) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = existingOwnedRuleId,
                headline = "Do Not Disturb access required",
                detail = "Grant Do Not Disturb access before Quietie can verify its rule.",
            )
        }

        val inspection = dndAdapter.inspectOwnedRuleState(existingOwnedRuleId)
        if (inspection.userDisabledRule && !allowRepairDisabledRule) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = inspection.ownedRuleId,
                userDisabledRule = true,
                headline = "Quietie rule is paused in Android",
                detail = "Quietie's Android rule is paused. Tap Re-enable Quietie rule to restore it cleanly.",
            )
        }

        val activateOutcome = if (allowRepairDisabledRule && inspection.userDisabledRule) {
            dndAdapter.repairAndEnableQuietRule(
                existingOwnedRuleId = inspection.ownedRuleId,
                allowStarredCallers = true,
                allowAllCallers = false,
            )
        } else {
            dndAdapter.enableQuietRule(
                existingOwnedRuleId = inspection.ownedRuleId,
                allowStarredCallers = true,
                allowAllCallers = false,
                respectUserDisabledRule = !allowRepairDisabledRule,
            )
        }

        if (activateOutcome.userDisabledRule) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = activateOutcome.ownedRuleId,
                userDisabledRule = true,
                headline = "Quietie rule is paused in Android",
                detail = activateOutcome.statusNote,
            )
        }

        if (!activateOutcome.applied || !activateOutcome.verifiedActive || activateOutcome.ownedRuleId == null) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = activateOutcome.ownedRuleId,
                headline = "Could not verify DND rule activation",
                detail = activateOutcome.statusNote,
            )
        }

        // Brief settle window to read back Android's live AutomaticZenRule state
        delay(120L)
        val verifiedState = dndAdapter.isOwnedRuleLiveActive(activateOutcome.ownedRuleId)

        if (!keepQuietActiveAfterCheck) {
            dndAdapter.disableOwnedRule(activateOutcome.ownedRuleId)
        }

        return if (verifiedState) {
            FunctionalCheckResult(
                passed = true,
                ownedRuleId = activateOutcome.ownedRuleId,
                headline = "DND rule verified",
                detail = if (keepQuietActiveAfterCheck) {
                    "Quietie's AutomaticZenRule activated and confirmed live."
                } else {
                    "Quietie activated, verified, and cleanly restored Normal mode."
                },
            )
        } else {
            FunctionalCheckResult(
                passed = false,
                ownedRuleId = activateOutcome.ownedRuleId,
                headline = "Android did not confirm rule state",
                detail = "Permission is granted, but Android did not report Quietie's rule as active. Check OEM Mode restrictions.",
            )
        }
    }

    /**
     * Disclosed, local-only Notification Listener self-test (Level C).
     * Requires POST_NOTIFICATIONS (Tier 2 on-demand) and active listener binding.
     * Clearly reports that this tests Quietie's listener connection only—not 3P app suppression.
     */
    suspend fun runLocalListenerSelfTest(): FunctionalCheckResult {
        if (!QuietieNotificationListenerService.isEnabledInSettings(context)) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = null,
                headline = "Notification access not granted",
                detail = "Grant Notification access on Quietie's Android toggle page first.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )
        }
        if (!QuietieNotificationListenerService.isConnected.value) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = null,
                headline = "Listener service disconnected",
                detail = "Permission is granted, but the listener is not bound yet. Tap Reconnect first.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )
        }
        val canPost = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!canPost) {
            return FunctionalCheckResult(
                passed = false,
                ownedRuleId = null,
                headline = "Notification posting permission needed",
                detail = "Allow Quietie to post one silent local test notification to verify the listener.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )
        }

        val nm = context.getSystemService(NotificationManager::class.java)
            ?: return FunctionalCheckResult(
                passed = false,
                ownedRuleId = null,
                headline = "NotificationManager unavailable",
                detail = "System notification service is unavailable.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )

        val beforeTs = QuietieNotificationListenerService.lastSelfTestObservedAtMillis.value
        val channel = NotificationChannel(
            SELF_TEST_CHANNEL_ID,
            "Quietie local verification",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setSound(null, null)
            enableVibration(false)
            description = "Used only when you run a local Notification Listener self-test."
        }
        nm.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(context, SELF_TEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quietie_logo)
            .setContentTitle("Quietie listener check")
            .setContentText("Verifying on-device listener connection.")
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(2_500L)
            .build()

        runCatching { nm.notify(SELF_TEST_NOTIFICATION_ID, notification) }
        delay(650L)
        runCatching { nm.cancel(SELF_TEST_NOTIFICATION_ID) }

        val observed = QuietieNotificationListenerService.lastSelfTestObservedAtMillis.value > beforeTs
        return if (observed) {
            FunctionalCheckResult(
                passed = true,
                ownedRuleId = null,
                headline = "Listener self-test passed",
                detail = "Quietie observed its silent local test event. Note: real third-party app sounds still depend on Android channel settings.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )
        } else {
            FunctionalCheckResult(
                passed = false,
                ownedRuleId = null,
                headline = "Self-test not observed yet",
                detail = "The test event was posted and cleared, but the listener callback did not arrive. Try Reconnect.",
                permission = ManagedPermission.NOTIFICATION_LISTENER,
            )
        }
    }

    companion object {
        const val SELF_TEST_CHANNEL_ID = "quietie_local_verification"
        const val SELF_TEST_NOTIFICATION_ID = 9402
    }
}
