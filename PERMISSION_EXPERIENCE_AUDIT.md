# QUIETIE — Permission Experience Audit (Phase 1)

**Document**: `PERMISSION_EXPERIENCE_AUDIT.md`  
**Specification Reference**: QUIETIE — Permission Experience Optimisation (Supplementary Development Specification V1.2, 7 December 2026)  
**Product**: Quietie (*"Quiet on your terms."*, `quietie.com`)  
**Package / App ID**: `applicationId = "com.aistudio.quietie.vnkxpw"`, `namespace = "com.example"`  
**Audit Date**: 7 December 2026  
**Implementation Status**: Historical Phase 1 Audit Snapshot (Superseded). The findings below reflect the pre-V1.2 baseline (`minSdk = 24`); **`minSdk = 35` (Android 15+)** is now enforced in `app/build.gradle.kts` (`compileSdk = 36`, `targetSdk = 36`). See `ANDROID_15_PLUS_COMPATIBILITY.md` and `PERMISSION_TEST_REPORT.md` for the current state.

---

## 1. Current Repository & Architecture Snapshot

Quietie is a native Kotlin + Jetpack Compose + Material 3 local-first Android application with zero cloud backend, zero login, zero AI, and zero third-party trackers.

### Key Existing Files Audited
| Area | File Path | Current Role |
|---|---|---|
| Build / SDK Config | `app/build.gradle.kts` | `minSdk = 24`, `compileSdk = 36`, `targetSdk = 36` |
| Manifest & Services | `app/src/main/AndroidManifest.xml` | Declares permissions, `<queries>`, `NotificationListenerService`, `CallScreeningService`, `TileService`, 3 Widgets, Boot/Schedule receiver |
| DND Controller | `app/src/main/java/com/example/poc/platform/DndZenRuleAdapter.kt` | `AutomaticZenRule` creation/update + legacy global `setInterruptionFilter` |
| Notification Listener | `app/src/main/java/com/example/poc/platform/QuietieNotificationListenerService.kt` | Listener binding state + general `ACTION_NOTIFICATION_LISTENER_SETTINGS` |
| Call Screening | `app/src/main/java/com/example/poc/platform/QuietieCallScreeningService.kt` | `ROLE_CALL_SCREENING` handler for per-contact Ring / Vibrate / Silent calls |
| Contacts / Apps / Usage | `app/src/main/java/com/example/poc/platform/InstalledAppsAndContactsAdapter.kt` | Zero-permission `ACTION_PICK` phone contact picker, launcher app query, Usage Access check, Call Screening role intent |
| Capability Probe | `app/src/main/java/com/example/poc/platform/PocCapabilityProbe.kt` | Live OS probe snapshot (`DeviceEnvironmentSnapshot`) and capability matrix |
| Central Coordinator | `app/src/main/java/com/example/poc/platform/QuietiePocCoordinator.kt` | Mode toggling, profile activation, Quick Quiet, schedule reconciliation, external DND sync, restore plan |
| State Persistence | `app/src/main/java/com/example/poc/data/QuietieStateStore.kt` | DataStore (`QuietieLiveState`, `QuietieUserPreferences`) |
| ViewModel | `app/src/main/java/com/example/poc/ui/QuietieViewModel.kt` | Bridges Room + DataStore + platform probes + lifecycle resume |
| App Shell | `app/src/main/java/com/example/MainActivity.kt` | `ON_RESUME` re-probe, foreground DND `BroadcastReceiver`, bottom sheets, navigation |
| Onboarding UI | `app/src/main/java/com/example/stagea/QuietieOnboardingViews.kt` | 8-step `OnboardingPreviewView` (currently only accessible via Settings preview, not triggered on first launch) |
| Permission Sheets | `app/src/main/java/com/example/stagea/QuietieSystemSheets.kt` | `QuickDndAccessSheet`, `NotificationAccessSheet`, `UsageAccessSheet`, `WidgetManualFallbackSheet` |
| Diagnostics UI | `app/src/main/java/com/example/stagea/QuietieEditorViews.kt` | `HealthCheckView` (DG-01) |
| Widgets & QS Tile | `QuietieMiniWidgetProvider.kt`, `QuietieClassicWidgetProvider.kt`, `QuietieProfilesWidgetProvider.kt`, `QuietieQuickSettingsTileService.kt` | Home-screen widgets & Quick Settings tile synced to `QuietieStateStore` |

