# Quietie — Stage A High-Fidelity Design Review Pack (V1.1)

- **Document Version**: Stage A Design Review Pack v1.1 (incorporating UI & Interaction Supplement V1.1 + AI Studio UI Addendum V1.1)
- **Date**: `2026-12-06 NZDT`
- **Brand Identity**: **Quietie** — *"Quiet on your terms."*
- **Core Product Model**:
  - **What can interrupt me?** → `My Apps`
  - **Who can interrupt me?** → `My People`
  - **When?** → `Profiles` & `Schedule`
  - **How?** → `Ring` / `Vibrate` / `Silent` / `System Default` + shared sound & haptic identity
- **Gate Status**: **STOPPED AT STAGE A — AWAITING PRODUCT OWNER APPROVAL**

---

## 1. Brand, Logo & Adaptive Icon Review (`BRAND`)

| Asset | Workspace Path | Spec Compliance | Review Notes |
| :--- | :--- | :--- | :--- |
| Master Vector SVG | `docs/stage_a/quietie_logo.svg` | Matches PDF p.2 / Supplement p.1 **second Q candidate** (open sage circular Q, empty center, gentle lower-right wave tail; no center dot, no leaf, no trailing period) | Ready for owner sign-off |
| Compose In-App Vector | `app/src/main/res/drawable/ic_quietie_logo.xml` | Matches master SVG; tinted dynamically via `LocalQuietieColors.current.brandSage` | Verify stroke readability at `24dp` (`QS-01` tile & top bar) |
| Adaptive Foreground + Background | `app/src/main/res/drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml` | Ivory `#F7F7F2` Q centered inside 66dp safe zone over soft sage `#8CA87E–#7B986E` gradient | Verify monochrome layer in `mipmap-anydpi-v26/ic_launcher.xml` for Android 13+ themed icons |
| Legacy Raster Mipmaps | `app/src/main/res/mipmap-{mdpi..xxxhdpi}/ic_launcher{,_round}.png` | Generated from approved vector across all 5 densities | Ready |
| Wordmark & Tagline | `Quietie` (Inter Light/Regular) + `Quiet on your terms.` | No lowercase `quietie.`, no `Hushly`, no `SilenceCraft` | Preserved across EN / 简体中文 / 繁體中文 |

---

## 2. Consolidated Navigation & Modal Architecture

To avoid screen bloat (per Addendum Section 1), the 51+ Supplement IDs are consolidated into **4 top-level tabs, 1 onboarding graph, 6 secondary routes, and 12 reusable modal bottom sheets** — zero dead-end screens, consistent predictive back handling, and a single source of truth (`SSOT`) shared across the App, Home Screen Widgets, and Quick Settings Tile.

```text
FIRST LAUNCH (Fresh Install)
  ON-01 (Welcome 1/4)
    └─► ON-02 (Choose Apps 2/4) ──[Search/Add]──► APP-01 (Sheet) ──[Improve]──► EX-01 (Usage Rationale)
          └─► ON-03 (Choose People 3/4) ──[Open contacts]──► PE-01 (Sheet / System Picker)
                └─► ON-04A (Review Rules 4/4) ──[Edit Other]──► RL-01 (Sheet)
                      └─► ON-04B (Make it work 4/4) ──[Notification access]──► PER-01 (Rationale Sheet)
                            └─► ON-04C (Guided Test)
                                  └─► ON-05 (Add 1×1 Widget) ──[Pin unsupported/declined]──► EX-02 (Manual Guide)
                                        └─► ON-06 (Ready in Normal) ──[Optional Trial]──► BI-01 (Trial Sheet)
                                              └─► HOME (HM-01: Normal — never auto-activates Quiet)

MAIN APP (4-Tab Compact Icon + Label Bottom Navigation — 48dp Touch Targets)
  ├── Tab 1: HOME (HM-01 Normal | HM-02 Quiet/Apps | HM-03 Quiet/People | HM-04 Check/Limited)
  │     ├── Central Switch tap ──► Toggle Normal ↔ Active Profile (or CF-02 / DG-01 if Check)
  │     ├── "Quick Quiet ›" ──► BS-03 (Compact Sheet) ──[More durations]──► QQ-01 (Full Sheet)
  │     ├── "Check access" banner (HM-04) ──► DG-01 (Health Check)
  │     ├── My Apps segment
  │     │     ├── "+" ──► APP-01 (Add Apps Sheet) ──► EX-01 (Usage Rationale)
  │     │     ├── "Edit" ──► APP-03 (Inline Edit / Pinned / Dismissible Suggestion)
  │     │     ├── Inline 3-icon segmented buttons (Ring / Vibrate / Silent) ──► Instant update (+ BS-02 once)
  │     │     ├── Tap App row ──► APP-02 (App Detail Sheet) ──► AU-01 (Sound) / HP-01 (Vibration) / CF-02
  │     │     └── "All other apps ›" ──► RL-01 (Other Apps & Callers Sheet)
  │     └── My People segment
  │           ├── "+" ──► PE-01 (Add People Sheet / System Contact Picker)
  │           ├── Inline 3-icon segmented buttons ──► Instant update (+ BS-01/CF-01 if conflict)
  │           ├── Tap Person row ──► PE-02 (Contact Detail Sheet) ──► AU-02 (Ringtone) / HP-01 / PE-03 (Boundaries)
  │           └── "All other callers ›" ──► RL-01 (Other Apps & Callers Sheet)
  │
  ├── Tab 2: PROFILES (PR-01)
  │     ├── Normal (Read-only baseline — tap to activate)
  │     ├── Quiet (Editable — tap to activate / "Edit" to inspect rules)
  │     └── "Create profile" / Custom profile edit ──► PR-02 (Create/Edit Profile; Pro/Trial gated -> BI-01/BI-02)
  │           └── Draft links ──► My Apps / My People / RL-01
  │
  ├── Tab 3: SCHEDULE (SC-01 Empty | EX-03 Populated + Manual Override Banner)
  │     ├── "Add schedule" / Tap schedule ──► SC-02 (New/Edit Schedule; Pro/Trial gated -> BI-01/BI-02)
  │     │     └── On overlap detected ──► SC-03 (Schedule Overlap Resolution Sheet)
  │     └── "End manual quiet" (EX-03 banner) ──► Re-evaluates active schedule immediately
  │
  └── Tab 4: SETTINGS (ST-01 — 9 Clean Rows)
        ├── Appearance / Language ──► ST-02 (Appearance & Language Screen)
        ├── Sounds & haptics › ──► AU-01 / AU-02 / HP-01 (Tabbed Audio & Haptics Library)
        ├── Widget setup › ──► WG-04 (Widget & Tile Gallery) ──► WG-05 (Configure) / EX-02 (Manual Guide)
        ├── Permissions & diagnostics › ──► DG-01 (Health Check) ──► PER-01 / ON-04C / DG-02 (Activity) / ST-03
        ├── Privacy › ──► Privacy Promise & Local-Only Disclosure Sheet
        ├── Help & support › ──► Calm FAQ / Capability Boundaries / Contact Info
        ├── Quietie Pro › ──► BI-01 (Trial) / BI-02 (Purchase) / BI-03 (Trial Expiry 3+3 Picker)
        └── Restore original settings › ──► ST-03 (Compare-Before-Restore Screen)

EXTERNAL ENTRY POINTS (Zero App Launch on Routine Toggle)
  ├── Home Screen Widgets (WG-01..03 1×1 Free, WG-04 2×1 / 4×2 / Per-Profile Pro)
  │     ├── Normal ↔ Quiet toggle via background broadcast (syncs SSOT + QS-01)
  │     └── Tap while in Check state ──► Deep-link to DG-01 (Health Check)
  └── Quick Settings Tile (QS-01 Free)
        ├── Normal ↔ Quiet toggle via TileService (syncs SSOT + Widgets)
        └── Tap while in Check state ──► Opens DG-01 via startActivityAndCollapse
```

