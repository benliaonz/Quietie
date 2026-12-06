# Quietie — Release Readiness Checklist

## Completed in Stage C (Verified in Build Environment)
- [x] **Zero Forbidden Dependencies**: No AI/Gemini SDK, no Firebase, no cloud/accounts, no ads, no `INTERNET` permission, no `QUERY_ALL_PACKAGES`, no `AccessibilityService`, no broad storage permissions.
- [x] **Privacy & Backup Isolation**: `quietie_poc.db` excluded from Android Auto Backup (`backup_rules.xml` & `data_extraction_rules.xml`); NotificationListenerService reads package metadata only and never stores message text.
- [x] **Approved Visual Branding**: Open circular sage `Q` monogram, Warm Porcelain light & Midnight dark themes, Zen/Zen Dark free themes, no pre-seeded Work/Sleep/Focus profiles.
- [x] **Persistent Local Storage**: Room v2 with explicit `MIGRATION_1_2` + DataStore Preferences.
- [x] **Original Audio & Haptics**: 12 synthesized notification tones, 8 synthesized ringtones, 8 haptic waveforms, zero-permission SAF audio import with lost-URI guard.
- [x] **Widgets & Tile**: 1×1 Mini (Free), 2×1 Classic (Pro), 4×2 Profiles (Pro), and Quick Settings Tile synced to single local state store with `EX-02` pin fallback.
- [x] **Debug Build & JVM Tests**: `compile_applet` PASS; 13/13 pure-JVM engine tests PASS.

## Required Owner Actions Before Google Play Production Release
- [ ] **Physical Device QA**: Install `app-debug.apk` on Pixel, Samsung One UI, OPPO ColorOS, and Xiaomi HyperOS and complete the physical checklist in `/docs/stage_b/POC_MATRIX.md` & `/docs/stage_c/TEST_REPORT.md`.
- [ ] **Local Robolectric Run**: Run `gradle :app:testDebugUnitTest` in Android Studio with Maven Central access to verify the 7 Robolectric tests on SDK 36.
- [ ] **Google Play Billing Wiring**: Add `com.android.billingclient:billing-ktx` and configure `quietie_pro_lifetime` in Google Play Console (closed test track with license testers) to replace the local development Pro unlock button before production upload.
- [ ] **Release Signing & AAB**: Configure secure release keystore credentials (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `gradle :app:bundleRelease` (never commit signing keys to source control).
- [ ] **Store Listing & Policy Declarations**: Confirm Play Data Safety form (zero data collected/shared) and store screenshots across Zen Light, Midnight Dark, and EN / 简体中文 / 繁體中文.
