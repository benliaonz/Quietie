package com.example.poc.permission

import android.os.Build

enum class DeviceOemFamily(val displayName: String) {
    OPPO_COLOROS("OPPO ColorOS"),
    ONEPLUS_OXYGENOS("OnePlus OxygenOS"),
    GOOGLE_PIXEL("Google Pixel"),
    SAMSUNG_ONE_UI("Samsung One UI"),
    XIAOMI_HYPEROS("Xiaomi HyperOS"),
    GENERIC_ANDROID_15("Android 15+"),
}

data class OemGuidanceSpec(
    val oemFamily: DeviceOemFamily,
    val badgeText: String,
    val headline: String,
    val settingsPathHint: String,
    val steps: List<String>,
    val backgroundStabilityTip: String?,
)

/**
 * Provides calm, manufacturer-specific guidance for Android 15+ devices (V1.2 Section 14),
 * prioritising OPPO ColorOS, Google Pixel, Samsung One UI, and Xiaomi HyperOS, with safe generic fallback.
 * Never assumes undocumented OEM component names or forces battery-optimisation exemptions.
 */
object DeviceCompatibilityAdvisor {

    fun detectOemFamily(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
    ): DeviceOemFamily {
        val normalized = "$manufacturer $brand".lowercase()
        return when {
            normalized.contains("oppo") || normalized.contains("realme") -> DeviceOemFamily.OPPO_COLOROS
            normalized.contains("oneplus") -> DeviceOemFamily.ONEPLUS_OXYGENOS
            normalized.contains("google") || normalized.contains("pixel") -> DeviceOemFamily.GOOGLE_PIXEL
            normalized.contains("samsung") -> DeviceOemFamily.SAMSUNG_ONE_UI
            normalized.contains("xiaomi") || normalized.contains("redmi") || normalized.contains("poco") ->
                DeviceOemFamily.XIAOMI_HYPEROS
            else -> DeviceOemFamily.GENERIC_ANDROID_15
        }
    }

    fun guidanceFor(
        permission: ManagedPermission,
        oemFamily: DeviceOemFamily = detectOemFamily(),
        sdkInt: Int = Build.VERSION.SDK_INT,
        showBackgroundTip: Boolean = false,
    ): OemGuidanceSpec {
        val badge = "${oemFamily.displayName} · Android ${sdkToMarketingVersion(sdkInt)}"
        return when (permission) {
            ManagedPermission.DND_CORE -> dndGuidance(oemFamily, badge)
            ManagedPermission.NOTIFICATION_LISTENER -> listenerGuidance(oemFamily, badge, showBackgroundTip)
            ManagedPermission.CALL_SCREENING -> OemGuidanceSpec(
                oemFamily = oemFamily,
                badgeText = badge,
                headline = "Enable Caller Control",
                settingsPathHint = "Android role prompt → Select Quietie → Set as default",
                steps = listOf(
                    "Tap Allow in the Android role dialog.",
                    "Select Quietie for Caller ID & spam / Call screening.",
                    "Return automatically — Quietie verifies access right away.",
                ),
                backgroundStabilityTip = null,
            )
            ManagedPermission.USAGE_ACCESS -> OemGuidanceSpec(
                oemFamily = oemFamily,
                badgeText = badge,
                headline = "Optional Usage Access",
                settingsPathHint = "Settings → Special app access → Usage access → Quietie",
                steps = listOf(
                    "Find Quietie in Android's Usage access list.",
                    "Turn on Allow usage tracking (optional).",
                    "Return to Quietie for recently used app suggestions.",
                ),
                backgroundStabilityTip = null,
            )
            ManagedPermission.POST_NOTIFICATIONS -> OemGuidanceSpec(
                oemFamily = oemFamily,
                badgeText = badge,
                headline = "Local self-test notification",
                settingsPathHint = "Allow in the Android prompt",
                steps = listOf(
                    "Tap Allow on the Android notification prompt.",
                    "Quietie posts one brief, silent local test event and clears it automatically.",
                ),
                backgroundStabilityTip = null,
            )
        }
    }