---

## 3. Full Screen & Modal Design Specification Matrix

Every ID from Supplement V1.1 and Addendum Section 2 is mapped below with its exact production route/modal, interactions, state source, gating, accessibility, failure state, and verification test case.

| ID | Route / Modal Entry | Primary & Secondary Actions | Back / Cancel / Exit | Real SSOT State Source | Permission & Entitlement Gate | Accessibility & Touch Targets | Failure / Edge State | Verification Test Case |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **BRAND** | App icon, splash, `Home` top bar, `ST-01` | Visual identity only | N/A | Static vector resources | None (Free) | `contentDescription="Quietie"`, crisp monochrome contrast | Small-size stroke thickening check at `24dp` | Visual check across light/dark/monochrome launchers |
| **ON-01** | `onboarding/welcome` | `Get started` (deep sage) | System back exits app cleanly | `OnboardingPrefs.completed == false` | None (Free) | 48dp CTA, 2.0x font-safe cards | Re-entering onboarding from Help returns cleanly | Fresh launch renders `ON-01`, never dark/black screen |
| **ON-02** | `onboarding/apps` | Toggle suggested apps, `Search or add other apps` (`APP-01`), `Continue · N apps`, `Set up later` | Back -> `ON-01` (preserves selections) | `PackageManager` installed launchable apps + draft selection | Zero permissions required (optional Usage Access never forced) | 56dp rows, TalkBack selected/unselected state | 0 selected allowed (`Continue` / `Set up later`); real app icons only | Toggle 3 apps -> counter reads `Continue · 3 apps`; skip works |
| **ON-03** | `onboarding/people` | `Choose from contacts` (system picker), toggle VIP, `Continue`, `Skip for now` | Back -> `ON-02` | System Contact Picker (`PickContact`) + draft VIP list | Zero upfront `READ_CONTACTS` | 56dp rows, VIP star announced in TalkBack | Picker cancelled or contact has no phone number -> calm inline hint | Pick contact without granting `READ_CONTACTS`; skip works |
| **ON-04A** | `onboarding/review` | Review `My Apps`, `My People`, `Other apps`, `Other callers`; `Confirm rules` | Back -> `ON-03` | Onboarding draft repository | None (Free) | Scrollable summary at `2.0x` font scale | Empty lists show honest `None selected yet` | Confirmed draft writes cleanly to local Room `Quiet` profile |
| **ON-04B** | `onboarding/permissions` | `Allow` Quiet mode (DND), `Allow` Notification access (`PER-01`), `Continue`, `Continue with limited access` | Back -> `ON-04A` | `NotificationManager.isNotificationPolicyAccessGranted`, NLS enabled check | Requests DND & NLS only here; never blocks exit | 56dp status rows + non-color badges (`OK` / `Not granted`) | User denies either permission -> `Continue with limited access` enabled | Deny DND -> status stays `Not granted`, app proceeds honestly |
| **PER-01** | Modal sheet from `ON-04B`, `DG-01`, `CF-02` | `Open Android settings` (`ACTION_NOTIFICATION_LISTENER_SETTINGS`), `Not now` | Dismiss / `Not now` returns to caller unchanged | `NotificationListenerService` component enabled state | Disclosure mandatory before OS settings intent | 3 trust checkmarks readable by TalkBack; clear contrast | OS settings activity unavailable -> fallback guidance text | Opening settings & returning updates status live on `onResume` |
| **ON-04C** | `onboarding/test` (reused in `DG-01`) | `Play` notification sound, `Play` vibration, `Test` priority call, `Finish setup`, `Skip tests` | Back -> `ON-04B` | Local `AudioManager` / `Vibrator` + manual call verification flag | None beyond local audio/haptics | 48dp Play/Test buttons; `Call test: not tested` pill | Device muted or no vibrator -> honest inline status, never fake pass | Local audio/haptic audition works; call test stays `Not tested` until real call |
| **ON-05** | `onboarding/widget` | `Add home screen widget` (`requestPinAppWidget`), `Maybe later` | Back -> `ON-04C` | `AppWidgetManager.isRequestPinAppWidgetSupported` | None (Free 1×1 widget) | 48dp CTAs; accessible widget preview description | Launcher blocks/declines pinning -> routes smoothly to `EX-02` | Unsupported launcher automatically displays `EX-02` manual guide |
| **ON-06** | `onboarding/ready` | `Go to Home` (deep sage), `Try Pro for 14 days` (`BI-01`) | Back -> `ON-05` | `OnboardingPrefs.completed = true`, `EffectiveState = NORMAL` | Trial optional; zero auto-charge | Clear hierarchy, 48dp actions | Completing onboarding never auto-enables Quiet mode | Tapping `Go to Home` lands on `HM-01` (`Normal`) |
| **HM-01** | `tab/home` (Normal) | Tap central switch -> Quiet, `Quick Quiet ›`, switch segment (`My Apps` / `My People`), `+`, inline 3-icon row controls, tap row | Root tab (system back exits app) | `QuietieStateRepository.effectiveState == NORMAL` | Free (3 apps + 3 people active) | 124dp central switch (`Role.Switch`), 48dp row controls, 48dp bottom nav | Empty lists show calm zero-state + `+ Add` CTA | Toggle switch transitions `Normal -> Activating -> Quiet` (or `Check`) |
| **HM-02** | `tab/home` (Quiet / My Apps) | Tap switch -> Normal, `Quick Quiet ›`, `+` (`APP-01`), `Edit` (`APP-03`), 3-icon row toggles, row tap (`APP-02`), `All other apps ›` (`RL-01`) | Root tab | `effectiveState == QUIET` + `AppRuleDao` | Free 3-app active cap; Pro unlimited | Non-color active icon states + TalkBack `"WhatsApp, Ring, selected"` | Uninstalled app badge (`Removed from device · Clean up`) | Tapping inline `Silent` updates DB & re-evaluates active Zen policy |
| **HM-03** | `tab/home` (Quiet / My People) | `+` (`PE-01`), 3-icon row toggles, row tap (`PE-02`), `All other callers ›` (`RL-01`) | Root tab | `effectiveState == QUIET` + `PersonRuleDao` | Free 3-person active cap; Pro unlimited | VIP star announced (`"Emma, Priority caller"`); 48dp hit targets | Missing phone number warns calmly | `+` on My People opens `PE-01` (never `APP-01`) |
| **HM-04** | `tab/home` (Limited / Check) | Tap `"Check access before activating"` banner -> `DG-01`, tap central switch -> `DG-01` / `CF-02` | Root tab | `PermissionMonitor` detects missing DND or disconnected NLS | Any tier | Exclamation icon + `"Check"` text + banner (never color-only) | Revoking DND externally flips Home, Widget, and Tile to `Check` | Revoke DND in Android Settings -> Home displays `HM-04`, never `Quiet` |
| **APP-01** | Modal sheet from `HM-02 +` / `ON-02` | Search installed apps, select from `Suggested for you` / `Other installed apps`, `Improve suggestions` (`EX-01`), `Add selected · N` | Swipe / Back / Close discards unsaved picks | `InstalledAppsRepository` + optional `UsageStatsManager` | Free cap (3 active) enforces calm inline notice -> `BI-01`/`BI-02` | 48dp search bar & rows; real app icons | Zero search results state; no fabricated usage labels without Usage Access | Search filters live; selecting 4th app on Free shows calm cap prompt |
| **APP-02** | Modal sheet from `HM-01..04` app row | 4 radio cards (`Ring`, `Vibrate`, `Silent`, `System Default`), `Notification sound` (`AU-01`), `Vibration pattern` (`HP-01`), `Notification categories ›` (if verified), `Pin/Unpin`, `Remove`, `Done` | Swipe / Back persists or closes cleanly | `AppRuleDao.observeById(pkg)` | Free (base tones/haptics); Pro (full library + custom import) | Stacked 56dp radio cards with description + TalkBack state | If Android restricts rule -> triggers `CF-02`; Silent keeps original notification | Selecting `System Default` stays distinct from `Silent` |
| **APP-03** | Inline edit mode on `HM-02` (`My Apps`) | Pin/unpin, `Reorder apps ›`, `Remove from My Apps ›`, inline `Suggested for you` (`Add` / `Dismiss suggestion`), `Done` | `Done` or Back exits edit mode | `AppRuleDao` + `DismissedSuggestionsPrefs` | Zero push notifications ever | 48dp reorder/remove controls | Dismissed suggestion stays suppressed locally | Dismissing inline suggestion removes card immediately without reappearing |
| **PE-01** | Modal sheet from `HM-03 +` / `ON-03` | `Open contacts` (system picker), optional `Suggested favorites · if authorised`, `Add selected`, `Not now` | `Not now` / Back discards | `ActivityResultContracts.PickContact` + optional `ContactsContract` (if granted) | Zero upfront `READ_CONTACTS`; Free 3-person cap | 48dp buttons; real avatar or initial | Picker cancelled or contact lacks number -> graceful hint | Adding contact via system picker works with `READ_CONTACTS` denied |
| **PE-02** | Modal sheet from `HM-03` person row | `Always Reach Me / Priority phone calls` toggle, `Quiet · Phone calls` (`Ring/Vibrate/Silent`), `Ringtone` (`AU-02`), `Vibration` (`Device support required · Check`), `Personal alert channels ›` (`PE-03`), `Remove`, `Done` | Swipe / Back closes | `PersonRuleDao` + `ContactRingtoneBackupDao` | Free (3 people, 3 ringtones); Pro (unlimited + custom) | 48dp toggle & rows; clear capability label | Unsupported per-contact vibration shows `Device support required` | Toggling VIP updates DND starred/priority caller policy in Stage B/C |
| **PE-03** | Modal sheet from `PE-02` | Inspect `Phone calls` (supported) vs `Text messages / WhatsApp / WeChat` (`Unavailable / Not verified`), `Done` | `Done` / Back closes | `CapabilityRegistry` (Stage B POC verified flags) | None — honesty boundary | Screen-reader clear status badges | Never renders interactive toggles for unverified channels | Verify third-party messaging channels show `Unavailable / Not verified` |
| **RL-01** | Modal sheet from `HM-02/03` footer & `PR-02` | Set `Other apps` (`System default` / `Silent`), set `Other callers` (`System default` / `Silent`), `Save` | Back / swipe cancels unsaved edits | `ProfileDao.observeActiveProfile()` | Free (for Quiet); Pro (for custom profiles) | 48dp radio options + Android caveat text | Shows `"Actual behaviour depends on Android support. Review before applying."` | Changing `Other callers` to `Silent` persists and updates Zen policy |
| **CF-01 / BS-01** | Modal sheet on rule overlap | Compare 2 rule summary cards; `Allow [Person]` (deep sage), `Keep [App] silent` (pale sage), `Cancel` | `Cancel` / Back leaves rules untouched | `ConflictDetector` (only when channel verified in Stage B) | Profile-scoped only | Full-width 48dp CTAs + clear summary | Never fires for unverified messaging channels | Choosing either option persists per-profile override; `Cancel` aborts |
| **CF-02** | Modal sheet when OS blocks rule | Inspect `Notification access · Open`, `System DND · Open`; `Review Android settings`, `Keep previous rule` | `Keep previous rule` / Back reverts pending change | `PermissionMonitor` + `ZenRuleStatus` | Any tier | Exclamation emblem + clear remediation actions | Guarantees UI never pretends a blocked rule will ring | Triggering rule edit with DND revoked opens `CF-02` and reverts on cancel |
| **PR-01** | `tab/profiles` | Activate `Normal` (read-only), activate/edit `Quiet`, activate/edit/rename/duplicate/delete custom profiles, `Create profile` | Root tab | `ProfileDao` + `EffectiveState` | Free (`Normal` + `Quiet`); Pro/Trial (custom profiles) | 56dp rows, explicit `Active` & `Edit` cues | Deleting active custom profile prompts & safely reverts to `Normal` | Zero pre-seeded Work/Sleep/Focus/Relax profiles on fresh install |
| **PR-02** | `profiles/editor/{id?}` | Enter `Name`, choose `Start from` (`Quiet` / `Blank`), edit `My Apps` / `My People` / `Other apps & callers`, `Save profile`, `Cancel` | `Cancel` / Back discards draft (confirm if dirty) | `ProfileEditorViewModel` -> `ProfileDao` | Pro / 14-day Trial | 48dp text field, radio cards, buttons | Empty or duplicate profile name shows inline validation error | Create custom profile, duplicate from Quiet, delete safely |
| **SC-01** | `tab/schedule` (Empty) | `Add schedule` (deep sage -> `SC-02` or Pro gate), `Learn more` | Root tab | `ScheduleDao.observeAll().isEmpty()` | Free shows calm info + Pro/Trial gate on create | Centered calm sun mark + 48dp CTA | Never shows fake pre-populated schedule on fresh install | Fresh install on Schedule tab renders `SC-01` empty state |
| **SC-02** | `schedule/editor/{id?}` | `Name`, `Profile`, `Repeat M–S` chips, `Starts`, `Ends`, `Enabled` switch, `Save schedule`, `Delete` (edit) | Back / Cancel discards draft | `ScheduleDao` + `ScheduleOverlapChecker` | Pro / 14-day Trial | 48dp day chips (`Mon`..`Sun` TalkBack full names), time pickers | Overnight span displays `"Ends the following day"`; exact alarm denied shows fallback notice | Saving overlapping schedule invokes `SC-03`; overnight `22:00–07:00` saves accurately |
| **SC-03** | Modal sheet from `SC-02` save | Inspect 2 overlapping schedule cards; `Use [A] in overlap`, `Use [B] in overlap`, `Change times`, `Cancel` | `Change times` / `Cancel` returns to `SC-02` | `ScheduleOverlapChecker` | Pro / Trial | Stacked 48dp resolution CTAs | Supports multi-day & overnight boundary overlaps | Overlapping `22:00–07:00` and `23:00–01:00` triggers `SC-03` before write |
| **QQ-01 / BS-03** | Modal sheet from `HM-01..03` `"Quick Quiet ›"` | Compact (`BS-03`): `30 minutes`, `1 hour`, `Start quiet`, `More durations`. Expanded (`QQ-01`): `15m / 30m / 1h / 2h / Until turned off`, `Start quiet` | Swipe / Back cancels | `ManualOverrideController` + `ScheduleEvaluator` | Free | 48dp duration rows & CTA | On expiry, re-evaluates whether a schedule applies now (never blindly forces Normal) | Starting 30m Quick Quiet activates Quiet & shows live expiry banner in `EX-03` |
| **AU-01** | Modal sheet from `APP-02` & `ST-01` | `Preview on selection` toggle, `System Default`, 12 original tones (4 Free + 8 Pro), `Choose your own sound · Pro` (SAF), `Done` | Back / `Done` | `AudioCatalog` + `AppRuleDao` (for inline duplicate hint) | 4 Free; 8 Pro + custom SAF import | 52dp rows, `Selected` state semantics | Duplicate usage shows inline `"Also used by Gmail"`; missing SAF file falls back to `System Default` | Audio files pending production (`Not tested`); selection & duplicate hint verified |
| **AU-02** | Modal sheet from `PE-02` & `ST-01` | `Preview on selection` toggle, `System Default`, 8 looping ringtones (3 Free + 5 Pro), `Choose your own ringtone · Pro`, `Done` | Back / `Done` | `RingtoneCatalog` + `PersonRuleDao` | 3 Free; 5 Pro + custom SAF import | 52dp rows, distinct from notification tones | SAF import failure shows calm error + preserves previous ringtone | Ringtone catalog kept strictly separate from short notification tones |
| **HP-01** | Modal sheet from `APP-02`, `PE-02`, `ST-01` | `System Default`, 8 original patterns (3 Free + 5 Pro), `Custom pattern · Pro`, `Done` | Back / `Done` | `HapticCatalog` + `Vibrator.hasVibrator()` | 3 Free; 5 Pro + custom pattern | 52dp rows + pattern descriptions | Device lacking vibrator or amplitude control falls back safely to standard pulse / System Default | Pattern audition uses `VibrationEffect.createWaveform` where supported (`Not tested` on HW) |
| **WG-01..03** | Android Home Screen (`1×1` Free Glance Widget) | Single tap toggles `Normal` ↔ `Quiet` (no app launch); tap in `Check` opens `DG-01` | N/A (Home screen) | Shared SSOT DataStore + `GlanceAppWidget` | Free | Distinct color + icon + text label (`Normal` light+sun / `Quiet` deep sage `#5B7A50`+white moon / `Check` light+exclamation) | Activating state shows subtle syncing cue; never opens MainActivity on routine toggle | Widget tap updates Home & `QS-01` within 1s without launching UI |
| **WG-04** | `settings/widgets` | Preview & add `1×1 Mini · Free`, `2×1 Classic · Pro`, `4×2 Profiles · Pro`, per-profile Pro widgets, `QS-01` tile guidance | Back -> `ST-01` | `AppWidgetManager` + `EntitlementState` | `1×1` + Tile Free; `2×1` / `4×2` / Per-profile Pro | Realistic launcher-cell proportions; 48dp actions | Pinning unsupported routes to `EX-02` | Free user can add `1×1`; Pro widgets show calm unlock sheet |
| **WG-05** | `widget/configure` (also `AppWidgetConfigureActivity`) | Pick `Activate` (`Quiet` / custom Pro profile) + `Stay quiet for` (`Until turned off` / timed), `Save widget` | Back cancels widget placement | `WidgetConfigDao` | Free (`Quiet`); Pro (custom profile binding) | 48dp option rows & deep sage `Save widget` | If bound custom profile is later deleted -> widget shows `Check` to rebind | Configuring widget binds target profile & persists across reboots |
| **QS-01** | Android Quick Settings Panel (`TileService`) | Single tap toggles `Normal` ↔ `Quiet` without opening app; tap in `Check` opens `DG-01` | N/A (SystemUI) | `QuietieTileService` observing SSOT | Free | Monochrome 24dp vector icon + state subtitle (`Normal` / `Quiet` / `Check`) | Tile inactive/unavailable when DND revoked -> labeled `Check` | Tile toggles state cleanly on locked/unlocked shade (`Not tested` until Stage B/C) |
| **DG-01** | `settings/health-check` (also from `HM-04`) | Status rows (`Quiet mode access`, `Notification listener`, `Background operation`), `Test alerts ›` (`ON-04C`), `Recent activity ›` (`DG-02`), `Review access` (deep sage), `Restore original settings` (`ST-03`) | Back -> caller (`ST-01` or `HM-04`) | `PermissionMonitor` + `BatteryOptimizationChecker` | Free | Icon + status text badges (never color-only); 52dp rows | Shows real Android/OEM status only — never fake green checks | Revoking permission immediately switches row to `Review` |
| **DG-02** | `settings/health-check/activity` | Inspect local P1 metadata log (`Applied` / `Unverified` / `Limited` / `Not verified`), `Clear activity` | Back -> `DG-01` | Local Room `ActivityMetadataDao` (P1 metadata only, rolling cap) | Free | Clear timestamps, status chips, disclaimer banner | Empty state (`"No recent activity recorded."`); zero message content stored | Clear wipes local table; disclaimer `"Applied is not proof of audible outcome"` always visible |
| **ST-01** | `tab/settings` | 9 rows: `Appearance`, `Language`, `Sounds & haptics ›`, `Widget setup ›`, `Permissions & diagnostics ›`, `Privacy ›`, `Help & support ›`, `Quietie Pro ›`, `Restore original settings ›` | Root tab | `PreferencesRepository` + `EntitlementState` | All rows visible; Pro items cleanly tagged | 54dp rows with trailing values & chevrons | Shows Trial days remaining or `Pro active` badge honestly | All 9 rows match Supplement p.15 with zero dead-end taps |
| **ST-02** | `settings/appearance` | Pick Theme (`Zen`, `Soft UI · Pro`, `Midnight · Pro`), toggle `System light/dark · Auto`, select Language (`English` / `简体中文` / `繁體中文`) | Back -> `ST-01` | `AppearancePrefs` + `AppCompatDelegate.setApplicationLocales` | `Zen` & `Zen Dark` Free; `Soft UI` & `Midnight` Pro | 48dp theme cards & radio rows; live preview | Free user tapping Pro theme can preview + see calm Pro sheet without losing Free theme | Switching language updates UI instantaneously across all screens |
| **ST-03** | `settings/restore` | Compare-before-restore list (`Quietie DND rules`, `Contact ringtones`, `External changes · Leave untouched`), uninstall caveat, `Restore original settings`, `Cancel` | `Cancel` / Back aborts with zero changes | `BackupSnapshotDao` vs live Android state diff | Free | Clear diff cards + warning banner + 48dp buttons | Never modifies non-Quietie DND rules or external contact ringtones; surfaces uninstall caveat | Restoring disables/removes Quietie `AutomaticZenRule` and reverts tracked ringtones |
| **BI-01** | Modal sheet from `ON-06`, `ST-01`, Pro gates | Review 14-day full-access trial terms (`No card or automatic charge`), `Start 14-day trial` (deep sage), `Continue with Free` | `Continue with Free` / Back dismisses | `LocalTrialRepository` + `BillingRepository` | Eligible once per install/account policy | 48dp CTAs; zero dark patterns or countdown pressure | Offline/Play unavailable still communicates calmly | Starting trial unlocks Pro themes/profiles/schedules for 14 days |
| **BI-02** | Modal sheet from `ST-01`, `BI-01`, `BI-03`, Pro gates | View one-time purchase benefits & Play localized price (`$4.99` launch reference), `Unlock Pro`, `Continue with Free`, `Restore purchase` | `Continue with Free` / Back dismisses | Google Play Billing (`billing-ktx:9.1.0`, `queryProductDetails` + `acknowledgePurchase`) | One-time in-app product (no subscription, no ads) | 48dp CTAs; clear localized price | Offline / Play Store unavailable / cancelled / pending purchase -> calm error state | Purchase acknowledged & persisted; `Restore purchase` handles found & not-found |
| **BI-03** | Modal sheet / route when 14-day trial expires | Select up to 3 active apps & 3 active people; extra items labeled `Saved, paused`; `Review and continue`, `Unlock Pro` | `Unlock Pro` -> `BI-02`; cannot accidentally delete saved rules | `EntitlementState.TrialExpiredNeedsSelection` + `RuleDao` | Post-trial Free transition | Clear `3 / 3 selected` counters + `Saved, paused` badges | Extra apps, people, custom profiles & schedules are NEVER deleted — reactivate automatically if Pro unlocked later | Selecting 3+3 transitions cleanly to Free while retaining paused items |
| **TH-01..03** | Global `QuietieTheme` | Applies across all 51 IDs + widgets | N/A | `AppearancePrefs` | `Zen` + `Zen Dark` Free; `Soft UI` + `Midnight` Pro | WCAG AA text/button contrast across all 4 schemes | Reduced-motion system preference disables transition animations | Switch all 4 themes live on Home, Sheets, Settings without contrast loss |
| **BS-02** | One-time modal sheet after setting first Ring rule | `"Make it recognisable."` — `Choose a sound` (`AU-01`/`AU-02`), `Keep system sound` | `Keep system sound` / Back dismisses permanently | `GuidancePrefs.soundGuidanceShown` | Free | 48dp CTAs; concise non-intrusive copy | Never shown a second time once dismissed | First Ring configuration triggers `BS-02` once; second does not |
| **EX-01** | Modal sheet from `APP-01` / `ON-02` | `"Better suggestions"` — `Usage access · Not granted · Allow`, `Open Android settings`, `Not now` | `Not now` / Back closes | `AppOpsManager.OPSTR_GET_USAGE_STATS` | Optional permission (never mandatory) | 48dp CTAs; honest local-only explanation | App works fully with Usage Access denied | Denying Usage Access never blocks adding apps or shows invented stats |
| **EX-02** | Modal sheet from `ON-05` / `WG-04` | 4-step visual launcher instructions (`Hold home screen → Widgets → Quietie → Drag 1×1`), `Done` | `Done` / Back closes | Triggered on unsupported/declined `requestPinAppWidget` | Free | Numbered step cards readable at `2.0x` font scale | Works on OEM launchers (ColorOS, MIUI, OneUI, Pixel) | Simulated unsupported pin opens `EX-02` cleanly |
| **EX-03** | `tab/schedule` (Populated + Manual Override) | Top override banner (`"Manual Quiet active until 10:30 PM"` + `"At expiry, Quietie checks which schedule applies now."`), toggle/edit schedules, `Add schedule`, `End manual quiet` | Root tab | `ScheduleDao` + `ManualOverrideState` | Pro / Trial (Free sees paused schedules if post-trial) | 56dp schedule rows + 48dp banner actions | Ending manual quiet immediately re-evaluates active schedule | Active manual override displays banner; tapping `End manual quiet` recalculates state |
| **QA** | 4-Stage Acceptance Gates | Gate A (Design) → Gate B (Native POC) → Gate C (Build) → Gate D (Device QA) | Cannot bypass gates | Verified test logs & device matrices | N/A | All gates verify accessibility & CJK fit | Any unverified OS capability stays `Not tested` or `Unsupported` | Real-device test matrix required in Gate B & Gate D |

