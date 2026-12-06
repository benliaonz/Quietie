package com.example.poc.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.poc.data.OwnedSettingChangeEntity
import com.example.poc.data.PocActivityLogEntity
import com.example.poc.data.QuietieLiveState
import com.example.poc.data.QuietiePocDatabase
import com.example.poc.data.QuietieStateStore
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.ManualOverrideSpec
import com.example.poc.domain.OwnedSettingSnapshot
import com.example.poc.domain.OwnedSettingType
import com.example.poc.domain.RestoreDecision
import com.example.poc.domain.RestorePlanItem
import com.example.poc.domain.RestoreSafetyEngine
import com.example.poc.domain.ScheduleEvaluationEngine
import java.util.Calendar

data class ToggleExecutionResult(
    val liveState: QuietieLiveState,
    val debounced: Boolean = false,
    val requiresHealthCheck: Boolean = false,
)

data class RestoreExecutionSummary(
    val removedZenRules: Int,
    val revertedContacts: Int,
    val skippedExternalEdits: Int,
    val note: String,
)

/**
 * Central Stage B POC coordinator syncing Home UI, 1x1 Widget, Quick Settings Tile,
 * DND AutomaticZenRule, local Room snapshots/logs, and schedule/override reconciliation.
 */
class QuietiePocCoordinator(private val context: Context) {

    private val appContext = context.applicationContext
    val stateStore = QuietieStateStore(appContext)
    val db: QuietiePocDatabase by lazy { QuietiePocDatabase.getInstance(appContext) }
    val dndAdapter = DndZenRuleAdapter(appContext)
    val audioHapticAdapter = AudioHapticPocAdapter(appContext)
    val appsContactsAdapter = InstalledAppsAndContactsAdapter(appContext)
    val capabilityProbe = PocCapabilityProbe(appContext, dndAdapter, audioHapticAdapter, appsContactsAdapter)

