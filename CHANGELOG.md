# Changelog

All notable changes to **Dot Island** are documented in this file.

---

## [1.4] (Build 10) — 2026-12-23

### Added
- **Full Panel Studio & Inline Layout Editor (`FullPanelContent`, `BehaviorScreen`, `DotIslandViewModel`, `IslandActionDispatcher`):** Full customization of `FULL_PANEL` elements — independently show/hide the active count badge, sub-tabs strip, event switcher, quiet pause bar, timer preset strip, and quick tools row; customize timer preset chips (`1m`, `3m`, `5m`, `10m`, `15m`, `25m`, `45m`); toggle and reorder quick tools; reset to defaults; and open an inline editor directly inside the floating panel.
- **Differentiated Rear Glyph Patterns & Per-App Overrides (`GlyphSyncController`, `BehaviorScreen`, `AppsScreen`):** Select independent patterns (`Single Pulse`, `Double Blink`, `Sequential Wave`, `Soft Breath`, `Urgent Strobe`) and intensities (`25%–100%`) for **Calls**, **VIP Messages & Alerts**, and **Deliveries & Timers**, plus per-app pattern overrides in **Apps**.
- **1-Tap Onboarding Setup Presets (`OnboardingScreen`, `IslandPreferences`):** Choose between **Minimal**, **Media & Calls**, or **Full Experience** on Step 2 to configure modules and aesthetics in one tap.

### Changed & Polished
- **Modularized Capsule Architecture:** Split `DotIslandComposable.kt` into dedicated composables under `ui/island/` (`CompactCapsule.kt`, `ExpandedMediaCard.kt`, `ExpandedCallCard.kt`, `ExpandedTimerCard.kt`, `ExpandedNotificationCard.kt`, `FullPanelContent.kt`, `SharedCapsuleComponents.kt`) while preserving all public entry points.
- **Cleaner Home & Collapsible Accordions:** Removed duplicate demo triggers from `HomeScreen` (keeping all demos centralized in `LabToolsScreen`) and grouped secondary/experimental options behind collapsible **"Advanced / Experimental"** accordions in `AppearanceScreen` and `BehaviorScreen` (auto-expanded when searching or filtering).
- **Isolated Niche Packs & Simplified Permissions:** Defaulted `enableNetworkSpeedMonitor` and `enableAudioRecorderModule` to `false` (opt-in via Plugin Packs or the Full Experience onboarding preset) and conditionally hid `RECORD_AUDIO` from `PermissionsScreen` unless the audio recorder or real FFT visualizer is active.
- **UX Polish & QoL Pass:** Added Messaging / Custom quick filter chips, 1-tap empty-search reset, and haptic Glyph pattern preview in `AppsScreen`; live truncated capsule chip preview, character counters, and ephemeral saved confirmation in `QuickReplyPresetsEditorDialog`; brief preview highlight when adjusting geometry/glass sliders in `AppearanceScreen`; active timer summary pill in `LabToolsScreen`; **Copy Latest** and per-row copy in recent notifications (when unredacted); `48dp` minimum touch targets on modal dialogs; IME `Search`/`Done` actions; overflow/truncation guards across cards; refined empty-state/contrast polish; and TalkBack tab semantics in bottom navigation.
- **6-Language i18n Parity (`AppStrings*`):** Complete translations for all v1.4 strings across `EN`, `ES`, `PT-BR`, `FR`, `DE`, and `IT`.

