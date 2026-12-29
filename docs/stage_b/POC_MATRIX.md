# Quietie — Stage B Native Android Technical POC & Capability Matrix

**Package / Application ID**: `com.aistudio.quietie.vnkxpw` (`namespace = com.example`)  
**SDK Targets**: `minSdk = 35` (Android 15+), `compileSdk = 36`, `targetSdk = 36`  
**Architecture**: 100% Native Kotlin + Jetpack Compose + Material 3 + Room + DataStore Preferences (Public Android SDKs only; **zero** AI/Gemini SDK, **zero** Firebase, **zero** `INTERNET` permission, **zero** cloud/accounts, **zero** `QUERY_ALL_PACKAGES`, **zero** `AccessibilityService`/root/ADB).

---

## 1. Honest Execution & Verification Summary

| Verification Track | Status | Evidence / Notes |
| --- | --- | --- |
| Android Debug Build (`compile_applet`) | **PASS** | Compiled cleanly with KSP Room generation, DataStore, Manifest services/receivers, Widget XML, and Warm Porcelain Compose UI. |
| Pure JVM Rule Engine Tests (`QuietiePocRuleEngineTest`) | **PASS (10 / 10)** | Verified OS boundary blocking, manual-override precedence, conflict revision invalidation, overnight schedule carryover, next-morning overlap detection, manual-override expiry recomputation, notification deduplication/cooldown, compare-before-restore external-edit preservation, free-tier 3+3 non-destructive cap, and all 8 haptic waveform specs. |
| Robolectric Platform Tests (`QuietiePocPlatformRobolectricTest`) | **COMPILED / BLOCKED IN OFFLINE SANDBOX** | Compiles cleanly (`:app:compileDebugUnitTestKotlin` passed). Runtime blocked only by sandbox offline network policy (`MavenArtifactFetcher IOException` when Robolectric 4.16.1 attempts to fetch SDK 36 `android-all-instrumented` jar). Runnable locally in Android Studio (`gradle :app:testDebugUnitTest`). |
| Physical Device / OEM Matrix (Pixel, Samsung One UI, OPPO ColorOS, Xiaomi HyperOS) | **NOT TESTED — Physical Device Required** | No physical Android device or ADB is available in this cloud build environment. All real-hardware checks (cellular call ringtones, live third-party app double-sound race, OEM launcher pinning, Doze schedule wake drift) require testing the exported APK on physical devices. |

---

## 2. Stage B Capability Matrix (Public Android SDKs Only)

