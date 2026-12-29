package com.example.stagea

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.poc.platform.QuietieSoundSynthesizer

enum class PreviewEffectiveState {
    NORMAL,
    ACTIVATING,
    QUIET,
    LIMITED,
    CHECK,
}

enum class AlertBehavior {
    RING,
    VIBRATE,
    SILENT,
    DEFAULT,
}

enum class OtherRulePolicy {
    SYSTEM_DEFAULT,
    SILENT,
}

enum class MainTab {
    HOME,
    PROFILES,
    SCHEDULE,
    SETTINGS,
}

enum class HomeSegment {
    APPS,
    PEOPLE,
}

enum class EntitlementPreviewMode {
    FREE,
    TRIAL_ACTIVE,
    TRIAL_EXPIRED,
    PRO_OWNED,
}

enum class SettingsSubRoute {
    NONE,
    ONBOARDING,
    BRAND_LOGO,
    APPEARANCE,
    LANGUAGE,
    SOUNDS_HUB,
    WIDGETS,
    WIDGET_CONFIG,
    HEALTH_CHECK,
    RECENT_ACTIVITY,
    RESTORE_SETTINGS,
    PROFILE_EDITOR,
    SCHEDULE_EDITOR,
}

sealed interface PreviewModal {
    data object AddApps : PreviewModal // APP-01
    data class AppDetail(val appId: String) : PreviewModal // APP-02
    data object AddPeople : PreviewModal // PE-01
    data class ContactDetail(val personId: String) : PreviewModal // PE-02
    data class PersonalChannels(val personName: String) : PreviewModal // PE-03
    data object OtherRules : PreviewModal // RL-01
    data class Conflict(val appName: String, val personName: String) : PreviewModal // CF-01 / BS-01
    data class RuleRestricted(val ruleTitle: String) : PreviewModal // CF-02
    data class SoundGuidance(val targetName: String, val isPerson: Boolean) : PreviewModal // BS-02
    data class QuickQuiet(val expanded: Boolean = false) : PreviewModal // BS-03 / QQ-01
    data class SoundPicker(val targetAppId: String?, val current: String) : PreviewModal // AU-01
    data class RingtonePicker(val targetPersonId: String?, val current: String) : PreviewModal // AU-02
    data class HapticPicker(val targetAppId: String?, val current: String) : PreviewModal // HP-01
    data class ScheduleOverlap(val candidateName: String, val existingName: String, val window: String) : PreviewModal // SC-03
    data object QuickDndAccess : PreviewModal // PVG DND Core Gate & Recovery
    data object PermissionRevoked : PreviewModal // Post-onboarding DND revocation recovery
    data object NotificationAccess : PreviewModal // PER-01 + Disconnected Recovery
    data object UsageAccess : PreviewModal // EX-01
    data object WidgetManualFallback : PreviewModal // EX-02
    data object TrialIntro : PreviewModal // BI-01
    data object ProPurchase : PreviewModal // BI-02
    data object TrialExpiry : PreviewModal // BI-03
    data object PrivacyInfo : PreviewModal // ST-01 -> Privacy
    data object HelpSupport : PreviewModal // ST-01 -> Help & support
    data object StageAReview : PreviewModal // Discreet Stage A review sheet
    data object AuthorPinGate : PreviewModal // Hidden author PIN verification
    data object AuthorTestingPanel : PreviewModal // Author Paid vs Free testing panel
}

@Immutable
data class PreviewAppRule(
    val id: String,
    val name: String,
    val monogram: String,
    val tint: Color,
    val behavior: AlertBehavior,
    val soundName: String,
    val hapticName: String,
    val pinned: Boolean = false,
    val pausedByFreeCap: Boolean = false,
)

@Immutable
data class PreviewPersonRule(
    val id: String,
    val name: String,
    val initial: String,
    val behavior: AlertBehavior,
    val isVip: Boolean,
    val ringtoneName: String,
    val hapticLabel: String,
    val pausedByFreeCap: Boolean = false,
    val phoneNumber: String = "+174 · +85 5399 6457",
    val overrideSoundSettings: Boolean = false,
    val priorityLevel: Float = 0.42f,
    val hasActiveIndicator: Boolean = true,
    val avatarPath: String? = null,
    val avatarTintKey: String? = null,
    val systemContactName: String = "",
    val secondaryPhoneNumber: String = "",
    val relationshipTag: String = "",
    val personalNote: String = "",
    val repeatCallerBreakthrough: Boolean = false,
)

@Immutable
data class PreviewProfile(
    val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val isReadOnly: Boolean,
    val subtitle: String,
)

@Immutable
data class PreviewSchedule(
    val id: String,
    val name: String,
    val profileName: String,
    val days: Set<Int>, // 0=Mon .. 6=Sun
    val startTime: String,
    val endTime: String,
    val overnight: Boolean,
    val enabled: Boolean,
)

@Immutable
data class PreviewActivityRecord(
    val id: String,
    val time: String,
    val summary: String,
    val status: String, // Applied / Unverified / Limited / Not verified
)

object QuietiePreviewFixtures {
    val initialApps = listOf(
        PreviewAppRule(
            id = "whatsapp",
            name = "WhatsApp",
            monogram = "W",
            tint = Color(0xFF25D366),
            behavior = AlertBehavior.RING,
            soundName = "Dew",
            hapticName = "Double Tap",
            pinned = true,
        ),
        PreviewAppRule(
            id = "wechat",
            name = "WeChat",
            monogram = "微",
            tint = Color(0xFF5D9668),
            behavior = AlertBehavior.VIBRATE,
            soundName = "Dew",
            hapticName = "Single Tap",
        ),
        PreviewAppRule(
            id = "gmail",
            name = "Gmail",
            monogram = "M",
            tint = Color(0xFFB36A5E),
            behavior = AlertBehavior.SILENT,
            soundName = "Bamboo",
            hapticName = "Soft Rhythm",
        ),
        PreviewAppRule(
            id = "calendar",
            name = "Calendar",
            monogram = "31",
            tint = Color(0xFF5B7E9E),
            behavior = AlertBehavior.DEFAULT,
            soundName = "Pearl",
            hapticName = "Single Tap",
        ),
    )

