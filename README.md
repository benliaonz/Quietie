# Quietie — *Quiet on your terms.*

**Quietie** 是一款 **100% 本地优先（Local-First）** 的原生 Android 个人防打扰与通知/来电精细化管理工具，采用 **Kotlin + Jetpack Compose + Material 3 + Room v5 + DataStore** 构建。

> **核心定位**：不依赖云端、不建账号、不读聊天正文、不买量插广告；用系统原生接口与高定极简交互，把「安静」与「不漏接重要的人」同时交还给用户。

- **Application ID**：`com.aistudio.quietie.vnkxpw`（Namespace：`com.example`）
- **当前版本**：`v1.0.34`（`versionCode = 34`）
- **系统要求**：`minSdk = 35`（Android 15+），`compileSdk = 36`，`targetSdk = 36`
- **隐私架构**：零账号、零云端同步、零 Firebase / AI 联网依赖、**不申请 `INTERNET` 权限**、零广告、绝不读取或存储任何通知消息文本。

---

## 核心功能清单

| 模块 | 功能名称 | 作用说明 |
| --- | --- | --- |
| **勿扰核心** | **一键安静模式引擎（Home Switch）** | 基于 Android 原生 `AutomaticZenRule` 独立管理 Quietie 专属规则（`quietie://zen/manual`），绝不覆盖或破坏用户原有的系统勿扰规则；支持 `Normal / Quiet / Timed / Limited / Check` 五态切换与定时安静，并包含 ColorOS/OEM 勿扰音频快照防失灵修复。 |
| **引导与核验** | **8 步新手引导与权限实测门控** | 包含语言选择、理念介绍、勿扰引擎授权与安全核验、挑选重要应用、挑选重要联系人、**独立必选「开启来电精准控制」步骤**（一键唤起系统 `RoleManager` 弹窗、授权后自动平滑推进，并在纯 Wi‑Fi 平板上智能跳过）、2×2 快速体检卡片及桌面小组件引导。 |
| **应用规则** | **重要应用通知分级管理（My Apps）** | 通过符合 Play 政策的 `<queries>`（无需 `QUERY_ALL_PACKAGES`）发现桌面应用，支持为每个应用独立设置 `Ring（响铃）`、`Vibrate（震动）`、`Silent（静音）`、`Default（默认）` 及专属提示音/震动，并可一键跳转系统单应用通知渠道设置避免双响冲突。 |
| **来电与联系人** | **重要联系人档案与来电精准控制（My People）** | 使用零权限系统联系人选择器（`PickContact`）添加重要的人；基于 `CallScreeningService`（无需 `READ_CALL_LOG`）在安静模式下精准放行重要联系人响铃/震动、自动静音普通与陌生来电；内置 **Contact Profile Studio**，支持自定义头像裁剪、昵称/备注、关系标签、VIP 标记与专属铃声。 |
| **场景模式** | **多场景模式与冲突裁决（Profiles）** | 内置 `Normal`（只读）与 `Quiet` 模式，支持自由新建和切换自定义场景模式，分别设定「其余应用」与「其余来电」的兜底策略，并通过带修订号校验的 `RuleResolutionEngine` 解决规则冲突。 |
| **定时自动化** | **智能定时计划与手动优先覆盖（Schedules）** | 支持按星期与跨午夜时间段自动切换场景，自动检测相邻及次日重叠冲突；手动切换优先于定时并在到期后自动重算；结合 `AlarmManager` 与开机/改时区广播（`BOOT_COMPLETED` / `TIME_SET` / `TIMEZONE_CHANGED`）保持计划可靠执行。 |
| **声学与触感** | **原创合成音效、SAF 音频导入与 8 种触感** | 内置 12 种 DSP 实时合成轻柔通知音 + 8 种旋律铃声（`AudioTrack`）；支持零存储权限 SAF（`OpenDocument`）导入本地音频及失效 URI 自动保护；提供 8 种 `VibratorManager` 柔和触感波形，严格尊重系统音量与响铃状态。 |
| **视觉与主题** | **15 套高定视觉主题与低奢顶栏体系** | 统一左上角低调品牌标识与 4 Tab 悬浮磨砂底栏，内置 **15 套完整主题**：经典系（`Zen`、`Zen Dark`、`Soft UI`、`Midnight`）、治愈/星辰系（`Sakura Milk`、`Lavender Cloud`、`Mint Cream`、`Peach Latte`、`Velvet Rose`、`Starry Lilac`）以及 **5 套男性硬核科技风**（`Cyber Neon`、`Titanium Stealth`、`Matrix Terminal`、`Cobalt Mecha`、`Crimson Overdrive`，带双色表盘扫光效果）。 |
| **桌面扩展** | **3 款原生桌面小组件与下拉快捷磁贴** | 提供 **1×1 Mini（免费）**、**2×1 Classic（Pro）**、**4×2 Multi-Profile（Pro）** 三种原生 `AppWidgetProvider` 小组件，全部适配 15 套主题配色并配备独立小组件图标避免 ColorOS 缓存错图；同时支持下拉控制中心 `TileService` 一键开关 Quiet 模式。 |
| **本地化与恢复** | **三语切换与卸载前安全还原** | 完整支持 **English / 简体中文 / 繁體中文** 实时切换；Room v5 数据库已从 Android Auto Backup 中排除；设置页提供 **Compare-Before-Restore（比对还原）**，在卸载前仅安全撤回 Quietie 写入过的系统规则，不误伤用户外部设置。 |

