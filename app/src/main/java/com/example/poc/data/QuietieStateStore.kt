package com.example.poc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.poc.domain.EffectiveModeState
import com.example.poc.permission.OnboardingStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.quietiePocDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quietie_poc_state",
)

data class QuietieLiveState(
    val effectiveMode: EffectiveModeState = EffectiveModeState.NORMAL,
    val activeProfileId: String = "normal",
    val activeProfileName: String = "Normal",
    val ownedZenRuleId: String? = null,
    val manualOverrideExpiresAtMillis: Long? = null,
    val manualOverrideDurationLabel: String? = null,
    val lastToggleEpochMillis: Long = 0L,
    val lastStatusNote: String = "Ready · Local only",
    val preQuietRingerModeLabel: String? = null,
    val preQuietRingVolumePercent: Int? = null,
    val preQuietVerifiedOutsideDnd: Boolean = false,
    val lastKnownNormalVolumePercent: Int? = null,
    val lastQuietDisabledEpochMillis: Long = 0L,
)

data class QuietieUserPreferences(
    val themeModeName: String = "ZEN",
    val followSystemDark: Boolean = false,
    val languageCode: String = defaultLanguageCodeForSystemLocale(),
    val onboardingLanguageChosen: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val onboardingStageName: String = OnboardingStage.WELCOME.name,
    val onboardingPaused: Boolean = false,
    val dndPreviouslyGranted: Boolean = false,
    val listenerPreviouslyGranted: Boolean = false,
    val dndRetryCount: Int = 0,
    val dndFunctionalVerified: Boolean = false,
    val dndUserDisabledRuleDetected: Boolean = false,
    val soundGuidanceShown: Boolean = false,
    val entitlementModeName: String = "FREE", // FREE, TRIAL_ACTIVE, TRIAL_EXPIRED, PRO_OWNED
    val trialStartedAtMillis: Long = 0L,
    val trialReminderDismissed: Boolean = false,
    val proAcknowledgedAtMillis: Long = 0L,
    val initialSeedDone: Boolean = false,
    val authorModeUnlocked: Boolean = false,
    val awaitingPermissionName: String? = null,
    val awaitingPermissionSinceMillis: Long = 0L,
    val pendingDndActionEncoded: String? = null,
)

fun defaultLanguageCodeForSystemLocale(locale: java.util.Locale = java.util.Locale.getDefault()): String {
    if (!locale.language.equals("zh", ignoreCase = true)) return "EN"
    val script = locale.script
    val country = locale.country.uppercase(java.util.Locale.ROOT)
    return if (script.equals("Hant", ignoreCase = true) || country in setOf("TW", "HK", "MO")) {
        "ZH_TW"
    } else {
        "ZH_CN"
    }
}

/**
 * Single local source of truth shared by Home UI, 1x1 / 2x1 / 4x2 Widgets,
 * Quick Settings Tile, NotificationListenerService, Permission Verification Gate,
 * OnboardingStateMachine, and Boot/Schedule reconciliation.
 */
class QuietieStateStore(private val context: Context) {

    private object Keys {
        val EFFECTIVE_MODE = stringPreferencesKey("effective_mode")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ACTIVE_PROFILE_NAME = stringPreferencesKey("active_profile_name")
        val OWNED_ZEN_RULE_ID = stringPreferencesKey("owned_zen_rule_id")
        val MANUAL_EXPIRES_AT = longPreferencesKey("manual_override_expires_at")
        val MANUAL_DURATION_LABEL = stringPreferencesKey("manual_duration_label")
        val LAST_TOGGLE_AT = longPreferencesKey("last_toggle_epoch_millis")
        val LAST_STATUS_NOTE = stringPreferencesKey("last_status_note")
        val PRE_QUIET_RINGER_MODE = stringPreferencesKey("pre_quiet_ringer_mode")
        val PRE_QUIET_RING_VOLUME = intPreferencesKey("pre_quiet_ring_volume")
        val PRE_QUIET_VERIFIED_OUTSIDE_DND = booleanPreferencesKey("pre_quiet_verified_outside_dnd")
        val LAST_KNOWN_NORMAL_VOLUME = intPreferencesKey("last_known_normal_volume")
        val LAST_QUIET_DISABLED_AT = longPreferencesKey("last_quiet_disabled_epoch_millis")

