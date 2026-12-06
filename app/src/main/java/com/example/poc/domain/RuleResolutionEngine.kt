package com.example.poc.domain

/**
 * Pure Kotlin deterministic engine for Quietie Stage B verification:
 * 1. Rule Precedence & Conflict Revision Invalidation
 * 2. Schedule & Overnight Overlap Evaluation + Manual Override Expiry Reconciliation
 * 3. Notification Listener Deduplication & Cooldown (Zero message content)
 * 4. Compare-Before-Restore Safety Planning
 * 5. Free-Tier 3+3 Non-Destructive Cap Enforcement
 */
data class RuleConflictOverride(
    val profileId: String,
    val appId: String,
    val personId: String,
    val winnerBehavior: PocAlertMode,
    val appRuleRevision: Int,
    val personRuleRevision: Int,
)

data class AppRuleSpec(
    val appId: String,
    val behavior: PocAlertMode,
    val revision: Int = 1,
    val pausedByFreeCap: Boolean = false,
)

data class PersonRuleSpec(
    val personId: String,
    val behavior: PocAlertMode,
    val isVipAlwaysReachMe: Boolean = false,
    val revision: Int = 1,
    val pausedByFreeCap: Boolean = false,
)

data class RuleResolutionInput(
    val profileId: String,
    val osBoundaryAllowed: Boolean,
    val activeManualOverrideBehavior: PocAlertMode? = null,
    val appRule: AppRuleSpec? = null,
    val personRule: PersonRuleSpec? = null,
    val conflictOverride: RuleConflictOverride? = null,
    val profileDefaultPolicy: PocDefaultPolicy = PocDefaultPolicy.SYSTEM_DEFAULT,
)

data class RuleResolutionResult(
    val effectiveMode: PocAlertMode,
    val decidedBy: String,
    val blockedByOsBoundary: Boolean = false,
    val conflictDetected: Boolean = false,
    val staleConflictInvalidated: Boolean = false,
)

object RulePrecedenceEngine {
    /**
     * Strict precedence per Master Prompt §5.2:
     * 1. OS boundary
     * 2. Active manual override
     * 3. Valid resolved conflict override (revision-checked) OR VIP Always Reach Me
     * 4. Explicit app/person rule
     * 5. Profile default
     * 6. System baseline
     */
    fun resolve(input: RuleResolutionInput): RuleResolutionResult {
        if (!input.osBoundaryAllowed) {
            return RuleResolutionResult(
                effectiveMode = PocAlertMode.DEFAULT,
                decidedBy = "OS_BOUNDARY",
                blockedByOsBoundary = true,
            )
        }

        input.activeManualOverrideBehavior?.let { manual ->
            return RuleResolutionResult(
                effectiveMode = manual,
                decidedBy = "MANUAL_OVERRIDE",
            )
        }

        val activeApp = input.appRule?.takeUnless { it.pausedByFreeCap }
        val activePerson = input.personRule?.takeUnless { it.pausedByFreeCap }

        var staleInvalidated = false
        val conflictExists = activeApp != null && activePerson != null && activeApp.behavior != activePerson.behavior

        if (conflictExists && input.conflictOverride != null) {
            val ov = input.conflictOverride
            val matchesContext = ov.profileId == input.profileId &&
                ov.appId == activeApp!!.appId &&
                ov.personId == activePerson!!.personId
            val revisionValid = ov.appRuleRevision == activeApp!!.revision &&
                ov.personRuleRevision == activePerson!!.revision
            if (matchesContext && revisionValid) {
                return RuleResolutionResult(
                    effectiveMode = ov.winnerBehavior,
                    decidedBy = "CONFLICT_OVERRIDE",
                    conflictDetected = true,
                )
            } else if (matchesContext) {
                staleInvalidated = true
            }
        }

        if (activePerson != null && activePerson.isVipAlwaysReachMe) {
            return RuleResolutionResult(
                effectiveMode = if (activePerson.behavior == PocAlertMode.DEFAULT) PocAlertMode.RING else activePerson.behavior,
                decidedBy = "VIP_ALWAYS_REACH_ME",
                conflictDetected = conflictExists,
                staleConflictInvalidated = staleInvalidated,
            )
        }

        if (activePerson != null && activePerson.behavior != PocAlertMode.DEFAULT) {
            return RuleResolutionResult(
                effectiveMode = activePerson.behavior,
                decidedBy = "EXPLICIT_PERSON_RULE",
                conflictDetected = conflictExists,
                staleConflictInvalidated = staleInvalidated,
            )
        }

        if (activeApp != null && activeApp.behavior != PocAlertMode.DEFAULT) {
            return RuleResolutionResult(
                effectiveMode = activeApp.behavior,
                decidedBy = "EXPLICIT_APP_RULE",
                conflictDetected = conflictExists,
                staleConflictInvalidated = staleInvalidated,
            )
        }

        return when (input.profileDefaultPolicy) {
            PocDefaultPolicy.SILENT -> RuleResolutionResult(
                effectiveMode = PocAlertMode.SILENT,
                decidedBy = "PROFILE_DEFAULT_SILENT",
                staleConflictInvalidated = staleInvalidated,
            )
            PocDefaultPolicy.SYSTEM_DEFAULT -> RuleResolutionResult(
                effectiveMode = PocAlertMode.DEFAULT,
                decidedBy = "SYSTEM_BASELINE",
                staleConflictInvalidated = staleInvalidated,
            )
        }
    }
}

