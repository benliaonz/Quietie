# Third-Party Notices & Asset Provenance

Quietie is built exclusively with official Android Jetpack / Kotlin standard libraries and original in-house code and assets. **No GPL code, no third-party app forks, no copied Apple/OEM audio assets, and no AI/Firebase/network SDKs are included.**

## 1. Active Runtime Dependencies (`app/build.gradle.kts`)

| Library | License | Purpose |
| --- | --- | --- |
| Kotlin Standard Library & `kotlinx-coroutines` | Apache-2.0 | Language runtime & structured concurrency |
| AndroidX Core KTX, Activity Compose, Lifecycle | Apache-2.0 | Core Android compatibility, edge-to-edge, ViewModel & Lifecycle state collection |
| Jetpack Compose BOM (`ui`, `graphics`, `material3`, `material-icons-extended`) | Apache-2.0 | Declarative Material 3 UI |
| AndroidX Room (`room-runtime`, `room-ktx`, `room-compiler`) | Apache-2.0 | Local-only SQLite persistence (`quietie_poc.db`) |
| AndroidX DataStore Preferences (`datastore-preferences`) | Apache-2.0 | Local single source of truth for active mode, theme, language, and entitlement state |

## 2. Test-Only Dependencies

| Library | License | Purpose |
| --- | --- | --- |
| JUnit 4 | EPL-1.0 | Deterministic JVM unit tests |
| `kotlinx-coroutines-test` | Apache-2.0 | Coroutine test runner |
| AndroidX Test (`core`, `ext:junit`) & Robolectric | Apache-2.0 / MIT | Local JVM Android framework verification |

## 3. Typography & Audio Asset Provenance

- **Inter Font (`res/font/inter.ttf`)**: Bundled locally via `font-util`; SIL Open Font License 1.1 (OFL-1.1). System CJK fallback used for Simplified & Traditional Chinese.
- **Logo & Adaptive Launcher Icons**: Original vector artwork created directly from the owner-approved open circular `Q` monogram specification.
- **12 Notification Tones & 8 Ringtones (`QuietieSoundSynthesizer.kt`)**: 100% original mathematical PCM-16 sine/harmonic synthesis generated on-device in Kotlin with soft attack/decay envelopes and normalized peak headroom. Zero third-party or proprietary OS audio samples copied.
- **Candidate Research Repositories**: Master Prompt §9 candidate repos (`app-alert-android`, `AutoMatrix`, `sift`, `PhoneProfilesPlus`, `notify-later`) were **not copied or linked**; all Quietie domain engines and Android platform adapters were written cleanly from scratch.
