package com.example.poc.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.poc.domain.EffectiveModeState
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
)

data class QuietieUserPreferences(
    val themeModeName: String = "ZEN",
    val followSystemDark: Boolean = false,
    val languageCode: String = "EN",
    val onboardingCompleted: Boolean = true,
    val soundGuidanceShown: Boolean = false,
    val entitlementModeName: String = "FREE", // FREE, TRIAL_ACTIVE, TRIAL_EXPIRED, PRO_OWNED
    val trialStartedAtMillis: Long = 0L,
    val trialReminderDismissed: Boolean = false,
    val proAcknowledgedAtMillis: Long = 0L,
)

/**
 * Single local source of truth shared by Home UI, 1x1 / 2x1 / 4x2 Widgets,
 * Quick Settings Tile, NotificationListenerService, and Boot/Schedule reconciliation.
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

        // Stage C user preferences & local entitlement cache
        val THEME_MODE = stringPreferencesKey("pref_theme_mode")
        val FOLLOW_SYSTEM_DARK = booleanPreferencesKey("pref_follow_system_dark")
        val LANGUAGE_CODE = stringPreferencesKey("pref_language_code")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("pref_onboarding_completed")
        val SOUND_GUIDANCE_SHOWN = booleanPreferencesKey("pref_sound_guidance_shown")
        val ENTITLEMENT_MODE = stringPreferencesKey("pref_entitlement_mode")
        val TRIAL_STARTED_AT = longPreferencesKey("pref_trial_started_at")
        val TRIAL_REMINDER_DISMISSED = booleanPreferencesKey("pref_trial_reminder_dismissed")
        val PRO_ACKNOWLEDGED_AT = longPreferencesKey("pref_pro_acknowledged_at")
    }

    val stateFlow: Flow<QuietieLiveState> = context.quietiePocDataStore.data.map { prefs ->
        val modeName = prefs[Keys.EFFECTIVE_MODE] ?: EffectiveModeState.NORMAL.name
        val parsedMode = runCatching { EffectiveModeState.valueOf(modeName) }
            .getOrDefault(EffectiveModeState.NORMAL)
        QuietieLiveState(
            effectiveMode = parsedMode,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "normal",
            activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Normal",
            ownedZenRuleId = prefs[Keys.OWNED_ZEN_RULE_ID],
            manualOverrideExpiresAtMillis = prefs[Keys.MANUAL_EXPIRES_AT]?.takeIf { it > 0L },
            manualOverrideDurationLabel = prefs[Keys.MANUAL_DURATION_LABEL]?.takeIf { it.isNotBlank() },
            lastToggleEpochMillis = prefs[Keys.LAST_TOGGLE_AT] ?: 0L,
            lastStatusNote = prefs[Keys.LAST_STATUS_NOTE] ?: "Ready · Local only",
        )
    }

    val preferencesFlow: Flow<QuietieUserPreferences> = context.quietiePocDataStore.data.map { prefs ->
        QuietieUserPreferences(
            themeModeName = prefs[Keys.THEME_MODE] ?: "ZEN",
            followSystemDark = prefs[Keys.FOLLOW_SYSTEM_DARK] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "EN",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: true,
            soundGuidanceShown = prefs[Keys.SOUND_GUIDANCE_SHOWN] ?: false,
            entitlementModeName = prefs[Keys.ENTITLEMENT_MODE] ?: "FREE",
            trialStartedAtMillis = prefs[Keys.TRIAL_STARTED_AT] ?: 0L,
            trialReminderDismissed = prefs[Keys.TRIAL_REMINDER_DISMISSED] ?: false,
            proAcknowledgedAtMillis = prefs[Keys.PRO_ACKNOWLEDGED_AT] ?: 0L,
        )
    }

    suspend fun readSnapshot(): QuietieLiveState = stateFlow.first()

    suspend fun readPreferences(): QuietieUserPreferences = preferencesFlow.first()

    suspend fun updateState(transform: (QuietieLiveState) -> QuietieLiveState): QuietieLiveState {
        var result = QuietieLiveState()
        context.quietiePocDataStore.edit { prefs ->
            val current = QuietieLiveState(
                effectiveMode = runCatching {
                    EffectiveModeState.valueOf(prefs[Keys.EFFECTIVE_MODE] ?: EffectiveModeState.NORMAL.name)
                }.getOrDefault(EffectiveModeState.NORMAL),
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "normal",
                activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Normal",
                ownedZenRuleId = prefs[Keys.OWNED_ZEN_RULE_ID],
                manualOverrideExpiresAtMillis = prefs[Keys.MANUAL_EXPIRES_AT]?.takeIf { it > 0L },
                manualOverrideDurationLabel = prefs[Keys.MANUAL_DURATION_LABEL]?.takeIf { it.isNotBlank() },
                lastToggleEpochMillis = prefs[Keys.LAST_TOGGLE_AT] ?: 0L,
                lastStatusNote = prefs[Keys.LAST_STATUS_NOTE] ?: "Ready · Local only",
            )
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
        }
        return result
    }

    suspend fun updatePreferences(transform: (QuietieUserPreferences) -> QuietieUserPreferences): QuietieUserPreferences {
        var result = QuietieUserPreferences()
        context.quietiePocDataStore.edit { prefs ->
            val current = QuietieUserPreferences(
                themeModeName = prefs[Keys.THEME_MODE] ?: "ZEN",
                followSystemDark = prefs[Keys.FOLLOW_SYSTEM_DARK] ?: false,
                languageCode = prefs[Keys.LANGUAGE_CODE] ?: "EN",
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: true,
                soundGuidanceShown = prefs[Keys.SOUND_GUIDANCE_SHOWN] ?: false,
                entitlementModeName = prefs[Keys.ENTITLEMENT_MODE] ?: "FREE",
                trialStartedAtMillis = prefs[Keys.TRIAL_STARTED_AT] ?: 0L,
                trialReminderDismissed = prefs[Keys.TRIAL_REMINDER_DISMISSED] ?: false,
                proAcknowledgedAtMillis = prefs[Keys.PRO_ACKNOWLEDGED_AT] ?: 0L,
            )
            val next = transform(current)
            result = next
            prefs[Keys.THEME_MODE] = next.themeModeName
            prefs[Keys.FOLLOW_SYSTEM_DARK] = next.followSystemDark
            prefs[Keys.LANGUAGE_CODE] = next.languageCode
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.SOUND_GUIDANCE_SHOWN] = next.soundGuidanceShown
            prefs[Keys.ENTITLEMENT_MODE] = next.entitlementModeName
            prefs[Keys.TRIAL_STARTED_AT] = next.trialStartedAtMillis
            prefs[Keys.TRIAL_REMINDER_DISMISSED] = next.trialReminderDismissed
            prefs[Keys.PRO_ACKNOWLEDGED_AT] = next.proAcknowledgedAtMillis
        }
        return result
    }

    companion object {
        const val DEBOUNCE_WINDOW_MS = 400L
    }
}