/**
 * Schedule evaluation & overlap engine supporting overnight spans (e.g., 22:00 -> 07:00)
 * and deterministic manual override expiry reconciliation.
 * Days of week use 0 = Monday .. 6 = Sunday.
 */
data class ScheduleSpec(
    val id: String,
    val name: String,
    val profileId: String,
    val days: Set<Int>,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val enabled: Boolean = true,
    val priorityOrder: Int = 0,
) {
    val isOvernight: Boolean
        get() = startMinuteOfDay > endMinuteOfDay
}

data class ManualOverrideSpec(
    val profileId: String,
    val targetState: EffectiveModeState,
    val expiresAtEpochMillis: Long?, // null = until turned off manually
)

data class EffectiveModeDecision(
    val state: EffectiveModeState,
    val activeProfileId: String,
    val source: String,
    val activeScheduleId: String? = null,
    val manualOverrideExpired: Boolean = false,
)

object ScheduleEvaluationEngine {
    /**
     * Checks whether [schedule] is active at [dayOfWeek] (0..6) and [minuteOfDay] (0..1439).
     * Properly handles overnight windows that started on the previous day!
     */
    fun isScheduleActiveAt(schedule: ScheduleSpec, dayOfWeek: Int, minuteOfDay: Int): Boolean {
        if (!schedule.enabled || schedule.days.isEmpty()) return false
        if (schedule.startMinuteOfDay == schedule.endMinuteOfDay) return false

        return if (!schedule.isOvernight) {
            dayOfWeek in schedule.days &&
                minuteOfDay >= schedule.startMinuteOfDay &&
                minuteOfDay < schedule.endMinuteOfDay
        } else {
            val startedToday = dayOfWeek in schedule.days && minuteOfDay >= schedule.startMinuteOfDay
            val previousDay = (dayOfWeek + 6) % 7
            val carriedFromYesterday = previousDay in schedule.days && minuteOfDay < schedule.endMinuteOfDay
            startedToday || carriedFromYesterday
        }
    }

