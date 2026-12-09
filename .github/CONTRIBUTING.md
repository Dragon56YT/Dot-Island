# Contributing to Dot Island

Thanks for your interest in improving **Dot Island**! Every contribution—bug reports, translations, hardware cutout presets, or Kotlin/Compose PRs—is welcome.

---

## Development Requirements

- **JDK**: 21 (Temurin recommended)
- **Android SDK**: `compileSdk = 36` (minor API level 1), `targetSdk = 36`, `minSdk = 24`
- **Build System**: Gradle Kotlin DSL (`9.3.1`)

> **Important:** Never commit `local.properties`, real keystores (`*.jks`, `*.keystore`), or `.env` secrets. The container and CI use `ANDROID_SDK_ROOT` / `ANDROID_HOME` and `debug.keystore.base64` (or GitHub Actions release secrets).

---

## Local Build & Verification

```bash
# 1. Build Debug APK
./gradlew :app:assembleDebug --no-daemon

# 2. Run the full unit & Robolectric test suite (14 suites)
./gradlew :app:testDebugUnitTest --no-daemon

# 3. Run Android Lint checks
./gradlew :app:lintDebug --no-daemon
```

---

## Architecture Map

```text
app/src/main/java/com/example/
├── DotIslandApplication.kt        # Process-wide orchestrator & lifecycle wiring
├── MainActivity.kt                # Single-activity Material 3 Compose host
├── core/
│   ├── engine/                    # IslandEventManager (priority, queue, stage state machine)
│   └── system/                    # Monitors & engines (NotificationListener, Media, Visualizer,
│                                  # Recorder, Timer/Pomodoro, NetworkSpeed, GlyphSync, Cutout, OTA)
├── data/prefs/                    # PreferencesRepository (DataStore + schema v5 JSON backup)
├── domain/model/                  # Immutable IslandState, IslandStage, IslandEvent sealed hierarchy
├── overlay/                       # OverlayWindowHost, OverlayPositionCalculator, Accessibility &
│                                  # Foreground Services, ActionDispatcher, TileService, VoiceReply
└── ui/
    ├── i18n/                      # AppLanguage + decoupled catalogs (EN, ES, PT-BR, FR, DE, IT)
    ├── island/                    # Floating capsule composables, Split Pill, Standby, Clip Vault, Recs
    ├── screens/                   # Home, Appearance, Behavior, Apps, LabTools, Calibrator, System, Onboarding
    ├── components/                # Shared Nothing dot-matrix cards, bezel preview, sliders, chips
    ├── theme/                     # Color, Typography (Doto / Space Grotesk / JetBrains Mono), Theme
    └── viewmodel/                 # DotIslandViewModel (optimistic slider flush, snackbars, undo jobs)
```

---

## Adding a Community Translation (i18n)

Dot Island stores all strings cleanly per language inside `app/src/main/java/com/example/ui/i18n/`:

1. Copy `AppStringsEn.kt` to `AppStrings<Code>.kt` (e.g. `AppStringsJa.kt`, `AppStringsNl.kt`).
2. Translate every field and lambda inside `AppStrings(...)`, keeping format placeholders (`%s`, counts, filenames, versions) intact.
3. Add the language enum entry in `AppLanguage.kt` with its BCP-47 tag and `locale()`.
4. Register the new catalog inside `AppStrings.kt` (`AppStringsCatalog.forLanguage(...)`).
5. Run `./gradlew :app:testDebugUnitTest --tests "com.example.LanguageLocalizationTest" --no-daemon` to verify all keys and formatting checks pass.

---

## Code & UI Guidelines

- **Privacy first**: Never send user data, notification payloads, or clipboard content over the network.
- **Lockscreen safety**: Gate any private action (OTP copy, Clip Vault, quick replies, recordings, full panel) with live `KeyguardManager` checks when `privacyMaskOnLockscreen` is enabled.
- **Accessibility & Compose**: Keep interactive touch targets at `>= 48.dp`, assign descriptive `contentDescription`, and preserve existing `Modifier.testTag(...)` identifiers used by Robolectric UI tests.
- **No unverified regressions**: Add regression tests inside `app/src/test/java/com/example/` for new logic or bug fixes.