---

## 2. Existing Permission Inventory

### 2.1 Manifest Permissions (`app/src/main/AndroidManifest.xml`)
| Permission / Capability | Protection Type | Currently Requested at Runtime? | Actually Used in Code? | Audit Finding |
|---|---|---|---|---|
| `android.permission.ACCESS_NOTIFICATION_POLICY` | Special Access (Settings) | Yes (via `ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`) | Yes (`DndZenRuleAdapter`) | **KEEP (Tier 1 Mandatory Core)** — Core DND access. Needs API 35 `AutomaticZenRule` lifecycle hardening & PVG verification. |
| `android.permission.VIBRATE` | Normal (install-time) | No (auto-granted) | Yes (`AudioHapticPocAdapter`, `QuietieCallScreeningService`) | **KEEP (Normal)** — Zero user friction; required for haptics & vibrate-only call pulses. |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Normal (install-time) | No (auto-granted) | Yes (`QuietieBootAndScheduleReceiver`) | **KEEP (Normal)** — Required for reboot schedule/override and permission-state reconciliation. |
| `android.permission.POST_NOTIFICATIONS` | Dangerous (Runtime, API 33+) | **No** (never requested) | **No** (no app notifications posted) | **AUDIT CONFLICT** — Declared in manifest without runtime request or active notification posting. Either remove if unused, or reclassify as **Tier 2 Feature-Dependent** solely if Quietie posts a user-initiated Level C Listener Verification Test notification. |
| `android.permission.READ_CONTACTS` | Dangerous (Runtime) | **No** (never requested) | Only conditionally checked inside `InstalledAppsAndContactsAdapter.readContactCustomRingtone()` | **AUDIT CONFLICT** — Contact addition already uses zero-permission `Intent(ACTION_PICK, CommonDataKinds.Phone.CONTENT_URI)`. Keeping `READ_CONTACTS` unused triggers unnecessary Play Store scrutiny; remove unless an explicit user-triggered custom-ringtone inspection feature requires it on demand. |
| `android.permission.WRITE_CONTACTS` | Dangerous (Runtime) | Not declared in Manifest | Referenced in `InstalledAppsAndContactsAdapter.revertContactCustomRingtone()` | **DEAD CODE** — Cannot succeed because it is not declared. Keep undeclared (zero broad contacts write permission) and guard cleanly. |

