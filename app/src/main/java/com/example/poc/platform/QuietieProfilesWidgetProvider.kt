package com.example.poc.platform

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
 * 4x2 Multi-Profile Home-Screen Widget synced to QuietieStateStore, Room Profiles, and
 * active QuietieThemeMode via pure native XML drawable resources (zero Bitmap IPC, zero
 * setColorFilter reflection).
 */
class QuietieProfilesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                val prefs = coordinator.stateStore.readPreferences()
                QuietieWidgetLocale.saveLanguageCode(context, prefs.languageCode)
                QuietieWidgetLocale.saveThemeModeName(context, prefs.themeModeName)
                val state = coordinator.resolveAuthoritativeSurfaceState()
                val customProfile = coordinator.db.profileDao().getAllOnce().firstOrNull { !it.isBuiltIn }
                val views = buildRemoteViews(context, state, customProfile?.id, customProfile?.name)
                appWidgetIds.forEach { runCatching { appWidgetManager.updateAppWidget(it, views) } }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SELECT_PROFILE -> {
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
                            openHealthCheck(context)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            ACTION_QUICK_QUIET -> {
                val label = intent.getStringExtra(EXTRA_DURATION_LABEL) ?: "30m"
                val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 30L * 60L * 1000L)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val coordinator = QuietiePocCoordinator(context)
                        val res = coordinator.startQuickQuiet(
                            durationLabel = label,
                            durationMillis = durationMs,
                        )
                        if (res.requiresHealthCheck) {
                            openHealthCheck(context)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun openHealthCheck(context: Context) {
        val repairIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(QuietieMiniWidgetProvider.EXTRA_OPEN_HEALTH_CHECK, true)
        }
        runCatching { context.startActivity(repairIntent) }
    }

    companion object {
        const val ACTION_SELECT_PROFILE = "com.aistudio.quietie.ACTION_WIDGET_SELECT_PROFILE"
        const val ACTION_QUICK_QUIET = "com.aistudio.quietie.ACTION_WIDGET_QUICK_QUIET"
        const val EXTRA_PROFILE_ID = "profile_id"
        const val EXTRA_PROFILE_NAME = "profile_name"
        const val EXTRA_DURATION_LABEL = "duration_label"
        const val EXTRA_DURATION_MS = "duration_ms"

        fun requestPinProfilesWidget(context: Context): Boolean =
            QuietieWidgetLocale.requestPin(
                context = context,
                providerClass = QuietieProfilesWidgetProvider::class.java,
                previewViews = buildRemoteViews(
                    context = context,
                    state = QuietieLiveState(effectiveMode = EffectiveModeState.QUIET),
                    customProfileId = null,
                    customProfileName = null,
                ),
            )

        fun refreshAll(
            context: Context,
            state: QuietieLiveState,
            customProfileId: String? = null,
            customProfileName: String? = null,
        ) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val provider = ComponentName(context, QuietieProfilesWidgetProvider::class.java)
            val views = buildRemoteViews(context, state, customProfileId, customProfileName)
            val ids = runCatching { mgr.getAppWidgetIds(provider) }.getOrDefault(IntArray(0))
            if (ids.isNotEmpty()) {
                runCatching { mgr.updateAppWidget(ids, views) }
            }
            runCatching { mgr.updateAppWidget(provider, views) }
        }

        fun buildRemoteViews(
            context: Context,
            state: QuietieLiveState,
            customProfileId: String?,
            customProfileName: String?,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_quietie_profiles)
            val copy = QuietieWidgetLocale.copyFor(context)
            val themeMode = QuietieWidgetLocale.resolveThemeMode(context)
            val spec = QuietieWidgetThemeRenderer.specFor(themeMode)
            val res = QuietieWidgetDrawableCatalog.drawablesFor(themeMode)

            val isQuiet = state.effectiveMode == EffectiveModeState.QUIET
            val isCheck = state.effectiveMode == EffectiveModeState.CHECK || state.effectiveMode == EffectiveModeState.LIMITED

            // Shell + Header Medallion + Header Title
            when {
                isQuiet -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", res.deckQuietBg)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", res.medSubtleBg)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, res.iconMoon)
                    val isDefaultProfile = state.activeProfileId.isBlank() ||
                        state.activeProfileId == "quiet" ||
                        state.activeProfileId == "normal" ||
                        state.activeProfileName.equals("Quiet", ignoreCase = true) ||
                        state.activeProfileName.equals("Normal", ignoreCase = true)
                    val headerTitle = if (isDefaultProfile) {
                        copy.quietModeTitle
                    } else {
                        state.activeProfileName.ifBlank { copy.quietModeTitle }
                    }
                    views.setTextViewText(R.id.widget_profiles_header, headerTitle)
                    views.setTextColor(R.id.widget_profiles_header, spec.textPrimary)
                }
                isCheck -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", res.deckCheckBg)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", res.medCheckBg)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, res.iconCheck)
                    views.setTextViewText(
                        R.id.widget_profiles_header,
                        if (state.effectiveMode == EffectiveModeState.LIMITED) copy.limitedModeTitle else copy.checkModeTitle,
                    )
                    views.setTextColor(R.id.widget_profiles_header, spec.textCheck)
                }
                else -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", res.deckNormalBg)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", res.medNormalBg)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, res.iconSun)
                    views.setTextViewText(R.id.widget_profiles_header, copy.normalModeTitle)
                    views.setTextColor(R.id.widget_profiles_header, spec.textPrimary)
                }
            }

            // Top-right Quick 30m pill
            val activeDuration = if (isQuiet && !state.manualOverrideDurationLabel.isNullOrBlank()) {
                state.manualOverrideDurationLabel
            } else {
                null
            }
            val chipIs30mActive = activeDuration == "30m" || activeDuration == "30 min"
            val chipIs1hActive = activeDuration == "1h" || activeDuration == "1 hr" || activeDuration == "60m"
            val chipActive = activeDuration != null
            views.setTextViewText(
                R.id.widget_btn_quick_30m,
                if (activeDuration != null) "$activeDuration · ${copy.quietShort}" else copy.quick30mChip,
            )
            views.setInt(
                R.id.widget_btn_quick_30m,
                "setBackgroundResource",
                if (chipActive) res.chipActiveBg else res.chipIdleBg,
            )
            views.setTextColor(
                R.id.widget_btn_quick_30m,
                if (chipActive) spec.chipActiveText else spec.chipIdleText,
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_quick_30m,
                quickQuietIntent(context, 9017, "30m", 30L * 60L * 1000L),
            )

            // Bottom 3 Sculpted Mode Cards
            val normalActive = state.effectiveMode == EffectiveModeState.NORMAL
            val customActive = isQuiet && (
                (customProfileId != null && state.activeProfileId == customProfileId) ||
                    (customProfileId == null && chipIs1hActive)
                )
            val quietActive = isQuiet && !customActive && !chipIs30mActive || (isQuiet && chipIs30mActive)

            styleModeCard(
                views = views,
                containerId = R.id.widget_btn_normal,
                iconId = R.id.widget_icon_normal,
                labelId = R.id.widget_label_normal,
                text = copy.normalShort,
                active = normalActive,
                activeBg = res.cardNormalActiveBg,
                idleBg = res.cardIdleBg,
                activeIcon = res.iconSunOutlineActive,
                idleIcon = res.iconSunOutlineIdle,
                activeTextColor = spec.cardNormalActiveText,
                idleTextColor = spec.cardIdleText,
            )
            styleModeCard(
                views = views,
                containerId = R.id.widget_btn_quiet,
                iconId = R.id.widget_icon_quiet,
                labelId = R.id.widget_label_quiet,
                text = copy.quietShort,
                active = quietActive,
                activeBg = res.cardActiveBg,
                idleBg = res.cardIdleBg,
                activeIcon = res.iconMoonOutlineActive,
                idleIcon = res.iconMoonOutlineIdle,
                activeTextColor = spec.cardActiveText,
                idleTextColor = spec.cardIdleText,
            )
            val thirdLabel = customProfileName ?: copy.quick1hBtn
            styleModeCard(
                views = views,
                containerId = R.id.widget_btn_custom,
                iconId = R.id.widget_icon_custom,
                labelId = R.id.widget_label_custom,
                text = thirdLabel,
                active = customActive,
                activeBg = res.cardActiveBg,
                idleBg = res.cardIdleBg,
                activeIcon = res.iconSparklesActive,
                idleIcon = res.iconSparklesIdle,
                activeTextColor = spec.cardActiveText,
                idleTextColor = spec.cardIdleText,
            )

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
                views.setOnClickPendingIntent(
                    R.id.widget_btn_custom,
                    quickQuietIntent(context, 9016, "1h", 60L * 60L * 1000L),
                )
            }
            return views
        }

        private fun styleModeCard(
            views: RemoteViews,
            containerId: Int,
            iconId: Int,
            labelId: Int,
            text: String,
            active: Boolean,
            activeBg: Int,
            idleBg: Int,
            activeIcon: Int,
            idleIcon: Int,
            activeTextColor: Int,
            idleTextColor: Int,
        ) {
            views.setTextViewText(labelId, text)
            views.setInt(
                containerId,
                "setBackgroundResource",
                if (active) activeBg else idleBg,
            )
            views.setImageViewResource(
                iconId,
                if (active) activeIcon else idleIcon,
            )
            views.setTextColor(
                labelId,
                if (active) activeTextColor else idleTextColor,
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

        private fun quickQuietIntent(context: Context, reqCode: Int, label: String, durationMs: Long): PendingIntent {
            val intent = Intent(context, QuietieProfilesWidgetProvider::class.java).apply {
                action = ACTION_QUICK_QUIET
                putExtra(EXTRA_DURATION_LABEL, label)
                putExtra(EXTRA_DURATION_MS, durationMs)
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
