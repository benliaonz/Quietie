package com.example.stagea

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.poc.domain.CapabilityStatus
import com.example.poc.domain.OwnedSettingType
import com.example.poc.domain.PocCapabilityItem
import com.example.poc.domain.RestoreDecision
import com.example.poc.domain.RestorePlanItem
import com.example.poc.permission.DeviceOemFamily
import com.example.poc.permission.FailureCategory
import com.example.poc.permission.FeatureReadiness
import com.example.poc.permission.FunctionalCheckResult
import com.example.poc.permission.ManagedPermission
import com.example.poc.permission.OemGuidanceSpec
import com.example.poc.permission.OnboardingStage
import com.example.poc.permission.PermissionGateRecord
import com.example.poc.permission.PermissionGateReport
import com.example.poc.permission.PermissionState
import com.example.poc.permission.VerificationLayerStatus
import com.example.poc.ui.PendingDndAction
import com.example.ui.theme.QuietieThemeMode

val LocalQuietieLanguage = compositionLocalOf { QuietieLanguage.EN }

fun QuietieLanguage.tr(en: String, zhCn: String, zhTw: String = zhCn): String = when (this) {
    QuietieLanguage.EN -> en
    QuietieLanguage.ZH_CN -> zhCn
    QuietieLanguage.ZH_TW -> zhTw
}

@Composable
fun tr(en: String, zhCn: String, zhTw: String = zhCn): String =
    LocalQuietieLanguage.current.tr(en, zhCn, zhTw)

data class LocalizedPermissionCopy(
    val summary: String,
    val levelADetail: String,
    val levelBDetail: String,
    val levelCDetail: String,
)

object QuietieLocalization {

    fun profileName(id: String, rawName: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return rawName
        return when {
            id.equals("normal", ignoreCase = true) || rawName.equals("Normal", ignoreCase = true) ->
                lang.tr("Normal", "正常", "正常")
            id.equals("quiet", ignoreCase = true) || rawName.equals("Quiet", ignoreCase = true) ->
                lang.tr("Quiet", "安静", "安靜")
            else -> rawName
        }
    }

    fun profileSubtitle(id: String, rawSubtitle: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return rawSubtitle
        return when {
            id.equals("normal", ignoreCase = true) ->
                lang.tr("Phone defaults · Never altered", "手机默认设置 · 永不改动", "手機預設設定 · 永不更動")
            id.equals("quiet", ignoreCase = true) ->
                lang.tr("Keep what matters", "仅保留重要提醒", "僅保留重要提醒")
            rawSubtitle.startsWith("Based on ", ignoreCase = true) -> {
                val baseRaw = rawSubtitle.removePrefix("Based on ").trim()
                val baseLoc = when {
                    baseRaw.equals("Quiet", ignoreCase = true) -> lang.tr("Quiet", "安静", "安靜")
                    baseRaw.equals("Normal", ignoreCase = true) -> lang.tr("Normal", "正常", "正常")
                    baseRaw.equals("Blank", ignoreCase = true) -> lang.tr("Blank", "空白模板", "空白範本")
                    else -> baseRaw
                }
                lang.tr("Based on $baseRaw", "基于「$baseLoc」", "基於「$baseLoc」")
            }
            else -> rawSubtitle
        }
    }

    fun scheduleName(id: String, rawName: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return rawName
        return when {
            id.equals("bedtime", ignoreCase = true) && rawName.equals("Bedtime", ignoreCase = true) ->
                lang.tr("Bedtime", "夜间睡眠", "夜間睡眠")
            else -> rawName
        }
    }

    fun durationLabel(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        return when (raw.trim().lowercase()) {
            "15 minutes", "15m" -> lang.tr("15 minutes", "15 分钟", "15 分鐘")
            "30 minutes", "30m" -> lang.tr("30 minutes", "30 分钟", "30 分鐘")
            "1 hour", "1h" -> lang.tr("1 hour", "1 小时", "1 小時")
            "2 hours", "2h" -> lang.tr("2 hours", "2 小时", "2 小時")
            "until turned off" -> lang.tr("Until turned off", "直到手动关闭", "直到手動關閉")
            else -> raw
        }
    }

    fun themeName(mode: QuietieThemeMode, lang: QuietieLanguage): String = when (mode) {
        QuietieThemeMode.ZEN -> lang.tr("Zen", "禅意浅色", "禪意淺色")
        QuietieThemeMode.ZEN_DARK -> lang.tr("Zen Dark", "禅意深色", "禪意深色")
        QuietieThemeMode.SOFT_UI -> lang.tr("Soft UI", "柔光浮雕", "柔光浮雕")
        QuietieThemeMode.MIDNIGHT -> lang.tr("Moonstone", "月光石", "月光石")
        QuietieThemeMode.SAKURA_MILK -> lang.tr("Sakura Milk", "樱花初雪", "櫻花初雪")
        QuietieThemeMode.LAVENDER_CLOUD -> lang.tr("Lavender Cloud", "微风薰衣草", "微風薰衣草")
        QuietieThemeMode.MINT_CREAM -> lang.tr("Mint Cream", "海盐薄荷", "海鹽薄荷")
        QuietieThemeMode.PEACH_LATTE -> lang.tr("Honey Linen", "蜂蜜亚麻", "蜂蜜亞麻")
        QuietieThemeMode.VELVET_ROSE -> lang.tr("Velvet Rose", "丝绒玫瑰", "絲絨玫瑰")
        QuietieThemeMode.STARRY_LILAC -> lang.tr("Starry Lilac", "星空香芋", "星空香芋")
        QuietieThemeMode.CYBER_NEON -> lang.tr("Cyber Neon", "赛博霓虹", "賽博霓虹")
        QuietieThemeMode.TITANIUM_STEALTH -> lang.tr("Titanium Stealth", "钛金暗影", "鈦金暗影")
        QuietieThemeMode.MATRIX_TERMINAL -> lang.tr("Matrix Terminal", "矩阵绿光", "矩陣綠光")
        QuietieThemeMode.COBALT_MECHA -> lang.tr("Alpine Circuit", "雪山蓝", "雪山藍")
        QuietieThemeMode.CRIMSON_OVERDRIVE -> lang.tr("Crimson Overdrive", "赤焰超频", "赤焰超頻")
    }

    fun soundName(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        return when (raw.trim().lowercase()) {
            "system default" -> lang.tr("System Default", "跟随系统", "跟隨系統")
            "default" -> lang.tr("Default", "默认", "預設")
            "vibrate" -> lang.tr("Vibrate", "震动", "震動")
            "custom" -> lang.tr("Custom", "自定义", "自訂")
            // 12 notification tones
            "dew" -> lang.tr("Dew", "晨露", "晨露")
            "bamboo" -> lang.tr("Bamboo", "竹韵", "竹韻")
            "pearl" -> lang.tr("Pearl", "珍珠", "珍珠")
            "amber" -> lang.tr("Amber", "琥珀", "琥珀")
            "rain" -> lang.tr("Rain", "细雨", "細雨")
            "breeze" -> lang.tr("Breeze", "微风", "微風")
            "echo" -> lang.tr("Echo", "回声", "回聲")
            "glass" -> lang.tr("Glass", "琉璃", "琉璃")
            "drop" -> lang.tr("Drop", "水滴", "水滴")
            "glow" -> lang.tr("Glow", "微光", "微光")
            "bloom" -> lang.tr("Bloom", "花绽", "花綻")
            "signal" -> lang.tr("Signal", "清讯", "清訊")
            // 8 ringtones + legacy aliases
            "sunrise" -> lang.tr("Sunrise", "日出", "日出")
            "dawn" -> lang.tr("Dawn", "拂晓", "拂曉")
            "orbit" -> lang.tr("Orbit", "星轨", "星軌")
            "meadow" -> lang.tr("Meadow", "草甸", "草甸")
            "horizon" -> lang.tr("Horizon", "地平线", "地平線")
            "pulse" -> lang.tr("Pulse", "律动", "律動")
            "beacon" -> lang.tr("Beacon", "灯塔", "燈塔")
            "mist" -> lang.tr("Mist", "轻雾", "輕霧")
            "breeze loop" -> lang.tr("Breeze Loop", "微风循环", "微風循環")
            "pearl chime" -> lang.tr("Pearl Chime", "珍珠风铃", "珍珠風鈴")
            "amber horizon" -> lang.tr("Amber Horizon", "琥珀天际", "琥珀天際")
            else -> raw
        }
    }