| # | Capability | Classification | Code Module | Verification Source | Known Android / OEM Limits | Proposed Stage C Degraded Behavior (Requires Owner Approval) |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | **DND / AutomaticZenRule (API 35–36)** | `SUPPORTED` (API 35+) / `LIMITED` (revoked access or OEM restriction) | `DndZenRuleAdapter.kt` | Live API probe + Build verified; Physical OEM **NOT TESTED** | Uses Android 15+ `AutomaticZenRule.Builder`, `getAutomaticZenRuleState()`, and `ZenPolicy.allowPriorityChannels(false)` (no repeat-callers bypass, zero `setInterruptionFilter()`). Quietie creates, toggles, and removes **only** its own tracked rule (`quietie://zen/manual`). Some OEMs (Xiaomi/OPPO) require extra DND/autostart permissions. | Verify OS state after write. If DND policy access is revoked or OS rejects rule update, transition UI/Widget/Tile to `Check` or `Limited` and route to Health Check (`DG-01`). Never claim Quiet is active without verifying rule state. |
| 2 | **Notification Listener (App Alert Observation)** | `LIMITED` | `QuietieNotificationListenerService.kt`, `NotificationDedupGuard` | Dedup/cooldown **JVM Verified**; Physical double-sound race **NOT TESTED** | Reads **P1 package metadata only** (`key`, `packageName`, `postTime`, ongoing/group flags). **Never reads or stores message text/titles**. **Critical Android limitation**: Public SDKs cannot intercept/mute another app's native notification channel sound without cancelling & reposting notifications (which is forbidden because it breaks replies, badges, and actions). | **Do NOT cancel/repost notifications.** For per-app custom sounds on Android 8+ (guaranteed on `minSdk = 35`), guide users cleanly to the app's native Android Notification Channel settings when a double-sound conflict occurs, rather than faking full suppression. |
| 3 | **Contacts & Priority Phone Calls** | `LIMITED` | `InstalledAppsAndContactsAdapter.kt` | Zero-perm picker wired; Physical cellular call **NOT TESTED** | Primary selection uses `ActivityResultContracts.PickContact()` with **zero upfront `READ_CONTACTS` permission**. Android `ZenPolicy` supports `PEOPLE_TYPE_STARRED` for priority cellular calls, not arbitrary non-starred contact IDs. | Clearly explain that VIP `Always Reach Me` uses Android Starred Contacts for cellular calls during Quiet mode. Only request `READ_CONTACTS` on-demand if user opts into contact suggestions or ringtone inspection. |
| 4 | **Contact Custom Ringtone (`CUSTOM_RINGTONE`)** | `LIMITED` | `InstalledAppsAndContactsAdapter.kt`, `RestoreSafetyEngine` | Compare-before-restore **JVM Verified**; Physical OEM write/revert **NOT TESTED** | Writing `ContactsContract.Contacts.CUSTOM_RINGTONE` requires `WRITE_CONTACTS` and varies across OEM contacts apps / cloud-synced contact accounts. | Keep `CUSTOM_RINGTONE` writes explicit, snapshot pre-change value in Room (`owned_setting_changes`), and compare current value vs `lastQuietieWrittenValue` before reverting so external user edits are never overwritten. |
| 5 | **Per-Contact Vibration & Per-Sender SMS / WhatsApp / WeChat Rules** | `UNSUPPORTED` | `PocCapabilityProbe.kt`, `PersonalAlertChannelsSheet` (`PE-03`) | SDK boundary verified; **JVM Verified** | Public Android SDKs provide no reliable API to assign per-contact call vibration patterns or filter individual senders inside SMS, WhatsApp, or WeChat without reading/suppressing message content. | **Keep strictly read-only / Unavailable in v1 (`PE-03`).** Never expose interactive toggles for unverified channels. |
| 6 | **Sound Audition & 8 Haptic Patterns** | `SUPPORTED` (devices with amplitude motor) / `LIMITED` (timing-only motor) / `UNSUPPORTED` (no vibrator) | `AudioHapticPocAdapter.kt`, `HapticPatternSpec` | 8 waveforms **JVM Verified**; Live hardware probe wired; Physical audio/motor **NOT TESTED** | Uses `RingtoneManager` (`USAGE_NOTIFICATION` / `USAGE_NOTIFICATION_RINGTONE`) and `VibratorManager`/`Vibrator` (`VibrationEffect.createWaveform`). Strictly respects current system volume & ringer mode (never forces alarm stream or raises volume). | Fall back to timing-only waveform when `hasAmplitudeControl() == false`; show honest message when phone is in Silent/Vibrate mode or 0% volume. Original 12 tones + 8 ringtones OGG production remains scoped to Stage C. |
| 7 | **1×1 Native Widget (`AppWidgetProvider`) & Quick Settings Tile (`TileService`)** | `SUPPORTED` (standard launchers) / `LIMITED` (OEM launchers blocking pin API) | `QuietieMiniWidgetProvider.kt`, `QuietieQuickSettingsTileService.kt`, `QuietieStateStore.kt` | Shared DataStore + debounce implemented; Physical launcher persistence **NOT TESTED** | Implemented with native `AppWidgetProvider` (`RemoteViews`) and `TileService` synced to `QuietieStateStore`. Always shows icon + text label (never color alone). Routine tap toggles in background without launching app; opens Health Check only in `Check` state. | Probe `AppWidgetManager.isRequestPinAppWidgetSupported`; when false or declined by OEM launcher, automatically display `EX-02` 4-step manual placement guide. |
| 8 | **Visible Launcher App Discovery** | `SUPPORTED` | `InstalledAppsAndContactsAdapter.kt`, `AndroidManifest.xml` | Play-compliant `<queries>` verified; Physical device list **NOT TESTED** | Uses `<queries>` for `ACTION_MAIN` + `CATEGORY_LAUNCHER` (**zero `QUERY_ALL_PACKAGES`**). Optional `Usage Access` is off by default and strictly opt-in (`EX-01`). | Deterministic alphabetical launcher app list works with zero special permissions; optional Usage Access improves ordering only if user grants it. |
| 9 | **Schedules, Overnight Windows & Manual Override** | `LIMITED` | `ScheduleEvaluationEngine`, `QuietieBootAndScheduleReceiver.kt`, `QuietiePocCoordinator.kt` | Overnight, overlap, and override expiry **JVM Verified**; Physical Doze timing **NOT TESTED** | Uses inexact `AlarmManager.setAndAllowWhileIdle` (avoids Play-restricted `SCHEDULE_EXACT_ALARM`) plus `BOOT_COMPLETED`, `TIME_SET`, and `TIMEZONE_CHANGED` reconciliation. | Accept minor Doze wake drift (~minutes) rather than requesting Play-sensitive exact-alarm permission; reconcile immediately on foreground/boot/time change and link OEM battery guidance in Health Check. |
| 10 | **Non-Destructive Restore Original Settings** | `SUPPORTED` (for Quietie-owned Zen rules) / `LIMITED` (contact ringtones if permissions revoked) | `RestoreSafetyEngine`, `QuietiePocDatabase.kt`, `RestoreSettingsView` (`ST-03`) | Compare-before-restore **JVM Verified**; Physical restore **NOT TESTED** | Android does not execute app code on uninstall. | Provide prominent pre-uninstall `Restore original settings` (`ST-03`) showing exact per-item plan (`Remove Quietie Zen rule`, `Revert to original`, `Leave untouched (external change)`). |

