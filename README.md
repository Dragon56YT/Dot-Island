<div align="center">

<img src="IMG.jpg" alt="Dot Island Banner" width="100%" />

# DOT ISLAND

**A native Dynamic Island & Glyph Sync capsule for Nothing OS & Android.**  
Turn your camera punch-hole into an interactive, physics-driven hub for calls, music, timers, 2FA codes, voice notes, and rear Glyph LEDs — **100% on-device, zero telemetry, no accounts.**

[![Version](https://img.shields.io/badge/version-v1.2%20(Build%206)-D71921?style=for-the-badge)](https://github.com/Dragon56YT/Dot-Island/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-SDK%2024%20→%2036-3DDC84?style=for-the-badge&logo=android&logoColor=black)](https://developer.android.com)
[![Languages](https://img.shields.io/badge/Languages-6%20Built--in-0A84FF?style=for-the-badge)](#-community-translations-i18n)
[![License](https://img.shields.io/badge/License-CC%20BY--NC%204.0-white?style=for-the-badge)](LICENSE)

[**Download APK**](https://github.com/Dragon56YT/Dot-Island/releases) · [**Build Manually**](https://github.com/Dragon56YT/Dot-Island/actions/workflows/build-apk.yml) · [**Report a Bug**](https://github.com/Dragon56YT/Dot-Island/issues/new?template=bug_report.yml) · [**Request Feature**](https://github.com/Dragon56YT/Dot-Island/issues/new?template=feature_request.yml)

---

[What is Dot Island?](#-what-is-dot-island) · [Features](#-feature-tour) · [Install & Permissions](#-installation--android-1416-setup) · [Languages](#-community-translations-i18n) · [Changelog](#-changelog) · [Developer Guide](#-developer--architecture-guide)

</div>

---

## What is Dot Island?

**Dot Island** transforms the dead space around your front camera cutout into a sleek, interactive **Nothing Dot-Matrix pill** (`#000000` pitch black with `Doto` pixel typography and spring physics).

| Why use Dot Island? | How it works |
| :--- | :--- |
| **Interactive at a glance** | Control music, answer calls, inspect GPS turns, copy 2FA OTPs, or record voice memos without leaving your current app. |
| **Designed for Nothing OS & Android** | Native rear **Glyph Progress Bar & VIP pulses** on Nothing phones plus hardware `DisplayCutout` calibration for any Android 7–16 device. |
| **Zero-cloud privacy** | No internet tracking, no analytics, no accounts, and `canRetrieveWindowContent="false"`. Everything runs locally on your phone. |

---

## Capsule Stages & Gestures at a Glance

```text
  [ COMPACT ]  ──(Event / Swipe)──▶  [ AUTO-EXPANDED ]  ──(Tap)──▶  [ INTERACTIVE ]  ──(Long Press)──▶  [ FULL PANEL ]
   Mini pill around                  Heads-up toast                   Media controls, lyrics,             Standby clock, 4 slots,
   the punch-hole                    or split metaball                replies, OTP copy, timer            Clip Vault, Voice Notes,
   (swipe L/R, 2x tap)               peek banner                      & turn-by-turn cards                Alerts history & pause
```

---

## Feature Tour

### Visual Capsule & Customization
- **4 Dynamic Stages:** Smooth spring transitions (`ULTRA`, `BALANCED`, `SMOOTH`, custom speed & intensity) between Compact, Auto-Expanded, Interactive Controls, and Full Panel.
- **Metaball Split Pill & Live Equalizer:** Liquid-bridge node splitting (`enableSplitPill` + `enableLiquidMetaball`) and a real-time **6-band FFT Audio Visualizer** synced to audio session `0`, paired with album-art color tinting and smooth marquee scrolling.
- **AOD / Lockscreen Minimal Pure-OLED Mode:** High-contrast `#000000` / `#FFFFFF` capsule aesthetic on the lockscreen with periodic **anti-burn-in pixel shift**.
- **3 Densities, 5 Accent Themes & 3 Quick Bundles:** Switch between `Mini`, `Standard`, and `XL` sizes, 5 accent palettes (`Nothing Red`, `Pure White`, `Cyber Amber`, `Matrix Cyan`, `Emerald Pulse`), or apply complete aesthetics in 1 tap (**AMOLED Minimal**, **Nothing Glass**, **Compact Pro**).
- **Pinned Live Preview & Visual Calibrator:** Real-time bezel preview on Home and collapsible sticky preview in Appearance, plus a dedicated **Crosshair Drag Calibrator** with `DisplayCutout` hardware auto-alignment and **7 Nothing/CMF device presets** (*Phone (1), (2), (2a), (2a) Plus, (3a), (3a) Pro, CMF Phone 1*).

### Media, Calls, GPS & Live Context
- **Extended Media Controller:** Album art, seekbar, track skip, **synced lyrics line** (`lyricsLine`), **1-tap Favorite / Like**, **Quick Audio Output Switcher**, queue counter badge, and **Bluetooth Battery Ring** in the compact pill.
- **Calls & Navigation:** Answer/end call controls with elapsed chronometer, plus directional turn-by-turn GPS banners and ETA telemetry.
- **Live Activities Parser:** Automatic compact & expanded cards for **Sports scores**, **Food/Package Deliveries**, and **Flights**.
- **System HUDs & Telemetry:** Live edge-swipe **Volume (left)** and **Brightness (right)** overlays, **Network Speed Monitor** (`Rx/Tx`), Ringer/DND status banners, and **Optimal Charge Alarm** (`70%–100%`).

### Productivity, Privacy & Smart Notifications
- **Multi-Timer + Stopwatch + Pomodoro:** Run up to **4 simultaneous timers** or a **25/5 Pomodoro focus cycle** with optional **Auto-DND** and phase skipping.
- **Internal Voice Recorder (`.m4a`):** Start/pause/stop voice memos from the capsule or LabTools, then **play, share via Android Share Sheet, or delete (with 4s Undo)** straight from the Full Panel.
- **2FA OTP Detector & Clip Vault:** Automatically extracts incoming OTP verification codes for **1-tap Copy** and keeps your last 5 clips/quick notes inside a **searchable, filterable Clip Vault** (with 4s Undo clear).
- **Quick Text & Voice Replies:** Editable localized quick-reply chips, inline keyboard input, and voice-to-text reply launcher (`VoiceReplyActivity`).
- **"Solo Island" Notification Shield & Essential VIPs:** Suppress native Android heads-up banners while keeping calls/GPS/music intact, filter out spam keywords (`typing...`, etc.), throttle notification bursts, and pin VIP apps or senders to pulse persistently.
- **Hardened Lockscreen Privacy:** Strict privacy masking (`privacyMaskOnLockscreen`) verified live against Android's `KeyguardManager` — hides sensitive bodies, Clip Vault, OTP actions, notification actions, quick replies, and voice notes while locked.
- **Standby Card, Quick Pause & Tile:** 4 customizable Standby slots (built-in tools or any installed app), localized clock/date, **"Do Not Disturb Capsule" pause (`15m` / `1h`)**, and an Android **Quick Settings Tile** (`DotIslandTileService`).

### Modular Control & Adaptive UI
- **Plugin Packs:** Independently disable background engines (*Calls, Navigation, Media, Live Activities, Timers, Voice Recorder, Battery & Bluetooth, Network Speed*) to maximize battery life.
- **Per-App Auto-Layout Profiles:** Automatically set apps to **Follow Global**, **Hide in App** (e.g. YouTube/Netflix while preserving calls), **Mini Capsule**, or **Full Visualizer** (e.g. Spotify), paired with searchable notification rules (`Global`, `Island Only`, `Blocked`).
- **Configurable Compact Gestures:** Custom **Double-Tap** (*Off, Play/Pause, Flashlight, Camera, Copy Latest OTP, Open Full Panel*) and **Horizontal Swipe** (*Smart Cycle/Skip, Track Only, Cycle Events Only, Off*).
- **Tablet & Foldable Responsive UI:** Uses `WindowSizeClass` to switch automatically from bottom bar to a side `NavigationRail` and dual-pane layouts on medium/expanded screens.
- **System, JSON Backup, Diagnostics & OTA:** Export/Import/Copy full settings JSON (excluding private GitHub tokens), export a Markdown **Support Diagnostics** report (cutout, permissions, signing cert hash), and update safely via **GitHub OTA**.

---

## Installation & Android 14–16 Setup

1. Download `DotIsland-v1.2.apk` (and optional `.sha256`) from [**Releases**](https://github.com/Dragon56YT/Dot-Island/releases).
2. *(Optional)* Verify file integrity: `sha256sum -c DotIsland-v1.2.apk.sha256`
3. Install the APK and open **Dot Island** — follow the 2-step **Onboarding Wizard** (or go to **System**).

### Android 14–16 Notice: "Allow Restricted Settings"
Android restricts **Accessibility** and **Notification Listener** permissions on sideloaded APKs by default:
1. Long-press the **Dot Island** icon in your launcher → **App info (ⓘ)**.
2. Tap the **⋮** menu (top-right) → **Allow restricted settings**.
3. Return to **Dot Island → System** and grant **Above Status Bar (Accessibility)** and **Notification Access**.

> **Switching signing keys?** If you installed a build compiled locally or in AI Studio with a different keystore, tap **System → Export JSON**, uninstall the old APK, install the GitHub Release APK, and tap **Import JSON**.

---

## Community Translations (i18n)

Dot Island v1.2 includes **6 built-in languages** across the entire UI, floating capsule, dates, quick replies, and keyword presets:

| Language | Code | Catalog File | Status |
| :--- | :---: | :--- | :---: |
| English (US) | `en` | [`AppStringsEn.kt`](app/src/main/java/com/example/ui/i18n/AppStringsEn.kt) | Complete |
| Español | `es` | [`AppStringsEs.kt`](app/src/main/java/com/example/ui/i18n/AppStringsEs.kt) | Complete |
| Português (BR) | `pt-BR` | [`AppStringsPt.kt`](app/src/main/java/com/example/ui/i18n/AppStringsPt.kt) | Complete |
| Français | `fr` | [`AppStringsFr.kt`](app/src/main/java/com/example/ui/i18n/AppStringsFr.kt) | Complete |
| Deutsch | `de` | [`AppStringsDe.kt`](app/src/main/java/com/example/ui/i18n/AppStringsDe.kt) | Complete |
| Italiano | `it` | [`AppStringsIt.kt`](app/src/main/java/com/example/ui/i18n/AppStringsIt.kt) | Complete |

**Want to add your language?** Copy `AppStringsEn.kt`, translate every field, register it in [`AppLanguage.kt`](app/src/main/java/com/example/ui/i18n/AppLanguage.kt) & [`AppStrings.kt`](app/src/main/java/com/example/ui/i18n/AppStrings.kt), and open a PR! See [`.github/CONTRIBUTING.md`](.github/CONTRIBUTING.md).

---

## Changelog

<details open>
<summary><b>v1.2 (Build 6) — Context Auto-Layout, Media Lyrics, AOD Minimal, 6 Languages, UX Polish & Bug Hunt Hardening</b></summary>

- **Extended Media Controls:** Synced lyrics line (`lyricsLine`), 1-tap Favorite toggle, queue badge, quick audio output switcher, and compact Bluetooth battery percentage ring.
- **AOD Minimal Mode:** Pure pitch-black/white lockscreen pill with periodic anti-burn-in shift.
- **Plugin Packs:** Modular switches to completely disable unused background engines (Calls, Navigation, Media, Live Activities, Timers, Voice Recorder, Battery/BT, Network Speed).
- **Nothing Multi-Device Presets & Auto-Calibration:** Automatic `DisplayCutout` alignment + 7 Nothing/CMF hardware presets.
- **Per-App Auto-Layout & Compact Gestures:** Automatic per-app visibility/density profiles (`Follow`, `Hide`, `Mini`, `Full Visualizer`), configurable Double-Tap, and Horizontal Swipe on the compact pill.
- **Voice Notes & Clip Vault UX:** Built-in `.m4a` playback/share/delete in Full Panel & Home, Clip Vault search & category filters (`All`/`OTP`/`Notes`), alert history filters, 4s **Undo** on deletions/clear, and **15m / 1h Quick Capsule Pause**.
- **Adaptive Layout & Community Support:** Responsive `NavigationRail` + dual-pane views (`Compact`/`Medium`/`Expanded`), Appearance **Quick Bundles**, pinned live preview, search bars in Behavior & System, centralized `SnackbarHost`, **Support Diagnostics** Markdown export, and **6 full languages (`EN`, `ES`, `PT-BR`, `FR`, `DE`, `IT`)**.
- **OTA & Security Bug Hunt Fixes:** Fixed SHA-256 extractor collision with signing cert fingerprints, enforced strict `https://` for OTA fetches/redirects with failed APK cache cleanup, gated all lockscreen sensitive actions with live `KeyguardManager` checks, hardened JSON backup imports against `null` values, fixed `MediaAudioVisualizerMonitor` stop race, filtered corrupt 0-byte `.m4a` files, fixed `< 4` Standby slot moves, and fixed multi-locale Standby dates + pause countdown rounding.

</details>

<details>
<summary><b>v1.1 (Build 5) — Full Spanish/English Localization & Manual Release CI</b></summary>

- Decoupled Kotlin Compose localization catalog (`AppStrings`) + Android `values-es/strings.xml` + in-app language switcher in Onboarding and System.
- Switched GitHub Actions APK generation to manual `workflow_dispatch` with custom `version_name`, `version_code`, signing mode selection, and automatic `.sha256` release publishing.
- Unified repository references to `Dragon56YT/Dot-Island` and added in-app repository / bug report / feature request shortcuts.

</details>

<details>
<summary><b>v1.0 (Build 4) — Productivity Lab, Glyph Sync & GitHub OTA</b></summary>

- Multi-timer engine (up to 4 concurrent timers), Pomodoro focus cycles with Auto-DND, Internal Audio Recorder, and Multi-Level Torch + SOS.
- Clip Vault + automatic 2FA OTP extractor, Quick Text & Voice replies, Burst Anti-Spam, Keyword Filters, and Essential VIP Apps/Senders.
- Nothing Glyph Interface integration (`GlyphSyncController`) with Glyph Progress Bar, Optimal Charge Alarm, Live Activities parser, Network Speed monitor, JSON backup Export/Import, and GitHub OTA Updater.

</details>

---

## Developer & Architecture Guide

### Package Structure

```text
app/src/main/java/com/example/
├── DotIslandApplication.kt        # Process-wide engine initialization & lifecycle coordination
├── MainActivity.kt                # Single-activity Edge-to-Edge Material 3 Compose entry
├── core/
│   ├── engine/
│   │   └── IslandEventManager.kt  # Priority queue, stage FSM, pause/snooze, clip vault, demo scenarios
│   └── system/                    # Hardware & OS monitors: NotificationListener, MediaSession,
│                                  # AudioVisualizer (FFT), AudioRecorder, InternalTimerEngine,
│                                  # SystemHardwareController, SystemBroadcastMonitor, ForegroundAppMonitor,
│                                  # NetworkSpeedMonitor, GlyphSyncController, DeviceCutoutCalibrator,
│                                  # GitHubUpdateChecker, LiveActivityParser, OtpCodeExtractor, DiagnosticsFormatter
├── data/prefs/                    # IslandPreferences + PreferencesRepository (DataStore + schema v5 JSON)
├── domain/model/                  # Immutable IslandState, IslandStage, IslandEvent sealed classes
├── overlay/                       # OverlayWindowHost, OverlayPositionCalculator, AccessibilityService,
│                                  # OverlayService, IslandActionDispatcher, DotIslandTileService, VoiceReplyActivity
└── ui/
    ├── i18n/                      # AppLanguage + AppStrings + EN/ES/PT-BR/FR/DE/IT catalogs
    ├── island/                    # DotIslandCapsule, CompactSplitCapsule, StandbyShortcutsCard, etc.
    ├── screens/                   # Home, Appearance, Behavior, Apps, LabTools, Calibrator, Permissions, Onboarding
    ├── components/                # Nothing dot-matrix UI primitives & live bezel preview
    ├── theme/                     # Theme, Color, Doto/SpaceGrotesk/JetBrainsMono typography
    └── viewmodel/                 # DotIslandViewModel (optimistic slider commits, snackbar bus, undo timers)
```

### Technical Highlights

- **Hybrid Overlay Architecture (`OverlayWindowHost`):** Supports `AUTO_HYBRID`, `ACCESSIBILITY_OVERLAY` (`TYPE_ACCESSIBILITY_OVERLAY` via `DotIslandAccessibilityService` to render above status bar/cutout), `APPLICATION_OVERLAY`, and `BELOW_STATUS_BAR`. Dynamically manages `FLAG_NOT_FOCUSABLE` for inline replies, `FLAG_NOT_TOUCHABLE` when sleeping/hidden, and `FLAG_BLUR_BEHIND` on Android 12+.
- **OTA Security & Multi-Cert Support (`GitHubUpdateChecker`):**
  1. Checks release asset `digest` (`sha256:...`), `.sha256` binary asset, and **APK SHA-256** lines in release notes (ignoring signing-certificate fingerprints).
  2. Enforces **HTTPS** on all API calls, downloads, and HTTP redirects (`isTrustedHttpsUrl`).
  3. Validates ZIP/APK header magic, `packageName`, downgrade protection (`versionCode`), and certificate compatibility across key rotations (`PackageInfo` + `JarFile` fallback) with recovery actions (*Force Install* / *Share APK*).
- **State & Persistence (`PreferencesRepository`):** Thread-safe Jetpack DataStore preferences with schema v5 JSON import/export that validates numeric bounds (`safeJsonFloat`), filters `JSONObject.NULL`, and strips sensitive fields (`githubUpdateToken`).

### Local Build & Test Commands

Requires **JDK 21** and **Android SDK 36** (`ANDROID_SDK_ROOT` configured, without creating `local.properties`):

```bash
# Build Debug APK
./gradlew :app:assembleDebug --no-daemon

# Run all 14 JVM & Robolectric test suites (Core, Privacy, OTA, i18n, UI, BugHunt regressions)
./gradlew :app:testDebugUnitTest --no-daemon

# Run Android Lint verification
./gradlew :app:lintDebug --no-daemon
```

### Manual GitHub Actions Builds

Releases are triggered manually (no unintended CI runs on every push):
1. Open [**Actions → Build Dot Island APK (Manual) → Run workflow**](https://github.com/Dragon56YT/Dot-Island/actions/workflows/build-apk.yml).
2. Set **`version_name`** (e.g. `1.2`), optional **`version_code`**, **`build_mode`** (`auto` / `debug` / `release`), **`run_tests`**, **`publish_release`**, and custom **`release_notes`**.
3. Add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias `upload`) in **Repository Secrets** for release signing; otherwise the workflow signs with the consistent repository `debug.keystore.base64` so OTA updates preserve signature continuity.

---

## Disclaimer & License

- **Dot Island** is an independent open-source community project and is **not affiliated with or endorsed by Nothing Technology Limited**.
- Created and maintained by **[@Dragon56YT](https://github.com/Dragon56YT)**.
- Licensed under [**CC BY-NC 4.0**](LICENSE).
