package com.example.poc.domain

/**
 * Deterministic Stage C Entitlement, 14-Day Free Trial, and Profile CRUD Engine.
 *
 * Business Model Guardrails (Master Prompt §10):
 * - Free: max 3 active apps + 3 active people, Normal/Quiet, 4 tones / 3 ringtones / 3 haptics,
 *   1x1 Mini Widget, Quick Settings Tile, Zen + Zen Dark.
 * - Pro (one-time `quietie_pro_lifetime`): unlimited apps/people, custom profiles, schedules,
 *   all 12 tones / 8 ringtones / 8 haptics, SAF audio import, custom haptic pattern,
 *   2x1 & 4x2 Pro widgets, Soft UI & Midnight themes.
 * - 14-day full Pro trial: user-activated only, zero card, zero auto-charge, gentle Day 11-13
 *   reminder, safe non-destructive expiry (`Saved, paused`).
 */
enum class EntitlementStatus {
    FREE,
    TRIAL_ACTIVE,
    TRIAL_EXPIRED,
    PRO_OWNED,
}

data class EntitlementEvaluation(
    val status: EntitlementStatus,
    val hasProAccess: Boolean,
    val trialDaysRemaining: Int,
    val showGentleExpiryReminder: Boolean,
    val requiresFreeCapSelection: Boolean,
)

object QuietieEntitlementEngine {
    const val PRO_PRODUCT_ID = "quietie_pro_lifetime"
    const val TRIAL_DURATION_DAYS = 14
    const val MILLIS_PER_DAY = 86_400_000L
    const val FREE_TONE_LIMIT = 4
    const val FREE_RINGTONE_LIMIT = 3
    const val FREE_HAPTIC_LIMIT = 3

    fun evaluate(
        storedStatus: EntitlementStatus,
        trialStartedAtMillis: Long,
        reminderDismissed: Boolean,
        nowMillis: Long,
        activeAppsCount: Int,
        activePeopleCount: Int,
    ): EntitlementEvaluation {
        if (storedStatus == EntitlementStatus.PRO_OWNED) {
            return EntitlementEvaluation(
                status = EntitlementStatus.PRO_OWNED,
                hasProAccess = true,
                trialDaysRemaining = 0,
                showGentleExpiryReminder = false,
                requiresFreeCapSelection = false,
            )
        }

        if (storedStatus == EntitlementStatus.TRIAL_ACTIVE && trialStartedAtMillis > 0L) {
            val elapsedMs = (nowMillis - trialStartedAtMillis).coerceAtLeast(0L)
            val elapsedDays = (elapsedMs / MILLIS_PER_DAY).toInt()
            val remainingDays = (TRIAL_DURATION_DAYS - elapsedDays).coerceAtLeast(0)

            return if (elapsedMs >= TRIAL_DURATION_DAYS * MILLIS_PER_DAY) {
                val exceedsFreeCap = activeAppsCount > FreeTierCapEngine.FREE_MAX_APPS ||
                    activePeopleCount > FreeTierCapEngine.FREE_MAX_PEOPLE
                EntitlementEvaluation(
                    status = EntitlementStatus.TRIAL_EXPIRED,
                    hasProAccess = false,
                    trialDaysRemaining = 0,
                    showGentleExpiryReminder = false,
                    requiresFreeCapSelection = exceedsFreeCap,
                )
            } else {
                // Gentle one-time in-app reminder during Days 11–13 (remaining 1..3 days)
                val inReminderWindow = elapsedDays in 10..13
                EntitlementEvaluation(
                    status = EntitlementStatus.TRIAL_ACTIVE,
                    hasProAccess = true,
                    trialDaysRemaining = remainingDays.coerceAtLeast(1),
                    showGentleExpiryReminder = inReminderWindow && !reminderDismissed,
                    requiresFreeCapSelection = false,
                )
            }
        }

        if (storedStatus == EntitlementStatus.TRIAL_EXPIRED) {
            val exceedsFreeCap = activeAppsCount > FreeTierCapEngine.FREE_MAX_APPS ||
                activePeopleCount > FreeTierCapEngine.FREE_MAX_PEOPLE
            return EntitlementEvaluation(
                status = EntitlementStatus.TRIAL_EXPIRED,
                hasProAccess = false,
                trialDaysRemaining = 0,
                showGentleExpiryReminder = false,
                requiresFreeCapSelection = exceedsFreeCap,
            )
        }

        return EntitlementEvaluation(
            status = EntitlementStatus.FREE,
            hasProAccess = false,
            trialDaysRemaining = 0,
            showGentleExpiryReminder = false,
            requiresFreeCapSelection = false,
        )
    }
}

sealed interface ProfileValidationResult {
    data class Valid(val normalizedName: String) : ProfileValidationResult
    data class Rejected(val reason: String) : ProfileValidationResult
}

object ProfileCrudValidator {
    private const val MAX_PROFILE_NAME_LENGTH = 28

    fun validateNewName(rawName: String, existingNames: Collection<String>): ProfileValidationResult {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return ProfileValidationResult.Rejected("Profile name cannot be empty.")
        if (trimmed.length > MAX_PROFILE_NAME_LENGTH) {
            return ProfileValidationResult.Rejected("Profile name must be $MAX_PROFILE_NAME_LENGTH characters or fewer.")
        }
        if (existingNames.any { it.trim().equals(trimmed, ignoreCase = true) }) {
            return ProfileValidationResult.Rejected("A profile named \"$trimmed\" already exists.")
        }
        return ProfileValidationResult.Valid(trimmed)
    }

    fun canDeleteProfile(profileId: String, isBuiltIn: Boolean): Boolean {
        return !isBuiltIn && profileId != "normal" && profileId != "quiet"
    }
}
