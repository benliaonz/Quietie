# Quietie — Android 15+ Compatibility Specification (V1.2)

**Build Configuration (`app/build.gradle.kts`)**:
- `minSdk = 35` (Android 15)
- `compileSdk = 36` (Android 16)
- `targetSdk = 36` (Android 16)

---

## 1. Strict Android 15+ `AutomaticZenRule` Lifecycle (Zero Global DND Mutations)

On Android 15+ (API 35+), apps targeting API 35+ are restricted from modifying global Do Not Disturb via `NotificationManager.setInterruptionFilter()` or `setNotificationPolicy()` — calling them creates hidden **implicit `AutomaticZenRule`s**, causing duplicate rules in Android Modes/DND settings and unpredictable behavior.

### Implemented Rules in `DndZenRuleAdapter.kt`
1. **Removed all `setInterruptionFilter()` calls**: Quietie exclusively controls its own explicit `AutomaticZenRule`.
2. **Single Deduplicated Owned Rule**: `findOwnedRuleId()` scans `notificationManager.automaticZenRules` for rules matching `QuietieZenRuleConfigurationActivity`, keeps one canonical rule, and removes any legacy duplicates.
3. **Android 15+ Builder Metadata**: Rules are constructed with `AutomaticZenRule.Builder(name, conditionId)` using:
   - `setType(AutomaticZenRule.TYPE_OTHER)`
   - `setManualInvocationAllowed(true)`
   - `setZenPolicy(ZenPolicy)` (honoring VIP/starred callers & priority categories)
   - `setDeviceEffects(ZenDeviceEffects.Builder().build())`
   - `setConfigurationActivity(ComponentName(context, QuietieZenRuleConfigurationActivity::class.java))`
4. **Condition-Only State Toggling**:
   - Activating Quiet: `setAutomaticZenRuleState(ruleId, Condition(conditionId, "Quietie Quiet active", Condition.STATE_TRUE))`
   - Returning to Normal: `setAutomaticZenRuleState(ruleId, Condition(conditionId, "Quietie Normal", Condition.STATE_FALSE))`
   - Quietie keeps `rule.isEnabled = true` so the user's manual OS-level toggle (`isEnabled == false`) remains an unambiguous signal.
5. **Respecting User-Disabled Rules (`RESTRICTED`)**:
   - If the user manually turns off Quietie's rule inside Android Settings (`existing.isEnabled == false`), Quietie detects `ruleUserDisabled = true`, transitions PVG to `PermissionState.RESTRICTED`, **never** silently re-enables the rule, and offers a direct link via `Settings.ACTION_AUTOMATIC_ZEN_RULE_SETTINGS` + `EXTRA_AUTOMATIC_ZEN_RULE_ID`.
6. **External DND / Modes Coexistence**:
   - `inspectOwnedRuleState()` checks whether another Android Mode or manual DND is active (`currentInterruptionFilter != INTERRUPTION_FILTER_ALL` while Quietie's rule is `STATE_FALSE`) and surfaces a calm informational notice without attempting to override external rules.

---

## 2. Notification Listener Direct Routing & Verification (API 35+)

- **Grant Check**: Uses `NotificationManager.isNotificationListenerAccessGranted(ComponentName)` instead of fragile `Settings.Secure.getString("enabled_notification_listeners")` parsing.
- **Shortest Supported Settings Path**:
  1. Primary: `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` with `Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME = ComponentName.flattenToString()`.
  2. Fallback 1: `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`.
  3. Fallback 2: `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` (`package:<packageName>`).
- **Safe Intent Verification**: `PermissionIntentRouter` always checks `intent.resolveActivity(packageManager) != null` before launching.
- **Rate-Limited Rebind Recovery**: `QuietieNotificationListenerService.requestRebindIfNeeded()` throttles automatic rebind requests (60s cooldown) and exposes `requestRebindManually()` for explicit user *Reconnect service* actions.

---

## 3. Zero-Permission Contacts & Play Policy Compliance

- Primary contact selection uses the zero-permission picker (`Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)`). `READ_CONTACTS` remains declared in `AndroidManifest.xml` strictly as an optional, on-demand permission requested **only** when a user explicitly taps *Sync from Contacts* inside Contact Profile Studio to refresh an avatar photo.
- `ROLE_CALL_SCREENING` requested via native `RoleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)`.
- Installed launcher apps queried cleanly via Manifest `<queries>` (`ACTION_MAIN` + `CATEGORY_LAUNCHER`).
- Zero `QUERY_ALL_PACKAGES`, zero `READ_CALL_LOG`, zero `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, zero `INTERNET`.
