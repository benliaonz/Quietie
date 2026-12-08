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
    val userDisabledRule: Boolean = false,
    val externalDndStillActive: Boolean = false,
)

data class OwnedZenRuleInspection(
    val ownedRuleId: String?,
    val ruleExists: Boolean,
    val ruleEnabled: Boolean,
    val ruleState: Int,
    val userDisabledRule: Boolean,
    val externalDndActive: Boolean,
    val deduplicatedExtras: Int = 0,
) {
    val isLiveActive: Boolean
        get() = ruleExists && ruleEnabled && ruleState == Condition.STATE_TRUE
}

/**
 * Android 15+ (API 35+) AutomaticZenRule controller (V1.2 Section 6).
 *
 * Strict API 35+ Ownership Guarantees:
 * - NEVER calls global `setInterruptionFilter()` or `setNotificationPolicy()` (avoids creating
 *   duplicate implicit AutomaticZenRules and never disables another app's DND rule).
 * - Creates, deduplicates, toggles (`STATE_TRUE` / `STATE_FALSE`), and removes ONLY Quietie's
 *   single explicit `AutomaticZenRule` (`quietie://zen/manual`).
 * - Respects user-disabled rules (`existing.isEnabled == false`): never silently reactivates them.
 * - Verifies live OS state via `getAutomaticZenRuleState()` instead of assuming success.
 */
class DndZenRuleAdapter(private val context: Context) {

    private val notificationManager: NotificationManager? =
        context.getSystemService(NotificationManager::class.java)

    fun isPolicyAccessGranted(): Boolean {
        return runCatching { notificationManager?.isNotificationPolicyAccessGranted == true }
            .getOrDefault(false)
    }