---

## 4. Unified Theme Tokens, Motion & Typography (`TH-01..03`, `ST-02`)

### 4.1 Updated Color Token Specification (Aligned to Supplement V1.1 PDF)

| Semantic Token | **Zen** (Default · Free) | **Zen Dark** (Basic Dark · Free) | **Soft UI** (Pro) | **Midnight** (Pro · Zero Neon) |
| :--- | :---: | :---: | :---: | :---: |
| `background` | `#F7F7F2` (Warm Ivory) | `#161B16` | `#E8EDF3` (Pale Blue-Gray) | `#151C19` (Deep Graphite) |
| `surface` (Cards) | `#FFFFFF` | `#202620` | `#E2E9F0` (with `#F6F9FC` top-left highlight & `#C2CEDB` drop shadow) | `#222D27` |
| `surfaceVariant` (Segmented pills / recessed) | `#F0F1EA` | `#273027` | `#D4DFE9` | `#29362F` |
| **`primaryButtonBg` (Updated per V1.1)** | **`#5B7A50` (Deep Sage)** | **`#6F9463`** | **`#4E6E84` (Slate Blue)** | **`#4F7860` (Calm Emerald-Sage)** |
| **`primaryButtonText` (Updated per V1.1)** | **`#FFFFFF` (~4.9:1 AA)** | **`#FFFFFF`** | **`#FFFFFF` (~5.5:1 AA)** | **`#FFFFFF` (~5.1:1 AA)** |
| `secondaryButtonBg` | `#E0E9D7` (Pale Sage) | `#2D3A2C` | `#CDD9E5` | `#34453B` |
| `secondaryButtonText` | `#344930` | `#E4EBE2` | `#2E4354` | `#DCE7DF` |
| `switchActiveFill` (Home Quiet circle) | `#E0E9D7` | `#2D3A2C` | `#CDD9E5` | `#34453B` |
| `widgetQuietBg` (`WG-02` / `WG-04` 2×1) | `#5B7A50` (`#FFFFFF` fg) | `#5B7A50` (`#FFFFFF` fg) | `#4E6E84` (`#FFFFFF` fg) | `#3D5E4B` (`#F2F7F4` fg) |
| `onSurface` (Primary Text) | `#2F422C` | `#E4EBE2` | `#2D4050` | `#DCE7DF` |
| `onSurfaceVariant` (Secondary Text) | `#5A6B56` | `#A2B19F` | `#53697B` | `#9AB0A2` |
| `outline` | `#DCDFD4` | `#344034` | `#C1CFDD` | `#34443B` |
| `warningBg` / `warningText` (`Check`) | `#F5ECD9` / `#6B501D` | `#382F1E` / `#E8CA8A` | `#EDE6D8` / `#6B5324` | `#36301F` / `#E4C98B` |