---

## 3. Privacy, Play Policy & Dependency Hygiene Audit

- **Zero AI / Zero Network**: Removed/commented out all starter template Firebase, App Check, Retrofit, OkHttp, and Moshi dependencies in `app/build.gradle.kts`. No `INTERNET` permission is declared in `AndroidManifest.xml`.
- **Zero Broad Storage / Package Permissions**: No `QUERY_ALL_PACKAGES`, no `READ_EXTERNAL_STORAGE`, no `READ_MEDIA_*`, no `CALL_LOG`, no `READ_PHONE_STATE`, no `AccessibilityService`.
- **Backup Isolation**: `quietie_poc.db` (local Room P1 diagnostic logs & owned setting snapshots) is explicitly excluded from Android Auto Backup (`backup_rules.xml` and `data_extraction_rules.xml`).
- **Zero Pre-Seeded Extra Profiles**: Only `Normal` (read-only) and `Quiet` exist by default; zero pre-seeded Work/Sleep/Focus/Relax profiles.

---

## 4. Physical Device Testing Checklist (For Owner Verification Before Stage C)

To validate physical hardware/OEM behavior outside this cloud build sandbox:
1. Export project / APK from AI Studio and install on target physical devices (Pixel, Samsung One UI, OPPO/ColorOS, Xiaomi/HyperOS).
2. Open **Settings → Health Check (`DG-01`)** to inspect live API/OEM capability statuses.
3. Grant **Do Not Disturb access**, return to Home, toggle the central porcelain puck, and verify Android creates & activates only Quietie's own `AutomaticZenRule` while leaving existing DND rules intact.
4. Pin the **1×1 Mini Widget** (or verify `EX-02` fallback) and add the **Quick Settings Tile**; confirm one-tap background switching updates Home, Widget, and Tile together without launching the app.
5. Test **Notification Listener** on a real third-party app (e.g., WhatsApp/Gmail) to verify P1 metadata logging in `DG-02` with zero message text and inspect any OEM notification channel sound interaction.
6. Run **Test alerts** in `DG-01` across Silent, Vibrate, and Normal ringer modes, then test **Restore original settings (`ST-03`)** before uninstalling.

---

## 5. Stage B Gate — Decisions Requested Before Stage C

Please review and confirm approval for the following degraded behaviors before starting **Stage C (Full Implementation & Polish)**:
1. **Per-app notification sounds**: Do NOT cancel/repost notifications; guide users to Android's native per-app Notification Channel settings when double-sound occurs.
2. **Per-contact rules**: Support ordinary cellular calls (`Starred Contacts` for DND priority + opt-in compare-before-restore `CUSTOM_RINGTONE`); keep per-contact vibration and per-sender SMS/WhatsApp/WeChat rules strictly **read-only / Unavailable** in v1.
3. **Scheduling precision**: Use inexact `AlarmManager` + boot/time/foreground reconciliation (accepting minor Doze drift) to avoid Play-restricted `SCHEDULE_EXACT_ALARM`.
4. **1×1 Widget implementation**: Keep native `AppWidgetProvider` (`RemoteViews`) with automatic `EX-02` manual placement fallback on launchers that block `requestPinAppWidget`.
