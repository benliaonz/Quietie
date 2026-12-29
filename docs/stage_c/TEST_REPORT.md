# Quietie — Stage C Test Report

**Build Target**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 35` (Android 15+; originally executed as a historical Stage C snapshot when `minSdk = 24`)  
**Environment**: Cloud Android build container (no physical device, no ADB, offline test runtime).

---

## 1. Executed & Verified Automated Checks

### A. Android Debug Compilation (`compile_applet`)
- **Result**: **PASS** (`Build succeeded - the applet is compiled`)
- **Verified**: Kotlin 2.x + Jetpack Compose + KSP Room v2 (`MIGRATION_1_2`) + DataStore Preferences + 3 native `AppWidgetProvider`s + `TileService` + `NotificationListenerService` + `QuietieBootAndScheduleReceiver` + all Warm Porcelain Stage A/C screens & `@Preview`s.

### B. Deterministic Pure-JVM Engine Tests
- **Command**: `gradle :app:testDebugUnitTest --tests "com.example.poc.*EngineTest"`
- **Result**: **PASS (13 / 13 tests passing, 0 failed)**
  1. `QuietiePocRuleEngineTest.osBoundaryBlocksRuleResolution` — PASS
  2. `QuietiePocRuleEngineTest.manualOverrideBeatsVipAndExplicitRules` — PASS
  3. `QuietiePocRuleEngineTest.validConflictOverrideAppliedAndStaleRevisionAutoInvalidated` — PASS
  4. `QuietiePocRuleEngineTest.overnightScheduleEvaluationHandlesPreviousDayCarryover` — PASS
  5. `QuietiePocRuleEngineTest.overnightScheduleOverlapDetectsNextMorningCollision` — PASS
  6. `QuietiePocRuleEngineTest.manualOverrideWinsOverActiveScheduleAndRecomputesOnExpiry` — PASS
  7. `QuietiePocRuleEngineTest.notificationDedupSkipsOngoingGroupDuplicateAndRespectsCooldown` — PASS
  8. `QuietiePocRuleEngineTest.compareBeforeRestoreRevertsQuietieEditsAndSkipsExternalEdits` — PASS
  9. `QuietiePocRuleEngineTest.freeTierCapMarksExtrasSavedPausedWithoutDeletion` — PASS
  10. `QuietiePocRuleEngineTest.hapticPatternSpecsAndLookupAreValidOnJvm` — PASS
  11. `QuietieStageCEngineTest.entitlementTrialLifecycleShowsGentleReminderDay11To13AndExpiresSafely` — PASS
  12. `QuietieStageCEngineTest.profileCrudValidatorRejectsEmptyDuplicatesAndProtectsBuiltInProfiles` — PASS
  13. `QuietieStageCEngineTest.originalSoundSynthesizerGenerates12TonesAnd8RingtonesWithoutClipping` — PASS

### C. Robolectric SDK 36 Platform Suite (`QuietiePocPlatformRobolectricTest` & `ExampleRobolectricTest`)
- **Compilation**: **PASS** (`:app:compileDebugUnitTestKotlin` succeeded cleanly)
- **Runtime in Cloud Sandbox**: **BLOCKED BY OFFLINE SANDBOX** (`MavenArtifactFetcher IOException` — Robolectric 4.16.1 attempts to fetch `android-all-instrumented` for SDK 36 from Maven Central, which is blocked in the offline container).
- **Action**: Run `gradle :app:testDebugUnitTest` locally in Android Studio with Maven Central access to execute all 7 Robolectric tests (Room DAO retention/clear, DND denied guard, live capability probe, widget RemoteViews, coordinator debounce).

---

## 2. Physical Device & OEM Acceptance Matrix

| Scenario | Status | Notes |
| --- | --- | --- |
| Pixel / Samsung One UI / OPPO ColorOS / Xiaomi HyperOS DND `AutomaticZenRule` live activation & non-destructive coexistence | **NOT TESTED — Physical Device Required** | Requires installing Debug APK on physical hardware and granting DND policy access. |
| Third-party app notification sound behavior (WhatsApp, WeChat, Gmail) & native channel settings deep link | **NOT TESTED — Physical Device Required** | Requires real incoming notifications while screen locked/unlocked. |
| Real cellular calls (Starred VIP vs non-VIP vs unknown) & `CUSTOM_RINGTONE` restore | **NOT TESTED — Physical Device Required** | Requires SIM/cellular call testing on physical hardware. |
| 1×1, 2×1, 4×2 Widgets + Quick Settings Tile background toggle, pin fallback (`EX-02`), reboot/Doze sync | **NOT TESTED — Physical Device Required** | Requires physical launcher & reboot testing. |
| Audition of all 12 synthesized tones, 8 ringtones, SAF audio import, and 8 haptic motors across Silent/Vibrate/Normal modes | **NOT TESTED — Physical Device Required** | Mathematical PCM normalization & zero-clipping verified on JVM; acoustic/motor listening requires physical speaker & linear actuator. |
| Google Play Billing closed test track (`quietie_pro_lifetime`) purchase, restore, refund, pending states | **NOT TESTED — Play Console Setup Required** | Local entitlement & 14-day trial math verified on JVM; real Play Billing integration requires Play Console product registration & license tester accounts. |