    fun soundDescription(rawName: String, isRingtone: Boolean, fallbackEn: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return fallbackEn
        val free = lang.tr("Free", "免费", "免費")
        val pro = "Pro"
        val key = rawName.trim().lowercase()
        val mapped = if (!isRingtone) {
            when (key) {
                "dew" -> lang.tr(fallbackEn, "自然 · 轻柔单滴露珠 · $free", "自然 · 輕柔單滴露珠 · $free")
                "bamboo" -> lang.tr(fallbackEn, "自然 · 温润空灵竹声 · $free", "自然 · 溫潤空靈竹聲 · $free")
                "pearl" -> lang.tr(fallbackEn, "极简 · 清透晶莹轻响 · $free", "極簡 · 清透晶瑩輕響 · $free")
                "amber" -> lang.tr(fallbackEn, "温暖 · 柔和低频铃音 · $free", "溫暖 · 柔和低頻鈴音 · $free")
                "rain" -> lang.tr(fallbackEn, "自然 · 三声轻柔雨滴 · $pro", "自然 · 三聲輕柔雨滴 · $pro")
                "breeze" -> lang.tr(fallbackEn, "自然 · 轻盈上扬泛音 · $pro", "自然 · 輕盈上揚泛音 · $pro")
                "echo" -> lang.tr(fallbackEn, "极简 · 遥远双脉冲 · $pro", "極簡 · 遙遠雙脈衝 · $pro")
                "glass" -> lang.tr(fallbackEn, "极简 · 清脆琉璃泛音 · $pro", "極簡 · 清脆琉璃泛音 · $pro")
                "drop" -> lang.tr(fallbackEn, "极简 · 利落水滴节奏 · $pro", "極簡 · 俐落水滴節奏 · $pro")
                "glow" -> lang.tr(fallbackEn, "温暖 · 柔和五度和弦 · $pro", "溫暖 · 柔和五度和弦 · $pro")
                "bloom" -> lang.tr(fallbackEn, "温暖 · 舒缓大三和弦 · $pro", "溫暖 · 舒緩大三和弦 · $pro")
                "signal" -> lang.tr(fallbackEn, "清晰 · 利落双音提示 · $pro", "清晰 · 俐落雙音提示 · $pro")
                else -> null
            }
        } else {
            when (key) {
                "sunrise" -> lang.tr(fallbackEn, "温暖 · 柔和上行五声音阶 · $free", "溫暖 · 柔和上行五聲音階 · $free")
                "dawn" -> lang.tr(fallbackEn, "自然 · 宁静晨间琶音 · $free", "自然 · 寧靜晨間琶音 · $free")
                "orbit" -> lang.tr(fallbackEn, "清晰 · 平稳柔和脉冲 · $free", "清晰 · 平穩柔和脈衝 · $free")
                "meadow" -> lang.tr(fallbackEn, "自然 · 田园开阔风铃循环 · $pro", "自然 · 田園開闊風鈴循環 · $pro")
                "horizon" -> lang.tr(fallbackEn, "温暖 · 宽广宁静和弦 · $pro", "溫暖 · 寬廣寧靜和弦 · $pro")
                "pulse" -> lang.tr(fallbackEn, "清晰 · 明快节奏信标 · $pro", "清晰 · 明快節奏信標 · $pro")
                "beacon" -> lang.tr(fallbackEn, "清晰 · 专注柔和来电旋律 · $pro", "清晰 · 專注柔和來電旋律 · $pro")
                "mist" -> lang.tr(fallbackEn, "极简 · 轻盈极简铃声循环 · $pro", "極簡 · 輕盈極簡鈴聲循環 · $pro")
                else -> null
            }
        }
        return mapped ?: when {
            fallbackEn.contains("Custom SAF", ignoreCase = true) ->
                lang.tr(fallbackEn, "自定义导入音频 · 零权限本地读取", "自訂匯入音訊 · 零權限本機讀取")
            else -> fallbackEn
        }
    }

    fun hapticName(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        return when (raw.trim().lowercase()) {
            "single tap" -> lang.tr("Single Tap", "轻点一次", "輕點一次")
            "double tap" -> lang.tr("Double Tap", "轻点两次", "輕點兩次")
            "triple tap" -> lang.tr("Triple Tap", "轻点三次", "輕點三次")
            "heartbeat" -> lang.tr("Heartbeat", "心跳节律", "心跳節律")
            "long pulse" -> lang.tr("Long Pulse", "平稳长震", "平穩長震")
            "wave" -> lang.tr("Wave", "海浪渐强", "海浪漸強")
            "ripple" -> lang.tr("Ripple", "涟漪余韵", "漣漪餘韻")
            "soft rhythm" -> lang.tr("Soft Rhythm", "舒缓韵律", "舒緩韻律")
            "device support required" -> lang.tr("Device support required", "需设备硬件支持", "需裝置硬體支援")
            else -> raw
        }
    }

    fun hapticDescription(rawName: String, fallbackEn: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return fallbackEn
        val free = lang.tr("Free", "免费", "免費")
        val pro = "Pro"
        return when (rawName.trim().lowercase()) {
            "single tap" -> lang.tr(fallbackEn, "1 次短促清脆震动 · $free", "1 次短促清脆震動 · $free")
            "double tap" -> lang.tr(fallbackEn, "2 次轻柔均衡震动 · $free", "2 次輕柔均衡震動 · $free")
            "heartbeat" -> lang.tr(fallbackEn, "短-长自然心跳节拍 · $free", "短-長自然心跳節拍 · $free")
            "triple tap" -> lang.tr(fallbackEn, "3 次清晰轻快震动 · $pro", "3 次清晰輕快震動 · $pro")
            "long pulse" -> lang.tr(fallbackEn, "持续平稳温润震动 · $pro", "持續平穩溫潤震動 · $pro")
            "wave" -> lang.tr(fallbackEn, "由弱渐强再渐弱 · $pro", "由弱漸強再漸弱 · $pro")
            "ripple" -> lang.tr(fallbackEn, "层层递减柔和余震 · $pro", "層層遞減柔和餘震 · $pro")
            "soft rhythm" -> lang.tr(fallbackEn, "舒缓从容的律动节奏 · $pro", "舒緩從容的律動節奏 · $pro")
            else -> fallbackEn
        }
    }

    fun entitlementName(mode: EntitlementPreviewMode, lang: QuietieLanguage): String = when (mode) {
        EntitlementPreviewMode.FREE -> lang.tr("Free", "免费版", "免費版")
        EntitlementPreviewMode.TRIAL_ACTIVE -> lang.tr("14d Trial", "14 天试用中", "14 天試用中")
        EntitlementPreviewMode.TRIAL_EXPIRED -> lang.tr("Trial ended", "试用已结束", "試用已結束")
        EntitlementPreviewMode.PRO_OWNED -> lang.tr("Pro Unlocked", "Pro 已解锁", "Pro 已解鎖")
    }

    fun proBadge(mode: EntitlementPreviewMode, lang: QuietieLanguage): String = when (mode) {
        EntitlementPreviewMode.FREE -> "$4.99 ›"
        EntitlementPreviewMode.TRIAL_ACTIVE -> lang.tr("14d Trial ›", "14 天试用 ›", "14 天試用 ›")
        EntitlementPreviewMode.TRIAL_EXPIRED -> lang.tr("Trial ended ›", "试用已结束 ›", "試用已結束 ›")
        EntitlementPreviewMode.PRO_OWNED -> lang.tr("Unlocked ›", "已解锁 ›", "已解鎖 ›")
    }

    fun permissionState(state: PermissionState, lang: QuietieLanguage): String = when (state) {
        PermissionState.NOT_REQUIRED -> lang.tr("Not required", "可选", "可選")
        PermissionState.NOT_GRANTED -> lang.tr("Not granted", "未开启", "未開啟")
        PermissionState.REQUESTING -> lang.tr("Opening settings", "正在前往设置", "正在前往設定")
        PermissionState.VERIFYING -> lang.tr("Verifying", "核验中", "核驗中")
        PermissionState.GRANTED -> lang.tr("Granted", "已授权", "已授權")
        PermissionState.FUNCTION_CHECK_REQUIRED -> lang.tr("Check required", "待核验", "待核驗")
        PermissionState.READY -> lang.tr("Ready", "已就绪", "已就緒")
        PermissionState.DENIED -> lang.tr("Not granted", "未开启", "未開啟")
        PermissionState.REVOKED -> lang.tr("Revoked", "已关闭", "已關閉")
        PermissionState.RESTRICTED -> lang.tr("Restricted", "已暂停", "已暫停")
        PermissionState.UNAVAILABLE -> lang.tr("Unavailable", "不支持", "不支援")
        PermissionState.FUNCTIONAL_FAILURE -> lang.tr("Check failed", "核验异常", "核驗異常")
    }