    suspend fun toggleMode(
        source: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if ((nowMillis - current.lastToggleEpochMillis) in 0 until QuietieStateStore.DEBOUNCE_WINDOW_MS) {
            return ToggleExecutionResult(liveState = current, debounced = true)
        }

        // Turning Quiet OFF -> Normal
        if (current.effectiveMode == EffectiveModeState.QUIET) {
            val outcome = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = outcome.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                )
            }
            cancelScheduledReconcile()
            appendLog("MODE", source, "Normal", outcome.statusNote, nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated)
        }

        // Turning Quiet ON -> verify DND policy access first
        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "DND access required before activating Quiet mode.",
                )
            }
            appendLog("DND", source, "Check", "Activation paused: Do Not Disturb access not granted.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val outcome = dndAdapter.enableQuietRule(existingOwnedRuleId = current.ownedZenRuleId)
        val nextMode = when {
            outcome.applied && outcome.verifiedActive -> EffectiveModeState.QUIET
            outcome.applied -> EffectiveModeState.LIMITED
            else -> EffectiveModeState.CHECK
        }
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = if (nextMode == EffectiveModeState.QUIET || nextMode == EffectiveModeState.LIMITED) "quiet" else it.activeProfileId,
                activeProfileName = if (nextMode == EffectiveModeState.QUIET || nextMode == EffectiveModeState.LIMITED) "Quiet" else it.activeProfileName,
                ownedZenRuleId = outcome.ownedRuleId,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = outcome.statusNote,
            )
        }

        if (outcome.ownedRuleId != null) {
            db.ownedSettingChangeDao().upsert(
                OwnedSettingChangeEntity.fromDomain(
                    OwnedSettingSnapshot(
                        id = "zen_${outcome.ownedRuleId}",
                        settingType = OwnedSettingType.ZEN_RULE,
                        targetKey = outcome.ownedRuleId,
                        displayLabel = "Quietie AutomaticZenRule",
                        originalValue = null,
                        lastQuietieWrittenValue = "ENABLED",
                        active = true,
                        updatedAtMillis = nowMillis,
                    ),
                ),
            )
        }

        appendLog("MODE", source, nextMode.label, outcome.statusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(
            liveState = updated,
            requiresHealthCheck = nextMode == EffectiveModeState.CHECK,
        )
    }

    /**
     * Activates a specific profile (Normal, Quiet, or custom profile) atomically from UI or 4x2 widget.
     */
    suspend fun activateProfile(
        profileId: String,
        profileName: String,
        source: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if (profileId == "normal") {
            val outcome = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = outcome.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = outcome.statusNote,
                )
            }
            cancelScheduledReconcile()
            appendLog("PROFILE", source, "Normal", outcome.statusNote, nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated)
        }

        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    activeProfileId = profileId,
                    activeProfileName = profileName,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "DND access required before activating $profileName.",
                )
            }
            appendLog("PROFILE", source, "Check", "Blocked: DND policy access missing.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val outcome = dndAdapter.enableQuietRule(existingOwnedRuleId = current.ownedZenRuleId)
        val nextMode = when {
            outcome.applied && outcome.verifiedActive -> EffectiveModeState.QUIET
            outcome.applied -> EffectiveModeState.LIMITED
            else -> EffectiveModeState.CHECK
        }
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = profileId,
                activeProfileName = profileName,
                ownedZenRuleId = outcome.ownedRuleId,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "$profileName · ${outcome.statusNote}",
            )
        }
        if (outcome.ownedRuleId != null) {
            db.ownedSettingChangeDao().upsert(
                OwnedSettingChangeEntity.fromDomain(
                    OwnedSettingSnapshot(
                        id = "zen_${outcome.ownedRuleId}",
                        settingType = OwnedSettingType.ZEN_RULE,
                        targetKey = outcome.ownedRuleId,
                        displayLabel = "Quietie AutomaticZenRule",
                        originalValue = null,
                        lastQuietieWrittenValue = "ENABLED",
                        active = true,
                        updatedAtMillis = nowMillis,
                    ),
                ),
            )
        }
        appendLog("PROFILE", "$source ($profileName)", nextMode.label, outcome.statusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(liveState = updated, requiresHealthCheck = nextMode == EffectiveModeState.CHECK)
    }

    /**
     * Approved Stage B degradation: legitimate deep link to an app's native Android
     * notification channel settings instead of cancel/repost hacks.
     */
    fun openAppNotificationSettingsIntent(packageName: String): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    suspend fun startQuickQuiet(
        durationLabel: String,
        durationMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
    ): ToggleExecutionResult {
        val current = stateStore.readSnapshot()
        if (!dndAdapter.isPolicyAccessGranted()) {
            val updated = stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.CHECK,
                    lastToggleEpochMillis = nowMillis,
                    lastStatusNote = "DND access required before starting Quick Quiet.",
                )
            }
            appendLog("QUICK_QUIET", durationLabel, "Check", "DND access not granted.", nowMillis)
            syncExternalSurfaces(updated)
            return ToggleExecutionResult(liveState = updated, requiresHealthCheck = true)
        }

        val outcome = dndAdapter.enableQuietRule(existingOwnedRuleId = current.ownedZenRuleId)
        val expiresAt = durationMillis?.let { nowMillis + it }
        val nextMode = if (outcome.applied && outcome.verifiedActive) EffectiveModeState.QUIET else EffectiveModeState.LIMITED
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = nextMode,
                activeProfileId = "quiet",
                activeProfileName = "Quiet",
                ownedZenRuleId = outcome.ownedRuleId,
                manualOverrideExpiresAtMillis = expiresAt,
                manualOverrideDurationLabel = durationLabel,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "Quick Quiet ($durationLabel) · ${outcome.statusNote}",
            )
        }
        if (expiresAt != null) {
            scheduleInexactReconcile(expiresAt)
        } else {
            cancelScheduledReconcile()
        }
        appendLog("QUICK_QUIET", durationLabel, nextMode.label, updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return ToggleExecutionResult(liveState = updated)
    }

    suspend fun reconcileSchedulesAndOverride(
        nowMillis: Long = System.currentTimeMillis(),
    ): QuietieLiveState {
        val current = stateStore.readSnapshot()
        val schedules = db.scheduleDao().getAllOnce().map { it.toDomain() }
        val manualSpec = if (current.effectiveMode == EffectiveModeState.QUIET) {
            ManualOverrideSpec(
                profileId = current.activeProfileId,
                targetState = current.effectiveMode,
                expiresAtEpochMillis = current.manualOverrideExpiresAtMillis,
            )
        } else {
            null
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val dayOfWeek = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

        val decision = ScheduleEvaluationEngine.resolveEffectiveMode(
            schedules = schedules,
            manualOverride = manualSpec,
            nowDayOfWeek = dayOfWeek,
            nowMinuteOfDay = minuteOfDay,
            nowEpochMillis = nowMillis,
        )

        val updated = if (decision.state == EffectiveModeState.QUIET && current.effectiveMode != EffectiveModeState.QUIET) {
            if (dndAdapter.isPolicyAccessGranted()) {
                val out = dndAdapter.enableQuietRule(current.ownedZenRuleId)
                stateStore.updateState {
                    it.copy(
                        effectiveMode = if (out.verifiedActive) EffectiveModeState.QUIET else EffectiveModeState.LIMITED,
                        activeProfileId = decision.activeProfileId,
                        activeProfileName = "Quiet",
                        ownedZenRuleId = out.ownedRuleId,
                        manualOverrideExpiresAtMillis = if (decision.manualOverrideExpired) null else it.manualOverrideExpiresAtMillis,
                        manualOverrideDurationLabel = if (decision.manualOverrideExpired) null else it.manualOverrideDurationLabel,
                        lastStatusNote = "Reconciled (${decision.source}): ${out.statusNote}",
                    )
                }
            } else {
                stateStore.updateState {
                    it.copy(
                        effectiveMode = EffectiveModeState.CHECK,
                        lastStatusNote = "Scheduled Quiet blocked: DND access missing.",
                    )
                }
            }
        } else if (decision.state == EffectiveModeState.NORMAL && current.effectiveMode == EffectiveModeState.QUIET) {
            val out = dndAdapter.disableOwnedRule(current.ownedZenRuleId)
            stateStore.updateState {
                it.copy(
                    effectiveMode = EffectiveModeState.NORMAL,
                    activeProfileId = "normal",
                    activeProfileName = "Normal",
                    ownedZenRuleId = out.ownedRuleId,
                    manualOverrideExpiresAtMillis = null,
                    manualOverrideDurationLabel = null,
                    lastStatusNote = if (decision.manualOverrideExpired) {
                        "Quick Quiet ended; returned to Normal."
                    } else {
                        "Schedule ended; returned to Normal."
                    },
                )
            }
        } else {
            current
        }

        appendLog("RECONCILE", decision.source, updated.effectiveMode.label, updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return updated
    }

    suspend fun buildRestorePlan(): List<RestorePlanItem> {
        val activeSnapshots = db.ownedSettingChangeDao().getActiveOnce().map { it.toDomain() }
        val currentMap = mutableMapOf<String, String?>()
        activeSnapshots.forEach { snap ->
            currentMap[snap.targetKey] = when (snap.settingType) {
                OwnedSettingType.ZEN_RULE ->
                    if (dndAdapter.hasOwnedRuleRegistered(snap.targetKey)) "ENABLED" else null
                OwnedSettingType.CONTACT_RINGTONE ->
                    appsContactsAdapter.readContactCustomRingtone(snap.targetKey)
            }
        }
        return RestoreSafetyEngine.buildPlan(activeSnapshots, currentMap)
    }

    suspend fun executeRestoreOriginalSettings(
        nowMillis: Long = System.currentTimeMillis(),
    ): RestoreExecutionSummary {
        val current = stateStore.readSnapshot()
        val plan = buildRestorePlan()
        var removedZen = 0
        var revertedContacts = 0
        var skippedExternal = 0

        plan.forEach { item ->
            when (item.decision) {
                RestoreDecision.REMOVE_OWNED_RULE -> {
                    val out = dndAdapter.removeOwnedRule(item.snapshot.targetKey)
                    if (out.applied) removedZen++
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.REVERT_TO_ORIGINAL -> {
                    if (appsContactsAdapter.revertContactCustomRingtone(item.snapshot.targetKey, item.snapshot.originalValue)) {
                        revertedContacts++
                    }
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.ALREADY_ORIGINAL -> {
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
                RestoreDecision.SKIP_EXTERNAL_EDIT -> {
                    skippedExternal++
                    db.ownedSettingChangeDao().markRestored(item.snapshot.id, nowMillis)
                }
            }
        }

        // Also remove tracked rule from DataStore if not yet recorded in Room
        if (!current.ownedZenRuleId.isNullOrBlank() && plan.none { it.snapshot.targetKey == current.ownedZenRuleId }) {
            val out = dndAdapter.removeOwnedRule(current.ownedZenRuleId)
            if (out.applied) removedZen++
        }

        cancelScheduledReconcile()
        val updated = stateStore.updateState {
            it.copy(
                effectiveMode = EffectiveModeState.NORMAL,
                activeProfileId = "normal",
                activeProfileName = "Normal",
                ownedZenRuleId = null,
                manualOverrideExpiresAtMillis = null,
                manualOverrideDurationLabel = null,
                lastToggleEpochMillis = nowMillis,
                lastStatusNote = "Restored to Normal (Zen removed: $removedZen, contacts reverted: $revertedContacts, external preserved: $skippedExternal).",
            )
        }
        appendLog("RESTORE", "Restore Settings", "Normal", updated.lastStatusNote, nowMillis)
        syncExternalSurfaces(updated)
        return RestoreExecutionSummary(
            removedZenRules = removedZen,
            revertedContacts = revertedContacts,
            skippedExternalEdits = skippedExternal,
            note = updated.lastStatusNote,
        )
    }

    suspend fun appendLog(
        category: String,
        targetLabel: String,
        statusBadge: String,
        summary: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        runCatching {
            val dao = db.activityLogDao()
            dao.insert(
                PocActivityLogEntity(
                    timestampMillis = timestampMillis,
                    category = category,
                    targetLabel = targetLabel,
                    statusBadge = statusBadge,
                    summary = summary,
                ),
            )
            dao.trimToRetentionLimit()
        }
    }

    suspend fun clearActivityLog() {
        runCatching { db.activityLogDao().clearAll() }
    }

    fun syncExternalSurfaces(
        state: QuietieLiveState,
        customProfileId: String? = null,
        customProfileName: String? = null,
    ) {
        QuietieMiniWidgetProvider.refreshAll(appContext, state)
        QuietieClassicWidgetProvider.refreshAll(appContext, state)
        QuietieProfilesWidgetProvider.refreshAll(appContext, state, customProfileId, customProfileName)
        QuietieQuickSettingsTileService.requestSync(appContext)
    }

    /**
     * Uses inexact setAndAllowWhileIdle / set to avoid requiring SCHEDULE_EXACT_ALARM Play policy declaration.
     * Potential Doze drift is honestly documented in Stage B POC_MATRIX.md.
     */
    private fun scheduleInexactReconcile(triggerAtMillis: Long) {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pi = reconcilePendingIntent()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun cancelScheduledReconcile() {
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        runCatching { alarmManager.cancel(reconcilePendingIntent()) }
    }

    private fun reconcilePendingIntent(): PendingIntent {
        val intent = Intent(appContext, QuietieBootAndScheduleReceiver::class.java).apply {
            action = QuietieBootAndScheduleReceiver.ACTION_SCHEDULE_RECONCILE
        }
        return PendingIntent.getBroadcast(
            appContext,
            9021,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
