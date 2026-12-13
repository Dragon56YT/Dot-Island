# Changelog

All notable changes to **Dot Island** are documented in this file.

---

## [1.3] (Build 7) — 2026-12-13

### Added
- **Android 16 Live Updates (`Notification.ProgressStyle`):** Full extraction of segmented progress bars, milestone points, and indeterminate states via `ProgressNotificationExtractor` (`Notification.Builder.recoverBuilder`), rendered inside capsule cards and synced to rear **Nothing Glyph Progress**.
- **Quick Timer Presets, Inline Rename & 1-Tap Repeat:** Instant `1m`, `5m`, `10m`, and `25m` presets inside the Full Panel; inline timer renaming with localized presets (`Pasta` / `Oven` / `Coffee` across all 6 languages); **Repeat Last Timer** chip; and `+5m Snooze` / `Silence` actions for finished alerts.
- **Interactive Track History & 3-Line Synced Lyrics:** New `LyricsParser` supporting timestamped `.lrc` lines (previous, highlighted active, and next line), expandable full lyrics viewer, 1-tap web lyrics search fallback, and deduplicated 8-track playback history inside the expanded media card.
- **Share-to-Dot-Island Shelf (`ShareToIslandActivity`):** Android Share Sheet target supporting single & multi-item (`EXTRA_STREAM` + `ClipData`) shares to pin URLs, boarding passes, and quick notes directly onto the capsule and Clip Vault.
- **Context-Aware Smart Gestures:** Adaptive double-tap and swipe actions that snooze/silence active or finished timers/alarms or toggle **Mute / Speakerphone** during active calls.
- **Visual Equalizer Styles, Perimeter Pulse Glow & Outdoor High Contrast:** Selectable **Dot Matrix EQ**, **Classic FFT Bars**, and **Capsule Contour Pulse Glow** with a live comparator in Design, plus **High-Contrast Outdoor Mode** (`1.5dp` crisp border + boosted contrast).
- **Dynamic Landscape Cutout Docking (`90° / 270°`) & Fullscreen Shield:** Automatically re-anchors the floating capsule over the true left/right `DisplayCutout` on landscape rotation and suppresses non-critical popups during fullscreen games and PiP video.
- **11 Device Cutout Presets & Geometry Undo Stack:** Added Pixel 8/9, Galaxy S24/S25, OnePlus 12/13, and Standard Center presets alongside Nothing/CMF models, plus a **15-step Geometry Undo stack** in Appearance & Calibrator.
- **Creator Post-Update Feedback Prompt:** One-time non-intrusive modal shown after upgrading to invite user feedback, bug reports, and feature ideas on GitHub.

### Changed & Polished
- Unified interactive phone-bezel preview (`UnifiedIslandPreviewBezel`) across Home, Appearance, Calibrator, and LabTools.
- Added responsive two-pane layouts on `Expanded` screens (tablets/foldables) for `CalibratorScreen` and `LabToolsScreen`.
- Reworked `AppsScreen` rows into collapsible accordions and unified search bars with live match counters and quick filter chips across Apps, Rules, and System.
- Enforced `>= 48dp` minimum touch targets, `ImeAction.Search`/`onDone` keyboard focus clearing, and full `DotIslandMotion.rememberReducedMotion()` compliance.
- Optimized performance via decoupled audio visualizer state flow (`audioVisualizerBandsFlow`) and deferred non-critical DataStore commits.

