package com.example.poc

import com.example.poc.domain.AppRuleSpec
import com.example.poc.domain.DedupDecision
import com.example.poc.domain.EffectiveModeState
import com.example.poc.domain.FreeTierCapEngine
import com.example.poc.domain.ManualOverrideSpec
import com.example.poc.domain.NotificationDedupGuard
import com.example.poc.domain.NotificationEventMetadata
import com.example.poc.domain.OwnedSettingSnapshot
import com.example.poc.domain.OwnedSettingType
import com.example.poc.domain.PersonRuleSpec
import com.example.poc.domain.PocAlertMode
import com.example.poc.domain.PocDefaultPolicy
import com.example.poc.domain.RestoreDecision
import com.example.poc.domain.RestoreSafetyEngine
import com.example.poc.domain.RuleConflictOverride
import com.example.poc.domain.RulePrecedenceEngine
import com.example.poc.domain.RuleResolutionInput
import com.example.poc.domain.ScheduleEvaluationEngine
import com.example.poc.domain.ScheduleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietiePocRuleEngineTest {

    @Test
    fun osBoundaryBlocksRuleResolution() {
        val result = RulePrecedenceEngine.resolve(
            RuleResolutionInput(
                profileId = "quiet",
                osBoundaryAllowed = false,
                activeManualOverrideBehavior = PocAlertMode.RING,
                appRule = AppRuleSpec("com.whatsapp", PocAlertMode.RING),
            ),
        )
        assertTrue(result.blockedByOsBoundary)
        assertEquals("OS_BOUNDARY", result.decidedBy)
        assertEquals(PocAlertMode.DEFAULT, result.effectiveMode)
    }

    @Test
    fun manualOverrideBeatsVipAndExplicitRules() {
        val result = RulePrecedenceEngine.resolve(
            RuleResolutionInput(
                profileId = "quiet",
                osBoundaryAllowed = true,
                activeManualOverrideBehavior = PocAlertMode.SILENT,
                appRule = AppRuleSpec("com.whatsapp", PocAlertMode.RING),
                personRule = PersonRuleSpec("mom", PocAlertMode.RING, isVipAlwaysReachMe = true),
            ),
        )
        assertEquals(PocAlertMode.SILENT, result.effectiveMode)
        assertEquals("MANUAL_OVERRIDE", result.decidedBy)
    }

    @Test
    fun validConflictOverrideAppliedAndStaleRevisionAutoInvalidated() {
        val conflict = RuleConflictOverride(
            profileId = "quiet",
            appId = "com.whatsapp",
            personId = "emma",
            winnerBehavior = PocAlertMode.SILENT,
            appRuleRevision = 2,
            personRuleRevision = 3,
        )

        val validResult = RulePrecedenceEngine.resolve(
            RuleResolutionInput(
                profileId = "quiet",
                osBoundaryAllowed = true,
                appRule = AppRuleSpec("com.whatsapp", PocAlertMode.SILENT, revision = 2),
                personRule = PersonRuleSpec("emma", PocAlertMode.RING, isVipAlwaysReachMe = true, revision = 3),
                conflictOverride = conflict,
            ),
        )
        assertEquals("CONFLICT_OVERRIDE", validResult.decidedBy)
        assertEquals(PocAlertMode.SILENT, validResult.effectiveMode)
        assertFalse(validResult.staleConflictInvalidated)

        // Updating person rule revision invalidates stale conflict override automatically
        val staleResult = RulePrecedenceEngine.resolve(
            RuleResolutionInput(
                profileId = "quiet",
                osBoundaryAllowed = true,
                appRule = AppRuleSpec("com.whatsapp", PocAlertMode.SILENT, revision = 2),
                personRule = PersonRuleSpec("emma", PocAlertMode.RING, isVipAlwaysReachMe = true, revision = 4),
                conflictOverride = conflict,
            ),
        )
        assertTrue(staleResult.staleConflictInvalidated)
        assertEquals("VIP_ALWAYS_REACH_ME", staleResult.decidedBy)
        assertEquals(PocAlertMode.RING, staleResult.effectiveMode)
    }

    @Test
    fun overnightScheduleEvaluationHandlesPreviousDayCarryover() {
        // Mon–Fri 22:00 (1320) -> 07:00 (420)
        val bedtime = ScheduleSpec(
            id = "bedtime",
            name = "Bedtime",
            profileId = "quiet",
            days = setOf(0, 1, 2, 3, 4),
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
            enabled = true,
        )
        assertTrue(bedtime.isOvernight)
        // Monday 22:30 -> active
        assertTrue(ScheduleEvaluationEngine.isScheduleActiveAt(bedtime, dayOfWeek = 0, minuteOfDay = 22 * 60 + 30))
        // Saturday 02:00 (carried over from Friday night!) -> active
        assertTrue(ScheduleEvaluationEngine.isScheduleActiveAt(bedtime, dayOfWeek = 5, minuteOfDay = 2 * 60))
        // Saturday 07:00 -> ended
        assertFalse(ScheduleEvaluationEngine.isScheduleActiveAt(bedtime, dayOfWeek = 5, minuteOfDay = 7 * 60))
        // Sunday 02:00 (Saturday was NOT enabled) -> inactive
        assertFalse(ScheduleEvaluationEngine.isScheduleActiveAt(bedtime, dayOfWeek = 6, minuteOfDay = 2 * 60))
    }

    @Test
    fun overnightScheduleOverlapDetectsNextMorningCollision() {
        val sundayOvernight = ScheduleSpec(
            id = "s1",
            name = "Sunday Night",
            profileId = "quiet",
            days = setOf(6), // Sunday 23:00 -> Monday 06:00
            startMinuteOfDay = 23 * 60,
            endMinuteOfDay = 6 * 60,
        )
        val mondayEarly = ScheduleSpec(
            id = "s2",
            name = "Monday Early",
            profileId = "quiet",
            days = setOf(0), // Monday 05:30 -> 08:00
            startMinuteOfDay = 5 * 60 + 30,
            endMinuteOfDay = 8 * 60,
        )
        val mondayLate = ScheduleSpec(
            id = "s3",
            name = "Monday Late",
            profileId = "quiet",
            days = setOf(0), // Monday 09:00 -> 11:00
            startMinuteOfDay = 9 * 60,
            endMinuteOfDay = 11 * 60,
        )

        assertTrue(ScheduleEvaluationEngine.schedulesOverlap(sundayOvernight, mondayEarly))
        assertFalse(ScheduleEvaluationEngine.schedulesOverlap(sundayOvernight, mondayLate))
    }

    @Test
    fun manualOverrideWinsOverActiveScheduleAndRecomputesOnExpiry() {
        val bedtime = ScheduleSpec(
            id = "bedtime",
            name = "Bedtime",
            profileId = "quiet",
            days = setOf(0),
            startMinuteOfDay = 22 * 60,
            endMinuteOfDay = 7 * 60,
        )
        val manualNormal = ManualOverrideSpec(
            profileId = "normal",
            targetState = EffectiveModeState.NORMAL,
            expiresAtEpochMillis = 10_000L,
        )

        // Before expiry: manual override wins even during bedtime schedule
        val duringOverride = ScheduleEvaluationEngine.resolveEffectiveMode(
            schedules = listOf(bedtime),
            manualOverride = manualNormal,
            nowDayOfWeek = 0,
            nowMinuteOfDay = 23 * 60,
            nowEpochMillis = 5_000L,
        )
        assertEquals(EffectiveModeState.NORMAL, duringOverride.state)
        assertEquals("MANUAL_OVERRIDE", duringOverride.source)
        assertFalse(duringOverride.manualOverrideExpired)

        // After expiry during active schedule: recomputes to active schedule!
        val afterExpiryDuringSchedule = ScheduleEvaluationEngine.resolveEffectiveMode(
            schedules = listOf(bedtime),
            manualOverride = manualNormal,
            nowDayOfWeek = 0,
            nowMinuteOfDay = 23 * 60,
            nowEpochMillis = 12_000L,
        )
        assertEquals(EffectiveModeState.QUIET, afterExpiryDuringSchedule.state)
        assertEquals("SCHEDULE", afterExpiryDuringSchedule.source)
        assertTrue(afterExpiryDuringSchedule.manualOverrideExpired)

        // After expiry outside schedule: returns cleanly to Normal
        val afterExpiryNoSchedule = ScheduleEvaluationEngine.resolveEffectiveMode(
            schedules = listOf(bedtime),
            manualOverride = manualNormal,
            nowDayOfWeek = 0,
            nowMinuteOfDay = 12 * 60,
            nowEpochMillis = 12_000L,
        )
        assertEquals(EffectiveModeState.NORMAL, afterExpiryNoSchedule.state)
        assertEquals("NORMAL_BASELINE", afterExpiryNoSchedule.source)
        assertTrue(afterExpiryNoSchedule.manualOverrideExpired)
    }

    @Test
    fun notificationDedupSkipsOngoingGroupDuplicateAndRespectsCooldown() {
        val guard = NotificationDedupGuard(keyUpdateWindowMs = 2_000L, packageCooldownMs = 1_000L)

        val ongoing = NotificationEventMetadata("k0", "com.spotify", 100L, isOngoing = true, isGroupSummary = false)
        assertEquals(DedupDecision.SKIP_ONGOING, guard.evaluate(ongoing, 1_000L))

        val summary = NotificationEventMetadata("k1", "com.whatsapp", 100L, isOngoing = false, isGroupSummary = true)
        assertEquals(DedupDecision.SKIP_GROUP_SUMMARY, guard.evaluate(summary, 1_000L))

        val first = NotificationEventMetadata("k2", "com.whatsapp", 1_000L, isOngoing = false, isGroupSummary = false)
        assertEquals(DedupDecision.PROCESS, guard.evaluate(first, 1_000L))

        // Same key rapid update within 2000ms -> skipped
        assertEquals(DedupDecision.SKIP_DUPLICATE_KEY_UPDATE, guard.evaluate(first, 1_500L))

        // Different key from same package within 1000ms cooldown -> skipped
        val secondKeyFast = first.copy(stableKey = "k3")
        assertEquals(DedupDecision.SKIP_PACKAGE_COOLDOWN, guard.evaluate(secondKeyFast, 1_600L))

        // After package cooldown -> processed
        assertEquals(DedupDecision.PROCESS, guard.evaluate(secondKeyFast, 2_200L))
    }

    @Test
    fun compareBeforeRestoreRevertsQuietieEditsAndSkipsExternalEdits() {
        val zenSnap = OwnedSettingSnapshot(
            id = "zen_1",
            settingType = OwnedSettingType.ZEN_RULE,
            targetKey = "rule_abc",
            displayLabel = "Quietie Zen Rule",
            originalValue = null,
            lastQuietieWrittenValue = "ENABLED",
            active = true,
            updatedAtMillis = 1_000L,
        )
        val untouchedByUser = OwnedSettingSnapshot(
            id = "contact_1",
            settingType = OwnedSettingType.CONTACT_RINGTONE,
            targetKey = "content://contacts/1",
            displayLabel = "Mom Ringtone",
            originalValue = "content://media/original",
            lastQuietieWrittenValue = "content://quietie/sunrise",
            active = true,
            updatedAtMillis = 1_000L,
        )
        val modifiedExternally = OwnedSettingSnapshot(
            id = "contact_2",
            settingType = OwnedSettingType.CONTACT_RINGTONE,
            targetKey = "content://contacts/2",
            displayLabel = "Emma Ringtone",
            originalValue = "content://media/default",
            lastQuietieWrittenValue = "content://quietie/dawn",
            active = true,
            updatedAtMillis = 1_000L,
        )

        val plan = RestoreSafetyEngine.buildPlan(
            snapshots = listOf(zenSnap, untouchedByUser, modifiedExternally),
            currentValuesByTarget = mapOf(
                "rule_abc" to "ENABLED",
                "content://contacts/1" to "content://quietie/sunrise",
                "content://contacts/2" to "content://user/custom_song", // edited externally!
            ),
        )

        assertEquals(RestoreDecision.REMOVE_OWNED_RULE, plan[0].decision)
        assertEquals(RestoreDecision.REVERT_TO_ORIGINAL, plan[1].decision)
        assertEquals(RestoreDecision.SKIP_EXTERNAL_EDIT, plan[2].decision)
    }

    @Test
    fun freeTierCapMarksExtrasSavedPausedWithoutDeletion() {
        data class Item(val id: String, val paused: Boolean = false)

        val fiveItems = (1..5).map { Item("item_$it") }
        val capped = FreeTierCapEngine.applyCap(
            items = fiveItems,
            isPro = false,
            maxFree = FreeTierCapEngine.FREE_MAX_APPS,
            idSelector = { it.id },
            preferredActiveIds = setOf("item_2", "item_4", "item_5"),
            markPaused = { item, paused -> item.copy(paused = paused) },
        )

        assertEquals(5, capped.size) // Never deleted!
        assertEquals(3, capped.count { !it.paused })
        assertEquals(2, capped.count { it.paused })
        assertTrue(capped.first { it.id == "item_1" }.paused)
        assertFalse(capped.first { it.id == "item_5" }.paused)

        // Profile default falls back cleanly when rule is paused
        val resolved = RulePrecedenceEngine.resolve(
            RuleResolutionInput(
                profileId = "quiet",
                osBoundaryAllowed = true,
                appRule = AppRuleSpec("item_1", PocAlertMode.RING, pausedByFreeCap = true),
                profileDefaultPolicy = PocDefaultPolicy.SILENT,
            ),
        )
        assertEquals(PocAlertMode.SILENT, resolved.effectiveMode)
        assertEquals("PROFILE_DEFAULT_SILENT", resolved.decidedBy)
    }

    @Test
    fun hapticPatternSpecsAndLookupAreValidOnJvm() {
        assertEquals(8, com.example.poc.domain.HapticPatternSpec.entries.size)
        com.example.poc.domain.HapticPatternSpec.entries.forEach { spec ->
            assertEquals(spec.timingsMs.size, spec.amplitudes.size)
            assertTrue(spec.timingsMs.all { it >= 0L })
            assertTrue(spec.amplitudes.all { it in 0..255 })
            assertEquals(spec, com.example.poc.domain.HapticPatternSpec.fromDisplayName(spec.displayName))
        }
        assertEquals(
            com.example.poc.domain.HapticPatternSpec.DOUBLE_TAP,
            com.example.poc.domain.HapticPatternSpec.fromDisplayName("Unknown Pattern"),
        )
    }
}