    val suggestedAddApps = listOf(
        PreviewAppRule("instagram", "Instagram", "Ig", Color(0xFF9C6D8A), AlertBehavior.SILENT, "Echo", "Ripple"),
        PreviewAppRule("telegram", "Telegram", "T", Color(0xFF4A89B8), AlertBehavior.RING, "Dew", "Single Tap"),
        PreviewAppRule("slack", "Slack", "S", Color(0xFF7D5A82), AlertBehavior.VIBRATE, "Pearl", "Double Tap"),
        PreviewAppRule("outlook", "Outlook", "O", Color(0xFF3E6F9E), AlertBehavior.SILENT, "Drop", "Single Tap"),
        PreviewAppRule("messages", "Messages", "Ms", Color(0xFF53846B), AlertBehavior.RING, "Rain", "Heartbeat"),
    )

    val initialPeople = listOf(
        PreviewPersonRule(
            id = "emma",
            name = "Emma",
            initial = "E",
            behavior = AlertBehavior.SILENT,
            isVip = true,
            ringtoneName = "Dew",
            hapticLabel = "Device support required",
            phoneNumber = "+174 · +85 5399 6457",
            overrideSoundSettings = true,
            priorityLevel = 0.45f,
            hasActiveIndicator = true,
        ),
        PreviewPersonRule(
            id = "liam",
            name = "Liam",
            initial = "L",
            behavior = AlertBehavior.SILENT,
            isVip = false,
            ringtoneName = "Dew",
            hapticLabel = "Device support required",
            phoneNumber = "+174 · +85 4821 9034",
            overrideSoundSettings = false,
            priorityLevel = 0.35f,
            hasActiveIndicator = true,
        ),
        PreviewPersonRule(
            id = "sophia",
            name = "Sophia",
            initial = "S",
            behavior = AlertBehavior.DEFAULT,
            isVip = false,
            ringtoneName = "Vibrate",
            hapticLabel = "Device support required",
            phoneNumber = "+174 · +85 7710 2289",
            overrideSoundSettings = false,
            priorityLevel = 0.30f,
            hasActiveIndicator = true,
        ),
        PreviewPersonRule(
            id = "noah",
            name = "Noah",
            initial = "N",
            behavior = AlertBehavior.DEFAULT,
            isVip = false,
            ringtoneName = "Default",
            hapticLabel = "Device support required",
            phoneNumber = "+174 · +85 6104 3318",
            overrideSoundSettings = false,
            priorityLevel = 0.20f,
            hasActiveIndicator = false,
        ),
    )

    val suggestedContacts = listOf(
        PreviewPersonRule("dad", "Dad", "D", AlertBehavior.RING, true, "Breeze Loop", "Device support required", phoneNumber = "+174 · +85 3301 4412"),
        PreviewPersonRule("alex", "Alex", "A", AlertBehavior.VIBRATE, false, "Pearl Chime", "Device support required", phoneNumber = "+174 · +85 9012 7781"),
        PreviewPersonRule("sarah", "Sarah", "S", AlertBehavior.SILENT, false, "System Default", "Device support required", phoneNumber = "+174 · +85 2190 5543"),
    )

    // Strict Decision #1: Only Normal (read-only) and Quiet exist by default; zero pre-seeded Work/Sleep/Focus/Relax.
    val initialProfiles = listOf(
        PreviewProfile("normal", "Normal", isBuiltIn = true, isReadOnly = true, subtitle = "Your usual Android settings"),
        PreviewProfile("quiet", "Quiet", isBuiltIn = true, isReadOnly = false, subtitle = "Keep what matters"),
    )

    val sampleScheduleBedtime = PreviewSchedule(
        id = "bedtime",
        name = "Bedtime",
        profileName = "Quiet",
        days = setOf(0, 1, 2, 3, 4, 5, 6),
        startTime = "22:00",
        endTime = "07:00",
        overnight = true,
        enabled = true,
    )

    val initialActivityLog = listOf(
        PreviewActivityRecord("a1", "21:45", "Quietie preview switch toggled (Stage A)", "Not verified"),
        PreviewActivityRecord("a2", "21:30", "Quiet rule check · DND policy (Stage B pending)", "Unverified"),
        PreviewActivityRecord("a3", "21:12", "Notification listener status check", "Limited"),
    )

    val notificationTones: List<Pair<String, String>> = QuietieSoundSynthesizer.notificationTones.map { spec ->
        val tier = if (spec.isFreeTier) "Free" else "Pro"
        spec.name to "${spec.family.label} · ${spec.description} · $tier"
    }

    val ringtones: List<Pair<String, String>> = QuietieSoundSynthesizer.ringtones.map { spec ->
        val tier = if (spec.isFreeTier) "Free" else "Pro"
        spec.name to "${spec.family.label} · ${spec.description} · $tier"
    }

    val haptics = listOf(
        "Single Tap" to "1 short crisp pulse · Free",
        "Double Tap" to "2 gentle pulses · Free",
        "Heartbeat" to "Short-long natural cadence · Free",
        "Triple Tap" to "3 crisp pulses · Pro",
        "Long Pulse" to "Sustained calm pulse · Pro",
        "Wave" to "Gradual swell & fade · Pro",
        "Ripple" to "Tapering soft pulses · Pro",
        "Soft Rhythm" to "Calm rhythmic pattern · Pro",
    )
}