### 4.2 Typography, Spacing & Motion Standards
- **Font Family**: Bundled `Inter` (`res/font/inter.ttf`) for Latin/numerals; clean Android system CJK fallback (`Noto Sans CJK`) for Simplified & Traditional Chinese.
- **Hierarchy**: Max 3 visible weights per screen (`Light/Regular` brand wordmark, `Medium` headings, `Regular/Medium` body & controls).
- **Layout Grid**: `20–24dp` horizontal screen padding, `16–20dp` card corner radius, `12–16dp` vertical card rhythm, `48dp × 48dp` minimum interactive touch targets, max content width `600dp` centered on tablets/foldables.
- **Restrained Motion**: `200–300ms` smooth easing on switch state & sheet transitions; respects Android `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` (reduced motion).
- **Dynamic Type & Localization**: Verified layout elasticity at `1.0x`, `1.3x`, and `2.0x` font scaling across English, 简体中文, and 繁體中文 (avoiding clipped labels in 3-icon segmented row controls and 4-tab bottom bar).

---

## 5. Widget & Quick Settings Tile Specification (`WG-01..05`, `QS-01`, `EX-02`)

| Surface | Tier | Real Launcher Dimensions | Visual & Interaction Contract |
| :--- | :---: | :--- | :--- |
| **`WG-01`–`WG-03` (1×1 Mini)** | **Free** | `~70dp × 70dp` (1×1 cell) | **Normal**: Ivory/surface card, subtle border, sun icon + `"Normal"`. **Quiet**: Deep sage `#5B7A50` card, crisp white moon + `"Quiet"`. **Check**: Light surface card, `ErrorOutline` icon + `"Check"`. Routine tap toggles directly via background broadcast (zero Activity launch); tap in `Check` opens `DG-01`. |
| **`WG-04` (2×1 Classic)** | **Pro** | `~150dp × 70dp` (2×1 cells) | Deep sage pill when Quiet active (`Moon + "Quiet"` + subtle status/tap cue); light surface pill when Normal; `Check` indicator if permissions missing. |
| **`WG-04` (4×2 Profiles)** | **Pro** | `~310dp × 150dp` (4×2 cells) | Header showing `Quietie · Active: [Profile]` + 3 large `48dp+` profile pills (`Normal`, `Quiet`, custom profile) for single-tap switching. |
| **Per-Profile 1×1 Widget** | **Pro** | `~70dp × 70dp` | Configured via `WG-05`; binds to a specific custom profile + optional duration. If bound profile is deleted, gracefully flips to `Check · Reconfigure`. |
| **`QS-01` (Quick Settings Tile)** | **Free** | SystemUI Tile (`24dp` monochrome icon) | Uses `TileService` synced to SSOT. State labels: `Quietie / Normal`, `Quietie / Quiet`, `Quietie / Check`. Never launches the app on routine toggle. |
| **`EX-02` (Manual Fallback)** | **Free** | In-app Modal Sheet | Automatically shown if `AppWidgetManager.isRequestPinAppWidgetSupported` is `false` or user declines launcher dialog. |

