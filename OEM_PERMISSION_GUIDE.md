# Quietie — OEM Permission & Compatibility Guide (V1.2)

**Implementation**: `app/src/main/java/com/example/poc/permission/DeviceCompatibilityAdvisor.kt` + `OemGuidanceCard` in `QuietiePermissionViews.kt`.

---

## 1. Design Principles
- **Public SDK Intents Only**: Quietie never relies on undocumented OEM component names or private activities that break across OS updates.
- **Safe Resolution & Graceful Fallbacks**: Every Settings navigation checks `resolveActivity()` first and falls back smoothly if an OEM omits a detail page.
- **Calm, Conditional Background Tips**: Quietie never nags users for battery exemptions during onboarding. Background stability tips appear **only** when a real runtime issue (such as a granted-but-disconnected Notification Listener) occurs.

---

## 2. Supported Manufacturer Guidance Profiles

### 1. OPPO ColorOS (Priority) & OnePlus OxygenOS
- **Detection**: `Build.MANUFACTURER` / `Build.BRAND` matching `oppo`, `realme`, or `oneplus`.
- **DND Settings Path Hint**: `Settings → Apps → Special app access → Do Not Disturb → Quietie`
- **Known UX Nuances**:
  - ColorOS groups Do Not Disturb under Special app access; users may need to scroll to locate Quietie and confirm a system prompt.
  - Direct `ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` falls back automatically to `ACTION_NOTIFICATION_LISTENER_SETTINGS` if a ColorOS build omits the detail activity.
- **Conditional Background Tip (shown only on listener disconnect)**:
  `Settings → Apps → App management → Quietie → Battery usage → Allow background activity`.

### 2. Google Pixel (Android 15 / 16 Stock Modes)
- **Detection**: `google` / `pixel`.
- **DND Settings Path Hint**: `Settings → Modes / Do Not Disturb access → Quietie`
- **Known UX Nuances**:
  - Android 15/16 Modes UI surfaces Quietie's owned `AutomaticZenRule` directly under Modes; turning it off there is respected as `PermissionState.RESTRICTED` without silent override.

### 3. Samsung One UI
- **Detection**: `samsung`.
- **DND Settings Path Hint**: `Settings → Apps → Special access → Do Not Disturb permission → Quietie`
- **Conditional Background Tip (shown only on listener disconnect)**:
  Check `Settings → Apps → Quietie → Battery` and ensure Quietie is not placed under *Deep sleeping apps*.

### 4. Xiaomi HyperOS
- **Detection**: `xiaomi`, `redmi`, `poco`.
- **DND Settings Path Hint**: `Settings → Privacy protection → Special permissions → Do Not Disturb → Quietie`
- **Known UX Nuances**:
  - HyperOS may present a short countdown confirmation dialog before enabling sensitive special permissions; Quietie's OEM card prepares the user calmly for this confirmation step.
- **Conditional Background Tip (shown only on listener disconnect)**:
  Check `App info → Autostart` and set `Battery saver` to `No restrictions`.

### 5. Generic Android 15+ Fallback
- **Detection**: All other manufacturers (Sony, Motorola, Nothing, Fairphone, AOSP, etc.).
- **DND Settings Path Hint**: `Settings → Apps → Special app access → Do Not Disturb → Quietie`
- Clear 4-step universal instructions with zero manufacturer assumptions.
