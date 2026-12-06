package com.example.poc.platform

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import com.example.MainActivity
import com.example.poc.domain.CapabilityStatus

data class DndApplyOutcome(
    val applied: Boolean,
    val verifiedActive: Boolean,
    val ownedRuleId: String?,
    val statusNote: String,
    val capabilityStatus: CapabilityStatus,
)

/**
 * Native Android DND / AutomaticZenRule POC adapter using public SDK APIs only.
 *
 * Non-destructive ownership guarantee:
 * - Creates, toggles, and removes ONLY Quietie's own AutomaticZenRule (`quietie://zen/manual`).
 * - Never deletes or overwrites other user/OEM DND rules.
 * - Verifies live OS state after applying instead of assuming success.
 */
class DndZenRuleAdapter(private val context: Context) {

    private val notificationManager: NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    fun isPolicyAccessGranted(): Boolean {
        return runCatching { notificationManager?.isNotificationPolicyAccessGranted == true }
            .getOrDefault(false)
    }

    fun currentInterruptionFilterLabel(): String {
        val filter = runCatching { notificationManager?.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
        return when (filter) {
            NotificationManager.INTERRUPTION_FILTER_ALL -> "All (Normal)"
            NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "Priority DND"
            NotificationManager.INTERRUPTION_FILTER_NONE -> "Total silence"
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> "Alarms only"
            else -> "Unknown"
        }
    }

    fun openPolicyAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun enableQuietRule(
        existingOwnedRuleId: String?,
        allowStarredCallers: Boolean = true,
        allowAlarms: Boolean = true,
        allowMedia: Boolean = true,
    ): DndApplyOutcome {
        val nm = notificationManager ?: return DndApplyOutcome(
            applied = false,
            verifiedActive = false,
            ownedRuleId = existingOwnedRuleId,
            statusNote = "NotificationManager unavailable on this device.",
            capabilityStatus = CapabilityStatus.UNSUPPORTED,
        )

        if (!isPolicyAccessGranted()) {
            return DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "Do Not Disturb access not granted. Review Health Check.",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }

        return runCatching {
            val conditionId = Uri.parse(QUIETIE_CONDITION_URI)
            val rule = buildQuietieRule(
                conditionId = conditionId,
                enabled = true,
                allowStarredCallers = allowStarredCallers,
                allowAlarms = allowAlarms,
                allowMedia = allowMedia,
            )

            var ruleId = existingOwnedRuleId
            if (ruleId != null) {
                val existing = nm.getAutomaticZenRule(ruleId)
                if (existing != null) {
                    nm.updateAutomaticZenRule(ruleId, rule)
                } else {
                    ruleId = nm.addAutomaticZenRule(rule)
                }
            } else {
                ruleId = nm.addAutomaticZenRule(rule)
            }

            if (ruleId == null) {
                return DndApplyOutcome(
                    applied = false,
                    verifiedActive = false,
                    ownedRuleId = null,
                    statusNote = "Android rejected AutomaticZenRule creation.",
                    capabilityStatus = CapabilityStatus.LIMITED,
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val activeCondition = Condition(
                    conditionId,
                    "Quietie active",
                    Condition.STATE_TRUE,
                )
                nm.setAutomaticZenRuleState(ruleId, activeCondition)
            }

            // Read back state from Android to avoid false active claims
            val verifiedRule = nm.getAutomaticZenRule(ruleId)
            val verified = verifiedRule != null && verifiedRule.isEnabled
            val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                CapabilityStatus.SUPPORTED
            } else {
                CapabilityStatus.LIMITED
            }
            DndApplyOutcome(
                applied = true,
                verifiedActive = verified,
                ownedRuleId = ruleId,
                statusNote = if (verified) {
                    "Quietie AutomaticZenRule active (API ${Build.VERSION.SDK_INT})."
                } else {
                    "Rule written, waiting for Android DND confirmation."
                },
                capabilityStatus = status,
            )
        }.getOrElse { error ->
            DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "DND apply restricted by OS: ${error.message ?: error.javaClass.simpleName}",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }
    }

    fun disableOwnedRule(existingOwnedRuleId: String?): DndApplyOutcome {
        val nm = notificationManager ?: return DndApplyOutcome(
            applied = false,
            verifiedActive = false,
            ownedRuleId = existingOwnedRuleId,
            statusNote = "NotificationManager unavailable.",
            capabilityStatus = CapabilityStatus.UNSUPPORTED,
        )
        if (!isPolicyAccessGranted()) {
            return DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "DND access revoked; cannot update owned rule.",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }
        if (existingOwnedRuleId.isNullOrBlank()) {
            return DndApplyOutcome(
                applied = true,
                verifiedActive = false,
                ownedRuleId = null,
                statusNote = "No active Quietie Zen rule to disable.",
                capabilityStatus = CapabilityStatus.SUPPORTED,
            )
        }

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val offCondition = Condition(
                    Uri.parse(QUIETIE_CONDITION_URI),
                    "Quietie off",
                    Condition.STATE_FALSE,
                )
                nm.setAutomaticZenRuleState(existingOwnedRuleId, offCondition)
            }
            val existing = nm.getAutomaticZenRule(existingOwnedRuleId)
            if (existing != null) {
                existing.isEnabled = false
                nm.updateAutomaticZenRule(existingOwnedRuleId, existing)
            }
            DndApplyOutcome(
                applied = true,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "Quietie Zen rule paused; external DND rules untouched.",
                capabilityStatus = CapabilityStatus.SUPPORTED,
            )
        }.getOrElse { error ->
            DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "Could not disable owned rule: ${error.message ?: error.javaClass.simpleName}",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }
    }

    /**
     * Permanently removes ONLY Quietie's owned AutomaticZenRule during Restore Original Settings.
     */
    fun removeOwnedRule(existingOwnedRuleId: String?): DndApplyOutcome {
        val nm = notificationManager ?: return DndApplyOutcome(
            applied = false,
            verifiedActive = false,
            ownedRuleId = null,
            statusNote = "NotificationManager unavailable.",
            capabilityStatus = CapabilityStatus.UNSUPPORTED,
        )
        if (!isPolicyAccessGranted() || existingOwnedRuleId.isNullOrBlank()) {
            return DndApplyOutcome(
                applied = existingOwnedRuleId.isNullOrBlank(),
                verifiedActive = false,
                ownedRuleId = null,
                statusNote = if (existingOwnedRuleId.isNullOrBlank()) {
                    "No owned Quietie DND rule existed."
                } else {
                    "DND access missing; open Android DND settings to remove Quietie rule manually."
                },
                capabilityStatus = if (isPolicyAccessGranted()) CapabilityStatus.SUPPORTED else CapabilityStatus.LIMITED,
            )
        }

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                nm.setAutomaticZenRuleState(
                    existingOwnedRuleId,
                    Condition(Uri.parse(QUIETIE_CONDITION_URI), "Quietie restored", Condition.STATE_FALSE),
                )
            }
            val removed = nm.removeAutomaticZenRule(existingOwnedRuleId)
            DndApplyOutcome(
                applied = removed,
                verifiedActive = false,
                ownedRuleId = if (removed) null else existingOwnedRuleId,
                statusNote = if (removed) {
                    "Removed Quietie AutomaticZenRule; external DND rules untouched."
                } else {
                    "Owned rule was already absent or could not be removed."
                },
                capabilityStatus = CapabilityStatus.SUPPORTED,
            )
        }.getOrElse { error ->
            DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "Remove failed: ${error.message ?: error.javaClass.simpleName}",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }
    }

    fun hasOwnedRuleRegistered(ruleId: String?): Boolean {
        if (ruleId.isNullOrBlank() || !isPolicyAccessGranted()) return false
        return runCatching { notificationManager?.getAutomaticZenRule(ruleId) != null }
            .getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun buildQuietieRule(
        conditionId: Uri,
        enabled: Boolean,
        allowStarredCallers: Boolean,
        allowAlarms: Boolean,
        allowMedia: Boolean,
    ): AutomaticZenRule {
        val configActivity = ComponentName(context, MainActivity::class.java)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val policy = buildZenPolicy(allowStarredCallers, allowAlarms, allowMedia)
            AutomaticZenRule.Builder(QUIETIE_RULE_NAME, conditionId)
                .setConfigurationActivity(configActivity)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setZenPolicy(policy)
                .setEnabled(enabled)
                .setTriggerDescription("Managed locally by Quietie")
                .build()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val policy = buildZenPolicy(allowStarredCallers, allowAlarms, allowMedia)
            AutomaticZenRule(
                QUIETIE_RULE_NAME,
                null,
                configActivity,
                conditionId,
                policy,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                enabled,
            )
        } else {
            AutomaticZenRule(
                QUIETIE_RULE_NAME,
                configActivity,
                conditionId,
                NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                enabled,
            )
        }
    }

    private fun buildZenPolicy(
        allowStarredCallers: Boolean,
        allowAlarms: Boolean,
        allowMedia: Boolean,
    ): ZenPolicy {
        val builder = ZenPolicy.Builder()
            .allowAlarms(allowAlarms)
            .allowMedia(allowMedia)
            .allowSystem(false)
            .allowReminders(false)
            .allowEvents(false)
            .allowRepeatCallers(false) // Explicitly NO repeated-call bypass per Quietie spec

        if (allowStarredCallers) {
            builder.allowCalls(ZenPolicy.PEOPLE_TYPE_STARRED)
        } else {
            builder.allowCalls(ZenPolicy.PEOPLE_TYPE_NONE)
        }
        return builder.build()
    }

    companion object {
        const val QUIETIE_RULE_NAME = "Quietie"
        const val QUIETIE_CONDITION_URI = "quietie://zen/manual"
    }
}
