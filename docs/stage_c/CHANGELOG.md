# Quietie — Changelog

## v1.0.0-stage-c (Full Local Implementation & Polish)
- **Room v2 + `MIGRATION_1_2`**: Full local persistence for managed apps, managed contacts, profiles (`Normal` read-only + `Quiet` built-in only, plus custom profiles), schedules, revision-checked conflict decisions, owned setting snapshots, SAF audio assets, and bounded P1 diagnostic logs.
- **Original DSP Audio Engine (`QuietieSoundSynthesizer`)**: Pure-Kotlin synthesis for all 12 calm notification tones and 8 melodic ringtones with normalized non-clipping output and click-free envelopes.
- **Zero-Permission SAF Audio Import**: `ActivityResultContracts.OpenDocument("audio/*")` with persistable URI permissions and lost-URI fallback guard.
- **Pro Home-Screen Widgets**: Added 2×1 Classic (`QuietieClassicWidgetProvider`) and 4×2 Multi-Profile (`QuietieProfilesWidgetProvider`) widgets alongside Free 1×1 Mini and Quick Settings Tile, all synced to `QuietieStateStore`.
- **Entitlement & 14-Day Trial Engine**: Added `QuietieEntitlementEngine` (Day 11–13 gentle reminder, safe `Saved, paused` downgrade on expiry, `quietie_pro_lifetime` ready) and `ProfileCrudValidator`.
- **Approved Stage B Degradation**: Added direct link to Android's native App Notification Channel settings inside `AppDetailSheet` instead of cancel/repost hacks.
- **Full ViewModel Architecture**: Unified `QuietieViewModel` (`AndroidViewModel` + `StateFlow`) persisting user preferences (theme, language, sound guidance) and all rules across restarts.
- **Tests & Docs**: Added `QuietieStageCEngineTest` (13/13 JVM tests passing), `README.md`, `TEST_REPORT.md`, `THIRD_PARTY_NOTICES.md`, and `RELEASE_CHECKLIST.md`.

## v0.2.0-stage-b (Native Android Technical POC)
- Removed starter Firebase/AI/Retrofit/OkHttp/Moshi runtime dependencies; declared least-privilege Manifest permissions and Play-compliant `<queries>`.
- Implemented `DndZenRuleAdapter` (`AutomaticZenRule` + `ZenPolicy`), `QuietieNotificationListenerService` (P1 metadata only), `AudioHapticPocAdapter` (8 haptic patterns), `InstalledAppsAndContactsAdapter`, `QuietieMiniWidgetProvider`, `QuietieQuickSettingsTileService`, `QuietieBootAndScheduleReceiver`, `PocCapabilityProbe`, and `POC_MATRIX.md`.

## v0.1.0-stage-a (Warm Porcelain & Minimal Monogram Design System)
- Finalized approved open circular sage `Q` monogram, Warm Porcelain tactile theme tokens (`Zen`, `Zen Dark`, `Soft UI`, `Midnight`), custom modifiers (`recessedDish`, `ceramicPuck`, `frostedPorcelainCard`, `tactilePebblePill`), floating frosted bottom dock, and complete `ON-01` to `EX-03` Compose screen coverage.
