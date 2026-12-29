package com.example.poc.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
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
 * 2x1 Classic Home-Screen Widget synced to QuietieStateStore and active QuietieThemeMode
 * via pure native XML drawable resources (zero Bitmap IPC, zero setColorFilter reflection).
 */
class QuietieClassicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                val prefs = coordinator.stateStore.readPreferences()
                QuietieWidgetLocale.saveLanguageCode(context, prefs.languageCode)
                QuietieWidgetLocale.saveThemeModeName(context, prefs.themeModeName)
                val state = coordinator.resolveAuthoritativeSurfaceState()
                val views = buildRemoteViews(context, state)
                appWidgetIds.forEach { runCatching { appWidgetManager.updateAppWidget(it, views) } }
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

        fun requestPinClassicWidget(context: Context): Boolean =
            QuietieWidgetLocale.requestPin(
                context = context,
                providerClass = QuietieClassicWidgetProvider::class.java,
                previewViews = buildRemoteViews(
                    context = context,
                    state = QuietieLiveState(effectiveMode = EffectiveModeState.QUIET),
                ),
            )

        fun refreshAll(context: Context, state: QuietieLiveState) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieClassicWidgetProvider::class.java)
            val views = buildRemoteViews(context, state)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isNotEmpty()) {
                runCatching { mgr.updateAppWidget(ids, views) }
            }
            runCatching { mgr.updateAppWidget(provider, views) }
        }

        fun buildRemoteViews(context: Context, state: QuietieLiveState): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_classic)
            val copy = QuietieWidgetLocale.copyFor(context)
            val themeMode = QuietieWidgetLocale.resolveThemeMode(context)
            val spec = QuietieWidgetThemeRenderer.specFor(themeMode)
            val res = QuietieWidgetDrawableCatalog.drawablesFor(themeMode)

            views.setImageViewResource(R.id.widget_classic_thumb_on, res.switchThumbOn)
            views.setImageViewResource(R.id.widget_classic_thumb_off, res.switchThumbOff)

            when (state.effectiveMode) {
                EffectiveModeState.QUIET -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", res.pillQuietBg)
                    views.setInt(R.id.widget_classic_medallion, "setBackgroundResource", res.medQuietBg)
                    views.setImageViewResource(R.id.widget_classic_icon, res.iconMoonMedallion)
                    val isDefaultProfile = state.activeProfileId.isBlank() ||
                        state.activeProfileId == "quiet" ||
                        state.activeProfileId == "normal" ||
                        state.activeProfileName.equals("Quiet", ignoreCase = true) ||
                        state.activeProfileName.equals("Normal", ignoreCase = true)
                    val title = if (isDefaultProfile) {
                        copy.quietShort
                    } else {
                        state.activeProfileName.ifBlank { copy.quietShort }
                    }
                    views.setTextViewText(R.id.widget_classic_title, title)
                    views.setTextViewText(
                        R.id.widget_classic_subtitle,
                        state.manualOverrideDurationLabel ?: copy.priorityOnlySub,
                    )
                    views.setTextColor(R.id.widget_classic_title, spec.textPrimary)
                    views.setTextColor(R.id.widget_classic_subtitle, spec.textMuted)
                    views.setInt(R.id.widget_classic_switch_track, "setBackgroundResource", res.switchTrackOn)
                    views.setViewVisibility(R.id.widget_classic_thumb_on, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_classic_thumb_off, View.GONE)
                }
                EffectiveModeState.CHECK, EffectiveModeState.LIMITED -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", res.pillCheckBg)
                    views.setInt(R.id.widget_classic_medallion, "setBackgroundResource", res.medCheckBg)
                    views.setImageViewResource(R.id.widget_classic_icon, res.iconCheck)
                    views.setTextViewText(
                        R.id.widget_classic_title,
                        if (state.effectiveMode == EffectiveModeState.LIMITED) copy.limitedShort else copy.checkShort,
                    )
                    views.setTextViewText(R.id.widget_classic_subtitle, copy.tapToReviewSub)
                    views.setTextColor(R.id.widget_classic_title, spec.textCheck)
                    views.setTextColor(R.id.widget_classic_subtitle, spec.textMuted)
                    views.setInt(R.id.widget_classic_switch_track, "setBackgroundResource", res.switchTrackOff)
                    views.setViewVisibility(R.id.widget_classic_thumb_on, View.GONE)
                    views.setViewVisibility(R.id.widget_classic_thumb_off, View.VISIBLE)
                }
                else -> {
                    views.setInt(R.id.widget_classic_root, "setBackgroundResource", res.pillNormalBg)
                    views.setInt(R.id.widget_classic_medallion, "setBackgroundResource", res.medNormalBg)
                    views.setImageViewResource(R.id.widget_classic_icon, res.iconSun)
                    views.setTextViewText(R.id.widget_classic_title, copy.normalShort)
                    views.setTextViewText(R.id.widget_classic_subtitle, copy.allAlertsNormalSub)
                    views.setTextColor(R.id.widget_classic_title, spec.textPrimary)
                    views.setTextColor(R.id.widget_classic_subtitle, spec.textMuted)
                    views.setInt(R.id.widget_classic_switch_track, "setBackgroundResource", res.switchTrackOff)
                    views.setViewVisibility(R.id.widget_classic_thumb_on, View.GONE)
                    views.setViewVisibility(R.id.widget_classic_thumb_off, View.VISIBLE)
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