### Fixed (v1.4 Bug Hunt Masiva — 13 Fixes)
- **BUG-001 (`SystemHardwareController`):** Updated `lastCapturedClipText` before `setPrimaryClip()` (with rollback on failure) so re-copying from Clip Vault / Quick Notes never triggers self-recapture.
- **BUG-002 (`InternalAudioRecorder`):** Added collision-safe incremental filename suffixes when starting multiple recordings within the same second.
- **BUG-003 (`PreferencesRepository`):** Prevented `null`/non-object JSON rule maps from wiping existing rules and read values using the original untrimmed JSON key.
- **BUG-004 (`IslandEventManager`, `IslandActionDispatcher`):** Kept notifications visible instead of dismissing/canceling them when launching the app or sending a `PendingIntent` action fails.
- **BUG-005 (`IslandEvent`, `IslandEventManager`, `HomeScreen`, `FullPanelContent`):** Evaluated `isCapsulePaused` against real wall-clock time (`capsulePausedUntilMs > System.currentTimeMillis()`) so pauses never stick after Doze.
- **BUG-006 (`DotIslandApplication`, `IslandEventManager`):** Exposed `hasLoadedPreferences` from `IslandEventManager` so cold-start flows wait for real DataStore emission.
- **BUG-007 (`ProgressNotificationExtractor`):** Changed `extractPointsFromBundle` denominator to `Float` to preserve fractional `ProgressStyle` segment sums in `(0f, 1f)`.
- **BUG-008 (`DotIslandTileService`):** Made Quick Settings tile toggles atomic inside `preferencesRepository.update { ... }`.
- **BUG-009 (`SystemHardwareController`):** Returned `false` from `setTorchStrengthLevel` when flash hardware is unavailable or fails.
- **BUG-010 (`FullPanelContent`):** Keyed `AnimatedContent` branches on an immutable `FullPanelCenterKey` snapshot to prevent abrupt swap flashes during exit transitions.
- **BUG-011 (`DotNotificationListenerService`, `ExpandedTimerCard`):** Preserved last observed duration when external timers pause and rendered live elapsed/remaining times on multi-timer chips.
- **BUG-012 (`CalibratorScreen`, `NothingComponents`, `AppearanceScreen`):** Aligned UI vertical offset slider bounds (`-30f..32f`) with `PreferencesRepository`.
- **BUG-016 (`DotNotificationListenerService`, `IslandActionDispatcher`, `IslandEventManager`):** Guarded `ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE` behind `SDK_INT >= 36` with API 34–35 fallback.

### Fixed (Overlay & Android 17 Stability Guards — 4 Fixes)
- **`OverlayWindowHost.destroy()`:** Detaches the overlay window before advancing `LifecycleRegistry` through `ON_PAUSE → ON_STOP → ON_DESTROY`, preventing Compose teardown/recomposer races.
- **`DotIslandOverlayService`:** Wrapped `startForeground()` in `runCatching` to avoid unhandled `ForegroundServiceStartNotAllowedException` / `SecurityException` crashes on Android 12–17, stopping cleanly and reporting the error via `ATTACH_ERROR`.
- **`DotIslandApplication.refreshOverlayHostStatus()`:** Stopped falsely reporting `ACTIVE_STANDARD` when no standard overlay window is attached — now reports `WAITING_ACCESSIBILITY_BIND` (in `AUTO_HYBRID` when Accessibility is granted but unbound) or `STOPPED`.
- **`DotMatrixComponents` (`computeMilestoneMarkerX`):** Guarded progress milestone marker positioning against narrow canvas widths (`<= 2 * radius`), non-positive widths, and non-finite `Float` values.
- **Regression Coverage:** Added `V14BugHuntMasivaRegressionTest` (8 tests) and `Android17OverlayCrashGuardTest` (5 tests).

### Deprecated Cleanup & Schema Migration
- **API 34+ & Legacy Cleanup:** Removed the deprecated `hideInLandscapeFullscreen` preference field (preserving read-only schema `v7` JSON and DataStore migration to `LandscapeBehavior`) and replaced deprecated calls across main and test suites (`AccessibilityEvent(type)`, `ShadowChoreographer.setFrameDelay(Duration)`, Android 14+ transition/activity launch helpers).

---

## [1.3.2] (Build 9) — 2026-12-13

