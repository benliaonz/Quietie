# Quietie — Permission Verification Gate (PVG) Architecture (V1.2)

**Core Implementation**:
- `app/src/main/java/com/example/poc/permission/PermissionModels.kt` (`PermissionVerificationGate`, `PermissionState`, `LayeredVerificationSnapshot`, `PermissionGateReport`)
- `app/src/main/java/com/example/poc/permission/PermissionIntentRouter.kt`
- `app/src/main/java/com/example/poc/permission/FunctionalVerificationEngine.kt`
- `app/src/main/java/com/example/poc/permission/DeviceCompatibilityAdvisor.kt`

---

## 1. The 12 Authoritative PVG States

Every managed permission evaluates deterministically to one of 12 explicit states:

| # | State | Meaning | User-Facing Readiness |
|---|---|---|---|
| 1 | `NOT_REQUIRED` | Optional permission not needed by currently enabled features | `Ready` |
| 2 | `NOT_GRANTED` | Required by core or enabled feature and not yet requested/granted | `Setup required` |
| 3 | `REQUESTING` | Shortest-path Android Settings / Role intent has been launched; awaiting `ON_RESUME` | `Setup required` |
| 4 | `VERIFYING` | User returned from Settings; PVG is actively evaluating Level A → B → C | `Check required` |
| 5 | `GRANTED` | OS grant exists (Level A passed), but service is disconnected (Level B failed — e.g., paused NotificationListenerService) | `Check required` |
| 6 | `FUNCTION_CHECK_REQUIRED` | OS grant exists, but Level C functional verification has not yet confirmed rule readiness | `Check required` |
| 7 | `READY` | All required layers verified (Level A + B + C for DND; Level A + B for Listener/Call Screening) | `Ready` |
| 8 | `DENIED` | User returned from Android Settings without granting (`retryCount > 0`) | `Setup required` |
| 9 | `REVOKED` | Permission was previously granted (`*PreviouslyGranted == true`) and later turned off in Android Settings | `Check required` |
| 10 | `RESTRICTED` | OS permission is granted, but Quietie's owned Android 15+ `AutomaticZenRule` was manually disabled by the user (`isEnabled == false`) | `System restriction` |
| 11 | `UNAVAILABLE` | Target Settings destination or Android Role (`ROLE_CALL_SCREENING`) does not resolve on this device | `Setup required` / `Limited functionality` |
| 12 | `FUNCTIONAL_FAILURE` | Permission granted, but safe Level C functional round-trip failed to confirm | `Limited functionality` |

---

## 2. Three-Layer Verification Model (Level A / B / C)

Quietie separates OS checkboxes from real runtime operability:

1. **Level A — OS Permission Grant**
   - `DND_CORE`: `NotificationManager.isNotificationPolicyAccessGranted`
   - `NOTIFICATION_LISTENER`: `NotificationManager.isNotificationListenerAccessGranted(ComponentName)` (replaces legacy `Settings.Secure` string parsing)
   - `CALL_SCREENING`: `RoleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)`
   - `POST_NOTIFICATIONS`: `ContextCompat.checkSelfPermission(POST_NOTIFICATIONS)`
   - `USAGE_ACCESS`: `AppOpsManager.unsafeCheckOpNoThrow(OPSTR_GET_USAGE_STATS)`
2. **Level B — Service Binding / Owned Rule Integrity**
   - `DND_CORE`: `DndZenRuleAdapter.inspectOwnedRuleState()` verifies a single deduplicated Quietie-owned `AutomaticZenRule` exists, is not user-disabled (`isEnabled == true`), and checks `getAutomaticZenRuleState(ruleId)`.
   - `NOTIFICATION_LISTENER`: Live `QuietieNotificationListenerService.isConnected` state flow (backed by `onListenerConnected()` / `onListenerDisconnected()`), with rate-limited `NotificationListenerService.requestRebind()` recovery.
   - `CALL_SCREENING`: `QuietieCallScreeningService` registered with `BIND_SCREENING_SERVICE`.
3. **Level C — Functional Verification (`FunctionalVerificationEngine`)**
   - `DND_CORE`: **Safe reversible DND round-trip** (`runSafeDndRoundTripCheck`): ensures Quietie's owned `AutomaticZenRule` exists, sets `Condition.STATE_TRUE`, verifies via `getAutomaticZenRuleState(ruleId) == Condition.STATE_TRUE`, and immediately restores `Condition.STATE_FALSE` (when keeping Normal) so Quiet is never left accidentally active.
   - `NOTIFICATION_LISTENER`: **Optional local self-test** (`runLocalListenerSelfTest`): posts a brief silent local notification (`ID = 9402`, requires on-demand `POST_NOTIFICATIONS`), confirms `QuietieNotificationListenerService.onNotificationPosted` receives the package event on-device within 1.8 seconds, and immediately cancels it.
   - `CALL_SCREENING`: Honestly labeled **`USER_ASSISTED`** — real incoming cellular calls cannot be fabricated locally.

---

## 3. Lifecycle & External Surface Synchronization

- **On `ON_RESUME`**: `QuietieViewModel.onAppResumed()` detects pending `requestingPermission`, displays a calm `VERIFYING` beat, runs Level A → B → C checks automatically, clears pending modal or routes to Calm Guided Recovery on denial/failure, and surfaces `PermissionRevokedSheet` if DND was revoked post-onboarding.
- **Live Foreground Broadcasts**: `MainActivity` registers `ACTION_INTERRUPTION_FILTER_CHANGED` and `ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED` to synchronize external OS changes immediately.
- **Widgets & Quick Settings Tile**: Every widget `onUpdate()` (`Mini`, `Classic`, `Profiles`) and `QuietieQuickSettingsTileService.onStartListening()` calls `QuietiePocCoordinator.resolveAuthoritativeSurfaceState()`, ensuring revoked DND access immediately renders `Check` instead of a stale `Quiet`.
