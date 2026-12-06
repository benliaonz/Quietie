package com.example.poc.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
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
 * Native 1x1 Home-Screen Widget (WG-01..03) synced to QuietieStateStore.
 *
 * - Always renders icon + concise text label (never color alone).
 * - Routine tap toggles Quietie state in background without opening MainActivity.
 * - Opens Health Check ONLY if permissions are missing (`CHECK` state).
 */
class QuietieMiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                val state = coordinator.stateStore.readSnapshot()
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context, state))
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_TOGGLE) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val coordinator = QuietiePocCoordinator(context)
                    val result = coordinator.toggleMode(source = "1x1 Widget")
                    if (result.requiresHealthCheck) {
                        val repairIntent = Intent(context, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            putExtra(EXTRA_OPEN_HEALTH_CHECK, true)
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
        const val ACTION_WIDGET_TOGGLE = "com.aistudio.quietie.ACTION_WIDGET_TOGGLE"
        const val EXTRA_OPEN_HEALTH_CHECK = "quietie_open_health_check"

        fun isRequestPinSupported(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val mgr = AppWidgetManager.getInstance(context) ?: return false
            return runCatching { mgr.isRequestPinAppWidgetSupported }.getOrDefault(false)
        }

        fun requestPinMiniWidget(context: Context): Boolean {
            if (!isRequestPinSupported(context)) return false
            val mgr = AppWidgetManager.getInstance(context) ?: return false
            val provider = ComponentName(context, QuietieMiniWidgetProvider::class.java)
            return runCatching { mgr.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        }

        fun refreshAll(context: Context, state: QuietieLiveState) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieMiniWidgetProvider::class.java)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isEmpty()) return
            val views = buildRemoteViews(context, state)
            ids.forEach { id -> mgr.updateAppWidget(id, views) }
        }

        fun buildRemoteViews(context: Context, state: QuietieLiveState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_mini)
            when (state.effectiveMode) {
                EffectiveModeState.QUIET -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_widget_quiet)
                    views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_moon)
                    views.setTextViewText(R.id.widget_label, context.getString(R.string.poc_state_quiet))
                    views.setTextColor(R.id.widget_label, Color.parseColor("#F5F4F0"))
                    views.setContentDescription(R.id.widget_root, "Quietie Quiet. Tap to switch to Normal.")
                }
                EffectiveModeState.CHECK, EffectiveModeState.LIMITED -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_widget_check)
                    views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_check)
                    val textRes = if (state.effectiveMode == EffectiveModeState.LIMITED) {
                        R.string.poc_state_limited
                    } else {
                        R.string.poc_state_check
                    }
                    views.setTextViewText(R.id.widget_label, context.getString(textRes))
                    views.setTextColor(R.id.widget_label, Color.parseColor("#8C5A2B"))
                    views.setContentDescription(R.id.widget_root, "Quietie needs check. Tap to review permissions.")
                }
                else -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.bg_widget_normal)
                    views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_sun)
                    views.setTextViewText(R.id.widget_label, context.getString(R.string.poc_state_normal))
                    views.setTextColor(R.id.widget_label, Color.parseColor("#1A1B19"))
                    views.setContentDescription(R.id.widget_root, "Quietie Normal. Tap to switch to Quiet.")
                }
            }

            val toggleIntent = Intent(context, QuietieMiniWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_TOGGLE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                9011,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            return views
        }
    }
}
