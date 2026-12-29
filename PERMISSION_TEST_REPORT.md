# Quietie — Permission Experience Test Report (V1.2)

**Date**: 7 December 2026  
**Build Target**: Android 15+ (`minSdk = 35`, `compileSdk = 36`, `targetSdk = 36`)  
**Verification Policy**: Strict separation between **Verified (Automated JVM / Robolectric)** and **Not Yet Tested (Physical Hardware)**. Zero simulated or fabricated hardware passes.

---

## 1. Before-and-After Interaction & Tap Comparison

| Journey | Before V1.2 | After V1.2 | Improvement |
|---|---|---|---|
| **Core DND Grant & Verification** | User tapped Quiet → fake Quiet preview shown → had to notice banner → open DND list → find Quietie → toggle → return → manually re-verify | Stage 2 or `DndPermissionGateSheet` opens Settings with 3-step preview + OEM hint → on `ON_RESUME`, Level A → B → C runs automatically and resumes pending action | Eliminates false Quiet state and removes manual re-check tap |
| **Notification Listener Enable** | Opened general `ACTION_NOTIFICATION_LISTENER_SETTINGS` list (scroll through all apps → select Quietie → toggle → confirm) | Opens direct `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + `EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (safe fallback to list if OEM omits detail page) | Saves 2–3 taps and removes scrolling on supported Android 15+ devices |
| **Call Screening Role (Per-Contact Vibrate/Silent)** | Contextual prompt only after tapping contact detail | 1-tap native `RoleManager` dialog in Stage 4 onboarding, Home My People card, Contact Detail, and Diagnostics (`0` `READ_CALL_LOG` permissions) | Direct 1-tap system dialog |
| **Contact Selection** | Manifest declared `READ_CONTACTS` without runtime flow | Primary picking uses zero-permission Android Phone Contact Picker (`ContactsContract.CommonDataKinds.Phone.CONTENT_URI`); `READ_CONTACTS` is kept strictly on demand for explicit *Sync from Contacts* avatar refresh | Zero contact prompts during onboarding & adding contacts |
| **Listener Disconnected Recovery** | Showed granted without clear reconnect recovery | Distinct `GRANTED` (Disconnected) PVG state with 1-tap `Reconnect service` (`requestRebind`) + conditional OEM background tip | Clear 1-tap recovery without blaming user |
| **Post-Onboarding Revocation** | Widgets/Home could render stale `Quiet` until next toggle | `resolveAuthoritativeSurfaceState()` downgrades Home, all 3 Widgets, and QS Tile to `Check` immediately + opens calm `PermissionRevokedSheet` preserving all config | Zero stale `Quiet` state |

---

## 2. Automated Verification Results (JVM + Robolectric API 36)

Executed via `gradle :app:testDebugUnitTest` against `compileSdk = 36`, `minSdk = 35`, `@Config(sdk = [36])`.

