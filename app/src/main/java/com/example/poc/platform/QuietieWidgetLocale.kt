package com.example.poc.platform

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.RemoteViews
import com.example.ui.theme.QuietieThemeMode
import java.util.Locale

internal data class WidgetCopy(
    val quietShort: String,
    val normalShort: String,
    val checkShort: String,
    val limitedShort: String,
    val quietModeTitle: String,
    val normalModeTitle: String,
    val checkModeTitle: String,
    val limitedModeTitle: String,
    val priorityOnlySub: String,
    val allAlertsNormalSub: String,
    val tapToReviewSub: String,
    val quick30mChip: String,
    val quick1hBtn: String,
)

/**
 * Fast synchronous locale & theme cache + localized copy + live pin preview helper
 * for Quietie's theme-synced home screen widgets.
 */
object QuietieWidgetLocale {
    private const val PREFS_NAME = "quietie_widget_locale_cache"
    private const val KEY_LANG = "language_code"
    private const val KEY_THEME = "theme_mode_name"

    @Volatile
    private var cachedLang: String? = null

    @Volatile
    private var cachedTheme: String? = null

    fun saveLanguageCode(context: Context, languageCode: String) {
        cachedLang = languageCode
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, languageCode)
                .apply()
        }
    }

    fun saveThemeModeName(context: Context, themeModeName: String) {
        cachedTheme = themeModeName
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_THEME, themeModeName)
                .apply()
        }
    }

    fun resolveThemeMode(context: Context): QuietieThemeMode {
        val mem = cachedTheme
        if (!mem.isNullOrBlank()) {
            runCatching { return QuietieThemeMode.valueOf(mem) }
        }
        val stored = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_THEME, null)
        }.getOrNull()
        if (!stored.isNullOrBlank()) {
            cachedTheme = stored
            runCatching { return QuietieThemeMode.valueOf(stored) }
        }
        return QuietieThemeMode.ZEN
    }

    fun resolveLanguageCode(context: Context): String {
        val mem = cachedLang
        if (!mem.isNullOrBlank()) return mem
        val stored = runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LANG, null)
        }.getOrNull()
        if (!stored.isNullOrBlank()) {
            cachedLang = stored
            return stored
        }
        val locale = Locale.getDefault()
        return when {
            locale.language.equals("zh", ignoreCase = true) &&
                (locale.country.equals("TW", ignoreCase = true) || locale.country.equals("HK", ignoreCase = true)) -> "ZH_TW"
            locale.language.equals("zh", ignoreCase = true) -> "ZH_CN"
            else -> "EN"
        }
    }

    internal fun copyFor(context: Context): WidgetCopy {
        return when (resolveLanguageCode(context)) {
            "ZH_CN" -> WidgetCopy(
                quietShort = "安静",
                normalShort = "正常",
                checkShort = "检查",
                limitedShort = "受限",
                quietModeTitle = "安静模式",
                normalModeTitle = "正常模式",
                checkModeTitle = "需要检查",
                limitedModeTitle = "受限模式",
                priorityOnlySub = "重要提醒",
                allAlertsNormalSub = "全部提醒",
                tapToReviewSub = "检查权限",
                quick30mChip = "快速 30分 ›",
                quick1hBtn = "专注 1h",
            )
            "ZH_TW" -> WidgetCopy(
                quietShort = "安靜",
                normalShort = "正常",
                checkShort = "檢查",
                limitedShort = "受限",
                quietModeTitle = "安靜模式",
                normalModeTitle = "正常模式",
                checkModeTitle = "需要檢查",
                limitedModeTitle = "受限模式",
                priorityOnlySub = "重要提醒",
                allAlertsNormalSub = "全部提醒",
                tapToReviewSub = "檢查權限",
                quick30mChip = "快速 30分 ›",
                quick1hBtn = "專注 1h",
            )
            else -> WidgetCopy(
                quietShort = "Quiet",
                normalShort = "Normal",
                checkShort = "Check",
                limitedShort = "Limited",
                quietModeTitle = "Quiet Mode",
                normalModeTitle = "Normal Mode",
                checkModeTitle = "Check Needed",
                limitedModeTitle = "Limited Mode",
                priorityOnlySub = "Priority",
                allAlertsNormalSub = "All on",
                tapToReviewSub = "Check setup",
                quick30mChip = "Quick 30m ›",
                quick1hBtn = "1h Quiet",
            )
        }
    }

    fun requestPin(
        context: Context,
        providerClass: Class<*>,
        previewViews: RemoteViews? = null,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val mgr = AppWidgetManager.getInstance(context) ?: return false
        val supported = runCatching { mgr.isRequestPinAppWidgetSupported }.getOrDefault(false)
        if (!supported) return false
        val provider = ComponentName(context, providerClass)
        val extras = if (previewViews != null) {
            Bundle().apply {
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
            }
        } else {
            null
        }
        return runCatching { mgr.requestPinAppWidget(provider, extras, null) }.getOrDefault(false)
    }
}