        // Stage C & V1.2 user preferences, PVG history, and onboarding progress
        val THEME_MODE = stringPreferencesKey("pref_theme_mode")
        val FOLLOW_SYSTEM_DARK = booleanPreferencesKey("pref_follow_system_dark")
        val LANGUAGE_CODE = stringPreferencesKey("pref_language_code")
        val ONBOARDING_LANGUAGE_CHOSEN = booleanPreferencesKey("pref_onboarding_language_chosen")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("pref_onboarding_completed")
        val ONBOARDING_STAGE = stringPreferencesKey("pref_onboarding_stage")
        val ONBOARDING_PAUSED = booleanPreferencesKey("pref_onboarding_paused")
        val DND_PREVIOUSLY_GRANTED = booleanPreferencesKey("pref_dnd_previously_granted")
        val LISTENER_PREVIOUSLY_GRANTED = booleanPreferencesKey("pref_listener_previously_granted")
        val DND_RETRY_COUNT = intPreferencesKey("pref_dnd_retry_count")
        val DND_FUNCTIONAL_VERIFIED = booleanPreferencesKey("pref_dnd_functional_verified")
        val DND_USER_DISABLED_DETECTED = booleanPreferencesKey("pref_dnd_user_disabled_detected")
        val SOUND_GUIDANCE_SHOWN = booleanPreferencesKey("pref_sound_guidance_shown")
        val ENTITLEMENT_MODE = stringPreferencesKey("pref_entitlement_mode")
        val TRIAL_STARTED_AT = longPreferencesKey("pref_trial_started_at")
        val TRIAL_REMINDER_DISMISSED = booleanPreferencesKey("pref_trial_reminder_dismissed")
        val PRO_ACKNOWLEDGED_AT = longPreferencesKey("pref_pro_acknowledged_at")
        val INITIAL_SEED_DONE = booleanPreferencesKey("pref_initial_seed_done")
        val AUTHOR_MODE_UNLOCKED = booleanPreferencesKey("pref_author_mode_unlocked")
        val AWAITING_PERMISSION_NAME = stringPreferencesKey("pref_awaiting_permission_name")
        val AWAITING_PERMISSION_SINCE = longPreferencesKey("pref_awaiting_permission_since")
        val PENDING_DND_ACTION = stringPreferencesKey("pref_pending_dnd_action")
    }

    val stateFlow: Flow<QuietieLiveState> = context.quietiePocDataStore.data.map { prefs ->
        parseLiveState(prefs)
    }

    val preferencesFlow: Flow<QuietieUserPreferences> = context.quietiePocDataStore.data.map { prefs ->
        parseUserPreferences(prefs)
    }

    suspend fun readSnapshot(): QuietieLiveState = stateFlow.first()

    suspend fun readPreferences(): QuietieUserPreferences = preferencesFlow.first()

    suspend fun updateState(transform: (QuietieLiveState) -> QuietieLiveState): QuietieLiveState {
        var result = QuietieLiveState()
        context.quietiePocDataStore.edit { prefs ->
            val current = parseLiveState(prefs)
            val next = transform(current)
            result = next
            prefs[Keys.EFFECTIVE_MODE] = next.effectiveMode.name
            prefs[Keys.ACTIVE_PROFILE_ID] = next.activeProfileId
            prefs[Keys.ACTIVE_PROFILE_NAME] = next.activeProfileName
            val zenId = next.ownedZenRuleId
            if (zenId != null) {
                prefs[Keys.OWNED_ZEN_RULE_ID] = zenId
            } else {
                prefs.remove(Keys.OWNED_ZEN_RULE_ID)
            }
            val expiresAt = next.manualOverrideExpiresAtMillis
            if (expiresAt != null && expiresAt > 0L) {
                prefs[Keys.MANUAL_EXPIRES_AT] = expiresAt
            } else {
                prefs.remove(Keys.MANUAL_EXPIRES_AT)
            }
            val durLabel = next.manualOverrideDurationLabel
            if (!durLabel.isNullOrBlank()) {
                prefs[Keys.MANUAL_DURATION_LABEL] = durLabel
            } else {
                prefs.remove(Keys.MANUAL_DURATION_LABEL)
            }
            prefs[Keys.LAST_TOGGLE_AT] = next.lastToggleEpochMillis
            prefs[Keys.LAST_STATUS_NOTE] = next.lastStatusNote
            val preQuietRinger = next.preQuietRingerModeLabel
            if (!preQuietRinger.isNullOrBlank()) {
                prefs[Keys.PRE_QUIET_RINGER_MODE] = preQuietRinger
            } else {
                prefs.remove(Keys.PRE_QUIET_RINGER_MODE)
            }
            val preQuietVol = next.preQuietRingVolumePercent
            if (preQuietVol != null) {
                prefs[Keys.PRE_QUIET_RING_VOLUME] = preQuietVol
            } else {
                prefs.remove(Keys.PRE_QUIET_RING_VOLUME)
            }
            prefs[Keys.PRE_QUIET_VERIFIED_OUTSIDE_DND] = next.preQuietVerifiedOutsideDnd
            val lastNormalVol = next.lastKnownNormalVolumePercent
            if (lastNormalVol != null && lastNormalVol > 0) {
                prefs[Keys.LAST_KNOWN_NORMAL_VOLUME] = lastNormalVol
            }
            if (next.lastQuietDisabledEpochMillis > 0L) {
                prefs[Keys.LAST_QUIET_DISABLED_AT] = next.lastQuietDisabledEpochMillis
            } else {
                prefs.remove(Keys.LAST_QUIET_DISABLED_AT)
            }
        }
        return result
    }

