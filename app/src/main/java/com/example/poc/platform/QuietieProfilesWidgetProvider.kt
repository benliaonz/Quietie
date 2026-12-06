package com.example.poc.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.poc.data.QuietieLiveState
import com.example.poc.domain.EffectiveModeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 4x2 Multi-Profile Home-Screen Widget (Pro · WG-04) synced to QuietieStateStore and Room Profiles.
 */
class QuietieProfilesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                val state = coordinator.stateStore.readSnapshot()
                val customProfile = coordinator.db.profileDao().getAllOnce().firstOrNull { !it.isBuiltIn }
                val views = buildRemoteViews(context, state, customProfile?.id, customProfile?.name)
                appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SELECT_PROFILE) {
            val targetId = intent.getStringExtra(EXTRA_PROFILE_ID) ?: "normal"
            val targetName = intent.getStringExtra(EXTRA_PROFILE_NAME) ?: "Normal"
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val coordinator = QuietiePocCoordinator(context)
                    val res = coordinator.activateProfile(
                        profileId = targetId,
                        profileName = targetName,
                        source = "4x2 Profiles Widget",
                    )
                    if (res.requiresHealthCheck) {
                        val repairIntent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            putExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, true)
                        }
                        runCatching { context.startActivity(repairIntent) }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_SELECT_PROFILE = "com.aistudio.quietie.ACTION_WIDGET_SELECT_PROFILE"
        const val EXTRA_PROFILE_ID = "profile_id"
        const val EXTRA_PROFILE_NAME = "profile_name"

        fun refreshAll(
            context: Context,
            state: QuietieLiveState,
            customProfileId: String? = null,
            customProfileName: String? = null,
        ) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieProfilesWidgetProvider::class.java)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, state, customProfileId, customProfileName)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        fun buildRemoteViews(
            context: Context,
            state: QuietieLiveState,
            customProfileId: String?,
            customProfileName: String?,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_profiles)
            val headerState = when (state.effectiveMode) {
                EffectiveModeState.QUIET -> state.activeProfileName.ifBlank { "Quiet" }
                EffectiveModeState.CHECK -> "Check required"
                EffectiveModeState.LIMITED -> "Limited"
                else -> "Normal"
            }
            views.setTextViewText(R.id.widget_profiles_header, "Quietie · $headerState")

            val normalActive = state.effectiveMode == EffectiveModeState.NORMAL
            val quietActive = state.effectiveMode == EffectiveModeState.QUIET && state.activeProfileId == "quiet"
            val customActive = state.effectiveMode == EffectiveModeState.QUIET &&
                customProfileId != null && state.activeProfileId == customProfileId

            styleButton(views, R.id.widget_btn_normal, "Normal", normalActive)
            styleButton(views, R.id.widget_btn_quiet, "Quiet", quietActive)

            val thirdLabel = customProfileName ?: "Health"
            styleButton(views, R.id.widget_btn_custom, thirdLabel, customActive)

            views.setOnClickPendingIntent(
                R.id.widget_btn_normal,
                profileIntent(context, 9013, "normal", "Normal"),
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_quiet,
                profileIntent(context, 9014, "quiet", "Quiet"),
            )
            if (customProfileId != null && customProfileName != null) {
                views.setOnClickPendingIntent(
                    R.id.widget_btn_custom,
                    profileIntent(context, 9015, customProfileId, customProfileName),
                )
            } else {
                val healthIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, true)
                }
                val pi = PendingIntent.getActivity(
                    context,
                    9016,
                    healthIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_btn_custom, pi)
            }
            return views
        }

        private fun styleButton(views: RemoteViews, viewId: Int, text: String, active: Boolean) {
            views.setTextViewText(viewId, text)
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (active) R.drawable.bg_widget_quiet else R.drawable.bg_widget_normal,
            )
            views.setTextColor(
                viewId,
                if (active) Color.parseColor("#F5F4F0") else Color.parseColor("#1A1B19"),
            )
        }

        private fun profileIntent(context: Context, reqCode: Int, id: String, name: String): PendingIntent {
            val intent = Intent(context, QuietieProfilesWidgetProvider::class.java).apply {
                action = ACTION_SELECT_PROFILE
                putExtra(EXTRA_PROFILE_ID, id)
                putExtra(EXTRA_PROFILE_NAME, name)
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
