# Dot Island

**A native Dynamic Island & Glyph Sync experience built for Nothing Phone (3a)**, inspired by **Nothing OS 5.0**. Written 100% in **Kotlin + Jetpack Compose** with strictly on-device processing — no servers, no analytics, and no telemetry.

[![Build Dot Island APK](https://github.com/AlejandroArbos/DotIsland/actions/workflows/build-apk.yml/badge.svg)](https://github.com/AlejandroArbos/DotIsland/actions/workflows/build-apk.yml)

---

## Features in v1.0

### Camera-Cutout Capsule & Visual Design
- **Punch-hole aligned overlay:** Renders around the Nothing Phone (3a) front camera cutout across Compact, Auto-Expanded, Interactive Expanded, and Full Panel states with spring-physics motion (`DotIslandMotion`).
- **Metaball Split Pill & Live Audio Spectrum:** Organic liquid-bridge animation between split nodes and a dot-matrix equalizer synced to active media playback.
- **5 Themes & 3 Capsule Densities (`Mini`, `Standard`, `XL`):** Includes an isolated live phone bezel preview and an interactive drag-and-drop Calibrator.
- **Smart Landscape & Immersive Handling:** Automatically hides when Android enters fullscreen/immersive mode (video/gaming), or lets you choose between **Hide**, **Next to side camera**, or **Keep on top**.

### Nothing Phone (3a) & Glyph Interface (Ketchum `24111`)
- **Real-time Glyph progress bar:** Mirrors active timer, Pomodoro, and download progress directly onto the rear Glyph LED strip via safe reflection against the Nothing Ketchum SDK.
- **Essential Notifications (Glyph + Island):** Pick VIP apps or contacts to keep a subtle synchronized pulse on both the capsule and rear Glyph LED until you read the alert.
- **Optimal Battery Charge Alert:** Configurable charge limit (`70%`–`100%`, default `80%`) with a gentle capsule alert and rear Glyph pulse to help preserve battery health.
- **Multi-level Flashlight & SOS Strobe:** Control torch brightness levels (Android 13+ / API 33+) and toggle SOS strobe right from the capsule or Lab tools.

### Productivity & Capsule Utilities
- **Multiple Simultaneous Timers:** Run up to 4 timers at once (e.g., kitchen timer + Pomodoro) and swipe horizontally between them in the capsule.
- **Multi-Cycle Pomodoro + Auto-DND:** Launch `25/5` focus/break cycles and automatically restore your ringer profile when finished.
- **Clip Vault (Ephemeral Quick Clipboard & Notes):** Keeps your last 5 copied snippets, extracted OTPs, or quick notes inside a dedicated Full Panel tab (**strictly hidden on the lockscreen**).
- **Standby Shortcuts (`01`–`04`) & Sound Profile Bar:** Pin any installed app or built-in tool, plus 1-tap Ring / Vibrate / Silent / DND toggles.
- **Quick Text & Voice Replies + M4A Audio Recorder:** Editable 1-tap quick-reply chips, inline reply input, translucent voice dictation window, and on-device audio recording.

### Notifications, Live Activities & Privacy
- **Live Activities via Persistent Notifications:** Dedicated capsule cards for live sports scores, package deliveries, and flight status updates.
- **Anti-Burst Spam Summary:** Automatically silences repeated vibrations during message bursts within 30 seconds while keeping a live counter on the capsule.
- **2FA OTP Extractor:** Detects verification codes from SMS/banking/auth notifications and surfaces a 1-tap **Copy** button that auto-dismisses the alert (strictly hidden on the lockscreen).
- **Per-App Rules, Chat Grouping (`+N`) & Keyword Filters:** Set apps to *Island + System*, *Island Only*, or *Blocked*, and filter repetitive phrases like *"typing..."* or *"backing up"*.
- **Lockscreen Privacy & Bluetooth Battery:** Mask/hide sensitive alerts, Clip Vault, and notifications on lockscreen; view connected Bluetooth headset battery and open the native audio switcher.

### System Tools & In-App OTA Updater
- **In-App GitHub Releases Updater:** Checks your configured GitHub repository for new releases, shows release notes with **Install now / Later**, downloads the APK in-app, verifies its signature, and launches the Android package installer.
- **JSON Backup & Restore:** Export and import your full configuration (optional private GitHub PAT tokens are never included in exports).

---

## Privacy & Permissions

- **100% Local Processing:** All notification parsing, OTP detection, Clip Vault storage, and Glyph synchronization happen locally on your device.
- **Accessibility Service (`TYPE_ACCESSIBILITY_OVERLAY`):** Used solely to render the floating capsule above the status bar and receive taps over the camera cutout area. It does not read screen content, passwords, or keystrokes outside the capsule.
- **Android 13–17 Restricted Settings:** Because sideloaded APKs outside Google Play restrict Accessibility and Notification Access by default:
  1. Long-press the **Dot Island** icon in your app drawer → **App info (ⓘ)**.
  2. Tap the **⋮** menu in the top-right corner → **Allow restricted settings**.
  3. Return to **Dot Island → System** and enable **Accessibility**, **Notification Access**, and optionally **Do Not Disturb Access** (for Pomodoro Auto-DND).

---

## Installation & Updating Without Losing Data

Every release built by the included GitHub Actions workflow uses a consistent signing key (`debug.keystore.base64` by default, or your own release keystore secrets), allowing seamless updates (`DotIsland-v1.0.apk`, `DotIsland-v1.1.apk`, etc.) alongside **Android Auto Backup** and **JSON Export/Import**.

1. Download the latest APK from [**Releases**](https://github.com/AlejandroArbos/DotIsland/releases) (or update directly inside **Dot Island → System → Check for updates**).
2. **If you previously installed an APK signed with a different key:** Android blocks installing over a mismatched signature. Use **Export JSON** in **System**, uninstall the older build once, install the GitHub Release APK, and **Import JSON**. All future updates will install cleanly in-place.

---

## Building the APK

### Option A: Automated GitHub Actions Build (No PC Required)
1. Fork or push changes to `main`/`master`, or push a `v*` tag (e.g., `v1.1`).
2. Go to **Actions → Build Dot Island APK** (runs automatically on push/tag, or trigger manually via *Run workflow*).
3. The workflow reads `versionName` from `app/build.gradle.kts`, builds `DotIsland-vX.Y.apk`, uploads it as an artifact, and publishes it to **GitHub Releases**.

> **Optional Custom Release Signing:** To sign releases with your own private certificate instead of the included `debug.keystore.base64`, add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (key alias `upload`) under **Settings → Secrets and variables → Actions**.

### Option B: Local Build
Requires JDK 21 and Android SDK (API 36):

```bash
# Build debug APK
gradle :app:assembleDebug

# Run unit & Robolectric test suite
gradle :app:testDebugUnitTest
```

---

## Disclaimer & License

- Dot Island is an independent open-source community project and is **not affiliated with or endorsed by Nothing Technology Limited**.
- Created by **[@AlejandroArbos](https://github.com/AlejandroArbos)**.
- Licensed under the [**MIT License**](LICENSE).