---

## 权限与 Google Play 合规说明

| 权限 / 声明 | 用途说明 |
| --- | --- |
| `ACCESS_NOTIFICATION_POLICY` | 安装时声明；引导用户在系统设置中授予勿扰策略访问权。 |
| `VIBRATE` | 安装时声明；驱动 8 种柔和触感震动波形。 |
| `RECEIVE_BOOT_COMPLETED` | 开机后恢复定时计划与手动覆盖状态。 |
| `POST_NOTIFICATIONS` | 按需请求的运行时权限，用于通知自测与状态反馈。 |
| `READ_CONTACTS` | 可选运行时权限（仅在同步联系人头像时按需请求；主选人流程零权限）。 |
| `PACKAGE_USAGE_STATS` | 可选增强权限（仅在用户主动开启智能应用建议时使用）。 |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | 仅读取通知包名与时间戳等 P1 元数据，**不读正文、不拦截删除通知**。 |
| `BIND_SCREENING_SERVICE` | 系统原生 `ROLE_CALL_SCREENING` 来电筛选角色，实现精准来电静音/放行。 |
| `<queries>` (`ACTION_MAIN` / `CATEGORY_LAUNCHER`) | 合规获取可见桌面应用列表（**不使用 `QUERY_ALL_PACKAGES`**）。 |

**明确未声明的敏感权限**：`INTERNET`、`QUERY_ALL_PACKAGES`、`READ_EXTERNAL_STORAGE`、`READ_MEDIA_*`、`SCHEDULE_EXACT_ALARM`、`READ_CALL_LOG`、`READ_PHONE_STATE`、`ACCESS_FINE_LOCATION`、`AccessibilityService`。

---

## 项目目录结构

```text
Quietie/
├── app/
│   ├── build.gradle.kts                     # App 构建配置、签名配置（环境变量注入）与依赖
│   ├── proguard-rules.pro                   # R8 / ProGuard 混淆规则
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # 权限、Activity、服务、小组件与广播声明
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt          # 主入口、系统权限/角色回调与状态联动
│       │   │   ├── poc/
│       │   │   │   ├── data/                # Room v5 数据库 (QuietiePocDatabase) 与 DataStore (QuietieStateStore)
│       │   │   │   ├── domain/              # 规则裁决引擎、权益管理、能力模型与 Debug 作者校验
│       │   │   │   ├── permission/          # 权限状态模型、实测核验引擎、意图路由与 OEM 兼容建议
│       │   │   │   ├── platform/            # DND 适配、通知监听、来电筛选、音效合成、3 款小组件与磁贴
│       │   │   │   └── ui/                  # QuietieViewModel 状态管理
│       │   │   ├── stagea/                  # Compose 页面与组件（首页、引导、规则弹窗、联系人编辑、三语本地化等）
│       │   │   └── ui/theme/                # 15 套主题配色 (Color/Theme)、字体排版 (Type)、圆角 (Shape) 与质感修饰符
│       │   └── res/                         # 图标、矢量、字体、小组件布局与三语字符串资源（详见下方）
│       └── test/java/com/example/poc/       # JUnit + Robolectric 单元测试与权限/规则/本地化验证
├── docs/                                    # 分阶段设计评审文档、POC 矩阵、变更记录与发布清单
│   ├── stage_a/                             # UI 设计评审文档与品牌矢量源图 (quietie_logo.svg)
│   ├── stage_b/                             # 平台能力 POC 矩阵
│   └── stage_c/                             # CHANGELOG、发布检查表、测试报告与第三方声明
├── gradle/                                  # Gradle Wrapper 与 libs.versions.toml 版本目录
├── PERMISSION_*.md / OEM_PERMISSION_GUIDE.md / ANDROID_15_PLUS_COMPATIBILITY.md
│                                            # 权限架构规范、厂商兼容指南与 Android 15+ 适配说明
├── .env.example                             # 环境变量模板（Quietie 默认纯离线，无需配置任何 API Key）
├── .gitignore                               # Git 忽略清单（已排除 .env、node_modules、APK、keystore 等）
├── build.gradle.kts / settings.gradle.kts   # 根 Gradle 配置
└── README.md                                # 项目说明文档
```

