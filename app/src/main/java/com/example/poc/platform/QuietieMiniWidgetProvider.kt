package com.example.poc.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
 * Native 1x1 Home-Screen Widget synced to QuietieStateStore and active QuietieThemeMode
 * via pure native XML drawable resources (zero Bitmap IPC, zero setColorFilter reflection).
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
                val prefs = coordinator.stateStore.readPreferences()
                QuietieWidgetLocale.saveLanguageCode(context, prefs.languageCode)
                QuietieWidgetLocale.saveThemeModeName(context, prefs.themeModeName)
                val state = coordinator.resolveAuthoritativeSurfaceState()
                val views = buildRemoteViews(context, state)
                appWidgetIds.forEach { widgetId ->
                    runCatching { appWidgetManager.updateAppWidget(widgetId, views) }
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

        fun requestPinMiniWidget(context: Context): Boolean =
            QuietieWidgetLocale.requestPin(
                context = context,
                providerClass = QuietieMiniWidgetProvider::class.java,
                previewViews = buildRemoteViews(
                    context = context,
                    state = QuietieLiveState(effectiveMode = EffectiveModeState.QUIET),
                ),
            )

        fun refreshAll(context: Context, state: QuietieLiveState) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieMiniWidgetProvider::class.java)
            val views = buildRemoteViews(context, state)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isNotEmpty()) {
                runCatching { mgr.updateAppWidget(ids, views) }
            }
            runCatching { mgr.updateAppWidget(provider, views) }
        }

        fun buildRemoteViews(context: Context, state: QuietieLiveState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_mini)
            val copy = QuietieWidgetLocale.copyFor(context)
            val themeMode = QuietieWidgetLocale.resolveThemeMode(context)
            val spec = QuietieWidgetThemeRenderer.specFor(themeMode)
            val res = QuietieWidgetDrawableCatalog.drawablesFor(themeMode)

            when (state.effectiveMode) {
                EffectiveModeState.QUIET -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", res.miniQuietBg)
                    views.setInt(R.id.widget_dial_well, "setBackgroundResource", res.dialRingQuiet)
                    views.setImageViewResource(R.id.widget_icon, res.iconMoon)
                    views.setTextViewText(R.id.widget_label, copy.quietShort)
                    views.setTextColor(R.id.widget_label, spec.textQuietAccent)
                    views.setContentDescription(R.id.widget_root, "Quietie ${copy.quietShort}. Tap to switch.")
                }
                EffectiveModeState.CHECK, EffectiveModeState.LIMITED -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", res.miniCheckBg)
                    views.setInt(R.id.widget_dial_well, "setBackgroundResource", res.dialRingCheck)
                    views.setImageViewResource(R.id.widget_icon, res.iconCheck)
                    val label = if (state.effectiveMode == EffectiveModeState.LIMITED) copy.limitedShort else copy.checkShort
                    views.setTextViewText(R.id.widget_label, label)
                    views.setTextColor(R.id.widget_label, spec.textCheck)
                    views.setContentDescription(R.id.widget_root, "Quietie $label. Tap to review permissions.")
                }
                else -> {
                    views.setInt(R.id.widget_root, "setBackgroundResource", res.miniNormalBg)
                    views.setInt(R.id.widget_dial_well, "setBackgroundResource", res.dialRingNormal)
                    views.setImageViewResource(R.id.widget_icon, res.iconSun)
                    views.setTextViewText(R.id.widget_label, copy.normalShort)
                    views.setTextColor(R.id.widget_label, spec.textSecondary)
                    views.setContentDescription(R.id.widget_root, "Quietie ${copy.normalShort}. Tap to switch to Quiet.")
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
