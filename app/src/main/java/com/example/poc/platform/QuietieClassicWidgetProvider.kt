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
 * 2x1 Classic Home-Screen Widget (Pro · WG-04) synced to QuietieStateStore.
 */
class QuietieClassicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val state = QuietiePocCoordinator(context).stateStore.readSnapshot()
                val views = buildRemoteViews(context, state)
                appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CLASSIC_TOGGLE) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val result = QuietiePocCoordinator(context).toggleMode(source = "2x1 Classic Widget")
                    if (result.requiresHealthCheck) {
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
        const val ACTION_CLASSIC_TOGGLE = "com.aistudio.quietie.ACTION_CLASSIC_WIDGET_TOGGLE"

        fun refreshAll(context: Context, state: QuietieLiveState) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieClassicWidgetProvider::class.java)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, state)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        fun buildRemoteViews(context: Context, state: QuietieLiveState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_classic)
            when (state.effectiveMode) {
                EffectiveModeState.QUIET -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", R.drawable.bg_widget_quiet)
                    views.setImageViewResource(R.id.widget_classic_icon, R.drawable.ic_widget_moon)
                    views.setTextViewText(R.id.widget_classic_title, state.activeProfileName.ifBlank { "Quiet" })
                    views.setTextViewText(
                        R.id.widget_classic_subtitle,
                        state.manualOverrideDurationLabel ?: context.getString(R.string.poc_widget_tap_to_switch),
                    )
                    views.setTextColor(R.id.widget_classic_title, Color.parseColor("#F5F4F0"))
                    views.setTextColor(R.id.widget_classic_subtitle, Color.parseColor("#D9E2D4"))
                }
                EffectiveModeState.CHECK, EffectiveModeState.LIMITED -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", R.drawable.bg_widget_check)
                    views.setImageViewResource(R.id.widget_classic_icon, R.drawable.ic_widget_check)
                    views.setTextViewText(
                        R.id.widget_classic_title,
                        if (state.effectiveMode == EffectiveModeState.LIMITED) "Limited" else "Check",
                    )
                    views.setTextViewText(R.id.widget_classic_subtitle, "Tap to review permissions")
                    views.setTextColor(R.id.widget_classic_title, Color.parseColor("#8C5A2B"))
                    views.setTextColor(R.id.widget_classic_subtitle, Color.parseColor("#8C5A2B"))
                }
                else -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", R.drawable.bg_widget_normal)
                    views.setImageViewResource(R.id.widget_classic_icon, R.drawable.ic_widget_sun)
                    views.setTextViewText(R.id.widget_classic_title, context.getString(R.string.poc_state_normal))
                    views.setTextViewText(R.id.widget_classic_subtitle, context.getString(R.string.poc_widget_tap_to_switch))
                    views.setTextColor(R.id.widget_classic_title, Color.parseColor("#1A1B19"))
                    views.setTextColor(R.id.widget_classic_subtitle, Color.parseColor("#575953"))
                }
            }

            val toggleIntent = Intent(context, QuietieClassicWidgetProvider::class.java).apply {
                action = ACTION_CLASSIC_TOGGLE
            }
            val pi = PendingIntent.getBroadcast(
                context,
                9012,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_classic_root, pi)
            return views
        }
    }
}