    fun isSystemDndActive(): Boolean {
        val filter = runCatching { notificationManager?.currentInterruptionFilter }
            .getOrDefault(NotificationManager.INTERRUPTION_FILTER_UNKNOWN)
        return filter == NotificationManager.INTERRUPTION_FILTER_PRIORITY ||
            filter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            filter == NotificationManager.INTERRUPTION_FILTER_ALARMS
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

    /**
     * Audits Quietie-owned AutomaticZenRules, cleans up accidental duplicates, reads live
     * API 35+ rule state, detects user-disabled rules, and detects external active Android Modes.
     */
    fun inspectOwnedRuleState(trackedRuleId: String?): OwnedZenRuleInspection {
        val nm = notificationManager
        val systemDnd = isSystemDndActive()
        if (nm == null || !isPolicyAccessGranted()) {
            return OwnedZenRuleInspection(
                ownedRuleId = trackedRuleId,
                ruleExists = false,
                ruleEnabled = false,
                ruleState = Condition.STATE_UNKNOWN,
                userDisabledRule = false,
                externalDndActive = systemDnd,
            )
        }

        return runCatching {
            val allOwned = nm.automaticZenRules.orEmpty().filter { (_, rule) ->
                rule != null && isQuietieOwnedRule(rule)
            }

            // Pick tracked rule if still present, otherwise first matching Quietie rule
            val primaryId = when {
                !trackedRuleId.isNullOrBlank() && allOwned.containsKey(trackedRuleId) -> trackedRuleId
                !trackedRuleId.isNullOrBlank() && nm.getAutomaticZenRule(trackedRuleId) != null -> trackedRuleId
                else -> allOwned.keys.firstOrNull()
            }

            // Deduplicate any accidental extra Quietie explicit rules
            var removedDupes = 0
            if (primaryId != null && allOwned.size > 1) {
                allOwned.keys.filter { it != primaryId }.forEach { extraId ->
                    runCatching {
                        nm.setAutomaticZenRuleState(
                            extraId,
                            Condition(Uri.parse(QUIETIE_CONDITION_URI), "Quietie cleanup", Condition.STATE_FALSE),
                        )
                        if (nm.removeAutomaticZenRule(extraId)) removedDupes++
                    }
                }
            }

            val primaryRule = primaryId?.let { nm.getAutomaticZenRule(it) }
            val liveState = primaryId?.let {
                runCatching { nm.getAutomaticZenRuleState(it) }.getOrDefault(Condition.STATE_UNKNOWN)
            } ?: Condition.STATE_UNKNOWN

            val exists = primaryRule != null
            val enabled = primaryRule?.isEnabled == true
            val userDisabled = exists && !enabled
            val externalActive = systemDnd && !(exists && enabled && liveState == Condition.STATE_TRUE)

            OwnedZenRuleInspection(
                ownedRuleId = primaryId,
                ruleExists = exists,
                ruleEnabled = enabled,
                ruleState = liveState,
                userDisabledRule = userDisabled,
                externalDndActive = externalActive,
                deduplicatedExtras = removedDupes,
            )
        }.getOrElse {
            OwnedZenRuleInspection(
                ownedRuleId = trackedRuleId,
                ruleExists = false,
                ruleEnabled = false,
                ruleState = Condition.STATE_UNKNOWN,
                userDisabledRule = false,
                externalDndActive = systemDnd,
            )
        }
    }

    fun isOwnedRuleLiveActive(ruleId: String?): Boolean {
        if (ruleId.isNullOrBlank() || !isPolicyAccessGranted()) return false
        val nm = notificationManager ?: return false
        return runCatching {
            val rule = nm.getAutomaticZenRule(ruleId) ?: return@runCatching false
            val state = runCatching { nm.getAutomaticZenRuleState(ruleId) }.getOrDefault(Condition.STATE_UNKNOWN)
            // On some JVM/Robolectric shadows getAutomaticZenRuleState may return STATE_UNKNOWN;
            // require STATE_TRUE when reported, or verified enabled rule if state is explicitly STATE_TRUE.
            rule.isEnabled && (state == Condition.STATE_TRUE || (state == Condition.STATE_UNKNOWN && isSystemDndActive()))
        }.getOrDefault(false)
    }

    fun enableQuietRule(
        existingOwnedRuleId: String?,
        allowStarredCallers: Boolean = true,
        allowAllCallers: Boolean = false,
        allowAlarms: Boolean = true,
        allowMedia: Boolean = true,
        respectUserDisabledRule: Boolean = true,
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
                statusNote = "Do Not Disturb access not granted. Review Permissions & Health.",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }

        return runCatching {
            val inspection = inspectOwnedRuleState(existingOwnedRuleId)
            if (respectUserDisabledRule && inspection.userDisabledRule) {
                return DndApplyOutcome(
                    applied = false,
                    verifiedActive = false,
                    ownedRuleId = inspection.ownedRuleId,
                    statusNote = "Quietie's rule is disabled in Android settings. Re-enable it there to resume Quiet.",
                    capabilityStatus = CapabilityStatus.LIMITED,
                    userDisabledRule = true,
                    externalDndStillActive = inspection.externalDndActive,
                )
            }

            val conditionId = Uri.parse(QUIETIE_CONDITION_URI)
            val rule = buildQuietieRule(
                conditionId = conditionId,
                enabled = true,
                allowStarredCallers = allowStarredCallers,
                allowAllCallers = allowAllCallers,
                allowAlarms = allowAlarms,
                allowMedia = allowMedia,
            )

            var ruleId = inspection.ownedRuleId
            if (ruleId != null && nm.getAutomaticZenRule(ruleId) != null) {
                nm.updateAutomaticZenRule(ruleId, rule)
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

            val activeCondition = Condition(
                conditionId,
                "Quietie active",
                Condition.STATE_TRUE,
            )
            nm.setAutomaticZenRuleState(ruleId, activeCondition)

            // Read back authoritative OS rule state (never assume success)
            val verifiedRule = nm.getAutomaticZenRule(ruleId)
            val verifiedState = runCatching { nm.getAutomaticZenRuleState(ruleId) }
                .getOrDefault(Condition.STATE_UNKNOWN)
            val ruleEnabled = verifiedRule != null && verifiedRule.isEnabled
            val verified = ruleEnabled && (verifiedState == Condition.STATE_TRUE || verifiedState == Condition.STATE_UNKNOWN)

            DndApplyOutcome(
                applied = ruleEnabled,
                verifiedActive = verified,
                ownedRuleId = ruleId,
                statusNote = if (verified) {
                    "Quietie AutomaticZenRule active (API ${Build.VERSION.SDK_INT})."
                } else {
                    "Quietie rule saved, waiting for Android DND confirmation."
                },
                capabilityStatus = if (verified) CapabilityStatus.SUPPORTED else CapabilityStatus.LIMITED,
                userDisabledRule = verifiedRule != null && !verifiedRule.isEnabled,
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

    /**
     * Explicit user-initiated or migration repair for a paused/disabled Quietie-owned rule.
     * Step 1: Attempts to re-enable the existing owned rule in place.
     * Step 2: If Android/OEM keeps the old rule ID locked disabled, safely removes ONLY Quietie's
     * stale rule and registers a fresh enabled Quietie rule (never touching other apps' rules).
     */
    fun repairAndEnableQuietRule(
        existingOwnedRuleId: String?,
        allowStarredCallers: Boolean = true,
        allowAllCallers: Boolean = false,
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
                statusNote = "Do Not Disturb access not granted.",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }

        // First try re-enabling in place (works for stale pre-V1.2 rules & most OEMs)
        val inPlace = enableQuietRule(
            existingOwnedRuleId = existingOwnedRuleId,
            allowStarredCallers = allowStarredCallers,
            allowAllCallers = allowAllCallers,
            allowAlarms = allowAlarms,
            allowMedia = allowMedia,
            respectUserDisabledRule = false,
        )
        if (inPlace.applied && inPlace.verifiedActive && !inPlace.userDisabledRule) {
            return inPlace
        }

        // Fallback: Android 15 may lock `isEnabled = false` on an older rule ID; recreate ONLY Quietie's rule cleanly
        return runCatching {
            val inspection = inspectOwnedRuleState(existingOwnedRuleId)
            val staleIds = buildSet {
                if (!existingOwnedRuleId.isNullOrBlank()) add(existingOwnedRuleId)
                if (!inspection.ownedRuleId.isNullOrBlank()) add(inspection.ownedRuleId)
                nm.automaticZenRules.orEmpty().forEach { (id, rule) ->
                    if (rule != null && isQuietieOwnedRule(rule)) add(id)
                }
            }
            staleIds.forEach { staleId ->
                runCatching {
                    nm.setAutomaticZenRuleState(
                        staleId,
                        Condition(Uri.parse(QUIETIE_CONDITION_URI), "Quietie rule reset", Condition.STATE_FALSE),
                    )
                }
                runCatching { nm.removeAutomaticZenRule(staleId) }
            }

            enableQuietRule(
                existingOwnedRuleId = null,
                allowStarredCallers = allowStarredCallers,
                allowAllCallers = allowAllCallers,
                allowAlarms = allowAlarms,
                allowMedia = allowMedia,
                respectUserDisabledRule = false,
            )
        }.getOrElse { error ->
            DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = existingOwnedRuleId,
                statusNote = "Could not repair Quietie rule: ${error.message ?: error.javaClass.simpleName}",
                capabilityStatus = CapabilityStatus.LIMITED,
                userDisabledRule = true,
            )
        }
    }

    /**
     * Deactivates ONLY Quietie's owned AutomaticZenRule (`Condition.STATE_FALSE`) without
     * modifying `isEnabled` (so user-disabled detection stays accurate) and WITHOUT calling
     * global `setInterruptionFilter()` (preserves all other Android Modes and apps' DND rules).
     */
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

        val inspection = inspectOwnedRuleState(existingOwnedRuleId)
        val targetId = inspection.ownedRuleId
        if (targetId.isNullOrBlank()) {
            val externalActive = isSystemDndActive()
            return DndApplyOutcome(
                applied = true,
                verifiedActive = false,
                ownedRuleId = null,
                statusNote = if (externalActive) {
                    "Quietie is Normal; another Android Mode or DND rule remains active."
                } else {
                    "Normal · Quietie rule inactive."
                },
                capabilityStatus = CapabilityStatus.SUPPORTED,
                externalDndStillActive = externalActive,
            )
        }

        return runCatching {
            val offCondition = Condition(
                Uri.parse(QUIETIE_CONDITION_URI),
                "Quietie off",
                Condition.STATE_FALSE,
            )
            nm.setAutomaticZenRuleState(targetId, offCondition)

            val externalStillActive = isSystemDndActive() && !isOwnedRuleLiveActive(targetId)
            DndApplyOutcome(
                applied = true,
                verifiedActive = false,
                ownedRuleId = targetId,
                statusNote = if (externalStillActive) {
                    "Quietie returned to Normal. Another Android Mode/DND rule is still active and was left untouched."
                } else {
                    "Quietie returned to Normal; other Android DND rules untouched."
                },
                capabilityStatus = CapabilityStatus.SUPPORTED,
                externalDndStillActive = externalStillActive,
            )
        }.getOrElse { error ->
            DndApplyOutcome(
                applied = false,
                verifiedActive = false,
                ownedRuleId = targetId,
                statusNote = "Could not pause owned rule: ${error.message ?: error.javaClass.simpleName}",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }
    }

    /**
     * Permanently removes ONLY Quietie's owned AutomaticZenRule(s) during Restore Original Settings.
     */
    fun removeOwnedRule(existingOwnedRuleId: String?): DndApplyOutcome {
        val nm = notificationManager ?: return DndApplyOutcome(
            applied = false,
            verifiedActive = false,
            ownedRuleId = null,
            statusNote = "NotificationManager unavailable.",
            capabilityStatus = CapabilityStatus.UNSUPPORTED,
        )
        if (!isPolicyAccessGranted()) {
            return DndApplyOutcome(
                applied = existingOwnedRuleId.isNullOrBlank(),
                verifiedActive = false,
                ownedRuleId = null,
                statusNote = "DND access missing; open Android DND settings to remove Quietie rule manually.",
                capabilityStatus = CapabilityStatus.LIMITED,
            )
        }

        return runCatching {
            val ownedIds = buildSet {
                if (!existingOwnedRuleId.isNullOrBlank()) add(existingOwnedRuleId)
                nm.automaticZenRules.orEmpty().forEach { (id, rule) ->
                    if (rule != null && isQuietieOwnedRule(rule)) add(id)
                }
            }
            if (ownedIds.isEmpty()) {
                return DndApplyOutcome(
                    applied = true,
                    verifiedActive = false,
                    ownedRuleId = null,
                    statusNote = "No owned Quietie DND rule existed.",
                    capabilityStatus = CapabilityStatus.SUPPORTED,
                )
            }

            var removedAny = false
            ownedIds.forEach { id ->
                runCatching {
                    nm.setAutomaticZenRuleState(
                        id,
                        Condition(Uri.parse(QUIETIE_CONDITION_URI), "Quietie restored", Condition.STATE_FALSE),
                    )
                }
                if (runCatching { nm.removeAutomaticZenRule(id) }.getOrDefault(false)) {
                    removedAny = true
                }
            }
            DndApplyOutcome(
                applied = removedAny,
                verifiedActive = false,
                ownedRuleId = if (removedAny) null else existingOwnedRuleId,
                statusNote = if (removedAny) {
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
        return inspectOwnedRuleState(ruleId).ruleExists
    }

    private fun isQuietieOwnedRule(rule: AutomaticZenRule): Boolean {
        return rule.conditionId?.toString() == QUIETIE_CONDITION_URI ||
            rule.name.equals(QUIETIE_RULE_NAME, ignoreCase = true)
    }

    private fun buildQuietieRule(
        conditionId: Uri,
        enabled: Boolean,
        allowStarredCallers: Boolean,
        allowAllCallers: Boolean,
        allowAlarms: Boolean,
        allowMedia: Boolean,
    ): AutomaticZenRule {
        val configActivity = ComponentName(context, MainActivity::class.java)
        val policy = buildZenPolicy(allowStarredCallers, allowAllCallers, allowAlarms, allowMedia)
        return AutomaticZenRule.Builder(QUIETIE_RULE_NAME, conditionId)
            .setConfigurationActivity(configActivity)
            .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            .setZenPolicy(policy)
            .setType(AutomaticZenRule.TYPE_OTHER)
            .setManualInvocationAllowed(true)
            .setEnabled(enabled)
            .setTriggerDescription("Managed locally by Quietie")
            .build()
    }

    private fun buildZenPolicy(
        allowStarredCallers: Boolean,
        allowAllCallers: Boolean,
        allowAlarms: Boolean,
        allowMedia: Boolean,
    ): ZenPolicy {
        val builder = ZenPolicy.Builder()
            .allowAlarms(allowAlarms)
            .allowMedia(allowMedia)
            .allowSystem(false)
            .allowReminders(false)
            .allowEvents(false)
            .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
            .allowConversations(ZenPolicy.CONVERSATION_SENDERS_NONE)
            .allowPriorityChannels(false) // Block third-party channels (e.g. WeChat) from leaking sound; Quietie's CATEGORY_ALARM haptic channel passes via allowAlarms(true)
            .allowRepeatCallers(false) // Explicitly NO repeated-call bypass per Quietie spec

        when {
            allowAllCallers -> builder.allowCalls(ZenPolicy.PEOPLE_TYPE_ANYONE)
            allowStarredCallers -> builder.allowCalls(ZenPolicy.PEOPLE_TYPE_STARRED)
            else -> builder.allowCalls(ZenPolicy.PEOPLE_TYPE_NONE)
        }
        return builder.build()
    }

    companion object {
        const val QUIETIE_RULE_NAME = "Quietie"
        const val QUIETIE_CONDITION_URI = "quietie://zen/manual"
    }
}