    suspend fun updatePreferences(transform: (QuietieUserPreferences) -> QuietieUserPreferences): QuietieUserPreferences {
        var result = QuietieUserPreferences()
        context.quietiePocDataStore.edit { prefs ->
            val current = parseUserPreferences(prefs)
            val next = transform(current)
            result = next
            prefs[Keys.THEME_MODE] = next.themeModeName
            prefs[Keys.FOLLOW_SYSTEM_DARK] = next.followSystemDark
            prefs[Keys.LANGUAGE_CODE] = next.languageCode
            prefs[Keys.ONBOARDING_LANGUAGE_CHOSEN] = next.onboardingLanguageChosen
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.ONBOARDING_STAGE] = next.onboardingStageName
            prefs[Keys.ONBOARDING_PAUSED] = next.onboardingPaused
            prefs[Keys.DND_PREVIOUSLY_GRANTED] = next.dndPreviouslyGranted
            prefs[Keys.LISTENER_PREVIOUSLY_GRANTED] = next.listenerPreviouslyGranted
            prefs[Keys.DND_RETRY_COUNT] = next.dndRetryCount
            prefs[Keys.DND_FUNCTIONAL_VERIFIED] = next.dndFunctionalVerified
            prefs[Keys.DND_USER_DISABLED_DETECTED] = next.dndUserDisabledRuleDetected
            prefs[Keys.SOUND_GUIDANCE_SHOWN] = next.soundGuidanceShown
            prefs[Keys.ENTITLEMENT_MODE] = next.entitlementModeName
            prefs[Keys.TRIAL_STARTED_AT] = next.trialStartedAtMillis
            prefs[Keys.TRIAL_REMINDER_DISMISSED] = next.trialReminderDismissed
            prefs[Keys.PRO_ACKNOWLEDGED_AT] = next.proAcknowledgedAtMillis
            prefs[Keys.INITIAL_SEED_DONE] = next.initialSeedDone
            prefs[Keys.AUTHOR_MODE_UNLOCKED] = next.authorModeUnlocked
            val awaitingName = next.awaitingPermissionName
            if (!awaitingName.isNullOrBlank()) {
                prefs[Keys.AWAITING_PERMISSION_NAME] = awaitingName
            } else {
                prefs.remove(Keys.AWAITING_PERMISSION_NAME)
            }
            if (next.awaitingPermissionSinceMillis > 0L) {
                prefs[Keys.AWAITING_PERMISSION_SINCE] = next.awaitingPermissionSinceMillis
            } else {
                prefs.remove(Keys.AWAITING_PERMISSION_SINCE)
            }
            val pendingAction = next.pendingDndActionEncoded
            if (!pendingAction.isNullOrBlank()) {
                prefs[Keys.PENDING_DND_ACTION] = pendingAction
            } else {
                prefs.remove(Keys.PENDING_DND_ACTION)
            }
        }
        return result
    }

    private fun parseLiveState(prefs: Preferences): QuietieLiveState {
        val modeName = prefs[Keys.EFFECTIVE_MODE] ?: EffectiveModeState.NORMAL.name
        val parsedMode = runCatching { EffectiveModeState.valueOf(modeName) }
            .getOrDefault(EffectiveModeState.NORMAL)
        return QuietieLiveState(
            effectiveMode = parsedMode,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "normal",
            activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Normal",
            ownedZenRuleId = prefs[Keys.OWNED_ZEN_RULE_ID],
            manualOverrideExpiresAtMillis = prefs[Keys.MANUAL_EXPIRES_AT]?.takeIf { it > 0L },
            manualOverrideDurationLabel = prefs[Keys.MANUAL_DURATION_LABEL]?.takeIf { it.isNotBlank() },
            lastToggleEpochMillis = prefs[Keys.LAST_TOGGLE_AT] ?: 0L,
            lastStatusNote = prefs[Keys.LAST_STATUS_NOTE] ?: "Ready · Local only",
            preQuietRingerModeLabel = prefs[Keys.PRE_QUIET_RINGER_MODE]?.takeIf { it.isNotBlank() },
            preQuietRingVolumePercent = prefs[Keys.PRE_QUIET_RING_VOLUME],
            preQuietVerifiedOutsideDnd = prefs[Keys.PRE_QUIET_VERIFIED_OUTSIDE_DND] ?: false,
            lastKnownNormalVolumePercent = prefs[Keys.LAST_KNOWN_NORMAL_VOLUME]?.takeIf { it > 0 },
            lastQuietDisabledEpochMillis = prefs[Keys.LAST_QUIET_DISABLED_AT] ?: 0L,
        )
    }

    private fun parseUserPreferences(prefs: Preferences): QuietieUserPreferences {
        val initialSeedDone = prefs[Keys.INITIAL_SEED_DONE] ?: false
        val onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: initialSeedDone
        val onboardingLanguageChosen = prefs[Keys.ONBOARDING_LANGUAGE_CHOSEN] ?: onboardingCompleted
        return QuietieUserPreferences(
            themeModeName = prefs[Keys.THEME_MODE] ?: "ZEN",
            followSystemDark = prefs[Keys.FOLLOW_SYSTEM_DARK] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: defaultLanguageCodeForSystemLocale(),
            onboardingLanguageChosen = onboardingLanguageChosen,
            onboardingCompleted = onboardingCompleted,
            onboardingStageName = prefs[Keys.ONBOARDING_STAGE] ?: OnboardingStage.WELCOME.name,
            onboardingPaused = prefs[Keys.ONBOARDING_PAUSED] ?: false,
            dndPreviouslyGranted = prefs[Keys.DND_PREVIOUSLY_GRANTED] ?: false,
            listenerPreviouslyGranted = prefs[Keys.LISTENER_PREVIOUSLY_GRANTED] ?: false,
            dndRetryCount = prefs[Keys.DND_RETRY_COUNT] ?: 0,
            dndFunctionalVerified = prefs[Keys.DND_FUNCTIONAL_VERIFIED] ?: false,
            dndUserDisabledRuleDetected = prefs[Keys.DND_USER_DISABLED_DETECTED] ?: false,
            soundGuidanceShown = prefs[Keys.SOUND_GUIDANCE_SHOWN] ?: false,
            entitlementModeName = prefs[Keys.ENTITLEMENT_MODE] ?: "FREE",
            trialStartedAtMillis = prefs[Keys.TRIAL_STARTED_AT] ?: 0L,
            trialReminderDismissed = prefs[Keys.TRIAL_REMINDER_DISMISSED] ?: false,
            proAcknowledgedAtMillis = prefs[Keys.PRO_ACKNOWLEDGED_AT] ?: 0L,
            initialSeedDone = initialSeedDone,
            authorModeUnlocked = prefs[Keys.AUTHOR_MODE_UNLOCKED] ?: false,
            awaitingPermissionName = prefs[Keys.AWAITING_PERMISSION_NAME]?.takeIf { it.isNotBlank() },
            awaitingPermissionSinceMillis = prefs[Keys.AWAITING_PERMISSION_SINCE] ?: 0L,
            pendingDndActionEncoded = prefs[Keys.PENDING_DND_ACTION]?.takeIf { it.isNotBlank() },
        )
    }

    companion object {
        const val DEBOUNCE_WINDOW_MS = 400L
        const val PENDING_RETURN_TTL_MS = 5 * 60 * 1000L
    }
}
