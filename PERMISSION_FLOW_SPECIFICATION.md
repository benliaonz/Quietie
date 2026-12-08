# Quietie — Permission Flow Specification (V1.2)

**Product**: Quietie (*"Quiet on your terms."*)  
**Target Platform**: Android 15+ (`minSdk = 35`, `compileSdk = 36`, `targetSdk = 36`)  
**Scope**: First-Time 6-Stage Onboarding, Contextual Tier 2/3 Grants, Automatic Return Verification, and Calm Guided Recovery.

---

## 1. Core Architectural Guarantees
1. **No False Operational Quiet Mode**: Quietie never reports `Quiet` as active on Home, Widgets, or the Quick Settings Tile unless Android `NotificationManager.isNotificationPolicyAccessGranted` is `true` **and** Quietie's owned `AutomaticZenRule` is verified enabled & active.
2. **Normal Initial Operating State**: Completing or pausing onboarding always lands on Home in `Normal`. Quietie never turns on Quiet automatically during setup.
3. **Zero Redundant Confirmation Taps**: Every external Android Settings journey transitions `REQUESTING → VERIFYING` automatically in `Lifecycle.Event.ON_RESUME`, probing authoritative OS state immediately without an *"I have granted permission"* button.
4. **Pause & Resume Across Process Death**: `OnboardingStage` (`WELCOME`, `ENABLE_CORE_DND`, `MY_APPS`, `MY_PEOPLE`, `VERIFY_AND_FINISH`, `ADD_QUIET_BUTTON`, `COMPLETED`) and `onboardingPaused` are persisted in DataStore (`QuietieStateStore`).

---

## 2. 6-Stage First-Time Onboarding Flow

| Stage | Screen | Purpose & Actions | Permission Requests | Skip / Pause Behavior |
|---|---|---|---|---|
| **Stage 1** | `Welcome` | Minimalist Q logo, core value proposition, privacy summary (100% local, 1 core permission, starts in Normal). | None | *Explore app first* pauses onboarding to Limited-Functionality Home. |
| **Stage 2** | `Enable Core DND` | Explains Quietie's Android 15+ `AutomaticZenRule`, shows 3-step settings preview + collapsible OEM guide, launches `ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`. Auto-skips if already `READY`; auto-advances to Stage 3 upon verified return. | **Tier 1 Mandatory**: `ACCESS_NOTIFICATION_POLICY` | *Pause setup* enters Limited Home with `SetupPausedBanner`; *Configure rules first* lets user configure Apps/People while keeping Quiet blocked. |
| **Stage 3** | `My Apps` | Lists real installed launcher apps (`ACTION_MAIN + CATEGORY_LAUNCHER`, no `QUERY_ALL_PACKAGES`) plus search sheet. Displays optional skippable Usage Access card. | **Tier 3 Optional**: `PACKAGE_USAGE_STATS` (only if tapped) | Always skippable; never blocks progression. |
| **Stage 4** | `My People` | Adds people via zero-permission Android Phone Contact Picker (`ContactsContract.CommonDataKinds.Phone.CONTENT_URI`). Offers contextual 1-tap `ROLE_CALL_SCREENING` card for per-contact Vibrate/Silent rules. | **Tier 2 Optional**: `ROLE_CALL_SCREENING` (native 1-tap dialog) | Always skippable; zero `READ_CONTACTS` or `READ_CALL_LOG`. |
| **Stage 5** | `Verify & Finish` | Displays live layered Level A / B / C DND readiness, safe DND round-trip check button, optional Notification Access card, real local sound & vibration tests, and honest user-assisted Priority Call guidance. | **Tier 2 Optional**: Notification Listener (only if tapped) | Sound/vibration tests optional; call test honestly marked *user-assisted*. |
| **Stage 6** | `Add Your Quiet Button` | Previews 1×1 Quiet button, triggers real `AppWidgetManager.requestPinAppWidget()` (with EX-02 manual fallback), mentions Quick Settings Tile, confirms starting in `Normal`, offers optional 14-day Pro Trial (no card). | None | Primary CTA finishes directly to Home in `Normal`. |

---

## 3. Contextual Permission Entry Points (Post-Onboarding)

1. **Tapping Quiet Switch / Quick Quiet / Profile without DND**:
   - Blocks false `Quiet` activation, records `PendingDndAction`, opens `DndPermissionGateSheet` (Warm Porcelain bottom sheet).
   - Returning from Android Settings runs Level A → Level B → Level C automatically; if verified, completes the user's pending Quiet action seamlessly.
2. **Revocation After Onboarding (`REVOKED`)**:
   - Detected on `ON_RESUME`, live `ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED` broadcast, Widget `onUpdate`, and QS Tile `onStartListening`.
   - Quietie immediately downgrades Home/Widgets/Tile to `CHECK` / `Normal` (never stale `Quiet`), preserves all apps/people/schedules, and displays `PermissionRevokedSheet`.
3. **User-Disabled Android DND Rule (`RESTRICTED`)**:
   - Detected via `AutomaticZenRule.isEnabled == false` in `DndZenRuleAdapter.inspectOwnedRuleState()`.
   - Quietie **never** silently re-enables a user-disabled rule; instead it displays a calm notice with a direct *Review rule in Settings* action (`Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS` + `EXTRA_AUTOMATIC_ZEN_RULE_ID`).
4. **Notification Listener (`PER-01` & Disconnected Recovery)**:
   - Opens direct `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` + `EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME` (fallback `ACTION_NOTIFICATION_LISTENER_SETTINGS`).
   - If granted (`isNotificationListenerAccessGranted == true`) but disconnected (`isConnected == false`), displays distinct *Service paused by Android* recovery with *Reconnect service* (`requestRebind`) and conditional OEM background stability guidance.
5. **On-Demand `POST_NOTIFICATIONS`**:
   - Never requested during onboarding or normal use; requested strictly on demand if the user explicitly taps *Test listener event* in Diagnostics or Listener Sheet.