    private fun dndGuidance(oem: DeviceOemFamily, badge: String): OemGuidanceSpec = when (oem) {
        DeviceOemFamily.OPPO_COLOROS -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "ColorOS Do Not Disturb path",
            settingsPathHint = "Settings → Apps → Special app access → Do Not Disturb → Quietie",
            steps = listOf(
                "Tap Open settings to jump to Do Not Disturb access.",
                "Find Quietie in the app list (if shown under Special app access).",
                "Turn on Allow Do Not Disturb access and confirm.",
                "Navigate back to Quietie — verification runs automatically.",
            ),
            backgroundStabilityTip = "ColorOS tip: if schedules pause in the background, check App info → Battery usage → Allow background activity.",
        )
        DeviceOemFamily.ONEPLUS_OXYGENOS -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "OxygenOS Do Not Disturb path",
            settingsPathHint = "Settings → Apps → Special app access → Do Not Disturb → Quietie",
            steps = listOf(
                "Tap Open settings to open Do Not Disturb access.",
                "Locate Quietie and toggle Allow ON.",
                "Return to Quietie — your Quiet rule is verified automatically.",
            ),
            backgroundStabilityTip = "OxygenOS tip: if scheduled Quiet delays, check App info → Battery usage → Allow background activity.",
        )
        DeviceOemFamily.SAMSUNG_ONE_UI -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "Samsung One UI Do Not Disturb path",
            settingsPathHint = "Settings → Apps → Special access → Do Not Disturb permission → Quietie",
            steps = listOf(
                "Tap Open settings to open Do Not Disturb permission.",
                "Scroll to Quietie and switch the toggle ON.",
                "Confirm Allow, then return to Quietie.",
            ),
            backgroundStabilityTip = "One UI tip: make sure Quietie is not listed under Deep sleeping apps if schedules stop firing.",
        )
        DeviceOemFamily.XIAOMI_HYPEROS -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "Xiaomi HyperOS Do Not Disturb path",
            settingsPathHint = "Settings → Privacy protection → Special permissions → Do Not Disturb → Quietie",
            steps = listOf(
                "Tap Open settings to open Do Not Disturb access.",
                "Select Quietie and turn Allow Do Not Disturb ON.",
                "If HyperOS displays a short confirmation countdown, wait and tap OK.",
                "Return to Quietie — readiness is verified automatically.",
            ),
            backgroundStabilityTip = "HyperOS tip: if background rules stop, check App info → Battery saver → No restrictions.",
        )
        DeviceOemFamily.GOOGLE_PIXEL -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "Pixel Do Not Disturb path",
            settingsPathHint = "Settings → Modes / Do Not Disturb access → Quietie",
            steps = listOf(
                "Tap Open settings to open Do Not Disturb access.",
                "Tap Quietie and turn Allow Do Not Disturb ON.",
                "Confirm Allow and tap Back to return to Quietie.",
            ),
            backgroundStabilityTip = null,
        )
        DeviceOemFamily.GENERIC_ANDROID_15 -> OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "Android Do Not Disturb path",
            settingsPathHint = "Settings → Apps → Special app access → Do Not Disturb → Quietie",
            steps = listOf(
                "Open Android settings.",
                "Find Quietie.",
                "Turn on Do Not Disturb access.",
                "Return to Quietie.",
            ),
            backgroundStabilityTip = null,
        )
    }

    private fun listenerGuidance(
        oem: DeviceOemFamily,
        badge: String,
        showBackgroundTip: Boolean,
    ): OemGuidanceSpec {
        val bgTip = if (!showBackgroundTip) {
            null
        } else {
            when (oem) {
                DeviceOemFamily.OPPO_COLOROS, DeviceOemFamily.ONEPLUS_OXYGENOS ->
                    "If Android disconnects Quietie repeatedly, check Settings → Apps → App management → Quietie → Battery usage → Allow background activity."
                DeviceOemFamily.SAMSUNG_ONE_UI ->
                    "If the listener disconnects repeatedly, check Settings → Apps → Quietie → Battery and remove Quietie from Deep sleeping apps."
                DeviceOemFamily.XIAOMI_HYPEROS ->
                    "If the listener disconnects repeatedly, check App info → Autostart and set Battery saver to No restrictions."
                else ->
                    "If Android paused the listener in the background, tap Reconnect or toggle Notification access off and on once."
            }
        }
        return OemGuidanceSpec(
            oemFamily = oem,
            badgeText = badge,
            headline = "Direct Notification Access path",
            settingsPathHint = "Quietie Notification Access page → Allow notification access",
            steps = listOf(
                "Quietie opens its direct Notification Access toggle page when supported.",
                "Turn on Allow notification access and confirm Android's prompt.",
                "Return to Quietie — both grant and live connection are verified automatically.",
            ),
            backgroundStabilityTip = bgTip,
        )
    }

    private fun sdkToMarketingVersion(sdkInt: Int): String = when {
        sdkInt >= 36 -> "16+"
        sdkInt == 35 -> "15"
        else -> "API $sdkInt"
    }
}