### Fixed (v1.3 Bug Hunt — 17 Fixes)
- **BH-001:** Fixed `ShareToIslandActivity` cold-start preferences race, scoped lifecycle coroutines, bounded text length (`2048` chars), and handled `ACTION_SEND_MULTIPLE` + `ClipData`.
- **BH-002:** Fixed `UnifiedIslandPreviewBezel` drag commits sending stale `(0f, 0f)` coordinates in Calibrator.
- **BH-003:** Prevented `DotNotificationListenerService` call-decline fallback from selecting `answerAction`.
- **BH-004:** Guarded `OverlayWindowHost` against infinite `addView()` retry loops after attach errors.
- **BH-005:** Fixed inverted horizontal offset sign on right-side landscape `MOVE_SIDE_CUTOUT` docking.
- **BH-006:** Fixed hardware model matcher prefix shadowing between base and `Pro`/`Plus` variants.
- **BH-007 & BH-017:** Fixed Shelf copy fallback when `actionUrl` is blank, hid `Open link` for plain notes, and enforced `http`/`https` + non-blank host validation in `IslandActionDispatcher.onOpenUrl()`.
- **BH-008:** Ensured `SystemHardwareController.stop()` turns off active flashlight/SOS hardware LEDs.
- **BH-009:** Switched `InternalAudioRecorder` elapsed duration from `System.currentTimeMillis()` to monotonic `SystemClock.elapsedRealtime()`.
- **BH-010:** Fixed `finishedSnapshots` cleanup in `InternalTimerEngine.stopTimer()`/`stopAndClear()` and preserved finished status when renaming completed alerts.
- **BH-011:** Recovered real API 36 `Notification.ProgressStyle` segments, points, and indeterminacy via `Notification.Builder.recoverBuilder`.
- **BH-012:** Prevented `burstCount` from inflating `groupedCount` when smart grouping is disabled.
- **BH-013:** Added `weight(1f, fill = false)` and ellipsis truncation in `CompactSplitCapsule` to prevent icon/badge clipping.
- **BH-014:** Added range clamping on `notificationDurationSec`/`autoCollapseSec` and collection/string bounds in schema `v6` `importConfigJson`.
- **BH-015 (SHA):** Preserved `apkFileSha256` inside `OtaDownloadState.PermissionRequired` across unknown-sources permission retries.
- **BH-016:** Initialized `isFastCharging = false` on raw power transition before battery telemetry and synced `lastAppliedSignature` on `sleepHideJob`.

---

## [1.2] (Build 6)

- Extended Media controls (`lyricsLine`, 1-tap Like, queue badge, audio output switcher, Bluetooth battery ring).
- AOD Minimal pure-OLED mode with anti-burn-in pixel shift.
- Modular **Plugin Packs** to disable unused background engines.
- 7 Nothing/CMF device presets + hardware `DisplayCutout` auto-calibration.
- Per-App Auto-Layout profiles (`Follow`, `Hide`, `Mini`, `Full Visualizer`) + configurable compact Double-Tap & Swipe.
- Voice note `.m4a` playback/share/delete with 4s Undo, searchable/filterable Clip Vault & Alert History, 15m/1h Quick Capsule Pause.
- Adaptive `NavigationRail`/dual-pane layouts, Quick Aesthetic Bundles, Support Diagnostics Markdown export, 6 full languages (`EN`, `ES`, `PT-BR`, `FR`, `DE`, `IT`), and OTA/lockscreen security hardening.

---

## [1.1] (Build 5)

- Full decoupled Kotlin Compose localization catalog (`AppStrings`) + Android `values-es/strings.xml`.
- Manual `workflow_dispatch` GitHub Actions APK builder with SHA-256 checksums and automatic GitHub Releases publishing.
- Unified repository references to `Dragon56YT/Dot-Island`.

---

## [1.0] (Build 4)

- Multi-timer engine (up to 4 concurrent timers), Pomodoro with Auto-DND, Internal Audio Recorder, and Multi-Level Torch + SOS.
- Clip Vault + automatic 2FA OTP extractor, Quick Text & Voice replies, Burst Anti-Spam, Keyword Filters, and Essential VIPs.
- Nothing Glyph Interface integration (`GlyphSyncController`) with Glyph Progress Bar, Optimal Charge Alarm, Live Activities parser, Network Speed monitor, JSON backup Export/Import, and GitHub OTA Updater.
