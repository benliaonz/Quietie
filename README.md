# Quietie — *Quiet on your terms.*

Quietie is a native, **100% local-first** Android personal interruption manager built with Kotlin, Jetpack Compose, Material 3, Room, and DataStore Preferences.

- **Application ID**: `com.aistudio.quietie.vnkxpw`
- **Minimum / Target SDK**: `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36`
- **Privacy Architecture**: Zero accounts, zero cloud sync, zero AI/Gemini SDK, zero Firebase, zero `INTERNET` permission, zero ads, and zero notification message text stored.

---

## Core Features Implemented (Stages A + B + C)

1. **Warm Porcelain & Minimal Monogram UI System**:
   - Approved open circular sage `Q` monogram on top-left header, recessed ceramic dish + floating warm porcelain hero switch (`Normal / Quiet / Timed / Limited / Check`), recessed segmented `My Apps` / `My People` control, frosted porcelain card with soft pebble alert pills (`Ring`, `Vibrate`, `Silent`, `Default`), and floating frosted 4-tab bottom dock (`Home / Profiles / Schedule / Settings`).
   - 4 themes: **Zen** (default, free), **Zen Dark** (free), **Soft UI** (Pro), and **Midnight** (Pro).
   - 3 languages: English (`EN`), Simplified Chinese (`简体中文`), Traditional Chinese (`繁體中文`).
2. **Local Persistence (`Room` v2 + `MIGRATION_1_2` + `DataStore`)**:
   - Persists managed apps, managed contacts, built-in (`Normal` read-only + `Quiet` only — zero pre-seeded Work/Sleep/Focus) & custom profiles, schedules, revision-checked conflict resolutions, owned setting snapshots, SAF imported audio URIs, bounded P1 diagnostic logs (max 100 rows), theme, language, and entitlement state.
   - `quietie_poc.db` is explicitly excluded from Android Auto Backup (`backup_rules.xml`, `data_extraction_rules.xml`).
3. **Native Android Platform Integration (Public SDKs Only)**:
   - **DND / `AutomaticZenRule`**: Owns, toggles, and removes *only* Quietie's rule (`quietie://zen/manual`), leaving external DND rules untouched.
   - **Notification Listener**: Reads P1 package metadata only (key, packageName, postTime, ongoing/group flags) with deduplication and cooldown. Never reads message text; never cancels or reposts notifications.
   - **Per-App Channel Guidance**: Direct link from `AppDetailSheet` to Android's native `ACTION_APP_NOTIFICATION_SETTINGS` so users can adjust channel sound cleanly without double-sound conflicts.
   - **Contacts & VIP Calls**: Zero-permission `ActivityResultContracts.PickContact()` primary picker; Starred Contacts DND priority; compare-before-restore `CUSTOM_RINGTONE` safety. Per-contact vibration and per-sender SMS/WhatsApp/WeChat remain read-only/unavailable (`PE-03`).
   - **Original Synthesized Audio + SAF Import + 8 Haptics**: 12 original DSP-synthesized calm notification tones + 8 melodic ringtones (`AudioTrack`), zero-permission SAF audio import (`ActivityResultContracts.OpenDocument`), lost-URI protection, and 8 `VibratorManager`/`VibrationEffect` haptic waveforms strictly respecting system volume and ringer mode.
   - **Home-Screen Widgets & Quick Settings Tile**: Native 1×1 Mini (Free), 2×1 Classic (Pro), and 4×2 Multi-Profile (Pro) `AppWidgetProvider` widgets + `TileService` synced to `QuietieStateStore`, with automatic `EX-02` manual fallback on launchers that block pinning.
   - **Schedules & Manual Override**: Overnight wrap-around and next-morning overlap detection, manual-wins override with expiry recomputation, inexact `AlarmManager` + `BOOT_COMPLETED`/`TIME_SET`/`TIMEZONE_CHANGED` reconciliation.

---

## Permissions & Play Policy Compliance

| Permission / Declaration | Usage |
| --- | --- |
| `ACCESS_NOTIFICATION_POLICY` | Normal install-time declaration; user grants DND policy access in Android Settings. |
| `VIBRATE` | Normal install-time permission for 8 calm haptic patterns. |
| `RECEIVE_BOOT_COMPLETED` | Reconciles persisted schedules & manual overrides after reboot. |
| `POST_NOTIFICATIONS` | Optional runtime permission (Android 13+) only when needed. |
| `READ_CONTACTS` | Optional runtime permission only; primary contact picker requires **zero** permission. |
| `<queries>` (`ACTION_MAIN` / `CATEGORY_LAUNCHER`) | Play-compliant visible launcher app discovery (**no `QUERY_ALL_PACKAGES`**). |

**Explicitly Omitted**: `INTERNET`, `QUERY_ALL_PACKAGES`, `READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `SCHEDULE_EXACT_ALARM`, `READ_CALL_LOG`, `READ_PHONE_STATE`, `ACCESS_FINE_LOCATION`, `AccessibilityService`.

---

## Build, Run & Android Studio Handover

1. **Build Debug APK**:
   ```bash
   gradle :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
2. **Run Deterministic JVM Unit Tests**:
   ```bash
   gradle :app:testDebugUnitTest --tests "com.example.poc.*EngineTest"
   ```
3. **Run Full Unit + Robolectric Suite (in Android Studio with Maven access)**:
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. **Release AAB (only after configuring your release keystore & Play Billing testing)**:
   Configure `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` in your secure CI/local environment (never commit secrets), then run `gradle :app:bundleRelease`.

---

## Pre-Uninstall Restore Note

Android does **not** run application code when an app is uninstalled. Before uninstalling Quietie, open **Settings → Restore original settings (`ST-03`)** to remove Quietie's owned `AutomaticZenRule` and safely revert any Quietie-written settings without touching changes you made externally.