### Improved (OTA Signing Diagnostics & Seamless Key Migration)
- **Full Copyable Signing SHA-256 & Origin Classification (`GitHubUpdateChecker`, `PermissionsScreen`):** Replaced truncated certificate previews with the full colon-formatted SHA-256 certificate fingerprint + 1-tap **Copy SHA** button, plus an automatic compatibility badge (**GitHub OTA Compatible ✓** vs. **External / AI Studio Key — 1-time switch required**) matched against the repository's canonical `debug.keystore.base64` identity.
- **Pre-Download Mismatch Warning & Smart Multi-APK Asset Selection (`GitHubUpdateChecker`, `OtaUpdatePromptDialog`, `PermissionsScreen`):** Parses `- **Signing Cert SHA-256:**` directly from GitHub Release notes to warn users *before* downloading when keys differ, and filters multi-APK releases to prefer signed `DotIsland-*.apk` builds over unsigned/debug artifacts.
- **1-Tap "Backup JSON + Save APK" & Step-0 Onboarding Restore (`DotIslandViewModel`, `OnboardingScreen`):** On `SignatureMismatch`, a single button now exports the user's JSON configuration backup AND saves the downloaded APK into `Downloads` (`MediaStore.Downloads`, zero storage permissions required). Fresh/reinstalled users can also tap **Restore JSON Backup** right on Onboarding Step 0.

### Added (All-User Welcome & Feature-Ideas Prompt)
- **Localized First-Entry Feedback Dialog (`DotIslandViewModel`, `DotIslandApp`, `AppStrings*`):** Displays a concise, non-intrusive creator feedback & feature-ideas prompt **once on first entry into the main app** for every user (both brand-new installs after onboarding and existing updaters), persisted cleanly via `hasShownWelcomeFeedbackPrompt` across all 6 built-in languages (`EN`, `ES`, `PT-BR`, `FR`, `DE`, `IT`).

### Performance & Battery Optimizations (Low-Power Backend Discipline)
- **Event-Driven Network Speed Monitoring (`NetworkSpeedMonitor`, `IslandEventManager`):** Replaced per-tick `ConnectivityManager` Binder polling with `registerDefaultNetworkCallback`, introduced `1500ms → 4000ms` adaptive idle backoff, and deduplicated identical `NetworkSpeedSnapshot` updates before `StateFlow` emission.
- **Zero-Waste Media & Audio Equalizer Pipeline (`MediaSessionMonitor`, `MediaAudioVisualizerMonitor`, `DotIslandApplication`):** Paused the 1-second media progress ticker whenever the screen is off or the capsule is compact, throttled Bluetooth battery queries to every 15 ticks, quantized progress updates to 64 steps, and added static FFT band thresholds with a `0.015f` deadband so audio visualizer jitter doesn't mutate `IslandState` or recompose the whole capsule.
- **Overlay Layout Slicing, Event-Driven Timers & Early Notification Filtering (`OverlayWindowHost`, `InternalTimerEngine`, `DotNotificationListenerService`):** Projected overlay layout observations into distinct `LayoutPrefsSlice` / `LayoutStateSlice` flows so 1s timers and media ticks never recalculate `WindowManager.LayoutParams`; skipped timer `StateFlow` emission between integer seconds; and deferred heavy `resolveAppIcon(pkg)` Binder/Drawable lookups until after noise, spam, duplicate, and category filters pass.