    /**
     * Accurately checks if two enabled schedules overlap on any minute of the 7-day week
     * (including overnight wrap-around into the next morning).
     */
    fun schedulesOverlap(a: ScheduleSpec, b: ScheduleSpec): Boolean {
        if (!a.enabled || !b.enabled) return false
        val intervalsA = expandWeeklyIntervals(a)
        val intervalsB = expandWeeklyIntervals(b)
        for ((s1, e1) in intervalsA) {
            for ((s2, e2) in intervalsB) {
                if (s1 < e2 && s2 < e1) return true
            }
        }
        return false
    }

    private fun expandWeeklyIntervals(schedule: ScheduleSpec): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        val weekMinutes = 7 * 1440
        for (day in schedule.days) {
            if (day !in 0..6) continue
            val base = day * 1440
            if (!schedule.isOvernight) {
                result += (base + schedule.startMinuteOfDay) to (base + schedule.endMinuteOfDay)
            } else {
                val start = base + schedule.startMinuteOfDay
                val end = base + 1440 + schedule.endMinuteOfDay
                if (end <= weekMinutes) {
                    result += start to end
                } else {
                    result += start to weekMinutes
                    result += 0 to (end - weekMinutes)
                }
            }
        }
        return result
    }

    /**
     * Resolves effective mode:
     * - Manual override wins while active (never overwritten silently by schedule).
     * - When manual override expires (`nowEpochMillis >= expiresAt`), recomputes active schedule
     *   or cleanly returns to NORMAL!
     */
    fun resolveEffectiveMode(
        schedules: List<ScheduleSpec>,
        manualOverride: ManualOverrideSpec?,
        nowDayOfWeek: Int,
        nowMinuteOfDay: Int,
        nowEpochMillis: Long,
    ): EffectiveModeDecision {
        val expired = manualOverride?.expiresAtEpochMillis != null &&
            nowEpochMillis >= manualOverride.expiresAtEpochMillis

        if (manualOverride != null && !expired) {
            return EffectiveModeDecision(
                state = manualOverride.targetState,
                activeProfileId = manualOverride.profileId,
                source = "MANUAL_OVERRIDE",
                manualOverrideExpired = false,
            )
        }

        val matchingSchedule = schedules
            .filter { isScheduleActiveAt(it, nowDayOfWeek, nowMinuteOfDay) }
            .minByOrNull { it.priorityOrder }

        return if (matchingSchedule != null) {
            EffectiveModeDecision(
                state = EffectiveModeState.QUIET,
                activeProfileId = matchingSchedule.profileId,
                source = "SCHEDULE",
                activeScheduleId = matchingSchedule.id,
                manualOverrideExpired = expired,
            )
        } else {
            EffectiveModeDecision(
                state = EffectiveModeState.NORMAL,
                activeProfileId = "normal",
                source = "NORMAL_BASELINE",
                manualOverrideExpired = expired,
            )
        }
    }
}

/**
 * Deduplication & cooldown guard for NotificationListenerService.
 * Uses ONLY metadata (key, packageName, postTime, flags) — NEVER reads or stores notification text.
 */
data class NotificationEventMetadata(
    val stableKey: String,
    val packageName: String,
    val postTimeMillis: Long,
    val isOngoing: Boolean,
    val isGroupSummary: Boolean,
)

enum class DedupDecision {
    PROCESS,
    SKIP_ONGOING,
    SKIP_GROUP_SUMMARY,
    SKIP_DUPLICATE_KEY_UPDATE,
    SKIP_PACKAGE_COOLDOWN,
}