    fun featureReadiness(readiness: FeatureReadiness, lang: QuietieLanguage): String = when (readiness) {
        FeatureReadiness.READY -> lang.tr("Ready", "已就绪", "已就緒")
        FeatureReadiness.SETUP_REQUIRED -> lang.tr("Setup required", "待配置", "待設定")
        FeatureReadiness.LIMITED_FUNCTIONALITY -> lang.tr("Limited functionality", "功能受限", "功能受限")
        FeatureReadiness.SYSTEM_RESTRICTION -> lang.tr("System restriction", "系统受限", "系統受限")
        FeatureReadiness.CHECK_REQUIRED -> lang.tr("Check required", "需要检查", "需要檢查")
    }

    fun verificationLayerStatus(status: VerificationLayerStatus, lang: QuietieLanguage): String = when (status) {
        VerificationLayerStatus.PASSED -> lang.tr("Passed", "已通过", "已通過")
        VerificationLayerStatus.PENDING -> lang.tr("Pending", "待核验", "待核驗")
        VerificationLayerStatus.FAILED -> lang.tr("Failed", "未通过", "未通過")
        VerificationLayerStatus.NOT_APPLICABLE -> lang.tr("Optional", "可选", "可選")
        VerificationLayerStatus.USER_ASSISTED -> lang.tr("User test", "手动测试", "手動測試")
    }

    fun onboardingStageTitle(stage: OnboardingStage, lang: QuietieLanguage): String = when (stage) {
        OnboardingStage.WELCOME -> lang.tr("Welcome", "欢迎使用", "歡迎使用")
        OnboardingStage.ENABLE_CORE_DND -> lang.tr("Enable Quiet", "开启安静模式", "開啟安靜模式")
        OnboardingStage.MY_APPS -> lang.tr("My Apps", "我的应用", "我的應用")
        OnboardingStage.MY_PEOPLE -> lang.tr("My People", "重要联系人", "重要聯絡人")
        OnboardingStage.ENABLE_CALL_CONTROL -> lang.tr("Call control", "来电精准控制", "來電精準控制")
        OnboardingStage.VERIFY_AND_FINISH -> lang.tr("Quick check", "快速确认", "快速確認")
        OnboardingStage.ADD_QUIET_BUTTON -> lang.tr("Add Quiet button", "添加桌面按钮", "新增桌面按鈕")
        OnboardingStage.COMPLETED -> lang.tr("Completed", "已完成", "已完成")
    }