---

## 6. Onboarding, Permission & Safety Flow (`ON-01..06`, `PER-01`, `EX-01`, `CF-02`, `ST-03`)

1. **Zero Upfront Walls**: No account sign-in, no cloud sync, no permission prompts on `ON-01`–`ON-04A`, and no automatic activation of Quiet at the end of onboarding (`ON-06` always lands in `Normal`).
2. **Least-Privilege Permission Timing**:
   - **DND Policy Access** (`ACCESS_NOTIFICATION_POLICY` via `AutomaticZenRule` + `ZenPolicy` for Android 15+ compliance): Requested only at `ON-04B` or when attempting to activate Quiet.
   - **Notification Listener Access** (`BIND_NOTIFICATION_LISTENER_SERVICE`): Requested only after presenting `PER-01` with 3 explicit local-privacy guarantees + honest Android content-exposure disclosure.
   - **Contacts**: System Contact Picker (`PickContact`) first — zero `READ_CONTACTS` required unless user explicitly opts into favorites suggestions (`PE-01`).
   - **Usage Access**: Strictly optional (`EX-01`), never required for adding apps or onboarding.
   - **Post Notifications / Exact Alarms**: Requested contextually only when needed (e.g., Android 13+ foreground/reminder notice or Pro schedules).
3. **Compare-Before-Restore (`ST-03`)**: Quietie tracks only its own `AutomaticZenRule` IDs and original contact ringtone URIs it modified; restoring reverts only Quietie-owned entries and leaves all external user/system DND rules untouched, with a transparent uninstall caveat.

