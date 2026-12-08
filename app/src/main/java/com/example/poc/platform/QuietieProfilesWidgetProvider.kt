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
 * 4x2 Multi-Profile Home-Screen Widget (Obsidian Dial Deck) synced to QuietieStateStore and Room Profiles.
 *
 * - Top row: Sculpted mode medallion + active mode title + 1-tap Quick 30m pill.
 * - Bottom row: 3 sculpted mode cards (Normal / Quiet / Custom Profile or 1h Quiet).
 */
class QuietieProfilesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                val prefs = coordinator.stateStore.readPreferences()
                QuietieWidgetLocale.saveLanguageCode(context, prefs.languageCode)
                val state = coordinator.resolveAuthoritativeSurfaceState()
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
            val copy = QuietieWidgetLocale.copyFor(context)

            val isQuiet = state.effectiveMode == EffectiveModeState.QUIET
            val isCheck = state.effectiveMode == EffectiveModeState.CHECK || state.effectiveMode == EffectiveModeState.LIMITED

            // Shell + Header Medallion + Header Title
            when {
                isQuiet -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", R.drawable.bg_widget_obsidian_card_quiet)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", R.drawable.bg_widget_medallion_quiet_subtle)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, R.drawable.ic_widget_moon)
                    val headerTitle = if (state.activeProfileId == "quiet" || state.activeProfileName.equals("Quiet", ignoreCase = true)) {
                        copy.quietModeTitle
                    } else {
                        state.activeProfileName.ifBlank { copy.quietModeTitle }
                    }
                    views.setTextViewText(R.id.widget_profiles_header, headerTitle)
                    views.setTextColor(R.id.widget_profiles_header, Color.parseColor("#F4F6F3"))
                }
                isCheck -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", R.drawable.bg_widget_obsidian_card_check)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", R.drawable.bg_widget_medallion_check)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, R.drawable.ic_widget_check)
                    views.setTextViewText(
                        R.id.widget_profiles_header,
                        if (state.effectiveMode == EffectiveModeState.LIMITED) copy.limitedModeTitle else copy.checkModeTitle,
                    )
                    views.setTextColor(R.id.widget_profiles_header, Color.parseColor("#F5D19B"))
                }
                else -> {
                    views.setInt(R.id.widget_profiles_root, "setBackgroundResource", R.drawable.bg_widget_obsidian_card_normal)
                    views.setInt(R.id.widget_profiles_medallion, "setBackgroundResource", R.drawable.bg_widget_medallion_normal)
                    views.setImageViewResource(R.id.widget_profiles_header_icon, R.drawable.ic_widget_sun)
                    views.setTextViewText(R.id.widget_profiles_header, copy.normalModeTitle)
                    views.setTextColor(R.id.widget_profiles_header, Color.parseColor("#EFF2EE"))
                }
            }

            // Top-right Quick 30m pill (shows active duration if timed Quick Quiet is running)
            val activeDuration = if (isQuiet && !state.manualOverrideDurationLabel.isNullOrBlank()) {
                state.manualOverrideDurationLabel
            } else {
                null
            }
            val chipIs30mActive = activeDuration == "30m" || activeDuration == "30 min"
            val chipIs1hActive = activeDuration == "1h" || activeDuration == "1 hr" || activeDuration == "60m"
            views.setTextViewText(
                R.id.widget_btn_quick_30m,
                if (activeDuration != null) "$activeDuration · ${copy.quietShort}" else copy.quick30mChip,
            )
            views.setInt(
                R.id.widget_btn_quick_30m,
                "setBackgroundResource",
                if (activeDuration != null) R.drawable.bg_widget_quick_chip_active else R.drawable.bg_widget_quick_chip_idle,
            )
            views.setTextColor(
                R.id.widget_btn_quick_30m,
                if (activeDuration != null) Color.parseColor("#D8ECD5") else Color.parseColor("#C8D2C9"),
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
                labelId = R.id.widget_label_normal,
                text = copy.normalShort,
                active = normalActive,
                activeDrawable = R.drawable.bg_widget_mode_btn_normal_active,
            )
            styleModeCard(
                views = views,
                containerId = R.id.widget_btn_quiet,
                labelId = R.id.widget_label_quiet,
                text = copy.quietShort,
                active = quietActive,
                activeDrawable = R.drawable.bg_widget_mode_btn_active,
            )
            val thirdLabel = customProfileName ?: copy.quick1hBtn
            styleModeCard(
                views = views,
                containerId = R.id.widget_btn_custom,
                labelId = R.id.widget_label_custom,
                text = thirdLabel,
                active = customActive,
                activeDrawable = R.drawable.bg_widget_mode_btn_active,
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
            labelId: Int,
            text: String,
            active: Boolean,
            activeDrawable: Int,
        ) {
            views.setTextViewText(labelId, text)
            views.setInt(
                containerId,
                "setBackgroundResource",
                if (active) activeDrawable else R.drawable.bg_widget_mode_btn_inactive,
            )
            views.setTextColor(
                labelId,
                if (active) Color.parseColor("#F5F8F4") else Color.parseColor("#B8C1BA"),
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
