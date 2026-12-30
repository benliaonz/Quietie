package com.example.poc.permission

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.example.poc.platform.QuietieNotificationListenerService

data class PermissionIntentRoute(
    val intent: Intent?,
    val destinationLabel: String,
    val isDirectAppDestination: Boolean,
    val isAvailable: Boolean,
    val fallbackUsed: Boolean,
    val routeKind: PermissionRouteKind = when {
        !isAvailable -> PermissionRouteKind.UNAVAILABLE
        isDirectAppDestination -> PermissionRouteKind.DIRECT_PERMISSION_TOGGLE
        fallbackUsed -> PermissionRouteKind.APP_INFO_FALLBACK
        else -> PermissionRouteKind.PERMISSION_APP_LIST
    },
)

/**
 * Shortest-path Android 15+ permission intent router (V1.2 Section 5 & 10).
 *
 * Strictly uses documented public SDK actions, verifies Intent resolution before launching,
 * prefers application-specific detail pages over general lists, and falls back gracefully on OEMs.
 */
class PermissionIntentRouter(private val context: Context) {

    fun resolveDndAccessRoute(): PermissionIntentRoute {
        val primary = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(primary)) {
            return PermissionIntentRoute(
                intent = primary,
                destinationLabel = "Android Do Not Disturb access",
                isDirectAppDestination = false,
                isAvailable = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.PERMISSION_APP_LIST,
            )
        }
        return resolveAppDetailsFallback("Android App Info (DND fallback)")
    }

    /**
     * Returns true ONLY when the device exposes Android 15's dedicated per-rule AutomaticZenRule
     * settings activity (e.g., Pixel Android 15 Modes). Returns false on OEMs like OPPO ColorOS
     * that omit per-rule settings so Quietie never loops users back to an already-granted DND list.
     */
    fun supportsDirectZenRuleSettings(ruleId: String?): Boolean {
        if (ruleId.isNullOrBlank()) return false
        val ruleSettings = Intent(Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS).apply {
            putExtra(Settings.EXTRA_AUTOMATIC_ZEN_RULE_ID, ruleId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return canResolve(ruleSettings)
    }

    /**
     * Direct route to inspect/re-enable Quietie's own AutomaticZenRule if supported by the OS.
     * Does NOT silently redirect to the general DND Access list when unsupported.
     */
    fun resolveQuietieZenRuleRoute(ruleId: String?): PermissionIntentRoute {
        if (!ruleId.isNullOrBlank()) {
            val ruleSettings = Intent(Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS).apply {
                putExtra(Settings.EXTRA_AUTOMATIC_ZEN_RULE_ID, ruleId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolve(ruleSettings)) {
                return PermissionIntentRoute(
                    intent = ruleSettings,
                    destinationLabel = "Quietie Android DND rule",
                    isDirectAppDestination = true,
                    isAvailable = true,
                    fallbackUsed = false,
                    routeKind = PermissionRouteKind.DIRECT_PERMISSION_TOGGLE,
                )
            }
        }
        return PermissionIntentRoute(
            intent = null,
            destinationLabel = "In-app Quietie rule repair",
            isDirectAppDestination = false,
            isAvailable = false,
            fallbackUsed = false,
            routeKind = PermissionRouteKind.UNAVAILABLE,
        )
    }

    /**
     * Shortest supported Notification Listener route (V1.2 Section 10):
     * 1. Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS + EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME
     * 2. Fallback: Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
     * 3. Fallback: App Details
     */
    fun resolveNotificationListenerRoute(): PermissionIntentRoute {
        val component = ComponentName(context, QuietieNotificationListenerService::class.java)
        val directDetail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
            putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(directDetail)) {
            return PermissionIntentRoute(
                intent = directDetail,
                destinationLabel = "Quietie Notification Access page",
                isDirectAppDestination = true,
                isAvailable = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.DIRECT_PERMISSION_TOGGLE,
            )
        }

        val listFallback = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(listFallback)) {
            return PermissionIntentRoute(
                intent = listFallback,
                destinationLabel = "Android Notification Access list",
                isDirectAppDestination = false,
                isAvailable = true,
                fallbackUsed = true,
                routeKind = PermissionRouteKind.PERMISSION_APP_LIST,
            )
        }

        return resolveAppDetailsFallback("Android App Info (Notification Access fallback)")
    }

    /**
     * Shortest supported Call Screening route: native in-app RoleManager dialog (1 tap).
     */
    fun resolveCallScreeningRoleRoute(): PermissionIntentRoute {
        val rm = context.getSystemService(RoleManager::class.java)
        val roleIntent = runCatching {
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            } else {
                null
            }
        }.getOrNull()

        return if (roleIntent != null) {
            PermissionIntentRoute(
                intent = roleIntent,
                destinationLabel = "Android Call Screening dialog",
                isDirectAppDestination = true,
                isAvailable = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.NATIVE_DIALOG,
            )
        } else {
            PermissionIntentRoute(
                intent = null,
                destinationLabel = "Call Screening unavailable",
                isDirectAppDestination = false,
                isAvailable = false,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.UNAVAILABLE,
            )
        }
    }

    /**
     * Optional Tier 3 Usage Access route: tries package-scoped URI first, falls back to Usage Access list.
     */
    fun resolveUsageAccessRoute(): PermissionIntentRoute {
        val directPackage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(directPackage)) {
            return PermissionIntentRoute(
                intent = directPackage,
                destinationLabel = "Quietie Usage Access",
                isDirectAppDestination = true,
                isAvailable = true,
                fallbackUsed = false,
                routeKind = PermissionRouteKind.DIRECT_PERMISSION_TOGGLE,
            )
        }

        val general = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(general)) {
            return PermissionIntentRoute(
                intent = general,
                destinationLabel = "Android Usage Access list",
                isDirectAppDestination = false,
                isAvailable = true,
                fallbackUsed = true,
                routeKind = PermissionRouteKind.PERMISSION_APP_LIST,
            )
        }

        return resolveAppDetailsFallback("Android App Info")
    }

    fun launchRouteSafely(route: PermissionIntentRoute): Boolean {
        val intent = route.intent ?: return false
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun resolveAppDetailsFallback(label: String): PermissionIntentRoute {
        val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val available = canResolve(appDetails)
        // Generic App Info is NOT a direct permission toggle page.
        return PermissionIntentRoute(
            intent = if (available) appDetails else null,
            destinationLabel = label,
            isDirectAppDestination = false,
            isAvailable = available,
            fallbackUsed = true,
            routeKind = if (available) PermissionRouteKind.APP_INFO_FALLBACK else PermissionRouteKind.UNAVAILABLE,
        )
    }

    private fun canResolve(intent: Intent): Boolean {
        return runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
    }
}
