package com.example.poc.domain

/**
 * Honest capability classification required by Stage B POC Matrix.
 */
enum class CapabilityStatus(val badge: String) {
    SUPPORTED("Supported"),
    LIMITED("Limited"),
    UNSUPPORTED("Unsupported"),
    UNKNOWN("Unknown"),
}

enum class VerificationSource(val label: String) {
    JVM_VERIFIED("JVM / Robolectric verified"),
    DEVICE_PROBE_LIVE("Live Android API probe"),
    NOT_TESTED_PHYSICAL_DEVICE("Not tested · Physical device required"),
}

data class PocCapabilityItem(
    val id: String,
    val title: String,
    val status: CapabilityStatus,
    val verificationSource: VerificationSource,
    val summary: String,
    val fallbackProposal: String,
    val actionLabel: String? = null,
)

enum class EffectiveModeState(val label: String) {
    NORMAL("Normal"),
    ACTIVATING("Activating"),
    QUIET("Quiet"),
    LIMITED("Limited"),
    CHECK("Check"),
}

enum class PocAlertMode {
    RING,
    VIBRATE,
    SILENT,
    DEFAULT,
}

enum class PocDefaultPolicy {
    SYSTEM_DEFAULT,
    SILENT,
}

enum class OwnedSettingType {
    ZEN_RULE,
    CONTACT_RINGTONE,
}

data class OwnedSettingSnapshot(
    val id: String,
    val settingType: OwnedSettingType,
    val targetKey: String,
    val displayLabel: String,
    val originalValue: String?,
    val lastQuietieWrittenValue: String?,
    val active: Boolean,
    val updatedAtMillis: Long,
)

enum class RestoreDecision(val label: String) {
    REMOVE_OWNED_RULE("Remove Quietie Zen rule"),
    REVERT_TO_ORIGINAL("Revert to original"),
    ALREADY_ORIGINAL("Already original"),
    SKIP_EXTERNAL_EDIT("Leave untouched (external change)"),
}

data class RestorePlanItem(
    val snapshot: OwnedSettingSnapshot,
    val currentSystemValue: String?,
    val decision: RestoreDecision,
    val note: String,
)

/**
 * 8 built-in calm haptic patterns from Master Prompt §5.2.
 * Each pattern defines waveform timings (ms) and optional amplitude levels (0..255).
 */
enum class HapticPatternSpec(
    val displayName: String,
    val description: String,
    val timingsMs: LongArray,
    val amplitudes: IntArray,
) {
    SINGLE_TAP(
        displayName = "Single Tap",
        description = "Brief soft confirmation",
        timingsMs = longArrayOf(0L, 45L),
        amplitudes = intArrayOf(0, 140),
    ),
    DOUBLE_TAP(
        displayName = "Double Tap",
        description = "Two balanced gentle taps",
        timingsMs = longArrayOf(0L, 40L, 90L, 40L),
        amplitudes = intArrayOf(0, 145, 0, 165),
    ),
    TRIPLE_TAP(
        displayName = "Triple Tap",
        description = "Light three-pulse cue",
        timingsMs = longArrayOf(0L, 35L, 75L, 35L, 75L, 45L),
        amplitudes = intArrayOf(0, 125, 0, 145, 0, 175),
    ),
    HEARTBEAT(
        displayName = "Heartbeat",
        description = "Calm lub-dub rhythm",
        timingsMs = longArrayOf(0L, 55L, 110L, 75L, 280L, 55L, 110L, 75L),
        amplitudes = intArrayOf(0, 150, 0, 195, 0, 150, 0, 195),
    ),
    LONG_PULSE(
        displayName = "Long Pulse",
        description = "Steady warm hold",
        timingsMs = longArrayOf(0L, 260L),
        amplitudes = intArrayOf(0, 155),
    ),
    WAVE(
        displayName = "Wave",
        description = "Gradual swell and release",
        timingsMs = longArrayOf(0L, 45L, 45L, 60L, 60L, 50L),
        amplitudes = intArrayOf(0, 75, 130, 190, 130, 70),
    ),
    RIPPLE(
        displayName = "Ripple",
        description = "Soft concentric echoes",
        timingsMs = longArrayOf(0L, 30L, 65L, 45L, 90L, 25L),
        amplitudes = intArrayOf(0, 180, 0, 135, 0, 85),
    ),
    SOFT_RHYTHM(
        displayName = "Soft Rhythm",
        description = "Gentle unhurried cadence",
        timingsMs = longArrayOf(0L, 40L, 120L, 40L, 180L, 70L),
        amplitudes = intArrayOf(0, 115, 0, 115, 0, 155),
    );

    companion object {
        fun fromDisplayName(name: String): HapticPatternSpec =
            entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: DOUBLE_TAP
    }
}
