# Privacy Policy for Quietie

**Effective Date:** December 29, 2026  
**Last Updated:** December 29, 2026  
**App Name:** Quietie  
**Package ID:** `com.aistudio.quietie.vnkxpw`

> Host this document on a public HTTPS URL (for example, GitHub Pages), then paste that URL into:
> 1. Google Play Console → **App content** → **Privacy policy**
> 2. `app/src/main/res/values/strings.xml` → `privacy_policy_url` (and fill `support_email` before release)

---

## English

### 1. Overview
Quietie is designed as a **100% local-first, offline** notification and call focus utility for Android 15+. Quietie does not require an account, does not operate remote servers, and does **not** collect, transmit, sell, or share any personal data off your device.

### 2. Data Stored Locally on Your Device
All data created or configured in Quietie stays exclusively inside your device's local app storage:
- **App rules:** Package names and user-chosen alert behaviors for apps you add via Android's Play-compliant launcher app query (`<queries>`).
- **Important contacts:** Contact names, phone numbers, relationship tags, notes, and optional avatar images that you explicitly select using Android's zero-permission contact picker (`ACTION_PICK`).
- **Profiles & schedules:** Custom focus profiles, quiet timers, and recurring schedules.
- **Custom audio references:** System Storage Access Framework (SAF) URIs for ringtones or alert sounds you pick.
- **Local diagnostic log:** Up to 100 recent metadata-only events (such as timestamp, package name, and applied rule) for Health Check troubleshooting. Quietie **never** reads, stores, or logs message titles or message text.
- **App preferences:** Selected theme, language, and onboarding status.

### 3. Permissions & Sensitive Android Access
Quietie requests only the minimum permissions needed for its core features:
- **Do Not Disturb Access (`ACCESS_NOTIFICATION_POLICY`):** Required to create and manage Quietie's own `AutomaticZenRule` so Quiet mode can filter alerts safely without overwriting your unrelated system settings.
- **Notification Listener (`BIND_NOTIFICATION_LISTENER_SERVICE`):** Used strictly on-device to detect incoming notification metadata (package name/category) and enforce your rules. Message bodies are never read or saved.
- **Call Screening Role (`ROLE_CALL_SCREENING`):** Used strictly on-device to apply your per-contact Ring / Vibrate / Silent rules for incoming calls without requesting `READ_CALL_LOG`.
- **Notifications (`POST_NOTIFICATIONS`):** Optional; used for on-demand diagnostic self-test notifications and quiet vibration alerts.
- **Contacts (`READ_CONTACTS`):** Optional and requested only when you tap *Sync from Contacts* to refresh an avatar for a contact you already added. Declining does not block core features.
- **Vibrate (`VIBRATE`) & Boot Completed (`RECEIVE_BOOT_COMPLETED`):** Used for tactile feedback and restoring active schedules after device reboot.

Quietie does **not** request `INTERNET`, `QUERY_ALL_PACKAGES`, `PACKAGE_USAGE_STATS`, `READ_CALL_LOG`, `READ_MEDIA_IMAGES`, `ACCESS_FINE_LOCATION`, or Accessibility access.

### 4. Data Sharing & Third-Party SDKs
- Quietie contains **no ads**, **no analytics SDKs**, **no crash-reporting uploads**, and **no cloud sync**.
- No data leaves your device. (If optional in-app purchases via Google Play Billing are added in a future release, this Privacy Policy and the Play Data safety declaration will be updated accordingly before launch.)

### 5. Data Deletion & Control
Because Quietie stores everything locally without accounts:
- You can revert Quietie's system rule and contact changes using **Settings → Restore original settings**.
- You can delete all local data at any time by clearing Quietie's app storage in Android Settings or uninstalling the app.

### 6. Children's Privacy
Quietie is a general productivity utility and is not directed to children under 13.

### 7. Contact
For privacy questions or support requests, contact: **onhdltd@gmail.com**

---

## 简体中文

### 1. 概述
Quietie 是一款面向 Android 15+ 的 **100% 本地优先、纯离线** 通知与来电专注管理工具。Quietie 无需注册或登录账号，不依赖远程服务器，**不会**向设备外部收集、上传、出售或共享任何个人数据。

### 2. 仅存储在设备本地的数据
您在 Quietie 中创建和配置的所有数据均仅保留在本机应用存储内：
- **应用规则**：您通过合规的桌面应用列表（`<queries>`）选定的应用包名与提醒规则。
- **重要联系人**：您通过系统零权限选择器（`ACTION_PICK`）主动添加的联系人姓名、号码、标签、备注及可选头像。
- **情景模式与定时计划**：自定义模式、快捷安静时长与周期定时规则。
- **自定义音频引用**：通过系统文件选择器（SAF）选取的铃声/提示音 URI。
- **本地诊断日志**：最多保留最近 100 条仅含元数据的记录（时间戳、包名、命中规则），用于权限诊断。Quietie **绝不**读取、存储或记录消息标题或正文内容。
- **应用偏好**：主题、语言与新手引导状态。

### 3. 权限与敏感系统能力说明
- **勿扰权限（`ACCESS_NOTIFICATION_POLICY`）**：核心必需，用于创建和管理 Quietie 自有的 `AutomaticZenRule`。
- **通知使用权（`BIND_NOTIFICATION_LISTENER_SERVICE`）**：仅在本地识别通知包名/元数据以执行提醒规则，绝不读取或保存消息正文。
- **来电筛选角色（`ROLE_CALL_SCREENING`）**：仅在本地按联系人执行响铃/震动/静音规则，不申请 `READ_CALL_LOG`。
- **发送通知（`POST_NOTIFICATIONS`）**：可选，用于本地诊断自检与静音振动通知。
- **通讯录权限（`READ_CONTACTS`）**：可选，仅在您手动点击“从通讯录同步头像”时按需申请，拒绝不影响核心功能。
- **震动（`VIBRATE`）与开机完成（`RECEIVE_BOOT_COMPLETED`）**：用于触觉反馈与设备重启后恢复定时计划。

Quietie **不申请** `INTERNET`、`QUERY_ALL_PACKAGES`、`PACKAGE_USAGE_STATS`、`READ_CALL_LOG`、`READ_MEDIA_IMAGES`、定位或无障碍权限。

### 4. 数据共享与第三方 SDK
- 当前版本**无广告、无统计埋点 SDK、无云端同步、无联网上传**。
- （若未来版本接入 Google Play 结算解锁内购，我们将在上线前同步更新本隐私政策与 Play Data safety 表单。）

### 5. 数据删除与控制
- 您可在应用内通过「设置 → 恢复原始设置」安全还原 Quietie 所做的系统规则与联系人铃声变更。
- 随时在系统设置中清除应用存储或卸载 Quietie，即可彻底删除全部本地数据。

### 6. 儿童隐私
Quietie 是一款通用效率工具，不面向 13 岁以下儿童。

### 7. 联系方式
如有任何隐私或支持问题，请联系：**onhdltd@gmail.com**
