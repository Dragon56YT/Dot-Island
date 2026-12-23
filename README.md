<div align="center">

<img src="IMG.jpg" alt="Dot Island Banner" width="100%" />

# DOT ISLAND

**A native Dynamic Island, Android 16 Live Updates & Glyph Sync capsule for Nothing OS & Android.**  
Turn your camera punch-hole into an interactive, physics-driven hub for calls, music & synced lyrics, timers, 2FA codes, Live Updates, Share Shelf pins, voice notes, and rear Glyph LEDs — **100% on-device, zero telemetry, no accounts.**

[![Version](https://img.shields.io/badge/version-v1.4%20(Build%2010)-D71921?style=for-the-badge)](https://github.com/Dragon56YT/Dot-Island/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose%20M3-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-SDK%2024%20→%2036%20(Android%2016)-3DDC84?style=for-the-badge&logo=android&logoColor=black)](https://developer.android.com)
[![Tests](https://img.shields.io/badge/Tests-25%20Suites%20%2F%20208%20Tests-0A84FF?style=for-the-badge)](#-local-build--test-commands)
[![Languages](https://img.shields.io/badge/Languages-6%20Built--in-111111?style=for-the-badge)](#-community-translations-i18n)
[![License](https://img.shields.io/badge/License-CC%20BY--NC%204.0-white?style=for-the-badge)](LICENSE)

[**Download v1.4 APK**](https://github.com/Dragon56YT/Dot-Island/releases/tag/v1.4) · [**All Releases**](https://github.com/Dragon56YT/Dot-Island/releases) · [**Build Manually**](https://github.com/Dragon56YT/Dot-Island/actions/workflows/build-apk.yml) · [**Report a Bug**](https://github.com/Dragon56YT/Dot-Island/issues/new?template=bug_report.yml) · [**Request Feature**](https://github.com/Dragon56YT/Dot-Island/issues/new?template=feature_request.yml)

---

[What is Dot Island?](#-what-is-dot-island) · [What's New in v1.4](#-whats-new-in-v14) · [Feature Tour](#-feature-tour) · [Install & Permissions](#-installation--android-1416-setup) · [Languages](#-community-translations-i18n) · [Changelog](#-changelog) · [Developer Guide](#-developer--architecture-guide)

</div>

---

## What is Dot Island?

**Dot Island** transforms the dead space around your front camera cutout into a sleek, interactive **Nothing Dot-Matrix pill** (`#000000` pitch black with `Doto` pixel typography and spring physics).

| Why use Dot Island? | How it works |
| :--- | :--- |
| **Interactive at a glance** | Control music, read 3-line synced lyrics, answer or mute calls, inspect segmented deliveries, copy 2FA OTPs, pin Share links, or launch timers without leaving your current app. |
| **Built for Nothing OS & Android 16** | Native **Android 16 `ProgressStyle` Live Updates**, rear **Glyph Progress Bar & VIP pulses**, `90°/270°` rotation cutout docking, and 11 hardware cutout presets. |
| **Zero-cloud privacy & battery discipline** | No internet tracking, no analytics, no accounts, `canRetrieveWindowContent="false"`, modular **Plugin Packs**, and idle sleep detaching. |

---

## What's New in v1.4

> Full-Panel Studio, differentiated Glyph patterns, 1-tap onboarding profiles, cleaner Nothing OS UX & modular architecture building on **v1.3.2 (Build 9)**. See [**CHANGELOG.md**](CHANGELOG.md) for the complete history.

- **Full Panel Studio ("Touch Everything"):** Toggle every strip inside the expanded Full Panel (**active count badge, sub-tabs, event switcher, pause bar, timer presets strip, quick tools row**), customize duration chips (`1m`, `3m`, `5m`, `10m`, `15m`, `25m`, `45m`), pick and reorder up to 4 quick tools (`Focus`, `Torch`, `SOS`, `Rec`, `Clip`, `DND`, `Setup`, `Hide`), or edit inline right from the floating capsule (`Tune` icon).
- **Differentiated Rear Glyph Patterns & Per-App Overrides (`GlyphSyncController`):** Independently configure pulse pattern (`Single Pulse`, `Double Blink`, `Sequential Wave`, `Soft Breath`, `Urgent Strobe`) and LED intensity (`25%–100%`) for **Incoming Calls**, **VIP Messages & Alerts**, and **Deliveries & Timers**, plus override the Glyph pattern per app in **Apps**.
- **1-Tap Onboarding Setup Presets:** Pick your starting profile on Onboarding Step 2 — **Minimal** (ultra-light pill), **Media & Calls** (balanced daily driver), or **Full Experience** (equalizer, live network speed, voice recorder, metaball).
- **Cleaner Home, Lighter Screens & Modular Optional Packs:** Removed duplicate demo triggers from **Home** (keeping all demos in **Lab**), tucked niche experimental switches behind collapsible **"Advanced / Experimental"** accordions in **Design** and **Behavior**, defaulted **Network Speed Monitor** & **Voice Recorder** to off until toggled, and hid `RECORD_AUDIO` from **System** unless an audio module is enabled.
- **Modularized Capsule & Android 14–17 API Modernization:** Split the ~4,600-line `DotIslandComposable.kt` into dedicated components (`CompactCapsule`, `ExpandedMediaCard`, `ExpandedCallCard`, `ExpandedTimerCard`, `ExpandedNotificationCard`, `FullPanelContent`, `SharedCapsuleComponents`), removed legacy `hideInLandscapeFullscreen` field (keeping read-only schema v7 migration), and replaced deprecated transition/window/test APIs.
- **UX Polish & QoL Upgrade:** Added Messaging/Custom quick filter chips, 1-tap empty-search reset, and haptic Glyph pattern previews in **Apps**; live chip preview + ephemeral saved confirmation in the **Quick Reply** editor; subtle preview highlight when tuning geometry/glass sliders in **Design**; active timer summary pill in **Lab**; **Copy Latest** / per-row copy in recent notification history; `48dp` modal touch targets; IME `Search`/`Done` actions; overflow/truncation guards; and TalkBack tab semantics.
- **Stability Hardening (13 Bug Hunt Fixes + 4 Overlay / Android 17 Guards):** Fixed clip self-recapture, same-second recording overwrites, null JSON rule wipes, notification dismissal on failed launch/action, Doze capsule-pause expiry, cold-start preferences sync, fractional `ProgressStyle` points, Quick Settings tile races, `setTorchStrengthLevel` return values, `FullPanelContent` transition snapshots, paused external timers, `-30dp..32dp` vertical calibration alignment, and API 36 activity-start guards; plus safe `OverlayWindowHost` detach-before-destroy ordering, guarded `startForeground()`, accurate `WAITING_ACCESSIBILITY_BIND`/`STOPPED` status reporting, and narrow-width/NaN-safe progress markers.
- **v1.3.2 → v1.3.1 Highlights Included:** Event-driven `NetworkCallback`, deadband equalizer flow, `LayoutPrefsSlice`/`LayoutStateSlice` overlay optimization, OTA SHA-256 diagnostics + 1-tap JSON+APK migration, zero-flicker `AccessibilityService` + `WindowInsets` fix, Android 16 `ProgressStyle`, 3-line synced lyrics, and Share Sheet Shelf.

- **Android 16 Live Updates (`Notification.ProgressStyle`) & Segmented Progress:** Parses native API 36 segmented bars, milestone dots, and indeterminate progress from deliveries, rides, downloads, and system updates — rendered inside the capsule and mirrored to the rear **Nothing Glyph Progress Bar**.
- **1-Tap Timer Presets, Inline Rename & Repeat Last:** Launch **`1m` / `5m` / `10m` / `25m`** timers directly from the Full Panel, rename running or finished timers inline (with localized quick chips like *Pasta / Oven / Coffee*), **+5m Snooze / Silence** finished alerts, or **Repeat Last Timer** in one tap.
- **Interactive Track History & 3-Line Synced Lyrics:** View previous, highlighted active, and upcoming synced `.lrc` lines inside the expanded media card, expand full lyrics, switch across your last **8 tracks** without duplicates, or tap **Search lyrics** if the player omits them.
- **Share-to-Dot-Island Shelf (`ShareToIslandActivity`):** Share links, boarding passes, multi-item `ClipData`, or quick notes straight from Android's **Share Sheet** to pin them onto the island with one-tap **Open Link** (`http`/`https` validated) and **Copy**.
- **Context-Aware Smart Gestures:** Double-tap or swipe gestures adapt to active context — snooze (`+5m`) or silence ringing timers/alarms, or toggle **Call Mute / Speakerphone** during active calls.
- **Dot Matrix EQ, Contour Pulse Glow & Outdoor High Contrast:** Choose between **Classic FFT Bars**, **Dot Matrix EQ**, and **Capsule Contour Pulse Glow**, preview them live in the **Equalizer Comparator**, and enable **High-Contrast Outdoor Mode** (`1.5dp` crisp border + higher opacity) for sunlight legibility.
- **Smart `90° / 270°` Cutout Docking & Fullscreen Game Suppression:** Dynamically re-anchors the floating capsule over the true left or right `DisplayCutout` on landscape rotation and auto-hides intrusive alerts during fullscreen games and PiP video.
- **UX Polish, Performance & 17-Fix Bug Hunt Hardening:** Unified interactive preview bezel across Home, Appearance, Calibrator & Lab; responsive dual-pane tablet/foldable layouts; 15-step geometry Undo stack; collapsible per-app rule accordions; unified search bars with result counters; full `rememberReducedMotion()` compliance; `48dp` touch targets; and 17 stability/security fixes.

---

## Capsule Stages & Gestures at a Glance

```text
  [ COMPACT ]  ──(Event / Swipe)──▶  [ AUTO-EXPANDED ]  ──(Tap)──▶  [ INTERACTIVE ]  ──(Long Press)──▶  [ FULL PANEL ]
   Mini pill around                  Heads-up toast,                  Media + 3-line lyrics,             Standby clock, 4 slots,
   punch-hole or side                segmented progress               call mute/speaker, OTP,            1m/5m/10m/25m timers,
   cutout (2x tap/swipe)             or metaball peek                 Shelf pin & inline rename          Clip Vault, Recs, Alerts
```

---

## Feature Tour

### Visual Capsule & Customization
- **4 Dynamic Stages:** Smooth spring transitions (`ULTRA`, `BALANCED`, `SMOOTH`, custom speed & intensity) between Compact, Auto-Expanded, Interactive Controls, and Full Panel, respecting Android's **Reduce Motion** preference.
- **Metaball Split Pill & 3 Equalizer Modes:** Liquid-bridge node splitting (`enableSplitPill` + `enableLiquidMetaball`), **Dot Matrix EQ**, **Classic FFT Bars**, and **Capsule Contour Pulse Glow** with live **Equalizer Comparator** and album-art tinting.
- **AOD / Lockscreen Pure-OLED & Outdoor Mode:** High-contrast `#000000` / `#FFFFFF` lockscreen capsule with periodic **anti-burn-in pixel shift**, plus **High-Contrast Outdoor Mode** for direct sunlight.
- **3 Densities, 5 Accent Themes & 3 Quick Bundles:** Switch between `Mini`, `Standard`, and `XL` sizes, 5 accent palettes (`Nothing Red`, `Pure White`, `Cyber Amber`, `Matrix Cyan`, `Emerald Pulse`), or apply coordinated bundles in 1 tap (**AMOLED Minimal**, **Nothing Glass**, **Compact Pro**).
- **Unified Live Preview, Undo Stack & 11 Device Cutout Presets:** Consistent `UnifiedIslandPreviewBezel` across Home, Appearance, Calibrator & Lab, a **15-step Geometry Undo stack**, crosshair drag calibration, hardware `DisplayCutout` auto-alignment, and **11 presets** (*Nothing Phone (1), (2), (2a), (2a) Plus, (3a), (3a) Pro, CMF Phone 1, Google Pixel 8/9, Samsung Galaxy S24/S25, OnePlus 12/13, Standard Center*).

### Media, Calls, Live Updates & Smart Context
- **Extended Media Controller + Synced Lyrics + History:** Album art, seekbar, track skip, **3-line synced `.lrc` lyrics window** + full expandable lyrics drawer + **Search lyrics**, **Track History (last 8)**, **1-tap Like**, **Quick Audio Output Switcher**, and **Bluetooth Battery Ring**.
- **Android 16 `ProgressStyle` & Live Activities:** Native segmented progress + milestones for rides/deliveries (Uber, Glovo, parcels), flights, sports scores, downloads, and system updates — synced to **Glyph Progress**.
- **Calls & Turn-by-Turn GPS:** Answer/decline/end controls with elapsed timer, in-capsule **Mute** & **Speaker** toggles, and directional GPS banners.
- **Smart Landscape (`90° / 270°`) & Fullscreen Shield:** Automatically docks to the physical side cutout in landscape and suppresses non-critical popups during fullscreen games or PiP.
- **System HUDs & Telemetry:** Live edge-swipe **Volume (left)** and **Brightness (right)** overlays, **Network Speed Monitor** (`Rx/Tx`), Ringer/DND banners, and **Optimal Charge Alarm** (`70%–100%`).

### Productivity, Privacy & Smart Notifications
- **Multi-Timer + Stopwatch + Pomodoro + Quick Presets:** Up to **4 concurrent timers**, **1m / 5m / 10m / 25m** Full Panel presets, **inline timer renaming** (*Pasta / Oven / Coffee*), **Repeat Last Timer**, **+5m Snooze / Silence** on finished alerts, and **25/5 Pomodoro** with **Auto-DND**.
- **Share Shelf Drop Zone & Clip Vault:** Pin URLs, boarding passes, or quick notes straight from Android's **Share Sheet** (`ShareToIslandActivity`), alongside automatic **2FA OTP** extraction and a searchable/filterable **5-item Clip Vault** (with 4s Undo).
- **Internal Voice Recorder (`.m4a`):** Monotonic-clock (`elapsedRealtime`) recording from the capsule or LabTools with **play, share, and Undo delete** directly inside the Full Panel.
- **Quick Text & Voice Replies:** Editable localized quick-reply chips, inline keyboard input, and voice dictation (`VoiceReplyActivity`).
- **"Solo Island" Shield, Essential VIPs & Hardened Lockscreen Privacy:** Suppresses duplicate system heads-up banners, filters spam keywords, throttles bursts, pins VIP apps/contacts with rear Glyph pulses, and strictly gates sensitive content against live `KeyguardManager` checks while locked.

### Modular Control & Adaptive UI
- **Plugin Packs:** Independently toggle background engines (*Calls, Navigation, Media, Live Activities, Timers, Voice Recorder, Battery & Bluetooth, Network Speed*).
- **Searchable Per-App Accordion & Auto-Layout Profiles:** Collapsible per-app rule cards (`AppsScreen`) with **Global / Solo Island / Blocked** rules, **VIP** toggles, and per-app capsule profiles (**Follow Global**, **Hide in App**, **Mini Capsule**, **Full Visualizer**).
- **Tablet & Foldable Two-Pane UI:** Uses `WindowSizeClass` for side `NavigationRail` and dual-pane `Calibrator` / `LabTools` layouts on `Expanded` screens.
- **System, Schema v7 JSON Backup, Diagnostics & Secure OTA:** Export/import full settings JSON (strictly bounded, excluding tokens), inspect the live **Quick Diagnostics Snapshot**, copy Markdown **Support Diagnostics**, and update safely via **GitHub OTA** with SHA-256 + signing-cert checks.

---

## Installation & Android 14–16 Setup

1. Download `DotIsland-v1.4.apk` (and optional `.sha256`) from [**Releases (v1.4)**](https://github.com/Dragon56YT/Dot-Island/releases/tag/v1.4).
2. *(Optional)* Verify file integrity: `sha256sum -c DotIsland-v1.4.apk.sha256`
3. Install the APK and open **Dot Island** — follow the **Onboarding Wizard** (or tap **Restore JSON Backup** directly on Step 0).

### Android 14–16 Notice: "Allow Restricted Settings"
Android restricts **Accessibility** and **Notification Listener** permissions on sideloaded APKs by default:
1. Long-press the **Dot Island** icon in your launcher → **App info (ⓘ)**.
2. Tap the **⋮** menu (top-right) → **Allow restricted settings**.
3. Return to **Dot Island → System** and grant **Above Status Bar (Accessibility)** and **Notification Access**.

> **Switching signing keys?** If you previously installed an APK from AI Studio or a local build with a different keystore, tap **Backup JSON + Save APK** in the OTA dialog (or **System**) → **Uninstall App** → install `DotIsland-v1.4.apk` from your Downloads folder → tap **Restore JSON Backup** on Step 0. Sticking to GitHub Releases from then on keeps every future OTA update seamless.

---

## Community Translations (i18n)

Dot Island v1.4 includes **6 built-in languages** across the entire UI, floating capsule, dates, quick replies, timer rename presets, and keyword presets:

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

> Full release history is also tracked in [**CHANGELOG.md**](CHANGELOG.md).

<details open>
<summary><b>v1.4 (Build 10) — Full Panel Studio, Differentiated Glyph Patterns, Onboarding Presets & Modular UX</b></summary>

- **Full Panel Studio & Inline Layout Editor:** Toggle individual Full Panel strips (`Header Count`, `Sub-Tabs`, `Event Switcher`, `Pause Bar`, `Timer Presets`, `Quick Tools`), pick timer duration chips, toggle & reorder quick tools, and edit right from the capsule or **Behavior → Full Panel Studio**.
- **Differentiated Rear Glyph Patterns:** Custom pattern (`Single Pulse`, `Double Blink`, `Sequential Wave`, `Soft Breath`, `Urgent Strobe`) and intensity (`25%–100%`) per event context (**Calls**, **VIP Messages**, **Deliveries & Timers**) plus per-app pattern overrides in **Apps**.
- **1-Tap Onboarding Setup Presets:** Choose **Minimal**, **Media & Calls**, or **Full Experience** during onboarding.
- **Cleaner Home & Collapsible Accordions:** Removed duplicate quick demos from **Home** (kept in **Lab**), collapsed advanced options under **"Advanced / Experimental"** accordions in **Design** & **Behavior**, defaulted niche packs (`NetworkSpeedMonitor`, `AudioRecorderModule`) to disabled, and conditionally gated `RECORD_AUDIO` in **System**.
- **Modular Capsule Refactor & API Cleanup:** Split `DotIslandComposable.kt` into dedicated components (`CompactCapsule`, `ExpandedMediaCard`, `ExpandedCallCard`, `ExpandedTimerCard`, `ExpandedNotificationCard`, `FullPanelContent`, `SharedCapsuleComponents`), removed legacy `hideInLandscapeFullscreen` field (keeping schema `v7` JSON read migration), and updated deprecated APIs.
- **UX Polish & QoL Pass:** Quick category chips (`Messaging` / `Custom`), 1-tap search reset, and Glyph haptic previews in **Apps**; live chip preview + saved banner in the **Quick Reply** editor; brief preview border highlight when adjusting geometry/glass sliders; active timer pill in **Lab** header; **Copy Latest** / per-row copy for unredacted notification history; `48dp` dialog touch targets; IME `Search`/`Done` actions; truncation guards; and TalkBack tab semantics.
- **13 Bug Hunt Fixes + 4 Overlay / Android 17 Stability Guards:** Fixed clip vault self-recapture (`BUG-001`), same-second recording overwrite (`BUG-002`), JSON null rule wipe & untrimmed keys (`BUG-003`), lost notification on failed launch/action (`BUG-004`), Doze capsule pause stuck (`BUG-005`), cold-start prefs race (`BUG-006`), fractional `ProgressStyle` weights (`BUG-007`), Quick Settings tile race (`BUG-008`), `setTorchStrengthLevel` return value (`BUG-009`), `FullPanelContent` exit-transition snapshot (`BUG-010`), paused external timer retention (`BUG-011`), `-30dp..32dp` vertical calibration range (`BUG-012`), and API 36 `MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE` guard (`BUG-016`); plus safe detach-before-`DESTROYED` ordering in `OverlayWindowHost`, `runCatching` `startForeground()` handling in `DotIslandOverlayService`, accurate `WAITING_ACCESSIBILITY_BIND`/`STOPPED` diagnostics instead of false `ACTIVE_STANDARD`, and narrow/NaN-safe milestone marker math in `DotMatrixComponents`.

</details>

<details>
<summary><b>v1.3.2 (Build 9) — Performance, Battery Discipline, OTA Signing UX, Welcome Prompt & 10 Bug-Hunt Fixes</b></summary>

- **Backend Battery & Fluidity Optimizations:** Switched `NetworkSpeedMonitor` to `ConnectivityManager.NetworkCallback` with `1.5s → 4s` adaptive backoff and duplicate filtering; paused `MediaSessionMonitor` ticks while compact or screen-off; isolated `audioVisualizerBandsFlow` with a `0.015f` deadband; added distinct `LayoutPrefsSlice`/`LayoutStateSlice` in `OverlayWindowHost`; skipped sub-second timer `StateFlow` churn; and deferred notification `resolveAppIcon()` lookups until post-filter events.
- **OTA Key Diagnostics & 1-Tap Migration:** Displays the full copyable SHA-256 certificate + origin compatibility badge, warns before download when release signing keys differ, adds **1-tap Backup JSON + Save APK**, and puts **Restore JSON Backup** directly on Onboarding Step 0.
- **One-Time First-Entry Feedback Prompt:** Localized creator feedback & feature-ideas modal shown once upon first entering the main app across all 6 languages.
- **10 Bug-Hunt Stability & Security Fixes:** Fixed `InternalAudioRecorder` player leak/stop release (`BUG-001`), `MediaSessionMonitor.skipRelative` swipe direction (`BUG-002`), `FULL_PANEL` lyrics/history/timer-rename chip wiring (`BUG-003`), `backupJsonAndSaveApkToDownloads` Share fallback confirmation (`BUG-004`), `GitHubUpdateChecker` release-list HTTPS/host validation + cancellation propagation (`BUG-005`), `OverlayWindowHost` zero-flash pre-attach & `IDLE_HIDDEN` status sync (`BUG-006`), `ACTION_POWER_CONNECTED` fast-charging preservation (`BUG-007`), early group/system/service/`IMPORTANCE_MIN` notification filtering (`BUG-008`), `DotIslandTileService` DataStore race + hardware/Glyph loop `isActive` guards (`BUG-009`), and Onboarding JSON error tinting (`BUG-010`).

</details>

<details>
<summary><b>v1.3.1 (Build 8) — Stability Hotfix: Zero-Flicker Overlay, Persistent Visibility & Guided OTA Migration</b></summary>

- **Fixed App-Launch Flicker (`DotIslandAccessibilityService`):** Removed false-positive `event.isFullScreen` triggers (Android sets `isFullScreen = true` on most normal `MATCH_PARENT` Activities), added `classifyWindowEvent()` + `isTransientNonAppWindow()` to ignore transient dialogs (`AlertDialog`/`Dialog`), `PopupWindow`, `Toast`, `SplashScreen`, IMEs, and `ResolverActivity`/`ChooserActivity`, and tightened PiP (`pictureinpicture`, `pipmenu`, `pipactivity`, `pipwindow`) and game (`UnityPlayerActivity`, `GameActivity`, Unreal, SDL2) tokens.
- **Fixed Spontaneous Disappearance (`OverlayWindowHost`):** Stopped reading unreliable `WindowInsets.Type.statusBars()` Z-order visibility on `TYPE_ACCESSIBILITY_OVERLAY` (which caused permanent invisible latches after transient bounces), and added a `320ms` `Handler` debounce on `TYPE_APPLICATION_OVERLAY` fullscreen transitions.
- **Guided OTA Key Migration (`GitHubUpdateChecker`, `DotIslandApp`, `PermissionsScreen`):** Added **Save to Downloads** (`MediaStore.Downloads` so the APK survives uninstalling the old build), **1-tap Uninstall App** (`ACTION_DELETE`), scrollable `OtaUpdatePromptDialog`, and clarified AI Studio vs. GitHub Release signing-key guidance across all 6 languages.

</details>

<details>
<summary><b>v1.3 (Build 7) — Android 16 Live Updates, Share Shelf, 3-Line Synced Lyrics, Smart Gestures, Visual Polish & Bug Hunt</b></summary>

- **Android 16 `ProgressStyle` & Segmented Live Updates:** Full extraction of `Notification.ProgressStyle` segments, milestone points, and indeterminate progress (`ProgressNotificationExtractor`), rendered inside Live Activity & download cards and synced to rear **Glyph Progress**.
- **Quick Timers, Inline Rename & 1-Tap Repeat:** `1m`, `5m`, `10m`, and `25m` quick presets inside the Full Panel, inline timer renaming with localized presets (`Pasta` / `Oven` / `Coffee`), **Repeat Last Timer**, and `+5m Snooze` / `Silence` actions on finished alerts.
- **Track History & 3-Line Synced Lyrics (`LyricsParser`):** Deduplicated 8-track media history, 3-line timestamped `.lrc` lyrics window (previous / highlighted current / next), expandable full lyrics panel, and 1-tap web lyrics search fallback.
- **Share-to-Dot-Island Shelf (`ShareToIslandActivity`):** Android Share Sheet target supporting single & multi-item shares (`EXTRA_STREAM` + `ClipData`) to pin links, boarding passes, and notes into the capsule and Clip Vault.
- **Context-Aware Smart Gestures:** Double-tap and swipe actions dynamically snooze/silence finished timers & alarms or toggle call **Mute / Speaker** during active calls.
- **New Equalizer Modes, Perimeter Pulse Glow & Outdoor Mode:** Choose **Dot Matrix EQ**, **Classic FFT**, or **Capsule Contour Pulse Glow** (with live comparator in Design), plus **High-Contrast Outdoor Mode**.
- **Smart `90° / 270°` Cutout Docking & Fullscreen Suppression:** Auto-anchors onto the real left/right `DisplayCutout` in landscape rotations and hides intrusive alerts during fullscreen games and PiP video.
- **Ergonomics, Performance & Adaptive UI:** Unified `UnifiedIslandPreviewBezel` across Home/Design/Calibrator/Lab, two-pane tablet/foldable layouts (`Calibrator` & `LabTools`), 15-step geometry Undo stack, collapsible `AppsScreen` rule accordions, unified search bars with match counters, **11 cutout presets** (adding Pixel 8/9, Galaxy S24/S25, OnePlus 12/13), `48dp` touch targets, `rememberReducedMotion()` compliance, deferred DataStore updates for smooth sliders, and a one-time post-update creator feedback prompt.
- **v1.3 Bug Hunt Hardening (17 fixes):** Fixed `ShareToIslandActivity` cold-start prefs race & unbounded text/multi-URIs, fixed Calibrator drag commit coordinates, fixed call decline fallback selecting `answerAction`, prevented infinite `OverlayWindowHost.addView()` retry loops, synced `sleepHideJob` visibility cache, fixed right-side landscape offset sign, fixed `Pro`/`Plus` model preset prefix shadowing, enforced strict `http`/`https` validation on Shelf `onOpenUrl` + fallback copy text, turned off hardware torch/SOS on `stop()`, switched audio recorder duration to `elapsedRealtime()`, fixed `finishedSnapshots` leak & renamed finished timer labels, fixed burst vs. grouping badge flag, added `CompactSplitCapsule` ellipsis weights, bounded schema `v6` JSON imports & `DataStore` durations, and preserved `expectedFileSha256` across OTA permission prompts.

</details>

<details>
<summary><b>v1.2 (Build 6) — Context Auto-Layout, Media Lyrics, AOD Minimal, 6 Languages, UX Polish & Bug Hunt Hardening</b></summary>

- **Extended Media Controls:** Synced lyrics line (`lyricsLine`), 1-tap Favorite toggle, queue badge, quick audio output switcher, and compact Bluetooth battery percentage ring.
- **AOD Minimal Mode:** Pure pitch-black/white lockscreen pill with periodic anti-burn-in shift.
- **Plugin Packs:** Modular switches to completely disable unused background engines (Calls, Navigation, Media, Live Activities, Timers, Voice Recorder, Battery/BT, Network Speed).
- **Nothing Multi-Device Presets & Auto-Calibration:** Automatic `DisplayCutout` alignment + 7 Nothing/CMF hardware presets.
- **Per-App Auto-Layout & Compact Gestures:** Automatic per-app visibility/density profiles (`Follow`, `Hide`, `Mini`, `Full Visualizer`), configurable Double-Tap, and Horizontal Swipe on the compact pill.
- **Voice Notes & Clip Vault UX:** Built-in `.m4a` playback/share/delete in Full Panel & Home, Clip Vault search & category filters (`All`/`OTP`/`Notes`), alert history filters, 4s **Undo** on deletions/clear, and **15m / 1h Quick Capsule Pause**.
- **Adaptive Layout & Community Support:** Responsive `NavigationRail` + dual-pane views (`Compact`/`Medium`/`Expanded`), Appearance **Quick Bundles**, pinned live preview, search bars in Behavior & System, centralized `SnackbarHost`, **Support Diagnostics** Markdown export, and **6 full languages (`EN`, `ES`, `PT-BR`, `FR`, `DE`, `IT`)**.
- **OTA & Security Bug Hunt Fixes:** Hardened SHA-256 verification, strict HTTPS OTA fetches, live `KeyguardManager` lockscreen gating, null-safe JSON imports, `MediaAudioVisualizerMonitor` stop race fix, and multi-locale Standby date fixes.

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
├── ShareToIslandActivity.kt       # Android Share Sheet receiver (single & multi-item Shelf pin)
├── core/
│   ├── engine/
│   │   └── IslandEventManager.kt  # Priority queue, stage FSM, media history, Shelf, Clip Vault, demos
│   └── system/                    # NotificationListener, ProgressNotificationExtractor (API 36),
│                                  # MediaSessionMonitor, LyricsParser, MediaAudioVisualizerMonitor,
│                                  # InternalAudioRecorder, InternalTimerEngine, SystemHardwareController,
│                                  # SystemBroadcastMonitor, NetworkSpeedMonitor, GlyphSyncController,
│                                  # DeviceCutoutCalibrator, GitHubUpdateChecker, LiveActivityParser,
│                                  # OtpCodeExtractor, DiagnosticsFormatter, InstalledAppsRepository
├── data/prefs/                    # IslandPreferences + PreferencesRepository (DataStore + schema v7 JSON)
├── domain/model/                  # Immutable IslandState, IslandStage, IslandEvent sealed classes
├── overlay/                       # OverlayWindowHost, OverlayPositionCalculator, AccessibilityService,
│                                  # OverlayService, IslandActionDispatcher, DotIslandTileService, VoiceReplyActivity
└── ui/
    ├── i18n/                      # AppLanguage + AppStrings + EN/ES/PT-BR/FR/DE/IT catalogs
    ├── island/                    # DotIslandCapsule, CompactCapsule, Expanded*Card, FullPanelContent,
    │                              # SharedCapsuleComponents, CompactSplitCapsule, DotIslandMotion, DotMatrixComponents
    ├── screens/                   # Home, Appearance, Behavior, Apps, LabTools, Calibrator, Permissions, Onboarding
    ├── components/                # UnifiedIslandPreviewBezel, Nothing dot-matrix cards, sliders, chips, PermissionWizardCard
    ├── theme/                     # Theme, Color, Doto/SpaceGrotesk/JetBrainsMono typography
    └── viewmodel/                 # DotIslandViewModel (optimistic slider commits, 15-step geometry Undo, snackbars, OTA)
```

### Technical Highlights

- **Hybrid Overlay Architecture (`OverlayWindowHost`):** Supports `AUTO_HYBRID`, `ACCESSIBILITY_OVERLAY` (`TYPE_ACCESSIBILITY_OVERLAY` via `DotIslandAccessibilityService` to render above status bar/cutout), `APPLICATION_OVERLAY`, and `BELOW_STATUS_BAR`. Dynamically tracks `90° / 270°` `DisplayCutout` positions (`OverlayPositionCalculator`), manages `FLAG_NOT_FOCUSABLE` / `FLAG_NOT_TOUCHABLE` / `FLAG_BLUR_BEHIND`, and guards against repeated `addView()` failure loops.
- **OTA Security & Multi-Cert Support (`GitHubUpdateChecker`):**
  1. Checks release asset `digest` (`sha256:...`), `.sha256` binary asset, and **APK SHA-256** lines in release notes (ignoring signing-certificate fingerprints) and preserves `expectedFileSha256` across permission retries.
  2. Enforces **HTTPS** on all API calls, downloads, and HTTP redirects (`isTrustedHttpsUrl`).
  3. Validates ZIP/APK header magic, `packageName`, downgrade protection (`versionCode`), and certificate compatibility across key rotations (`PackageInfo` + `JarFile` fallback) with recovery actions (*Save to Downloads* / *Share APK* / *Uninstall App* / *Try Installer* / *Backup JSON*).
- **State & Persistence (`PreferencesRepository`):** Thread-safe Jetpack DataStore preferences with schema **v7** JSON import/export that clamps numeric bounds (`safeJsonFloat`, `coerceIn`), caps collection lengths, filters `JSONObject.NULL`, and strips sensitive fields (`githubUpdateToken`).

### Local Build & Test Commands

Requires **JDK 21** and **Android SDK 36** (`ANDROID_SDK_ROOT` configured, without creating `local.properties`):

```bash
# Build Debug APK
./gradlew :app:assembleDebug --no-daemon

# Run all 25 JVM & Robolectric test suites (Core, v1.3–v1.4 Features, QoL, Privacy, OTA, i18n, UI, Stability & Overlay Crash Guards)
./gradlew :app:testDebugUnitTest --max-workers=1 --no-daemon

# Run Android Lint verification
./gradlew :app:lintDebug --no-daemon
```

### Manual GitHub Actions Builds

Releases are triggered manually (no unintended CI runs on every push):
1. Open [**Actions → Build Dot Island APK (Manual) → Run workflow**](https://github.com/Dragon56YT/Dot-Island/actions/workflows/build-apk.yml).
2. Set **`version_name`** (e.g. `1.4`), optional **`version_code`**, **`build_mode`** (`auto` / `debug` / `release`), **`run_tests`**, **`publish_release`**, and custom **`release_notes`**.
3. Add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (alias `upload`) in **Repository Secrets** for release signing; otherwise the workflow signs with the consistent repository `debug.keystore.base64` so OTA updates preserve signature continuity.

---

## Feedback, Ideas & Support

Dot Island is built independently with community input! If you spot a bug, have an alignment preset for your phone, or want to suggest features for **v1.5 / v2.0**, please open an issue using the templates in [**Issues**](https://github.com/Dragon56YT/Dot-Island/issues) (and attach **System → Copy Diagnostics** for bug reports).

---

## Disclaimer & License

- **Dot Island** is an independent open-source community project and is **not affiliated with or endorsed by Nothing Technology Limited**.
- Created and maintained by **[@Dragon56YT](https://github.com/Dragon56YT)**.
- Licensed under [**CC BY-NC 4.0**](LICENSE).