### 2.2 Special Accesses, System Roles & Service Bindings
| Capability | Android Mechanism | Current Implementation | Audit Finding |
|---|---|---|---|
| **Notification Listener Access** | `BIND_NOTIFICATION_LISTENER_SERVICE` (`QuietieNotificationListenerService`) | Opened via general `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`; checked via `Settings.Secure.getString("enabled_notification_listeners")` | **SUBOPTIMAL & OUTDATED** — Should use `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + `EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (direct app page!) and `NotificationManager.isNotificationListenerAccessGranted(ComponentName)`. |
| **Call Screening Role** | `RoleManager.ROLE_CALL_SCREENING` (`QuietieCallScreeningService`) | Opened via `roleManager.createRequestRoleIntent(ROLE_CALL_SCREENING)` (native system role dialog!) | **GOOD (Tier 2)** — Shortest possible native dialog (1 tap). Play-compliant (zero `READ_CALL_LOG`). Needs integration into PVG state model & People feature readiness. |
| **Usage Access** | `AppOpsManager.OPSTR_GET_USAGE_STATS` (`PACKAGE_USAGE_STATS` not in manifest!) | Checked via `AppOpsManager.checkOpNoThrow()`; opens `Settings.ACTION_USAGE_ACCESS_SETTINGS` | **BUG / INCONSISTENCY** — `android.permission.PACKAGE_USAGE_STATS` is **missing** from `AndroidManifest.xml`, so Quietie may not even appear in Android's Usage Access settings list on Android 15+ if the user taps "Better suggestions"! Must either declare `PACKAGE_USAGE_STATS` (protected, optional Tier 3) with `tools:ignore="ProtectedPermissions"` OR omit the Usage Access prompt if Play policy review prefers launcher-only recommendations. |
| **Launcher App Discovery** | `<queries>` with `ACTION_MAIN` + `CATEGORY_LAUNCHER` | `PackageManager.queryIntentActivities()` | **GOOD (Zero-Permission)** — Fully Google Play compliant; avoids `QUERY_ALL_PACKAGES`. |
| **SAF Audio Import** | `ActivityResultContracts.OpenDocument("audio/*")` | Zero storage permissions | **GOOD (Zero-Permission)** — Fully Play compliant. |
| **Quick Settings Tile** | `BIND_QUICK_SETTINGS_TILE` (`QuietieQuickSettingsTileService`) | Native TileService | **GOOD** — Needs PVG readiness check before toggling Quiet. |
| **App Widgets (1×1, 2×1, 4×2)** | `AppWidgetProvider` + `requestPinAppWidget()` | Native pinning with `EX-02` manual fallback | **GOOD** — Needs PVG verification check on `onUpdate()` and `onReceive()` so revoked DND immediately displays `Check`. |

---

## 3. Permission Dependency Matrix (V1.2 Tier Classification)

| Tier | Permission / Access | Dependent Quietie Feature(s) | Shortest Android 15+ Path | Verification Layers Required | Play Policy Notes |
|---|---|---|---|---|---|
| **Tier 1 — Mandatory Core** | **Do Not Disturb Access** (`ACCESS_NOTIFICATION_POLICY`) | Normal ↔ Quiet switching, Quick Quiet, Profiles, Schedules, 1×1/2×1/4×2 Widgets, Quick Settings Tile | 1. Evaluate `Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS` (and OEM-safe package-specific deep link only if resolved via documented API)<br>2. Fallback: `ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS` | **Level A**: `nm.isNotificationPolicyAccessGranted()`<br>**Level B**: Owned `AutomaticZenRule` exists, valid, not user-disabled, no duplicate implicit rule<br>**Level C**: Safe activate/deactivate probe confirming `getAutomaticZenRuleState(id)` transitions | Standard special access; never bypasses Android 15 global DND restriction. |
| **Tier 2 — Feature-Dependent** | **Notification Listener Access** (`BIND_NOTIFICATION_LISTENER_SERVICE`) | Per-app notification recognition, quiet-mode alert observation & conflict handling | 1. **`Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS`** + `EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (direct Quietie toggle!)<br>2. Fallback: `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS` | **Level A**: `nm.isNotificationListenerAccessGranted(component)`<br>**Level B**: `onListenerConnected()` active (distinct from Granted!)<br>**Level C**: Optional user-initiated test event / honest disclosure of sound limitations | Prominent disclosure required (local-only, no message text stored/uploaded). |
| **Tier 2 — Feature-Dependent** | **Call Screening Role** (`ROLE_CALL_SCREENING`) | Per-contact **Vibrate-only** and **Silent** incoming call rules while in Quiet mode | Native **`RoleManager.createRequestRoleIntent(ROLE_CALL_SCREENING)`** (in-app system dialog) | **Level A**: `roleManager.isRoleHeld(ROLE_CALL_SCREENING)`<br>**Level B**: `QuietieCallScreeningService` enabled + contact phone number saved<br>**Level C**: Honest user-assisted real cellular call test | Zero `READ_CALL_LOG` needed; fully Play-compliant. |
| **Tier 2 — Feature-Dependent (Conditional)** | **Post Notifications** (`POST_NOTIFICATIONS`) | Only if Quietie posts a self-test notification for Level C listener verification or optional active status | Native runtime permission dialog (`ActivityResultContracts.RequestPermission`) | **Level A**: `ContextCompat.checkSelfPermission == GRANTED` | Remove from Manifest if Quietie does not post its own notifications, or request strictly on demand during Level C test. |
| **Tier 3 — Optional** | **Usage Access** (`PACKAGE_USAGE_STATS`) | Enhanced "recently used" ranking in My Apps picker (optional; launcher list works without it) | `Settings.ACTION_USAGE_ACCESS_SETTINGS` (with `package:` URI where resolved, fallback to list) | **Level A**: `AppOpsManager.unsafeCheckOpNoThrow(OPSTR_GET_USAGE_STATS, ...)` | Never blocks onboarding; graceful fallback to installed launcher apps. |
| **Tier 3 — Optional** | **OEM Background / Auto-launch Guidance** | Preventing aggressive OEM killing of `NotificationListenerService` on ColorOS / HyperOS | Manufacturer-specific guidance card only when listener disconnects repeatedly | **Level B**: Service stability observation | Never force global battery-optimisation exemption (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` not declared). |
| **Zero-Permission** | **Contact Selection / Audio Import / App List** | Adding VIP contacts (`ACTION_PICK` Phone), Pro SAF audio import (`OpenDocument`), App catalog (`<queries>` Launcher) | Native Android pickers / queries | N/A — Zero permission prompts | Best-in-class Play compliance. |