---

## 7. Unresolved Decisions, Capability Limitations & Honest Environment Disclosures

1. **Capabilities Unverified Until Stage B POC (`Unsupported` / `Not tested` in Stage A)**:
   - **`PE-03` Third-Party Per-Person Messaging** (WhatsApp, WeChat, SMS sender-level ring inside a silenced app): Remains marked **`Unavailable / Not verified`** in UI unless Stage B proves deterministic, reliable handling on real Android 14–16 devices.
   - **Per-Contact Custom Vibration** (`PE-02`): Marked **`Device support required · Check`** until Stage B verifies OEM support.
   - **Pre-Sound Notification Suppression & OEM Background Retention** (especially OPPO ColorOS / Android 15–16): Must be empirically measured on physical devices in Stage B & Stage D; zero fabricated pass claims.
   - **Android Uninstall Cleanup**: Android does not execute app code on uninstall; mitigated transparently via `ST-03` before-uninstall restore flow.
2. **Original Audio Asset Production**:
   - The 12 notification tones and 8 looping ringtones (`AU-01` / `AU-02`) are designed in taxonomy only; actual copyright-clean `.ogg` audio files have **not yet been generated or approved** and must be reviewed separately before Stage C completion.
3. **AI Studio Cloud Environment Limitations**:
   - This cloud build environment has **no physical Android devices and no agent-accessible ADB/emulator screenshot runner**; real-device POC testing (Stage B) and multi-OEM verification (Stage D, including OPPO ColorOS) will require testing the exported APK on physical hardware.
   - The live interactive Compose preview is rendered in the user's **AI Studio Preview tab**.