| Test Suite | Type | Tests | Passed | Failed | Coverage Highlights |
|---|---|---|---|---|---|
| `QuietiePermissionGateUnitTest` | Pure JVM | 3 | 3 | 0 | All 12 PVG states, Level A/B/C gating, OEM advisor (OPPO ColorOS, OnePlus, Pixel, Samsung, Xiaomi, generic), 6-stage onboarding traversal |
| `QuietiePermissionVerificationGateTest` | Robolectric (API 36) | 5 | 5 | 0 | Direct `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + fallback routing, all 12 PVG states, authoritative `Check` downgrade on revoked DND, `DndZenRuleAdapter` missing-permission safety, Widget `Check` rendering |
| `QuietiePocPlatformRobolectricTest` | Robolectric (API 36) | 6 | 6 | 0 | Room P1 activity log retention/clearing, DND adapter missing-access handling, capability probe honesty, 8 haptic specs, Widget state rendering, toggle debounce + `CHECK` transition |
| `QuietiePocRuleEngineTest` | Pure JVM | 10 | 10 | 0 | Rule precedence, conflict resolution, schedule overlap & overnight windows, restore safety compare-before-revert |
| `QuietieStageCEngineTest` | Pure JVM | 3 | 3 | 0 | 14-day trial & Pro entitlement engine, Free 3+3 cap (`Saved, paused`), Profile CRUD validator |
| `QuietieFixesUnitTest` | Pure JVM | 3 | 3 | 0 | Author PIN `509923` debug guard, cross-country phone number matching, sound synthesizer tone/ringtone resolution |
| `ExampleRobolectricTest` | Robolectric (API 36) | 1 | 1 | 0 | App name resource verification (`Quietie`) |
| `ExampleUnitTest` | Pure JVM | 1 | 1 | 0 | Baseline JVM arithmetic sanity check |
| **TOTAL** | | **32** | **32** | **0** | **100% PASS** |

---

## 3. 24 Real-Device Verification Scenarios (Manual Hardware Checklist)

> **Honest Disclosure**: This cloud build environment does not have physical Android 15/16 devices or ADB attached. All 24 hardware scenarios below are **IMPLEMENTED IN CODE** and **NOT YET TESTED ON PHYSICAL HARDWARE** unless explicitly verified on your target test devices (priority: **OPPO ColorOS**, **Google Pixel**, **Samsung One UI**, **Xiaomi HyperOS**).

| # | Scenario | Code Status | Physical Device Status | Manual Check Steps |
|---|---|---|---|---|
| 1 | Fresh install launches 6-stage onboarding in `Normal` | Implemented | **NOT VERIFIED** | Install APK cleanly; confirm Stage 1 Welcome opens and Quiet is NOT active. |
| 2 | Stage 2 DND grant auto-verifies on return (zero extra confirm tap) | Implemented | **NOT VERIFIED** | Tap Open Settings → grant Quietie → press Back → verify spinner + auto-advance to Stage 3. |
| 3 | Stage 2 DND denial triggers Calm Guided Recovery + OEM card | Implemented | **NOT VERIFIED** | Open Settings → return without granting → confirm *"One more step."* + OEM path card. |
| 4 | Pause onboarding mid-flow → Limited-Functionality Home | Implemented | **NOT VERIFIED** | Tap *Later* / *Pause setup* → confirm `Normal` Home with amber banner + `SetupPausedBanner`. |
| 5 | Process death / reboot mid-onboarding resumes exact stage | Implemented | **NOT VERIFIED** | Force-stop or reboot at Stage 3/4 → reopen Quietie → confirm persisted stage restores. |
| 6 | Stage 3 real launcher apps list works without Usage Access | Implemented | **NOT VERIFIED** | Verify installed apps appear with Usage Access skipped. |
| 7 | Stage 3 optional Usage Access opens & verifies on return | Implemented | **NOT VERIFIED** | Tap optional Usage Access → grant → return → confirm `Ready`. |
| 8 | Stage 4 zero-permission phone contact picker adds real number | Implemented | **NOT VERIFIED** | Pick a contact → verify name & phone number save without `READ_CONTACTS` dialog. |
| 9 | Stage 4 1-tap `ROLE_CALL_SCREENING` native dialog | Implemented | **NOT VERIFIED** | Tap Caller Control → confirm system role sheet → verify `Ready`. |
| 10 | Stage 5 Safe DND round-trip check confirms & restores `Normal` | Implemented | **NOT VERIFIED** | Run safe DND check → confirm Level A/B/C Passed and phone remains in `Normal`. |
| 11 | Stage 5 real local sound & vibration previews | Implemented | **NOT VERIFIED** | Tap Play on sound and vibration → confirm audible chime and tactile pulse. |
| 12 | Stage 6 1×1 Widget pin request (or EX-02 fallback) | Implemented | **NOT VERIFIED** | Tap Add widget → pin on launcher (or confirm EX-02 manual guide on unsupported launchers). |
| 13 | Tapping Quiet without DND blocks false `Quiet` & opens PVG sheet | Implemented | **NOT VERIFIED** | Revoke DND → tap Home Hero Switch → confirm `Check`/amber ring + `DndPermissionGateSheet`. |
| 14 | Single deduplicated Android 15+ `AutomaticZenRule` (no duplicates) | Implemented | **NOT VERIFIED** | Toggle Quiet 5× → open Android Modes/DND settings → confirm only 1 Quietie rule exists. |
| 15 | User disables Quietie rule in Android Settings → `RESTRICTED` | Implemented | **NOT VERIFIED** | Disable Quietie's rule in Android Settings → return → confirm Quietie does NOT silently re-enable it and offers *Review rule in Settings*. |
| 16 | External Android Mode / DND coexistence | Implemented | **NOT VERIFIED** | Enable manual Android DND → open Quietie → confirm calm coexistence note & Quietie does not disable external DND. |
| 17 | Post-onboarding DND revocation triggers `PermissionRevokedSheet` | Implemented | **NOT VERIFIED** | Revoke DND in Android Settings → return to Quietie → confirm calm revocation sheet & preserved apps/people/schedules. |
| 18 | Widgets & QS Tile downgrade immediately to `Check` on revocation | Implemented | **NOT VERIFIED** | Revoke DND while Quiet was active → inspect 1×1/2×1/4×2 widgets & QS tile → confirm `Check` state. |
| 19 | Notification Listener opens direct detail page (or falls back) | Implemented | **NOT VERIFIED** | Open Notification Access → confirm direct Quietie toggle page opens (or clean list fallback). |
| 20 | Notification Listener granted-but-disconnected shows `Reconnect` | Implemented | **NOT VERIFIED** | Simulate/observe unbound listener → confirm `GRANTED` (not `READY`), `Reconnect service` CTA, and conditional OEM tip. |
| 21 | On-demand `POST_NOTIFICATIONS` requested ONLY for Listener self-test | Implemented | **NOT VERIFIED** | Verify zero notification prompt during onboarding; tap *Test listener event* → prompt appears → silent test passes & clears. |
| 22 | OPPO ColorOS 15+ DND & Notification Access verification | Implemented | **NOT VERIFIED** | Test scenarios 2, 3, 14, 15, 19, 20 on physical OPPO ColorOS 15+ device. |
| 23 | Google Pixel Android 15/16 Modes UI verification | Implemented | **NOT VERIFIED** | Test scenarios 2, 14, 15, 16 on physical Pixel running Android 15/16. |
| 24 | Samsung One UI & Xiaomi HyperOS special-access verification | Implemented | **NOT VERIFIED** | Test scenarios 2, 3, 19, 20 on Samsung One UI and Xiaomi HyperOS hardware. |
