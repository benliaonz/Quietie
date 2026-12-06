# Quietie — Stage A Final Warm Porcelain & Minimal Monogram Coverage Matrix

**Status**: Stage A Design System & Compose UI Pack COMPLETE — awaiting explicit owner sign-off before Stage B (Native POC).
**Brand Lock**: Approved open circular sage `Q` monogram (`#819E74` Light / `#95B59B` Dark), empty center, subtle lower-right tail. Top-left Home header renders ONLY the `Q` monogram with zero redundant `Quietie` text.
**Default Profiles**: `Normal` (read-only baseline) and `Quiet` ONLY (zero pre-seeded Work / Sleep / Focus / Relax profiles).

---

## 1. Warm Porcelain Tactile System Deliverables

| Deliverable | File | Key Tokens & Craft |
|---|---|---|
| Color System | `app/src/main/java/com/example/ui/theme/Color.kt` | Zen Light (`#F5F4F0` linen, `#FFFFFF` 88% frosted card, `#EAECE7` puck, `#3B4F37` botanical sage, `#819E74` Q monogram, `#1A1B19` ink); Midnight Dark (`#111312` obsidian ceramic, `#1B1E1C` 88% dark card, `#242E27` muted sage puck, `#95B59B` moonlit sage) |
| Theme Provider | `app/src/main/java/com/example/ui/theme/Theme.kt` | `QuietieTheme`, `QuietieThemeMode` (`ZEN`, `MIDNIGHT`, `SOFT_UI`, `ZEN_DARK`), `LocalQuietieColors` |
| Typography | `app/src/main/java/com/example/ui/theme/Type.kt` | Bundled `Inter` (`res/font/inter.ttf`) + system CJK fallback, scalable `sp` ramp |
| Shape System | `app/src/main/java/com/example/ui/theme/Shape.kt` | `QuietieShapes` (`10dp / 14dp / 18dp / 22dp frosted card / 28dp floating dock`) |
| Tactile Modifiers | `app/src/main/java/com/example/ui/theme/PorcelainModifiers.kt` | `Modifier.recessedDish()`, `Modifier.ceramicPuck()`, `Modifier.frostedPorcelainCard()`, `Modifier.tactilePebblePill()` |
| `@Preview` Catalog | `app/src/main/java/com/example/stagea/QuietieStageAPreviews.kt` | Home (Light/Dark, Quiet/Normal/Timed/Check), Onboarding (1–4), App/Person Detail, Conflict Sheet, 1×1 & 2×1 Glance Widgets |

---

## 2. Complete Screen ID Coverage Matrix (`ON-01` → `EX-03`)