4. **Deferred Engineering Cleanup (Held Until Stage B Approval)**:
   - *(Historical Stage A note — superseded)* Initially proposed bumping `minSdk` from `24` to `26` (Android 8.0+ / API 26+). **Active repository baseline is now `minSdk = 35` (Android 15+)**, `compileSdk = 36`, `targetSdk = 36` (see `ANDROID_15_PLUS_COMPATIBILITY.md`).
   - Removing unused template dependencies/plugins (Firebase BOM, Google Services plugin, Secrets plugin) so the production APK remains lean and strictly local-first (with Google Play Billing as the sole approved network dependency).

---

## 8. Stage A Design Approval Gate — Next Step Decision

Per the Master Development Prompt and UI Addendum V1.1, **all development is paused here pending explicit Product Owner approval**.

Please confirm which path you approve:
- **Option A — Upgrade Interactive Stage A Preview First**: Apply the visual & coverage fixes from `UI_GAP_AUDIT.md` (deep sage `#5B7A50` primary CTAs, 3-icon inline Home row controls, icon+label bottom nav, and the 20 missing screens/sheets) to the Stage A interactive Compose Preview so you can inspect all 51 IDs live in the AI Studio Preview tab before Stage B.
- **Option B — Approve Stage A Design Pack & Proceed to Stage B (Native POC)**: Accept the design review pack as specified above and authorize moving into **Stage B** (updating `minSdk = 26`, cleaning unused template dependencies, and implementing the minimal native Android capability POC for `AutomaticZenRule`/DND, `NotificationListenerService`, `TileService`, and `Glance` widget verification).