---

## 图片与静态资源文件路径说明

| 路径 | 包含内容与用途 |
| --- | --- |
| `app/src/main/res/drawable/` | • **品牌与启动器矢量**：`ic_quietie_logo.xml`、`ic_launcher_foreground.xml`、`ic_launcher_background.xml`<br>• **15 套主题小组件原生 XML 资源**：`bg_w_*`、`ic_w_*`、`bg_widget_*`、`ic_widget_*`（覆盖 Zen、Dark、Soft、Sakura、Lavender、Mint、Peach、Velvet、Starry 及 5 套科技风主题的卡片/表盘/开关/图标）<br>• **内置预设联系人头像（运行时使用）**：`img_avatar_emma_1796589876551.jpg`、`img_avatar_liam_1796589878450.jpg`、`img_avatar_noah_1796589878621.jpg`、`img_avatar_sophia_1796589877621.jpg` |
| `app/src/main/res/drawable-nodpi/` | 系统桌面小组件选择器预览图：`widget_preview_mini.png`、`widget_preview_classic.png`、`widget_preview_profiles.png`。 |
| `app/src/main/res/mipmap-anydpi-v26/` & `mipmap-{mdpi..xxxhdpi}/` | 自适应应用图标（`ic_launcher.xml`、`ic_launcher_round.xml`）及专用于小组件中心防缓存的独立图标（`ic_launcher_widget.xml`）。 |
| `app/src/main/res/font/` | 本地打包的高定字体资源：`inter.ttf`、`plus_jakarta_sans.ttf`、`jetbrains_mono.ttf`。 |
| `app/src/main/res/layout/` | 3 款原生桌面小组件 RemoteViews 布局：`widget_quietie_mini.xml`、`widget_quietie_classic.xml`、`widget_quietie_profiles.xml`。 |
| `app/src/main/res/xml/` | 小组件元数据（`quietie_*_widget_info.xml`）及 Android 自动备份排除配置（`backup_rules.xml`、`data_extraction_rules.xml`）。 |
| `app/src/main/res/values/`、`values-zh-rCN/`、`values-zh-rTW/` | 英文、简体中文、繁體中文系统字符串与应用主题样式。 |
| `docs/stage_a/quietie_logo.svg` | Quietie 品牌 Logo 原始 SVG 矢量稿。 |
| `public/assets/aistudio/` | AI Studio 对话过程中上传的临时截图/参考资料（**非 Android 应用资源**，已在 `.gitignore` 中忽略，不会推入 GitHub）。 |

---

## 本地构建与测试

1. **构建 Debug APK**：
   ```bash
   ./gradlew :app:assembleDebug
   ```
   产物路径：`app/build/outputs/apk/debug/app-debug.apk`
2. **运行全部单元与 Robolectric 测试**：
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
3. **构建 Release AAB（需先通过环境变量配置发布签名，切勿将密钥写入代码）**：
   ```bash
   export KEYSTORE_PATH="/path/to/your-upload-key.jks"
   export STORE_PASSWORD="your_store_password"
   export KEY_PASSWORD="your_key_password"
   ./gradlew :app:bundleRelease
   ```