---

## 4. Current Authorisation Paths vs Shortest Android 15+ Paths & Unnecessary Interactions

| Flow | Current Implementation Path | Current User Taps | Unnecessary Interactions / Friction Identified | Proposed V1.2 Shortest Android 15+ Path | Target Taps |
|---|---|---|---|---|---|
| **First-Time Core Setup (DND)** | App skips onboarding (`onboardingCompleted = true` default!), drops into Home, allows fake "Quiet preview" toggle, shows amber pill → Bottom Sheet → General DND Settings list → User scrolls to find Quietie → Toggle → Return (no verification UI or functional check) | **6–8+ taps** + scrolling + confusion over fake Quiet | 1. Onboarding hidden in Settings instead of guiding first launch.<br>2. Tapping Quiet without DND enters false "Quiet preview" instead of PVG.<br>3. No guided return verification or functional rule confirmation.<br>4. No recovery screen if user taps Back without toggling. | Stage 1 Welcome → Stage 2 DND Explanation → Shortest DND Settings Intent → Toggle Quietie → Back → **Auto-Verify (Level A→B→C)** → **Auto-Advance** | **4 taps** (zero manual "I granted it" button) |
| **Notification Listener Access** | Settings/Health Check → Rationale Sheet → `ACTION_NOTIFICATION_LISTENER_SETTINGS` (full app list) → Scroll to find Quietie → Tap Quietie → Toggle → Confirm Android dialog → Return (sheet already dismissed on button tap!) | **6–7 taps** + scrolling + manual re-check | 1. Uses generic list Intent instead of `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` (wastes scroll + app tap).<br>2. Sheet calls `onDismiss()` immediately before Settings opens, losing guided context on return.<br>3. Uses legacy `Settings.Secure` string parsing instead of `isNotificationListenerAccessGranted()`.<br>4. Does not distinguish Granted vs Disconnected. | Contextual trigger (only when per-app notification recognition is used) → Privacy Rationale → **`ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS`** (opens Quietie directly!) → Toggle + Confirm → Return → **Auto-Verify (Granted + Connected)** | **3–4 taps** (eliminates searching list) |
| **Call Screening (Vibrate/Silent Calls)** | Contact Detail / Home chip → Native `RoleManager` dialog → Select Quietie → Set as default | **2 taps** | Good shortest path, but not tracked in PVG state machine, no guided recovery if declined, and not surfaced in Stage 4 ("My People") when user sets Vibrate/Silent. | Contextual native `RoleManager` dialog when user selects Vibrate/Silent on a contact → Auto-verify `isRoleHeld()` | **2 taps** (unchanged optimal native dialog) |
| **Usage Access (Optional)** | Add Apps Sheet → Rationale Sheet → `ACTION_USAGE_ACCESS_SETTINGS` (Quietie missing from list because `PACKAGE_USAGE_STATS` isn't declared!) | **Broken / Dead-end** | Declaring/launching Settings without `PACKAGE_USAGE_STATS` means the user cannot find Quietie in Usage Access settings. | Either add `PACKAGE_USAGE_STATS` with `package:` deep-link attempt + fallback OR remove dead-end affordance (recommended: declare `PACKAGE_USAGE_STATS` as strictly optional Tier 3 with honest fallback). | **3 taps** (optional; 0 taps if skipped) |
| **Manual "Refresh" in Diagnostics** | `HealthCheckView` requires tapping "Device capabilities & diagnostics" or re-opening screen | **1–2 extra taps** | Health Check only shows binary "Allowed ✓ / Allow ›" without distinguishing Level A (Permission), Level B (Rule/Service), and Level C (Functional Check). | Automatic live PVG StateFlow updates on resume, broadcast, and listener callback. | **0 extra taps** |

---

## 5. Identified Conflicts, Bugs & Gaps Against Specification V1.2

### Critical Conflicts (P0)
1. **`minSdk = 24` Conflicts with V1.2 Section 3 (`minSdk = 35`)**  
   - **Where**: `app/build.gradle.kts` line 25 (`minSdk = 24`).  
   - **Impact**: Legacy `Build.VERSION.SDK_INT` branches across `DndZenRuleAdapter`, `QuietieNotificationListenerService`, `QuietieCallScreeningService`, `QuietieQuickSettingsTileService`, and `QuietieMiniWidgetProvider` target Android 7–14 instead of focusing cleanly on Android 15+ (API 35+).  
   - **Required Change**: Raise `minSdk = 35` while maintaining stable `compileSdk = 36` / `targetSdk = 36`.

2. **False Operational Quiet Mode Without DND Permission (`QuietieViewModel.kt:492-526`)**  
   - **Where**: `QuietieViewModel.toggleMainSwitch()` lines 492–526.  
   - **Current Behavior**: When `!dndGranted`, tapping the hero switch still writes `EffectiveModeState.QUIET` ("Quiet preview") into `QuietieStateStore` and updates Widgets/Tile to `QUIET`!  
   - **V1.2 Violation**: Directly violates Sections 1, 4, 7, 12, and 15 (*"Quietie must not claim that Quiet mode is operational unless this permission and the corresponding DND implementation have been verified"*).  
   - **Required Change**: Never transition to `QUIET` without verified Level A + Level B (+ Level C) DND readiness. Route directly into the PVG DND flow or present `Setup required` / `Check` / `Limited` state honestly.

3. **Global `setInterruptionFilter()` Call Violates Android 15+ DND Architecture (`DndZenRuleAdapter.kt:140-152`)**  
   - **Where**: `DndZenRuleAdapter.disableSystemDndToNormal()` line 146 calls `nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)`.  
   - **Android 15+ Impact (Confirmed via Official Android 15 Docs)**: On apps targeting API 35+, calling `setInterruptionFilter()` **cannot turn off system DND or another app's rule** — instead, Android creates/toggles a **hidden implicit `AutomaticZenRule`**, causing **duplicate explicit + implicit DND rules** in Android Modes/DND settings!  
   - **V1.2 Violation**: Directly violates Section 6 (*"Do not implement Quietie as an unrestricted global DND controller... Avoid accidentally creating duplicate explicit and implicit DND rules... Quietie must not disable another application's DND rule"*).  
   - **Required Change**: Remove `setInterruptionFilter()` completely. Manage **only** Quietie's single owned explicit `AutomaticZenRule` using `addAutomaticZenRule()`, `updateAutomaticZenRule()`, `getAutomaticZenRule()`, `getAutomaticZenRuleState()`, `setAutomaticZenRuleState()`, and `removeAutomaticZenRule()`. Detect external active DND modes separately and inform the user honestly when another Android mode/rule keeps DND active while Quietie's own rule is off.

4. **Missing API 35 `AutomaticZenRule` Conflict, Snooze & User-Disabled Rule Protection (`DndZenRuleAdapter.kt`)**  
   - **Where**: `DndZenRuleAdapter.enableQuietRule()` and `syncWithSystemDndState()`.  
   - **Gap**: Does not inspect `nm.automaticZenRules` to deduplicate stray Quietie rules, does not call `nm.getAutomaticZenRuleState(ruleId)` (API 35) to verify actual rule state, and does not detect when the user explicitly disabled Quietie's rule in Android Settings (`existing.isEnabled == false`) — risking silently re-enabling a rule the user disabled.  
   - **Required Change**: Audit `nm.automaticZenRules`, track user-disabled state (`RESTRICTED` / `FUNCTIONAL_FAILURE`), never reactivate a user-disabled rule without explicit user intent, and surface external DND conflict status cleanly.

5. **Outdated Notification Listener Intent & Verification (`QuietieNotificationListenerService.kt:132-145`)**  
   - **Where**: `QuietieNotificationListenerService.isEnabledInSettings()` and `openListenerSettingsIntent()`.  
   - **Current Behavior**: Uses `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS` (general list) and parses `Settings.Secure.getString("enabled_notification_listeners")`.  
   - **V1.2 Violation**: Violates Section 10.  
   - **Required Change**: Use `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` with `Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (`ComponentName.flattenToString()`), falling back to `ACTION_NOTIFICATION_LISTENER_SETTINGS` if unresolved. Verify access with `NotificationManager.isNotificationListenerAccessGranted(componentName)`. Track `GRANTED` vs `READY` (connected) separately, and add rate-limited `requestRebind(componentName)` recovery when granted but disconnected.

### High-Priority Architectural & UX Gaps (P1)
6. **No Centralised 12-State Permission Verification Gate (PVG)**  
   - Currently `DeviceEnvironmentSnapshot` only exposes booleans (`dndGranted`, `listenerEnabledInSettings`, `listenerConnected`, `usageAccessGranted`, `callScreeningRoleHeld`).  
   - Missing all 12 PVG states (`NOT_REQUIRED`, `NOT_GRANTED`, `REQUESTING`, `VERIFYING`, `GRANTED`, `FUNCTION_CHECK_REQUIRED`, `READY`, `DENIED`, `REVOKED`, `RESTRICTED`, `UNAVAILABLE`, `FUNCTIONAL_FAILURE`) and layered Level A / B / C verification.

7. **Onboarding Defaults to Completed (`QuietieStateStore.kt:35, 96`)**  
   - `onboardingCompleted: Boolean = true` means fresh installs bypass onboarding entirely and never run the guided 6-stage V1.2 setup!  
   - Also lacks persisted `OnboardingStateMachine` (current stage, paused flag, retry count) to survive process death, exit/resume, and device reboot.

8. **No Guided Failure Recovery or Manufacturer-Specific Assistance (Section 9 & 14)**  
   - When a user returns from Android Settings without toggling DND, `onAppResumed()` simply returns silently (`if (!dndGranted) return@launch`) — leaving the user confused with no calm recovery guidance or OPPO ColorOS / Samsung One UI / Xiaomi HyperOS / Pixel steps.

9. **Unsafe Settings Intent Launching (Section 5)**  
   - `MainActivity.kt` launches `startActivity(intent)` inside bare `runCatching {}` without checking `resolveActivity(packageManager)`, without fallback chaining, and without logging/handling `UNAVAILABLE` OEM destinations.

10. **Widget & Quick Settings Tile Stale Permission State (Section 15 & 16)**  
    - `QuietieMiniWidgetProvider.onUpdate()` and `QuietieQuickSettingsTileService.onStartListening()` read cached `QuietieStateStore` without checking live `isPolicyAccessGranted()`. If the user revokes DND in Android Settings, the Widget/Tile can still display `Quiet` until tapped!  
    - `QuietieBootAndScheduleReceiver` does not reconcile revoked permissions or re-verify owned ZenRule state after reboot.

11. **Unused / Misaligned Manifest Permissions**  
    - `POST_NOTIFICATIONS` and `READ_CONTACTS` are declared in `AndroidManifest.xml` without runtime request flows.  
    - `PACKAGE_USAGE_STATS` is queried in `InstalledAppsAndContactsAdapter` (`openUsageAccessSettingsIntent()`) but omitted from `AndroidManifest.xml`, breaking the optional Usage Access flow.

12. **Guided Functional Verification (Level C) Missing Real DND Round-Trip Check**  
    - `HealthCheckView` only tests local synthesized sound & vibration; it does not offer a disclosed, reversible **Safe DND Rule Check** (activate Quietie rule → verify `getAutomaticZenRuleState() == STATE_TRUE` → restore previous state).

---

## 6. Android 15+ (`minSdk = 35`) Compatibility Findings & Technical Limitations

### 6.1 Verified Android 15 (API 35) Platform Facts (Official Android Docs)
| Platform Area | Verified Android 15+ Behaviour | Implication for Quietie |
|---|---|---|
| **Global DND Restrictions** | Apps targeting API 35+ cannot modify global DND state or disable other apps' rules via `setInterruptionFilter()` / `setNotificationPolicy()`. Calling them creates an **implicit `AutomaticZenRule`**. | Quietie **must exclusively use explicit `AutomaticZenRule` APIs** (`addAutomaticZenRule`, `updateAutomaticZenRule`, `getAutomaticZenRule`, `getAutomaticZenRuleState`, `setAutomaticZenRuleState`, `removeAutomaticZenRule`) and never call `setInterruptionFilter()`. |
| **Modes & `AutomaticZenRule` Metadata** | Android 15 introduces `AutomaticZenRule.Builder` enhancements (`setType(TYPE_OTHER)`, `setTriggerDescription()`, `setIconResId()`, `setManualInvocationAllowed()`, `setAllowManualInvocation()`). | Quietie can present a clean, recognizable **"Quietie"** mode inside Android 15+ Modes/DND settings and verify state via `getAutomaticZenRuleState(id)`. |
| **Most-Restrictive-Policy-Wins Merging** | Android merges all active `AutomaticZenRule` instances using most-restrictive-wins semantics. | If another system Mode (e.g., Bedtime or Driving) is active, turning Quietie to Normal will deactivate Quietie's rule cleanly, while Android's other Mode remains active. Quietie must explain this honestly rather than pretending DND is off. |
| **Direct Notification Listener Detail Intent** | `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + `EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (API 30+, guaranteed available on `minSdk = 35`) opens Quietie's own toggle screen directly. | Eliminates scrolling through all installed apps; `ACTION_NOTIFICATION_LISTENER_SETTINGS` remains as safe OEM fallback. |
| **DND Access Detail Settings** | Standard public SDK action is `Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`. (`ACTION_NOTIFICATION_POLICY_ACCESS_DETAIL_SETTINGS` is a hidden/system action on AOSP and cannot be relied upon universally.) | Check `ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS` first; evaluate `Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS` only for inspecting/re-enabling an already-created Quietie rule when user-disabled. |
| **Call Screening Role (`ROLE_CALL_SCREENING`)** | Available API 29+, fully supported on API 35+. Provides incoming call handle + `setSilenceCall(true)` without `READ_CALL_LOG`. | Retains our Play-compliant per-contact Vibrate / Silent / Ring call engine. |

### 6.2 Honest Technical Limitations (Must Never Be Hidden or Faked)
1. **Notification Listener Double-Sound Limitation**: `NotificationListenerService` observes notifications *after* Android posts them. It cannot guarantee intercepting a third-party app's original notification sound before playback begins. Per-app notification silencing/sound customization on Android 15+ must rely on Quietie's `AutomaticZenRule` (`ZenPolicy`) and native Android app notification channel deep-links (`ACTION_APP_NOTIFICATION_SETTINGS`), with honest disclosure.
2. **Third-Party Messaging Sender Filtering**: Android does not expose a guaranteed, cross-app sender ID for all messaging apps (WhatsApp, WeChat, Telegram) across OEM notification styles, nor can it reliably silence one sender while ringing another before the OS plays the channel tone.
3. **Per-Contact Custom Vibration / Call Delivery**: `CallScreeningService` can silence a call (`setSilenceCall(true)`) and Quietie can pulse local vibration while `AudioManager.MODE_RINGTONE` is active, but real cellular call delivery and OEM telecom audio focus behavior vary across Pixel, OPPO ColorOS, Samsung One UI, and Xiaomi HyperOS and **require real-device testing** (no physical emulator/SIM is available in the cloud build container).
4. **OEM Settings Path Fragmentation**: Even on Android 15+, OPPO ColorOS, Samsung One UI, and Xiaomi HyperOS customize menu labels and background process policies. Quietie must resolve Intents safely and show device-matched visual steps rather than assuming undocumented OEM component names.
5. **Cloud Environment Testing Boundary**: Automated Robolectric unit tests can verify PVG state transitions, intent routing fallbacks, and DND adapter logic on JVM, but all **24 Real-Device Test Matrix scenarios** (Section 20) on Pixel, OPPO ColorOS, Samsung One UI, and Xiaomi HyperOS will be explicitly marked **NOT VERIFIED (Manual Real-Device Test Required)** until executed on physical hardware.

---

## 7. Preserved Features & Minimal Compatible Change Boundary

To strictly honor Section 2 (*"Preserve all previously approved functionality, branding, themes and commercial requirements. Do not rebuild the entire application unnecessarily."*):

- **Preserved**: Minimalist Q logo, Zen / Zen Dark / Soft UI / Midnight themes, Warm Porcelain aesthetic, Glowing Amber Home ring & Option A notice style, Free (3+3 cap + *Saved, paused*) vs 14-day Trial vs Pro Lifetime commercial logic, Author Unique Code `509923` debug testing panel, `CallScreeningService` Vibrate/Silent/Ring call handling, audible synthesized ringtone/tone picker + SAF import, 1×1 / 2×1 / 4×2 Widgets & Quick Settings Tile, Room v2 & DataStore persistence, zero-cloud local-first privacy.
- **Targeted Additions (Pending Phase 2 Approval)**:
  1. `minSdk = 35` update + cleanup of pre-API-35 dead branches.
  2. Clean Manifest permission alignment (audit/remove unused `READ_CONTACTS`; clarify `POST_NOTIFICATIONS` & `PACKAGE_USAGE_STATS`).
  3. Centralised PVG architecture (`PermissionStateRepository`, `PermissionVerificationGate`, `PermissionIntentRouter`, `DeviceCompatibilityAdvisor`, `FunctionalVerificationEngine`, `OnboardingStateMachine`, `WidgetStateSynchroniser`) integrated cleanly into existing `QuietiePocCoordinator` & `QuietieViewModel`.
  4. Strict Android 15+ explicit `AutomaticZenRule` lifecycle in `DndZenRuleAdapter` (zero `setInterruptionFilter()`).
  5. Direct `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + `isNotificationListenerAccessGranted()` + guarded `requestRebind()` in `QuietieNotificationListenerService`.
  6. Updated 6-stage First-Time Onboarding, Guided Failure Recovery (with OPPO ColorOS / Pixel / Samsung / Xiaomi tips), Revocation Handling, and Layered Level A/B/C Diagnostics UI.