class NotificationDedupGuard(
    private val keyUpdateWindowMs: Long = 2_500L,
    private val packageCooldownMs: Long = 1_200L,
) {
    private val lastSeenByKey = LinkedHashMap<String, Long>()
    private val lastProcessedByPackage = LinkedHashMap<String, Long>()

    @Synchronized
    fun evaluate(event: NotificationEventMetadata, nowMillis: Long): DedupDecision {
        if (event.isOngoing) return DedupDecision.SKIP_ONGOING
        if (event.isGroupSummary) return DedupDecision.SKIP_GROUP_SUMMARY

        val prevKeyTime = lastSeenByKey[event.stableKey]
        if (prevKeyTime != null && (nowMillis - prevKeyTime) < keyUpdateWindowMs) {
            return DedupDecision.SKIP_DUPLICATE_KEY_UPDATE
        }

        val prevPkgTime = lastProcessedByPackage[event.packageName]
        if (prevPkgTime != null && (nowMillis - prevPkgTime) < packageCooldownMs) {
            return DedupDecision.SKIP_PACKAGE_COOLDOWN
        }

        lastSeenByKey[event.stableKey] = nowMillis
        lastProcessedByPackage[event.packageName] = nowMillis
        pruneIfNeeded()
        return DedupDecision.PROCESS
    }

    private fun pruneIfNeeded() {
        if (lastSeenByKey.size > 200) {
            val iterator = lastSeenByKey.entries.iterator()
            repeat(50) { if (iterator.hasNext()) { iterator.next(); iterator.remove() } }
        }
        if (lastProcessedByPackage.size > 100) {
            val iterator = lastProcessedByPackage.entries.iterator()
            repeat(25) { if (iterator.hasNext()) { iterator.next(); iterator.remove() } }
        }
    }
}

/**
 * Compare-before-restore engine ensuring Quietie NEVER overwrites external user/system edits.
 */
object RestoreSafetyEngine {
    fun buildPlan(
        snapshots: List<OwnedSettingSnapshot>,
        currentValuesByTarget: Map<String, String?>,
    ): List<RestorePlanItem> {
        return snapshots.filter { it.active }.map { snap ->
            val current = currentValuesByTarget[snap.targetKey]
            when (snap.settingType) {
                OwnedSettingType.ZEN_RULE -> RestorePlanItem(
                    snapshot = snap,
                    currentSystemValue = current,
                    decision = RestoreDecision.REMOVE_OWNED_RULE,
                    note = "Removes only Quietie's tracked AutomaticZenRule; other DND rules stay untouched.",
                )
                OwnedSettingType.CONTACT_RINGTONE -> when {
                    current == snap.originalValue -> RestorePlanItem(
                        snapshot = snap,
                        currentSystemValue = current,
                        decision = RestoreDecision.ALREADY_ORIGINAL,
                        note = "Already matches pre-Quietie baseline.",
                    )
                    current == snap.lastQuietieWrittenValue -> RestorePlanItem(
                        snapshot = snap,
                        currentSystemValue = current,
                        decision = RestoreDecision.REVERT_TO_ORIGINAL,
                        note = "Current value matches Quietie's last write; safe to revert.",
                    )
                    else -> RestorePlanItem(
                        snapshot = snap,
                        currentSystemValue = current,
                        decision = RestoreDecision.SKIP_EXTERNAL_EDIT,
                        note = "Modified outside Quietie; preserved without overwriting.",
                    )
                }
            }
        }
    }
}

/**
 * Free-tier 3+3 safe cap engine (never deletes saved rules; marks extras Saved, paused).
 */
object FreeTierCapEngine {
    const val FREE_MAX_APPS = 3
    const val FREE_MAX_PEOPLE = 3

    fun <T> applyCap(
        items: List<T>,
        isPro: Boolean,
        maxFree: Int,
        idSelector: (T) -> String,
        preferredActiveIds: Set<String> = emptySet(),
        markPaused: (T, Boolean) -> T,
    ): List<T> {
        if (isPro) return items.map { markPaused(it, false) }
        val activeIds = LinkedHashSet<String>()
        items.forEach { item ->
            val id = idSelector(item)
            if (id in preferredActiveIds && activeIds.size < maxFree) {
                activeIds += id
            }
        }
        items.forEach { item ->
            val id = idSelector(item)
            if (activeIds.size < maxFree) activeIds += id
        }
        return items.map { item -> markPaused(item, idSelector(item) !in activeIds) }
    }
}