| Screen ID | Screen / State | Implementation | Stage A Status |
|---|---|---|---|
| `BRAND` | Approved Q Logo & Swatches | `BrandLogoReviewView` | Implemented (Stage A review sheet) |
| `ON-01` | 1/4 Welcome (`Quiet on your terms.`) | `OnboardingPreviewView` (step 0) | Implemented + `@Preview` |
| `ON-02` | 2/4 Choose your apps | `OnboardingPreviewView` (step 1) | Implemented + `@Preview` |
| `ON-03` | 3/4 Choose your people | `OnboardingPreviewView` (step 2) | Implemented + `@Preview` |
| `ON-04A` | 4/4 Make it yours (Rule Review) | `OnboardingPreviewView` (step 3) | Implemented |
| `ON-04B` | 4/4 Make it work (On-demand Permissions) | `OnboardingPreviewView` (step 4) | Implemented |
| `ON-04C` | Ready for quiet? (Guided Test) | `OnboardingPreviewView` (step 5) & `GuidedTestContent` | Implemented (honest `Not tested`) |
| `ON-05` | Optional 1×1 Widget Prompt | `OnboardingPreviewView` (step 6) | Implemented |
| `ON-06` | Completion (`Normal` baseline + optional trial) | `OnboardingPreviewView` (step 7) | Implemented |
| `PER-01` | Notification Access Trust Disclosure | `NotificationAccessSheet` | Implemented |
| `HM-01` | Home · `Normal` (saved rules dimmed) | `HomeTabScreen` (`NORMAL`) | Implemented + `@Preview` |
| `HM-02` | Home · `Quiet` / `My Apps` (Porcelain hero + frosted card) | `HomeTabScreen` (`QUIET`, `APPS`) | Implemented + Light/Dark `@Preview` |
| `HM-03` | Home · `Quiet` / `My People` | `HomeTabScreen` (`QUIET`, `PEOPLE`) | Implemented |
| `HM-04` | Home · `Check` / `Limited` | `HomeTabScreen` (`CHECK` / `LIMITED`) | Implemented + Dark `@Preview` |
| `APP-01` | Add Apps Sheet | `AddAppsSheet` | Implemented |
| `APP-02` | App Detail Sheet (4 options + sound/haptic/pin/remove) | `AppDetailSheet` | Implemented + `@Preview` |
| `APP-03` | Pin / Remove / Discovery | `AppDetailSheet` & `AddAppsSheet` | Implemented (zero clutter on Home) |
| `PE-01` | Add People Sheet (system picker first) | `AddPeopleSheet` | Implemented |
| `PE-02` | Contact Detail & Always Reach Me (VIP) | `ContactDetailSheet` | Implemented + `@Preview` |
| `PE-03` | Personal Alert Capability Boundaries | `PersonalAlertChannelsSheet` | Implemented (read-only unverified) |
| `RL-01` | Other Apps & Callers Default Policy | `OtherRulesSheet` | Implemented |
| `CF-01` / `BS-01` | Conflict Resolution Sheet (`Let Emma through?`) | `ResolveConflictSheet` | Implemented + `@Preview` |
| `CF-02` | Cannot Apply Rule / Android Restriction | `RuleRestrictedSheet` | Implemented |
| `PR-01` | Profiles Overview (`Normal` & `Quiet` default) | `ProfilesTabScreen` | Implemented |
| `PR-02` | Create / Edit Custom Profile | `ProfileEditorView` | Implemented |
| `SC-01` | Schedule Empty State | `ScheduleTabScreen` | Implemented |
| `SC-02` | New / Edit Schedule (overnight +1d) | `ScheduleEditorView` | Implemented |
| `SC-03` | Schedule Overlap Resolution | `ScheduleOverlapSheet` | Implemented |
| `QQ-01` / `BS-03` | Quick Quiet (Compact & Expanded 5 durations) | `QuickQuietSheet` | Implemented |
| `AU-01` / `AU-02` | Notification Sound (12) & Call Ringtone (8) Pickers | `AudioHapticPickerSheet` & `SoundsHubView` | Implemented |
| `HP-01` | Vibration Pattern (8) Picker | `AudioHapticPickerSheet` & `SoundsHubView` | Implemented |
| `WG-01..04` | 1×1 Free, 2×1 Pro, 4×2 Pro Widgets | `WidgetsPreviewView` & `PreviewGlanceWidgets` | Implemented + Light/Dark `@Preview` |
| `WG-05` | Widget One-Time Configuration | `WidgetConfigureView` | Implemented |
| `QS-01` | Quick Settings Tile Spec Preview | `WidgetsPreviewView` | Implemented |
| `DG-01` | Health Check & Diagnostics | `HealthCheckView` | Implemented |
| `DG-02` | Recent Activity (Local P1 Metadata Only) | `RecentActivityView` | Implemented |
| `ST-01` | Settings (`Preferences` — 9 floating porcelain cards) | `SettingsTabScreen` | Implemented |
| `ST-02` | Appearance & Language (`Zen Light / Midnight / Soft UI / Basic Dark` + EN/简/繁) | `AppearanceLanguageView` | Implemented |
| `ST-03` | Restore Original Settings | `RestoreSettingsView` | Implemented |
| `BI-01` / `BI-02` / `BI-03` | 14-Day Trial, `$4.99` Pro One-Time, Trial Expiry (`Saved, paused`) | `TrialIntroSheet`, `QuietieProSheet`, `TrialExpirySheet` | Implemented |
| `BS-02` | One-Time Contextual Sound Guidance | `SoundGuidanceSheet` | Implemented |
| `EX-01` | Optional Usage Access Rationale | `UsageAccessSheet` | Implemented |
| `EX-02` | Manual Widget Placement Fallback | `WidgetManualFallbackSheet` | Implemented |
| `EX-03` | Active Schedule List + Manual Quiet Override Banner | `ScheduleTabScreen` | Implemented |

---

## 3. Stage Gate Boundary
- **Completed**: Stage A visual system, tactile ceramic modifiers, live interactive Compose preview, `@Preview` catalog, and full `ON-01..EX-03` coverage.
- **Not Started (Blocked Pending Approval)**: Stage B native POC (`NotificationListenerService`, `AutomaticZenRule`, `ContactsContract`, `GlanceAppWidget`, `TileService`, Room/DataStore, Play Billing).