### Fixed (v1.3.2 Bug Hunt — 10 Fixes)
- **BUG-001 (`InternalAudioRecorder`):** Prevented native `MediaPlayer` leak when `prepare()`/`start()` fails and separated `stop()` vs. `release()` error handling in `stopPlayback()`.
- **BUG-002 (`MediaSessionMonitor`):** Fixed inverted horizontal swipe media track direction in `skipRelative()` so left swipe (`direction < 0`) triggers `skipNext()` and right swipe triggers `skipPrevious()`.
- **BUG-003 (`DotIslandComposable`):** Wired `mediaExpandMode`, `isRenamingTimer`, and `holdInteractiveSubpanel` into `FullPanelContent` so Full Panel lyrics, track history, and inline timer-rename controls respond properly.
- **BUG-004 (`DotIslandViewModel`):** Preserved `_configTransferStatus` and snackbar confirmation when `backupJsonAndSaveApkToDownloads()` saves JSON successfully and falls back to Share Sheet for the APK.
- **BUG-005 (`GitHubUpdateChecker`):** Enforced strict `isTrustedHttpsUrl()` and `shouldAttachGithubAuthHeader()` checks in `fetchFirstReleaseFromList()` and preserved coroutine cancellation (`ensureActive()` + rethrowing `CancellationException`) in `downloadAndVerifyApk()`.
- **BUG-006 (`OverlayWindowHost`):** Pre-applied hidden/non-touchable flags prior to `WindowManager.addView()` to prevent a visible/touchable first-frame flash, and refreshed host status to `IDLE_HIDDEN` when detaching on `hideWhenIdle`.
- **BUG-007 (`SystemBroadcastMonitor`):** Preserved `lastKnownFastCharging` across `ACTION_POWER_CONNECTED` broadcasts so rapid charging badges do not flicker off.
- **BUG-008 (`DotNotificationListenerService`):** Evaluated `FLAG_GROUP_SUMMARY`, `SILENT_NOISE_CATEGORIES`, `SYSTEM_NOISE_PACKAGES` (non-messaging), and `IMPORTANCE_MIN` noise filters *before* `ProgressNotificationExtractor` and `LiveActivityParser`, while keeping `FLAG_ONGOING_EVENT` filtering after them.
- **BUG-009 (`DotIslandTileService`, `DotIslandApplication`, `SystemHardwareController`, `GlyphSyncController`):** Synchronized `DotIslandTileService` toggles with `preferences.first` + `latestSyncedOverlayConfig` so `shouldRunStandardOverlayService()` never races with DataStore propagation, and added coroutine `isActive` guards to SOS/Glyph pulse loops.
- **BUG-010 (`OnboardingScreen`):** Styled JSON read/import error statuses in `NothingRed` instead of success emerald.

---

## [1.3.1] (Build 8) — 2026-12-13

### Fixed (Overlay Flicker & Spontaneous Disappearance Hotfix)
- **Eliminated App-Launch Flicker (`DotIslandAccessibilityService`):** Removed the false-positive `AccessibilityEvent.isFullScreen` trigger (Android sets `isFullScreen = true` on most standard `MATCH_PARENT` Activities while transient dialogs/popups set `false`), preventing the capsule from toggling hidden/visible on every app open or switch.
- **Transient Window Filtering & Narrowed Matchers:** Added `classifyWindowEvent()` + `isTransientNonAppWindow()` to ignore `AlertDialog`/`Dialog`, `PopupWindow`, `Toast`, `SplashScreen`/`StartingWindow`, IME windows, and system `ResolverActivity`/`ChooserActivity`. Tightened PiP detection to explicit tokens (`pictureinpicture`, `pipmenu`, `pipactivity`, `pipwindow`) and real game engines (`UnityPlayerActivity`, `GameActivity`, Unreal, SDL2) so normal apps (e.g., `PipelineActivity`) never trigger fullscreen suppression.
- **Fixed Random Disappearance (`OverlayWindowHost`):** Stopped latching `WindowInsets.Type.statusBars()` visibility on `TYPE_ACCESSIBILITY_OVERLAY` (where Android's Z-order reports `statusBars = false` by default and any transient `true` bounce permanently locked the capsule invisible). Added a `320ms` `Handler` debounce on `TYPE_APPLICATION_OVERLAY` status-bar hiding so brief transition flashes do not blink the capsule.

### Improved (OTA Signature Migration UX)
- **Guided APK Key Migration Flow (`GitHubUpdateChecker`, `DotIslandApp`, `PermissionsScreen`):** Added **Save to Downloads** (`MediaStore.Downloads` API 29+ / Share fallback below API 29) so a downloaded OTA APK survives uninstalling the previous app, plus a 1-tap **Uninstall App** (`ACTION_DELETE`) button, **Share APK**, **Try Installer** (renamed from *Force Install APK*), and **Backup JSON**.
- **Clearer Signature Mismatch Diagnostics & Scrollable OTA Dialog:** Updated `SignatureMismatch` copy across all 6 languages (`EN`, `ES`, `PT-BR`, `FR`, `DE`, `IT`) to explain AI Studio vs. GitHub Actions signing certificate differences and made `OtaUpdatePromptDialog` vertically scrollable on compact displays.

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