    fun permissionRecord(record: PermissionGateRecord, lang: QuietieLanguage): LocalizedPermissionCopy {
        if (lang == QuietieLanguage.EN) {
            return LocalizedPermissionCopy(
                summary = record.summary,
                levelADetail = record.layers.levelADetail,
                levelBDetail = record.layers.levelBDetail,
                levelCDetail = record.layers.levelCDetail,
            )
        }
        return when (record.permission) {
            ManagedPermission.DND_CORE -> when (record.state) {
                PermissionState.VERIFYING -> LocalizedPermissionCopy(
                    summary = if (record.failureCategory == com.example.poc.permission.FailureCategory.SYNC_DELAYED) {
                        lang.tr(record.summary, "系统正在同步勿扰权限状态，即将自动复检…", "系統正在同步勿擾權限狀態，即將自動複檢…")
                    } else {
                        lang.tr(record.summary, "正在核验勿扰权限与 Quietie 专属规则…", "正在核驗勿擾權限與 Quietie 專屬規則…")
                    },
                    levelADetail = lang.tr(record.layers.levelADetail, "正在检查 Android 勿扰权限…", "正在檢查 Android 勿擾權限…"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "正在检查 Quietie 专属勿扰规则…", "正在檢查 Quietie 專屬勿擾規則…"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "正在确认规则安全状态…", "正在確認規則安全狀態…"),
                )
                PermissionState.REQUESTING -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "请在系统勿扰设置中开启 Quietie，然后返回本应用。", "請在系統勿擾設定中開啟 Quietie，然後返回本應用。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "等待从系统设置返回", "等待從系統設定返回"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "返回后将自动核验", "返回後將自動核驗"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "等待 A 与 B 项完成", "等待 A 與 B 項完成"),
                )
                PermissionState.REVOKED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "勿扰权限已在系统设置中被关闭。你的应用和联系人规则均已保留。", "勿擾權限已在系統設定中被關閉。你的應用與聯絡人規則均已保留。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "未授予勿扰权限", "未授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "需先开启勿扰权限", "需先開啟勿擾權限"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "授予权限后方可核验", "授予權限後方可核驗"),
                )
                PermissionState.DENIED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "仍需开启勿扰权限，安静模式才能正常生效。", "仍需開啟勿擾權限，安靜模式才能正常生效。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "未授予勿扰权限", "未授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "需先开启勿扰权限", "需先開啟勿擾權限"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "授予权限后方可核验", "授予權限後方可核驗"),
                )
                PermissionState.UNAVAILABLE -> LocalizedPermissionCopy(
                    summary = if (record.failureCategory == com.example.poc.permission.FailureCategory.SETTINGS_LAUNCH_FAILED) {
                        lang.tr(record.summary, "系统拦截了自动跳转设置页，请按下方手动步骤开启。", "系統攔截了自動跳轉設定頁，請按下方手動步驟開啟。")
                    } else {
                        lang.tr(record.summary, "无法自动打开系统勿扰设置，请参考下方手动路径开启。", "無法自動開啟系統勿擾設定，請參考下方手動路徑開啟。")
                    },
                    levelADetail = lang.tr(record.layers.levelADetail, "未授予勿扰权限", "未授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "需先开启勿扰权限", "需先開啟勿擾權限"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "授予权限后方可核验", "授予權限後方可核驗"),
                )
                PermissionState.NOT_GRANTED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "开启勿扰权限后，Quietie 即可独立管理专属安静规则。", "開啟勿擾權限後，Quietie 即可獨立管理專屬安靜規則。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "未授予勿扰权限", "未授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "需先开启勿扰权限", "需先開啟勿擾權限"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "授予权限后方可核验", "授予權限後方可核驗"),
                )
                PermissionState.RESTRICTED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "Quietie 的专属规则在系统设置中被暂停。请重新启用以恢复安静模式。", "Quietie 的專屬規則在系統設定中被暫停。請重新啟用以恢復安靜模式。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已授予勿扰权限", "已授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "Quietie 系统规则当前已暂停", "Quietie 系統規則目前已暫停"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "Quietie 不会擅自覆盖已手动暂停的规则", "Quietie 不會擅自覆寫已手動暫停的規則"),
                )
                PermissionState.FUNCTIONAL_FAILURE -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "权限已开启，但系统未确认 Quietie 勿扰规则激活。", "權限已開啟，但系統未確認 Quietie 勿擾規則啟動。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已授予勿扰权限", "已授予勿擾權限"),
                    levelBDetail = if (record.layers.levelBServiceOrRule == VerificationLayerStatus.PASSED) {
                        lang.tr(record.layers.levelBDetail, "Quietie 专属勿扰规则已注册", "Quietie 專屬勿擾規則已註冊")
                    } else {
                        lang.tr(record.layers.levelBDetail, "系统拒绝创建勿扰规则", "系統拒絕建立勿擾規則")
                    },
                    levelCDetail = lang.tr(record.layers.levelCDetail, "勿扰规则状态切换未获系统确认", "勿擾規則狀態切換未獲系統確認"),
                )
                PermissionState.FUNCTION_CHECK_REQUIRED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "权限已开启，请核验 Quietie 勿扰规则以完成配置。", "權限已開啟，請核驗 Quietie 勿擾規則以完成設定。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已授予勿扰权限", "已授予勿擾權限"),
                    levelBDetail = if (record.layers.levelBServiceOrRule == VerificationLayerStatus.PASSED) {
                        lang.tr(record.layers.levelBDetail, "Quietie 规则已注册", "Quietie 規則已註冊")
                    } else {
                        lang.tr(record.layers.levelBDetail, "Quietie 规则尚未创建", "Quietie 規則尚未建立")
                    },
                    levelCDetail = lang.tr(record.layers.levelCDetail, "运行安全核验以确认规则可用", "執行安全核驗以確認規則可用"),
                )
                else -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "Quietie 专属 Android 15+ 勿扰规则已验证就绪。", "Quietie 專屬 Android 15+ 勿擾規則已驗證就緒。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已授予勿扰权限", "已授予勿擾權限"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "Quietie 专属勿扰规则已激活并验证", "Quietie 專屬勿擾規則已啟用並驗證"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "本机安全状态切换已确认", "本機安全狀態切換已確認"),
                )
            }
            ManagedPermission.NOTIFICATION_LISTENER -> when (record.state) {
                PermissionState.VERIFYING -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "正在检查通知使用权与监听服务连接…", "正在檢查通知使用權與監聽服務連線…"),
                    levelADetail = lang.tr(record.layers.levelADetail, "正在检查通知监听授权…", "正在檢查通知監聽授權…"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "正在检查服务实时连接状态…", "正在檢查服務即時連線狀態…"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "支持可选的本地自检", "支援可選的本機自檢"),
                )
                PermissionState.REQUESTING -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "请在系统「通知使用权」页面开启 Quietie 后返回。", "請在系統「通知使用權」頁面開啟 Quietie 後返回。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "等待从通知使用权页面返回", "等待從通知使用權頁面返回"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "授权后系统将自动绑定服务", "授權後系統將自動綁定服務"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "绑定后可进行本地自检", "綁定後可進行本機自檢"),
                )
                PermissionState.REVOKED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "通知使用权已关闭。重新开启后即可在本机识别应用提醒。", "通知使用權已關閉。重新開啟後即可在本機識別應用提醒。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "通知使用权已被关闭", "通知使用權已被關閉"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "监听服务未连接", "監聽服務未連線"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "不影响核心安静模式", "不影響核心安靜模式"),
                )
                PermissionState.GRANTED -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "权限已开启，但系统暂停了监听服务。请轻点「重连服务」。", "權限已開啟，但系統暫停了監聽服務。請輕點「重連服務」。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "系统已授予通知使用权", "系統已授予通知使用權"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "监听服务当前已断开（被系统暂停）", "監聽服務目前已中斷（被系統暫停）"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "请先重连服务再运行测试", "請先重連服務再執行測試"),
                )
                PermissionState.READY -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "已在本机实时连接（仅识别应用包名，绝不保存消息正文）。", "已在本機即時連線（僅識別應用套件名，絕不保存訊息正文）。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已授予通知使用权", "已授予通知使用權"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "监听服务实时连接正常", "監聽服務即時連線正常"),
                    levelCDetail = if (record.layers.levelCFunctional == VerificationLayerStatus.PASSED) {
                        lang.tr(record.layers.levelCDetail, "本地自检已通过（仅元数据模式）", "本機自檢已通過（僅中繼資料模式）")
                    } else {
                        lang.tr(record.layers.levelCDetail, "仅元数据模式运行中 · 可选本地自检", "僅中繼資料模式運作中 · 可選本機自檢")
                    },
                )
                else -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "可选权限，用于安静模式下的应用震动/响铃识别。不保存或上传消息内容。", "可選權限，用於安靜模式下的應用震動/響鈴識別。不儲存或上傳訊息內容。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "未开启（仅应用提醒识别需要）", "未開啟（僅應用提醒識別需要）"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "监听服务未连接", "監聽服務未連線"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "不影响核心安静模式", "不影響核心安靜模式"),
                )
            }
            ManagedPermission.CALL_SCREENING -> when (record.state) {
                PermissionState.UNAVAILABLE -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "当前设备不支持来电筛选角色，将回退使用星标联系人勿扰策略。", "目前裝置不支援來電篩選角色，將回退使用星標聯絡人勿擾策略。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "本机不支持来电筛选角色", "本機不支援來電篩選角色"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "已回退：系统勿扰星标来电策略", "已回退：系統勿擾星標來電策略"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "需通过真实来电验证", "需透過真實來電驗證"),
                )
                PermissionState.READY -> LocalizedPermissionCopy(
                    summary = lang.tr(record.summary, "已激活：支持按联系人设置来电响铃、仅震动或静音。", "已啟用：支援按聯絡人設定來電響鈴、僅震動或靜音。"),
                    levelADetail = lang.tr(record.layers.levelADetail, "已获取来电筛选角色（无需读取通话记录）", "已取得來電篩選角色（無需讀取通話記錄）"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "Quietie 来电筛选服务运行中", "Quietie 來電篩選服務運作中"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "方便时可用真实来电测试确认", "方便時可用真實來電測試確認"),
                )
                else -> LocalizedPermissionCopy(
                    summary = if (record.state == PermissionState.NOT_GRANTED) {
                        lang.tr(record.summary, "开启来电控制后，联系人的「仅震动」和「静音」规则即可对来电生效。", "開啟來電控制後，聯絡人的「僅震動」和「靜音」規則即可對來電生效。")
                    } else {
                        lang.tr(record.summary, "仅在需要为联系人设置来电震动或静音时开启。", "僅在需要為聯絡人設定來電震動或靜音時開啟。")
                    },
                    levelADetail = lang.tr(record.layers.levelADetail, "通过 Android 弹窗一键开启来电控制", "透過 Android 彈窗一鍵開啟來電控制"),
                    levelBDetail = lang.tr(record.layers.levelBDetail, "设置联系人震动/静音时需启用", "設定聯絡人震動/靜音時需啟用"),
                    levelCDetail = lang.tr(record.layers.levelCDetail, "需通过真实来电验证", "需透過真實來電驗證"),
                )
            }
            ManagedPermission.POST_NOTIFICATIONS -> LocalizedPermissionCopy(
                summary = if (record.state == PermissionState.READY) {
                    lang.tr(record.summary, "已允许发送本地测试与诊断通知。", "已允許發送本機測試與診斷通知。")
                } else {
                    lang.tr(record.summary, "日常运行无需开启，仅在执行本地通知自检时请求。", "日常運作無需開啟，僅在執行本機通知自檢時請求。")
                },
                levelADetail = if (record.state == PermissionState.READY) {
                    lang.tr(record.layers.levelADetail, "已允许本地自检通知", "已允許本機自檢通知")
                } else {
                    lang.tr(record.layers.levelADetail, "仅在运行通知监听自检时申请", "僅在執行通知監聽自檢時申請")
                },
                levelBDetail = lang.tr(record.layers.levelBDetail, "不常驻状态栏通知", "不常駐狀態列通知"),
                levelCDetail = lang.tr(record.layers.levelCDetail, "可选", "可選"),
            )
            ManagedPermission.USAGE_ACCESS -> LocalizedPermissionCopy(
                summary = if (record.state == PermissionState.READY) {
                    lang.tr(record.summary, "已开启，仅在本机用于优化常用应用推荐排序。", "已開啟，僅在本機用於優化常用應用推薦排序。")
                } else {
                    lang.tr(record.summary, "完全可选。即使不开启，Quietie 也会直接列出本机已安装应用。", "完全可選。即使不開啟，Quietie 也會直接列出本機已安裝應用。")
                },
                levelADetail = if (record.state == PermissionState.READY) {
                    lang.tr(record.layers.levelADetail, "已授予使用情况访问权限", "已授予使用情況存取權限")
                } else {
                    lang.tr(record.layers.levelADetail, "可选 · 不开启亦可读取已安装应用列表", "可選 · 不開啟亦可讀取已安裝應用清單")
                },
                levelBDetail = lang.tr(record.layers.levelBDetail, "绝不阻塞引导或安静模式", "絕不阻塞引導或安靜模式"),
                levelCDetail = lang.tr(record.layers.levelCDetail, "本地回退列表已启用", "本機回退清單已啟用"),
            )
        }
    }

    fun conflictNote(report: PermissionGateReport?, lang: QuietieLanguage): String? {
        val raw = report?.dndRuleConflictNote ?: return null
        if (lang == QuietieLanguage.EN) return raw
        return when {
            report.dndUserDisabledDetected ->
                lang.tr(raw, "Quietie 的规则在系统勿扰设置中被关闭。准备好后可在下方一键重新启用。", "Quietie 的規則在系統勿擾設定中被關閉。準備好後可在下方一鍵重新啟用。")
            report.externalDndActive ->
                lang.tr(raw, "当前已有其他系统勿扰或专注模式正在运行，Quietie 不会擅自覆盖它。", "目前已有其他系統勿擾或專注模式正在運作，Quietie 不會擅自覆寫它。")
            else -> raw
        }
    }

    fun oemGuidance(
        permission: ManagedPermission,
        base: OemGuidanceSpec,
        showBackgroundTip: Boolean,
        lang: QuietieLanguage,
    ): OemGuidanceSpec {
        if (lang == QuietieLanguage.EN) return base
        val oem = base.oemFamily
        return when (permission) {
            ManagedPermission.DND_CORE -> when (oem) {
                DeviceOemFamily.OPPO_COLOROS -> base.copy(
                    headline = lang.tr(base.headline, "ColorOS 勿扰权限开启路径", "ColorOS 勿擾權限開啟路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 应用 → 特殊应用权限 → 勿扰权限 → Quietie", "設定 → 應用 → 特殊應用權限 → 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "轻点「前往系统勿扰设置」跳转至勿扰权限列表。", "輕點「前往系統勿擾設定」跳轉至勿擾權限清單。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "在应用列表中找到 Quietie。", "在應用清單中找到 Quietie。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "打开「允许勿扰权限」开关并确认。", "開啟「允許勿擾權限」開關並確認。"),
                        lang.tr(base.steps.getOrElse(3) { "" }, "返回 Quietie，系统将自动完成核验。", "返回 Quietie，系統將自動完成核驗。"),
                    ),
                    backgroundStabilityTip = lang.tr(
                        base.backgroundStabilityTip.orEmpty(),
                        "ColorOS 提示：如定时计划在后台暂停，请前往 应用信息 → 耗电管理 → 允许后台运行。",
                        "ColorOS 提示：若排程在背景暫停，請前往 應用資訊 → 耗電管理 → 允許背景運作。",
                    ),
                )
                DeviceOemFamily.ONEPLUS_OXYGENOS -> base.copy(
                    headline = lang.tr(base.headline, "OxygenOS 勿扰权限开启路径", "OxygenOS 勿擾權限開啟路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 应用 → 特殊应用权限 → 勿扰权限 → Quietie", "設定 → 應用 → 特殊應用權限 → 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "轻点「前往系统勿扰设置」打开勿扰权限页。", "輕點「前往系統勿擾設定」開啟勿擾權限頁。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "找到 Quietie 并开启允许开关。", "找到 Quietie 並開啟允許開關。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "返回 Quietie，安静规则将自动核验。", "返回 Quietie，安靜規則將自動核驗。"),
                    ),
                    backgroundStabilityTip = lang.tr(
                        base.backgroundStabilityTip.orEmpty(),
                        "OxygenOS 提示：如定时切换有延迟，请检查 应用信息 → 耗电管理 → 允许后台活动。",
                        "OxygenOS 提示：若排程切換有延遲，請檢查 應用資訊 → 耗電管理 → 允許背景活動。",
                    ),
                )
                DeviceOemFamily.SAMSUNG_ONE_UI -> base.copy(
                    headline = lang.tr(base.headline, "Samsung One UI 勿扰权限路径", "Samsung One UI 勿擾權限路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 应用程序 → 特殊访问权限 → 勿扰权限 → Quietie", "設定 → 應用程式 → 特殊存取權限 → 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "轻点「前往系统勿扰设置」打开勿扰权限页。", "輕點「前往系統勿擾設定」開啟勿擾權限頁。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "滑动找到 Quietie 并打开开关。", "滑動找到 Quietie 並開啟開關。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "确认允许后返回 Quietie。", "確認允許後返回 Quietie。"),
                    ),
                    backgroundStabilityTip = lang.tr(
                        base.backgroundStabilityTip.orEmpty(),
                        "One UI 提示：若定时计划未触发，请确认 Quietie 未被加入「深度休眠应用」。",
                        "One UI 提示：若排程未觸發，請確認 Quietie 未被加入「深度休眠應用程式」。",
                    ),
                )
                DeviceOemFamily.XIAOMI_HYPEROS -> base.copy(
                    headline = lang.tr(base.headline, "Xiaomi HyperOS 勿扰权限路径", "Xiaomi HyperOS 勿擾權限路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 隐私保护 → 特殊权限设置 → 勿扰权限 → Quietie", "設定 → 隱私權保護 → 特殊權限設定 → 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "轻点「前往系统勿扰设置」打开勿扰权限页。", "輕點「前往系統勿擾設定」開啟勿擾權限頁。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "选择 Quietie 并开启允许勿扰权限。", "選擇 Quietie 並開啟允許勿擾權限。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "如 HyperOS 弹出倒计时确认框，等待倒计时结束并点击确定。", "若 HyperOS 彈出倒數確認框，等待倒數結束並點擊確定。"),
                        lang.tr(base.steps.getOrElse(3) { "" }, "返回 Quietie，系统将自动完成核验。", "返回 Quietie，系統將自動完成核驗。"),
                    ),
                    backgroundStabilityTip = lang.tr(
                        base.backgroundStabilityTip.orEmpty(),
                        "HyperOS 提示：如后台规则停止运行，请前往 应用信息 → 省电策略 → 无限制。",
                        "HyperOS 提示：若背景規則停止運作，請前往 應用資訊 → 省電策略 → 無限制。",
                    ),
                )
                DeviceOemFamily.GOOGLE_PIXEL -> base.copy(
                    headline = lang.tr(base.headline, "Pixel 勿扰权限路径", "Pixel 勿擾權限路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 模式 / 勿扰权限 → Quietie", "設定 → 模式 / 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "轻点「前往系统勿扰设置」打开勿扰权限页。", "輕點「前往系統勿擾設定」開啟勿擾權限頁。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "点击 Quietie 并开启「允许勿扰」。", "點擊 Quietie 並開啟「允許勿擾」。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "确认允许后点击返回即可回到 Quietie。", "確認允許後點擊返回即可回到 Quietie。"),
                    ),
                )
                DeviceOemFamily.GENERIC_ANDROID_15 -> base.copy(
                    headline = lang.tr(base.headline, "Android 勿扰权限开启路径", "Android 勿擾權限開啟路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 应用 → 特殊应用权限 → 勿扰权限 → Quietie", "設定 → 應用 → 特殊應用權限 → 勿擾權限 → Quietie"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "打开 Android 系统设置。", "開啟 Android 系統設定。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "在列表中找到 Quietie。", "在清單中找到 Quietie。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "开启「勿扰权限」。", "開啟「勿擾權限」。"),
                        lang.tr(base.steps.getOrElse(3) { "" }, "返回 Quietie 完成核验。", "返回 Quietie 完成核驗。"),
                    ),
                )
            }
            ManagedPermission.NOTIFICATION_LISTENER -> {
                val bgTip = if (!showBackgroundTip) {
                    null
                } else {
                    when (oem) {
                        DeviceOemFamily.OPPO_COLOROS, DeviceOemFamily.ONEPLUS_OXYGENOS ->
                            lang.tr(
                                base.backgroundStabilityTip.orEmpty(),
                                "如果系统反复断开 Quietie 监听服务，请前往 设置 → 应用 → 应用管理 → Quietie → 耗电管理 → 允许后台活动。",
                                "若系統反覆中斷 Quietie 監聽服務，請前往 設定 → 應用 → 應用管理 → Quietie → 耗電管理 → 允許背景活動。",
                            )
                        DeviceOemFamily.SAMSUNG_ONE_UI ->
                            lang.tr(
                                base.backgroundStabilityTip.orEmpty(),
                                "如果监听服务反复断开，请前往 设置 → 应用程序 → Quietie → 电池，并将 Quietie 移出深度休眠应用。",
                                "若監聽服務反覆中斷，請前往 設定 → 應用程式 → Quietie → 電池，並將 Quietie 移出深度休眠應用程式。",
                            )
                        DeviceOemFamily.XIAOMI_HYPEROS ->
                            lang.tr(
                                base.backgroundStabilityTip.orEmpty(),
                                "如果监听服务反复断开，请检查 应用信息 → 自启动，并将省电策略设为「无限制」。",
                                "若監聽服務反覆中斷，請檢查 應用資訊 → 自啟動，並將省電策略設為「無限制」。",
                            )
                        else ->
                            lang.tr(
                                base.backgroundStabilityTip.orEmpty(),
                                "如果系统在后台暂停了监听服务，请轻点「重连服务」，或重新开关一次通知使用权。",
                                "若系統在背景暫停了監聽服務，請輕點「重連服務」，或重新開關一次通知使用權。",
                            )
                    }
                }
                base.copy(
                    headline = lang.tr(base.headline, "通知使用权直达路径", "通知使用權直達路徑"),
                    settingsPathHint = lang.tr(base.settingsPathHint, "Quietie 通知使用权页面 → 允许通知使用权", "Quietie 通知使用權頁面 → 允許通知使用權"),
                    steps = listOf(
                        lang.tr(base.steps.getOrElse(0) { "" }, "支持直达时，Quietie 会直接打开本应用的通知使用权开关页。", "支援直達時，Quietie 會直接開啟本應用的通知使用權開關頁。"),
                        lang.tr(base.steps.getOrElse(1) { "" }, "打开「允许通知使用权」并在系统弹窗中确认。", "開啟「允許通知使用權」並在系統彈窗中確認。"),
                        lang.tr(base.steps.getOrElse(2) { "" }, "返回 Quietie，将自动同时核验权限与实时连接状态。", "返回 Quietie，將自動同時核驗權限與即時連線狀態。"),
                    ),
                    backgroundStabilityTip = bgTip,
                )
            }
            ManagedPermission.CALL_SCREENING -> base.copy(
                headline = lang.tr(base.headline, "开启来电控制", "開啟來電控制"),
                settingsPathHint = lang.tr(base.settingsPathHint, "系统角色弹窗 → 选择 Quietie → 设为默认", "系統角色彈窗 → 選擇 Quietie → 設為預設"),
                steps = listOf(
                    lang.tr(base.steps.getOrElse(0) { "" }, "在系统角色授权弹窗中轻点「允许」。", "在系統角色授權彈窗中輕點「允許」。"),
                    lang.tr(base.steps.getOrElse(1) { "" }, "为「来电显示与骚扰拦截 / 来电筛选」选择 Quietie。", "為「來電顯示與騷擾攔截 / 來電篩選」選擇 Quietie。"),
                    lang.tr(base.steps.getOrElse(2) { "" }, "自动返回后，Quietie 会立即确认权限状态。", "自動返回後，Quietie 會立即確認權限狀態。"),
                ),
            )
            ManagedPermission.USAGE_ACCESS -> base.copy(
                headline = lang.tr(base.headline, "可选：使用情况访问权限", "可選：使用情況存取權限"),
                settingsPathHint = lang.tr(base.settingsPathHint, "设置 → 特殊应用权限 → 使用情况访问权限 → Quietie", "設定 → 特殊應用權限 → 使用情況存取權限 → Quietie"),
                steps = listOf(
                    lang.tr(base.steps.getOrElse(0) { "" }, "在系统的使用情况访问权限列表中找到 Quietie。", "在系統的使用情況存取權限清單中找到 Quietie。"),
                    lang.tr(base.steps.getOrElse(1) { "" }, "打开「允许访问使用情况」（完全可选）。", "開啟「允許存取使用情況」（完全可選）。"),
                    lang.tr(base.steps.getOrElse(2) { "" }, "返回 Quietie 即可获得近期常用应用推荐。", "返回 Quietie 即可獲得近期常用應用推薦。"),
                ),
            )
            ManagedPermission.POST_NOTIFICATIONS -> base.copy(
                headline = lang.tr(base.headline, "本地自检通知", "本機自檢通知"),
                settingsPathHint = lang.tr(base.settingsPathHint, "在 Android 权限弹窗中点击允许", "在 Android 權限彈窗中點擊允許"),
                steps = listOf(
                    lang.tr(base.steps.getOrElse(0) { "" }, "在系统通知权限弹窗中轻点「允许」。", "在系統通知權限彈窗中輕點「允許」。"),
                    lang.tr(base.steps.getOrElse(1) { "" }, "Quietie 会发送一条短暂静音的本地测试通知并自动清除。", "Quietie 會發送一條短暫靜音的本機測試通知並自動清除。"),
                ),
            )
        }
    }

    fun capabilityStatus(status: CapabilityStatus, lang: QuietieLanguage): String = when (status) {
        CapabilityStatus.SUPPORTED -> lang.tr("Supported", "已支持", "已支援")
        CapabilityStatus.LIMITED -> lang.tr("Limited", "部分受限", "部分受限")
        CapabilityStatus.UNSUPPORTED -> lang.tr("Unsupported", "系统不支持", "系統不支援")
        CapabilityStatus.UNKNOWN -> lang.tr("Unknown", "未知", "未知")
    }

    fun capabilityItem(item: PocCapabilityItem, lang: QuietieLanguage): Pair<String, String> {
        if (lang == QuietieLanguage.EN) return item.title to item.summary
        return when (item.id) {
            "poc_dnd_zen_rule" -> lang.tr(item.title, "系统勿扰 / 专属规则", "系統勿擾 / 專屬規則") to
                if (item.actionLabel == "Granted") {
                    lang.tr(item.summary, "已授予勿扰权限。Quietie 仅管理自身专属的 AutomaticZenRule，不影响你的其他模式。", "已授予勿擾權限。Quietie 僅管理自身專屬的 AutomaticZenRule，不影響你的其他模式。")
                } else {
                    lang.tr(item.summary, "尚未授予勿扰权限。请前往系统勿扰设置开启。", "尚未授予勿擾權限。請前往系統勿擾設定開啟。")
                }
            "poc_notification_listener" -> lang.tr(item.title, "通知监听服务（仅包名元数据）", "通知監聽服務（僅套件名中繼資料）") to
                when {
                    item.summary.startsWith("Connected live") ->
                        lang.tr(item.summary, "已实时连接 · 仅识别应用包名，绝不存储消息文本。如需避免部分应用重复响铃，可在系统通知渠道中将原生声音调静。", "已即時連線 · 僅識別應用套件名，絕不儲存訊息文字。若需避免部分應用重複響鈴，可在系統通知頻道中將原生聲音調靜。")
                    item.summary.startsWith("Enabled in Settings") ->
                        lang.tr(item.summary, "已在系统设置中开启，正在等待系统绑定监听服务（仅读取应用包名）。", "已在系統設定中開啟，正在等待系統綁定監聽服務（僅讀取應用套件名）。")
                    else ->
                        lang.tr(item.summary, "未开启。用于安静模式下的应用震动/响铃识别（绝不存储消息内容）。", "未開啟。用於安靜模式下的應用震動/響鈴識別（絕不儲存訊息內容）。")
                }
            "poc_contacts_calls" -> lang.tr(item.title, "联系人、来电控制与仅震动来电", "聯絡人、來電控制與僅震動來電") to
                if (item.status == CapabilityStatus.SUPPORTED) {
                    lang.tr(item.summary, "来电控制已激活 · 安静模式下支持按联系人区分响铃、仅震动与静音。", "來電控制已啟用 · 安靜模式下支援按聯絡人區分響鈴、僅震動與靜音。")
                } else {
                    lang.tr(item.summary, "零权限系统联系人选择器已就绪。开启来电控制后，震动与静音规则即可对来电生效。", "零權限系統聯絡人選擇器已就緒。開啟來電控制後，震動與靜音規則即可對來電生效。")
                }
            "poc_per_contact_vibration_messaging" -> lang.tr(item.title, "单联系人专属震动与第三方单聊覆盖", "單聯絡人專屬震動與第三方單聊覆寫") to
                lang.tr(item.summary, "Android 公开接口不支持单联系人来电震动，也无法在第三方聊天应用内按单人覆盖系统通知渠道。", "Android 公開介面不支援單聯絡人來電震動，也無法在第三方聊天應用內按單人覆寫系統通知頻道。")
            "poc_sound_haptics" -> lang.tr(item.title, "本地音效与 8 种震动波形", "本機音效與 8 種震動波形") to
                lang.tr(item.summary, "支持本地合成 12 首柔和通知音、8 首铃声与 8 种震动节律，严格遵循设备音量与硬件支持。", "支援本機合成 12 首柔和通知音、8 首鈴聲與 8 種震動節律，嚴格遵循裝置音量與硬體支援。")
            "poc_widget_qs_tile" -> lang.tr(item.title, "桌面小组件与快捷设置磁贴", "桌面小工具與快速設定磚") to
                if (item.status == CapabilityStatus.SUPPORTED) {
                    lang.tr(item.summary, "当前桌面支持一键固定小组件；快捷设置磁贴已就绪。", "目前桌面支援一鍵釘選小工具；快速設定磚已就緒。")
                } else {
                    lang.tr(item.summary, "当前桌面不支持弹窗固定，将自动展示 4 步手动添加指引；快捷设置磁贴已就绪。", "目前桌面不支援彈窗釘選，將自動顯示 4 步手動新增指引；快速設定磚已就緒。")
                }
            "poc_installed_apps_discovery" -> lang.tr(item.title, "已安装应用识别", "已安裝應用識別") to
                lang.tr(item.summary, "通过合规的系统查询接口本地识别已安装桌面应用（无需高敏感权限）。", "透過合規的系統查詢介面本機識別已安裝桌面應用（無需高敏感權限）。")
            "poc_schedule_restore" -> lang.tr(item.title, "定时计划、手动优先与安全恢复", "定時排程、手動優先與安全還原") to
                lang.tr(item.summary, "支持跨日定时、冲突检测、手动优先及恢复前状态比对，仅撤销 Quietie 自身改动。", "支援跨日排程、衝突檢測、手動優先及還原前狀態比對，僅撤銷 Quietie 自身更動。")
            else -> item.title to item.summary
        }
    }

    fun restoreDecision(decision: RestoreDecision, lang: QuietieLanguage): String = when (decision) {
        RestoreDecision.REMOVE_OWNED_RULE -> lang.tr("Remove Quietie Zen rule", "移除 Quietie 勿扰规则", "移除 Quietie 勿擾規則")
        RestoreDecision.REVERT_TO_ORIGINAL -> lang.tr("Revert to original", "恢复为原有设置", "還原為原有設定")
        RestoreDecision.ALREADY_ORIGINAL -> lang.tr("Already original", "已是原有状态", "已是原有狀態")
        RestoreDecision.SKIP_EXTERNAL_EDIT -> lang.tr("Leave untouched (external change)", "保持不变（检测到外部修改）", "保持不變（偵測到外部修改）")
    }

    fun restorePlanItem(item: RestorePlanItem, lang: QuietieLanguage): Triple<String, String, String> {
        if (lang == QuietieLanguage.EN) {
            return Triple(item.snapshot.displayLabel, item.decision.label, item.note)
        }
        val label = when (item.snapshot.settingType) {
            OwnedSettingType.ZEN_RULE -> lang.tr(item.snapshot.displayLabel, "Quietie 专属勿扰规则", "Quietie 專屬勿擾規則")
            OwnedSettingType.CONTACT_RINGTONE -> lang.tr(item.snapshot.displayLabel, "联系人铃声：${item.snapshot.displayLabel}", "聯絡人鈴聲：${item.snapshot.displayLabel}")
        }
        val decision = restoreDecision(item.decision, lang)
        val note = when (item.decision) {
            RestoreDecision.REMOVE_OWNED_RULE ->
                lang.tr(item.note, "将安全移除 Quietie 创建的专属规则，不影响你其他的系统勿扰模式。", "將安全移除 Quietie 建立的專屬規則，不影響你其他的系統勿擾模式。")
            RestoreDecision.REVERT_TO_ORIGINAL ->
                lang.tr(item.note, "检测到当前仍为 Quietie 写入的值，将安全恢复为修改前的原有设置。", "偵測到目前仍為 Quietie 寫入的值，將安全還原為修改前的原有設定。")
            RestoreDecision.ALREADY_ORIGINAL ->
                lang.tr(item.note, "当前系统设置已与原有状态一致，无需改动。", "目前系統設定已與原有狀態一致，無需更動。")
            RestoreDecision.SKIP_EXTERNAL_EDIT ->
                lang.tr(item.note, "检测到你在系统设置中修改过该项，Quietie 将保持现状不予覆盖。", "偵測到你在系統設定中修改過該項，Quietie 將保持現狀不予覆寫。")
        }
        return Triple(label, decision, note)
    }

    fun functionalCheckDetail(result: FunctionalCheckResult, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return result.detail
        return when {
            result.userDisabledRule ->
                lang.tr(result.detail, "检测到 Quietie 的系统勿扰规则处于关闭状态，请轻点下方一键重新启用。", "偵測到 Quietie 的系統勿擾規則處於關閉狀態，請輕點下方一鍵重新啟用。")
            result.passed && result.permission == ManagedPermission.NOTIFICATION_LISTENER ->
                lang.tr(result.detail, "本地监听自检已通过：服务已成功接收到 Quietie 发出的静音测试事件并自动清除。", "本機監聽自檢已通過：服務已成功接收到 Quietie 發出的靜音測試事件並自動清除。")
            result.passed ->
                lang.tr(result.detail, "已安全核验 Quietie 专属勿扰规则的注册与状态切换，当前已恢复原状。", "已安全核驗 Quietie 專屬勿擾規則的註冊與狀態切換，目前已恢復原狀。")
            result.permission == ManagedPermission.NOTIFICATION_LISTENER ->
                lang.tr(result.detail, "监听服务暂未收到测试事件，请确认通知使用权已开启并尝试重连服务。", "監聽服務暫未收到測試事件，請確認通知使用權已開啟並嘗試重連服務。")
            else ->
                lang.tr(result.detail, "未完成勿扰规则安全核验，请确认系统勿扰权限已开启且未被暂停。", "未完成勿擾規則安全核驗，請確認系統勿擾權限已開啟且未被暫停。")
        }
    }

    fun activityStatus(status: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return status
        return when (status.trim().lowercase()) {
            "normal" -> lang.tr(status, "正常", "正常")
            "quiet" -> lang.tr(status, "安静", "安靜")
            "check", "setup required" -> lang.tr(status, "需检查", "需檢查")
            "limited" -> lang.tr(status, "受限", "受限")
            "verified", "passed", "applied", "active" -> lang.tr(status, "已生效", "已生效")
            "restricted" -> lang.tr(status, "已暂停", "已暫停")
            "played" -> lang.tr(status, "已试听", "已試聽")
            "muted" -> lang.tr(status, "已静音", "已靜音")
            "unavailable" -> lang.tr(status, "不可用", "不可用")
            "not verified", "unverified" -> lang.tr(status, "未核验", "未核驗")
            "saf import" -> lang.tr(status, "本地导入", "本機匯入")
            "picked + number", "picked (0 perm)" -> lang.tr(status, "已添加", "已新增")
            "saved, paused" -> lang.tr(status, "已保存·暂停", "已儲存·暫停")
            "ring" -> lang.tr(status, "响铃", "響鈴")
            "vibrate" -> lang.tr(status, "震动", "震動")
            "silent" -> lang.tr(status, "静音", "靜音")
            "default" -> lang.tr(status, "默认", "預設")
            else -> status
        }
    }

    fun ringerModeLabel(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        return when (raw.trim().lowercase()) {
            "normal" -> lang.tr(raw, "响铃", "響鈴")
            "vibrate" -> lang.tr(raw, "震动", "震動")
            "silent" -> lang.tr(raw, "静音", "靜音")
            else -> raw
        }
    }

    fun pendingDndActionLabel(action: PendingDndAction?, lang: QuietieLanguage): String {
        return when (action) {
            null, PendingDndAction.ToggleQuiet -> lang.tr("Quiet mode", "安静模式", "安靜模式")
            is PendingDndAction.ActivateProfile -> profileName(action.profile.id, action.profile.name, lang)
            is PendingDndAction.StartQuickQuiet -> {
                val dur = durationLabel(action.durationLabel, lang)
                lang.tr("Quick Quiet (${action.durationLabel})", "快速安静（$dur）", "快速安靜（$dur）")
            }
        }
    }

    fun profileValidationError(rawReason: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return rawReason
        return when {
            rawReason.contains("empty", ignoreCase = true) || rawReason.contains("blank", ignoreCase = true) ->
                lang.tr(rawReason, "请输入模式名称。", "請輸入模式名稱。")
            rawReason.contains("reserved", ignoreCase = true) ->
                lang.tr(rawReason, "该名称为系统内置模式保留名称，请换一个名称。", "該名稱為系統內建模式保留名稱，請換一個名稱。")
            rawReason.contains("already exists", ignoreCase = true) || rawReason.contains("duplicate", ignoreCase = true) ->
                lang.tr(rawReason, "已存在同名模式，请换一个名称。", "已存在同名模式，請換一個名稱。")
            rawReason.contains("long", ignoreCase = true) || rawReason.contains("character", ignoreCase = true) ->
                lang.tr(rawReason, "模式名称过长，请控制在 24 个字符以内。", "模式名稱過長，請控制在 24 個字元以內。")
            else -> rawReason
        }
    }

    fun dayShortLabels(lang: QuietieLanguage): List<String> = when (lang) {
        QuietieLanguage.EN -> listOf("M", "T", "W", "T", "F", "S", "S")
        QuietieLanguage.ZH_CN -> listOf("一", "二", "三", "四", "五", "六", "日")
        QuietieLanguage.ZH_TW -> listOf("一", "二", "三", "四", "五", "六", "日")
    }

    fun statusNote(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN || raw.isBlank()) return raw
        return when {
            raw.equals("Ready · Local only", ignoreCase = true) ->
                lang.tr(raw, "已就绪 · 仅本机运行", "已就緒 · 僅本機運作")
            raw.contains("Ready in Normal", ignoreCase = true) ->
                lang.tr(raw, "当前为正常模式。需要专注时，轻点切换安静模式即可。", "目前為正常模式。需要專注時，輕點切換安靜模式即可。")
            raw.contains("Setup paused", ignoreCase = true) ->
                lang.tr(raw, "引导已暂停 · 准备好后可随时开启勿扰权限。", "引導已暫停 · 準備好後可隨時開啟勿擾權限。")
            raw.contains("Do Not Disturb access granted", ignoreCase = true) ->
                lang.tr(raw, "已授予勿扰权限，安静模式随时可用。", "已授予勿擾權限，安靜模式隨時可用。")
            raw.contains("Allow Do Not Disturb access before activating", ignoreCase = true) ->
                lang.tr(raw, "开启安静模式前，请先授予系统勿扰权限。", "開啟安靜模式前，請先授予系統勿擾權限。")
            raw.contains("rule is paused", ignoreCase = true) || raw.contains("disabled", ignoreCase = true) ->
                lang.tr(raw, "Quietie 的系统勿扰规则已暂停，请轻点重新启用。", "Quietie 的系統勿擾規則已暫停，請輕點重新啟用。")
            raw.contains("Restored", ignoreCase = true) || raw.contains("reverted", ignoreCase = true) ->
                lang.tr(raw, "已安全恢复 Quietie 管理的设置，并切回正常模式。", "已安全還原 Quietie 管理的設定，並切回正常模式。")
            raw.contains("volume is 0", ignoreCase = true) || raw.contains("muted", ignoreCase = true) ->
                lang.tr(raw, "系统媒体或提示音量为 0，请调高音量后再试听。", "系統媒體或提示音量為 0，請調高音量後再試聽。")
            raw.contains("Vibrator unavailable", ignoreCase = true) || raw.contains("no vibrator", ignoreCase = true) ->
                lang.tr(raw, "当前设备不支持硬件震动马达。", "目前裝置不支援硬體震動馬達。")
            raw.contains("Could not play imported file", ignoreCase = true) ->
                lang.tr(raw, "无法播放该导入音频，请检查文件是否仍可访问。", "無法播放該匯入音訊，請檢查檔案是否仍可存取。")
            raw.contains("Played", ignoreCase = true) && raw.contains("haptic", ignoreCase = true) ->
                lang.tr(raw, "已播放震动波形试触。", "已播放震動波形試觸。")
            raw.contains("Played", ignoreCase = true) || raw.contains("Playing", ignoreCase = true) ->
                lang.tr(raw, "已播放本机合成试听音频。", "已播放本機合成試聽音訊。")
            raw.contains("Stopped", ignoreCase = true) ->
                lang.tr(raw, "已停止当前试听。", "已停止目前試聽。")
            else -> raw
        }
    }

    fun activityTime(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        val parts = raw.split(" · ", limit = 2)
        if (parts.size < 2) return raw
        val cat = when (parts[1].trim().uppercase()) {
            "AUDIO" -> lang.tr("AUDIO", "音效", "音效")
            "HAPTIC" -> lang.tr("HAPTIC", "震动", "震動")
            "DND" -> lang.tr("DND", "勿扰", "勿擾")
            "PVG" -> lang.tr("PVG", "权限核验", "權限核驗")
            "CONTACTS" -> lang.tr("CONTACTS", "联系人", "聯絡人")
            "ENTITLEMENT" -> lang.tr("ENTITLEMENT", "会员状态", "會員狀態")
            "AUTHOR" -> lang.tr("AUTHOR", "开发者", "開發者")
            "CONFLICT" -> lang.tr("CONFLICT", "规则冲突", "規則衝突")
            "RESTORE" -> lang.tr("RESTORE", "恢复设置", "還原設定")
            "SCHEDULE" -> lang.tr("SCHEDULE", "定时计划", "定時排程")
            "WIDGET" -> lang.tr("WIDGET", "桌面小组件", "桌面小工具")
            "TILE" -> lang.tr("TILE", "快捷磁贴", "快速磁磚")
            "LISTENER" -> lang.tr("LISTENER", "通知监听", "通知監聽")
            else -> parts[1]
        }
        return "${parts[0]} · $cat"
    }

    fun activitySummary(raw: String, lang: QuietieLanguage): String {
        if (lang == QuietieLanguage.EN) return raw
        val idx = raw.indexOf(": ")
        if (idx <= 0) return statusNote(raw, lang)
        val rawTarget = raw.substring(0, idx)
        val rawDetail = raw.substring(idx + 2)
        val target = when (rawTarget.trim()) {
            "Home Switch" -> lang.tr(rawTarget, "首页开关", "首頁開關")
            "Profiles Tab" -> lang.tr(rawTarget, "模式页", "模式頁")
            "14-Day Trial" -> lang.tr(rawTarget, "14 天免费试用", "14 天免費試用")
            "Author Access" -> lang.tr(rawTarget, "开发者通道", "開發者通道")
            "Entitlement" -> lang.tr(rawTarget, "会员权限", "會員權限")
            "Free Cap" -> lang.tr(rawTarget, "免费额度", "免費額度")
            "Quick Quiet" -> lang.tr(rawTarget, "快速安静", "快速安靜")
            else -> {
                val localizedTone = soundName(rawTarget, lang)
                if (localizedTone != rawTarget) localizedTone else hapticName(rawTarget, lang)
            }
        }
        val detail = when {
            rawDetail.contains("Blocked false Quiet activation", ignoreCase = true) ->
                lang.tr(rawDetail, "已拦截未授权的安静模式切换：系统勿扰权限尚未开启。", "已攔截未授權的安靜模式切換：系統勿擾權限尚未開啟。")
            rawDetail.contains("started 14-day full Pro trial", ignoreCase = true) ->
                lang.tr(rawDetail, "已开启 14 天完整 Pro 试用（免绑卡、不自动扣费）。", "已開啟 14 天完整 Pro 試用（免綁卡、不自動扣費）。")
            rawDetail.contains("Pro lifetime unlocked", ignoreCase = true) ->
                lang.tr(rawDetail, "已通过开发者测试模式解锁 Pro 永久版。", "已透過開發者測試模式解鎖 Pro 永久版。")
            rawDetail.contains("Added contact via zero-permission", ignoreCase = true) ->
                lang.tr(rawDetail, "已通过零权限系统选择器添加联系人。", "已透過零權限系統選擇器新增聯絡人。")
            rawDetail.contains("Imported via zero-permission Android SAF", ignoreCase = true) ->
                lang.tr(rawDetail, "已通过系统文件选择器（SAF）安全导入本地音频。", "已透過系統檔案選擇器（SAF）安全匯入本機音訊。")
            rawDetail.contains("Saved conflict resolution", ignoreCase = true) ->
                lang.tr(rawDetail, "已保存应用与联系人之间的规则冲突决策。", "已儲存應用與聯絡人之間的規則衝突決策。")
            rawDetail.contains("Kept 3+3 active rules", ignoreCase = true) ->
                lang.tr(rawDetail, "已保留 3 个应用与 3 位联系人生效，其余规则保留为已暂停。", "已保留 3 個應用與 3 位聯絡人生效，其餘規則保留為已暫停。")
            else -> statusNote(rawDetail, lang)
        }
        return "$target：$detail"
    }
}
