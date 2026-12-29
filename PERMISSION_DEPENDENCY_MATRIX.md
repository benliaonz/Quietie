# Quietie — Permission Dependency Matrix (V1.2)

**Platform Baseline**: Android 15+ (`minSdk = 35`, `compileSdk = 36`, `targetSdk = 36`)

---

## 1. Permission Classification & Least-Privilege Policy

| Permission / Access | Tier | Manifest Declaration | When Requested | Features Enabled | Fallback / Behavior When Missing |
|---|---|---|---|---|---|
| `ACCESS_NOTIFICATION_POLICY` (Do Not Disturb Access) | **Tier 1 — Mandatory Core** | Declared in `AndroidManifest.xml` | Stage 2 of Onboarding, or contextually when activating Quiet / Profile / Quick Quiet | Creating & toggling Quietie's owned Android 15+ `AutomaticZenRule`, starring/priority caller bypass policy, widgets, Quick Settings tile, schedules | Quiet mode cannot activate (blocks false `Quiet`). App remains usable in Limited-Functionality Home (`Normal` / `Check`) to configure apps, people, themes, and sounds. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` (Notification Access) | **Tier 2 — Feature-Dependent** | Declared on `QuietieNotificationListenerService` | Optional in Stage 5, or contextually in Permissions & Diagnostics | On-device package metadata observation for app alert recognition (zero message text read/stored) | Core Quiet mode works fully via DND alone. Honest disclosure explains Notification Access cannot suppress third-party channel sound prior to playback. |
| `RoleManager.ROLE_CALL_SCREENING` (Call Screening Service) | **Tier 2 — Feature-Dependent** | Declared on `QuietieCallScreeningService` | Stage 4 (optional 1-tap) or when configuring a contact to Vibrate-only / Silent | Per-contact incoming call Ring / Vibrate-only / Silent control with zero `READ_CALL_LOG` permission | Graceful fallback to Android DND starred-callers policy; banner invites 1-tap role grant when Vibrate/Silent contact rules exist. |
| `POST_NOTIFICATIONS` | **Tier 2 — Feature-Dependent (On-Demand)** | Declared in `AndroidManifest.xml` | Strictly on demand when user taps **Test listener event** | Posting a single brief, local silent test notification to verify live NotificationListenerService receipt (Level C) | Never requested during onboarding or normal operation. If denied, listener still operates normally without local self-test. |
| `PACKAGE_USAGE_STATS` (Usage Access) | **Tier 3 — Optional** | Declared with `tools:ignore="ProtectedPermissions"` | Optional card in Stage 3 / Add Apps / Diagnostics | Recently used app ranking suggestions on-device | Completely skippable. Quietie already queries visible launcher apps via Manifest `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`). |
| `RECEIVE_BOOT_COMPLETED` / `VIBRATE` | **Normal / Install-Time** | Declared in `AndroidManifest.xml` | Install-time | Local schedule persistence across reboot & haptic previews | Zero runtime prompt friction. |
| `READ_CONTACTS` | **Tier 2 — Optional (On-Demand)** | Declared in `AndroidManifest.xml` | Strictly on demand when user taps *Sync from Contacts* for avatar photo sync | Refreshes an existing contact's avatar photo from the system address book | Never requested during onboarding or primary contact picking (which uses zero-permission `ACTION_PICK` on `ContactsContract.CommonDataKinds.Phone`). |
| `READ_CALL_LOG` / `QUERY_ALL_PACKAGES` / `SCHEDULE_EXACT_ALARM` / `INTERNET` | **Removed / Prohibited** | **Not declared** | Never | Replaced by `ROLE_CALL_SCREENING`, `<queries>`, inexact `AlarmManager`, and 100% offline architecture | Maximum Google Play compliance and user privacy. |

---

## 2. Feature Readiness Mapping (PVG → UI Surfaces)

| Feature Surface | Required PVG Condition | State When Satisfied | State When Unsatisfied / Revoked |
|---|---|---|---|
| **Home Hero Switch** | `DND_CORE == READY` | `Normal` ↔ `Quiet` (verified) | `Normal` / `Check` with glowing amber attention ring + Option A amber banner (never fake `Quiet`) |
| **1×1 / 2×1 / 4×2 Widgets** | `DND_CORE` policy granted & rule active | `Normal` / `Quiet` | `Check` (distinct amber state tapping directly to Permissions & Diagnostics) |
| **Quick Settings Tile** | `DND_CORE` policy granted & rule active | `STATE_INACTIVE` (Normal) / `STATE_ACTIVE` (Quiet) | `STATE_INACTIVE` with subtitle `"Check access"` opening Diagnostics |
| **App Alert Recognition** | `NOTIFICATION_LISTENER == READY` (Level A + Level B) | `Ready` (metadata-only live) | `Not required` / `Setup required` / `Granted (Disconnected → Reconnect)` |
| **Per-Contact Silent / Vibrate Calls** | `CALL_SCREENING == READY` + `DND_CORE == READY` | `Ready` (user-assisted call verification) | `Setup required` (1-tap RoleManager prompt) or `Unavailable` (DND starred-caller fallback) |
| **Installed App Discovery** | Zero permissions required (`<queries>`) | `Ready` immediately | Optional `USAGE_ACCESS` adds recency hints only |
