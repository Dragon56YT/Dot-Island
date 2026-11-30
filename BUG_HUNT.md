# 🐛 BUG HUNT MASIVA — Dot Island v1.0 (`com.aistudio.dotisland.nx3a7q`)

---

## FASE 0 — MAPA DEL PROYECTO Y CHECKLISTS

### 1. Stack, módulos y persistencia
- **Lenguaje / UI**: Kotlin + Jetpack Compose + Material Design 3 + AndroidX DataStore Preferences (`dot_island_prefs`) + Navigation (`Screen` enum en `DotIslandApp.kt`) + Servicios Android (`DotNotificationListenerService`, `DotIslandOverlayService`, `DotIslandAccessibilityService`, `DotIslandTileService`) + `VoiceReplyActivity`.
- **Hardware / SDKs**: Reflexión sobre Nothing Ketchum SDK (`com.nothing.ketchum.GlyphManager`, `Common.is24111`, `Glyph.Code_24111`) para Phone (3a); `CameraManager.TorchCallback` + `turnOnTorchWithStrengthLevel` (API 33+); `AudioManager` / `Visualizer` (API 29+/31+); `MediaSessionManager`; `TrafficStats`; `BatteryManager`; `Vibrator` / `VibratorManager`.
- **Persistencia**:
  - **Disco (DataStore Preferences)**: `PreferencesRepository` (geometría, tema, animaciones, comportamiento de cola/supresión, reglas por app, filtros por palabra, atajos Standby, respuestas rápidas, Glyph sync/barra de progreso, Essential VIP packages/senders, alarma de carga óptima, Clip Vault, anti-ráfagas, Live Activities, monitor de red, slug/token OTA).
  - **En memoria (`StateFlow`)**: `IslandEventManager.state` (`IslandState`), `InternalTimerEngine.snapshot`/`snapshots`, `InternalAudioRecorder.snapshot`, `DotIslandApplication.overlayHostStatus`/`overlayHostError`.
- **Flujos de navegación y puntos de entrada**:
  - `MainActivity` -> `OnboardingScreen` o `DotIslandApp` (`Inicio`, `Apariencia`, `Comportamiento`, `Lab & Tools`, `Permisos`; subpantallas `CalibratorScreen`, `AppsScreen`).
  - `OverlayWindowHost` (`DotIslandOverlayService` y `DotIslandAccessibilityService`) -> `DotIslandCapsule` (`COMPACT`, `AUTO_EXPANDED`, `INTERACTIVE_EXPANDED`, `FULL_PANEL`).
  - `DotNotificationListenerService` -> parsers de Llamadas, Navegación, Temporizador externo, Alarma, Live Activities (Deportes/Vuelos/Paquetes), Descargas, Notificaciones + OTP + Anti-ráfagas + Solo Isla.

### 2. Inventario de features y checklists activos (Cobertura estimada: ~88% estático / ~72% dinámico Robolectric)
- **A. Cápsula y UI flotante**: Compacto (estándar + Split Pill + Metaball), Auto-expandido, Expandido interactivo, Panel completo (Standby + Avisos + Clip Vault), Calibrador visual, Vista previa móvil en vivo, Gestos tap/long-press/swipe/bordes.
- **B. Hardware Nothing (3a) & Glyph**: Progreso en tiempo real en LEDs Glyph (`displayProgress`), Essential Notifications VIP (`essentialPackages` / `essentialSenders`), Alarma de carga óptima (`70%-100%`), Linterna con intensidad + Estrobo SOS.
- **C. Productividad**: Múltiples temporizadores simultáneos (hasta 4 + swipe horizontal), Pomodoro 25/5 con Auto-DND, Cronómetro, Clip Vault (últimos 5 clips/OTP/notas rápidas, oculto en bloqueo), Grabadora de audio M4A.
- **D. Notificaciones y Privacidad**: Detector OTP 2FA, Agrupación `+N`, Resumen anti-ráfagas (30s), Live Activities (Deportes, Paquetes, Vuelos), Reglas por app + filtros por palabra, Modo Solo Isla, Privacidad en bloqueo (`privacyMaskOnLockscreen`, `hideOnLockscreen`), Respuestas rápidas inline y por voz (`VoiceReplyActivity`).
- **E. Sistema y OTA**: Auditoría de permisos + guía permisos restringidos, Export/Import JSON de configuración, Comprobación/descarga/verificación SHA-256 e instalador OTA desde GitHub Releases.

---

## FASE 1A — ESTADO BASE DE COMPILACIÓN, LINT Y TESTS
- **`compile_applet`**: OK (sin modificaciones previas).
- **`lint_applet`**: OK (sin modificaciones previas).
- **Suite Robolectric base (`task-698`, `--rerun-tasks`)**: **80/81 tests pasaron (2m 24s)**. 1 fallo intermitente (`ExampleRobolectricTest > muteNotificationPackage removes active notifications and persists blocklist`: `TimeoutCancellationException` esperando emisión de DataStore bajo carga secuencial de 81 tests). `LockscreenAndPrivacyTest` falló en `task-517` bajo contención y pasó **7/7 en 15.5s** al ejecutarse aislado (`task-672`).

---

## FASE 2, FASE 3 & FASE 4 — LISTA CONSOLIDADA DE BUGS (AGRUPADA Y ORDENADA POR SEVERIDAD)

### 🔴 Críticos

#### [BUG-001] Parar un temporizador congela todos los demás temporizadores activos
- **Severidad**: 🔴 Crítico
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_001` tras la corrección)
- **Archivo / Causa raíz**: `InternalTimerEngine.kt` (`stopTimer`, `advancePomodoroOrFinish`, `finishTimersFromTicker`) — se evita incrementar `tickerGeneration` cuando `tickerJob?.isActive == true` para no matar el ticker compartido con otros temporizadores activos.

#### [BUG-002] `PreferencesRepository.importConfigJson` acepta `NaN` en floats y desalinea rangos respecto a los sliders
- **Severidad**: 🔴 Crítico
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_002` tras la corrección)
- **Archivo / Causa raíz**: `PreferencesRepository.kt` (`safeFloat`, `safeJsonFloat`, `update`, `mapPrefs`, `importConfigJson`) — rechaza `NaN`/`Infinity` mediante `isFinite()` y alinea los límites de `compactHeightDp` (`28f..48f`), `cornerRadiusDp` (`12f..36f`) y `verticalOffsetDp` (`-30f..32f`) con `AppearanceScreen`.

---

### 🟠 Altos

#### [BUG-003] `DotIslandApplication` apaga la barra LED Glyph de progreso en cuanto se apaga la pantalla
- **Severidad**: 🟠 Alto
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_003` tras la corrección)
- **Archivo / Causa raíz**: `DotIslandApplication.kt` — eliminada la restricción `&& state.isScreenInteractive` al calcular el progreso Glyph para mantener la sincronización con el teléfono boca abajo o con pantalla apagada.

#### [BUG-004] `GlyphSyncController`: `clearProgress()` apaga Essential VIP, caché prematura de progreso y `init()` repetitivo
- **Severidad**: 🟠 Alto
- **Estado**: **CORREGIDO ESTÁTICAMENTE / NO VERIFICADO DINÁMICAMENTE** (requiere SDK `com.nothing.ketchum` y hardware Phone (3a) reales)
- **Archivo / Causa raíz**: `GlyphSyncController.kt` — añadido `initPending` para evitar re-invocar `GlyphManager.init()` mientras el enlace está pendiente; solo cachea `lastSyncedProgressPct` cuando `sessionOpened == true` (si Ketchum está disponible); `clearProgress()` respeta `!essentialPulseActive` antes de `turnOff()`.

#### [BUG-005] `InternalTimerEngine` retiene temporizadores terminados como `active = true` en `activeTimers`/`snapshots`
- **Severidad**: 🟠 Alto
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_005` tras la corrección)
- **Archivo / Causa raíz**: `InternalTimerEngine.kt` (`advancePomodoroOrFinish`, `finishTimersFromTicker`) — retira de `activeTimers` los temporizadores finalizados inmediatamente tras publicar el evento transitorio de fin (`publishFinishedEvent`), evitando tarjetas fantasma en `00:00`.

#### [BUG-006] `LiveActivityParser` & `IslandEventManager`: periodos deportivos vacíos (`HT`/`FT`), colisión de paquetes múltiples y fantasmas `live_`
- **Severidad**: 🟠 Alto
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_006` tras la corrección)
- **Archivo / Causa raíz**: `LiveActivityParser.kt`, `DotNotificationListenerService.kt`, `IslandEvent.kt`, `IslandEventManager.kt` — captura correcta de grupos regex 1 y 2 en deportes (`HT`/`FT`/`Q1`/`Final`), ID único con discriminador por `sbnKey`/título normalizado en envíos concurrentes y poda de eventos `live_` huérfanos en `reconcileActiveNotifications` usando `sbnKey`.

#### [BUG-007] `VoiceReplyActivity` relanza `RecognizerIntent` al recrear la Activity
- **Severidad**: 🟠 Alto
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_007` tras la corrección)
- **Archivo / Causa raíz**: `VoiceReplyActivity.kt` — persiste `launchedSpeech` (`KEY_LAUNCHED_SPEECH`) en `onSaveInstanceState` y condiciona `speechLauncher.launch(...)` a `savedInstanceState == null && !launchedSpeech`.

#### [BUG-008] Timeout intermitente de DataStore en ejecución conjunta de la suite Robolectric (`task-517`, `task-698`)
- **Severidad**: 🟠 Alto (infraestructura de test)
- **Estado**: **NO VERIFICADO DINÁMICAMENTE COMO BUG DE PRODUCCIÓN** (en Fase 5 pasaron **81/81** tests con `--rerun-tasks`; la causa observada previamente en `task-517`/`task-698` fue contención en Robolectric al instanciar ~80 `DotIslandApplication` sin `onTerminate()` ni cierre de corrutinas de fondo sobre `Dispatchers.IO`/`Default`, probablemente mitigada también al serializar escrituras en `BUG-011`).

---

### 🟡 Medios

#### [BUG-009] `PermissionsScreen`: snap-back al borrar/editar `Repositorio GitHub` y al editar `Token GitHub`
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_009` tras la corrección)
- **Archivo / Causa raíz**: `PermissionsScreen.kt` — estado de borrador desacoplado (`remember { mutableStateOf(...) }` + `repoSlugFocused`/`tokenFocused` + sincronización diferida y commit al perder foco, acción `Done` o pulsar buscar), evitando sobreescribir el texto mientras el usuario escribe o borra.

#### [BUG-010] `GitHubUpdateChecker`: validación débil de `repoSlug`, comparación errónea en pre-releases (`-beta1`) y sin validar esquema URL
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_010` tras la corrección)
- **Archivo / Causa raíz**: `GitHubUpdateChecker.kt` — regex estricto `REPO_SLUG_REGEX` + bloqueo de `..`, validación de esquema `http`/`https` en `openReleaseInBrowser`, y `compareVersions` con soporte correcto de sufijos pre-release/build semver.

#### [BUG-011] `DotIslandViewModel`: `toggleAppNotification` / `setAppNotificationRule` evitan `prefsWriteMutex` y `_optimisticPrefs`
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_011` tras la corrección)
- **Archivo / Causa raíz**: `DotIslandViewModel.kt` — enrutado a través de `updatePrefs` (bajo `prefsWriteMutex` + `_optimisticPrefs`), aplicando además `pendingSliderApplier` aunque `_optimisticPrefs.value == null`.

#### [BUG-012] Detección frágil de Pomodoro por prefijo de texto y `Saltar` sin `timerId`
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_012` tras la corrección)
- **Archivo / Causa raíz**: `DotIslandComposable.kt`, `IslandActionDispatcher.kt`, `LabToolsScreen.kt` — comprobación por ID exacto (`InternalTimerEngine.INTERNAL_POMODORO_EVENT_ID`) y sobrecarga `onSkipPomodoroPhase(timerId: String)`.

#### [BUG-013] `FullPanelContent` retiene la sub-pestaña `CLIPS` (o `HISTORY`) cuando dejan de estar disponibles
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_013` tras la corrección)
- **Archivo / Causa raíz**: `DotIslandComposable.kt` — `LaunchedEffect(redactLockscreen, prefs.enableClipVault, hasHistoryTab)` restablece `activeSubTab` a `EVENT` y el cuerpo de `CLIPS` exige `!redactLockscreen`.

#### [BUG-014] `SystemBroadcastMonitor`: subir el % objetivo de carga óptima en plena sesión omite alarma y `lastRingerMode` se desincroniza
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO** (reproducido antes del fix y verificado en test `BUG_014` tras la corrección)
- **Archivo / Causa raíz**: `SystemBroadcastMonitor.kt` — rastrea `lastAlertedTargetPercent` para rearmar si el usuario eleva el umbral antes de alcanzarlo y actualiza `lastRingerMode` antes de salir por `showSystemModeAlerts == false`.

#### [BUG-015] `CalibratorScreen`: `detectDragGestures` carece de `onDragCancel`
- **Severidad**: 🟡 Medio
- **Estado**: **CORREGIDO ESTÁTICAMENTE / NO VERIFICADO DINÁMICAMENTE** (sin interrupción real del gesto por el sistema)
- **Archivo / Causa raíz**: `CalibratorScreen.kt` — añadido `onDragCancel = { dragX = prefs.horizontalOffsetDp; dragY = prefs.verticalOffsetDp }`.

---

### 🟢 Bajos

#### [BUG-016] Límites de contactos VIP (8) y filtros por palabra (20) borran el borrador del usuario en silencio
- **Severidad**: 🟢 Bajo
- **Estado**: **CORREGIDO ESTÁTICAMENTE / NO VERIFICADO DINÁMICAMENTE** (inspección en código; interacción UI de límite no ejecutada en test dedicado)
- **Archivo / Causa raíz**: `BehaviorScreen.kt`, `AppsScreen.kt` — deshabilita el botón `+`, conserva el texto escrito si se alcanza el límite (8 VIP / 20 filtros) y muestra aviso `"Límite máximo alcanzado (...)"`.

---

## FASE 5 — VERIFICACIÓN FINAL (TRAS TODOS LOS FIXES Y LIMPIEZA)
- **Suite temporal `MassiveBugHuntTempTest` (antes de borrarla)**: **14/14 tests pasaron (`BUILD SUCCESSFUL`, `task-884`)**.
- **Limpieza verificada**: eliminado `app/src/test/java/com/example/MassiveBugHuntTempTest.kt` y `/tmp/dot_island_backup`; ningún test preexistente fue modificado ni eliminado.
- **Suite unitaria completa (`:app:testDebugUnitTest --rerun-tasks`, `task-891`)**: **81/81 tests pasaron (`0` fallos, `0` errores, `0` omitidos)** en las 10 clases de test existentes (`BugHuntRegressionTest` 7, `ExampleRobolectricTest` 11, `IslandHardeningAndGesturesTest` 5, `LockscreenAndPrivacyTest` 7, `NotificationLogicAndPriorityTest` 4, `OverlayServiceAndPositionTest` 8, `V02FeaturesAndPolishTest` 8, `V03FeaturesAndBugHuntTest` 11, `V10NewFeaturesTest` 12, `V10PolishAndOtaTest` 8).
- **`compile_applet`**: **OK (`Build succeeded - the applet is compiled`)**.
- **`lint_applet`**: **OK (`Linting completed successfully`)**.

---

## LIMITACIONES DE ENTORNO (NO VERIFICADO DINÁMICAMENTE)
En este contenedor no hay emulador Android, ADB ni hardware físico Nothing Phone (3a):
1. Renderizado real en `WindowManager` sobre apps del sistema y alineación física con el punch-hole del Phone (3a).
2. Activación física de LEDs traseros mediante `com.nothing.ketchum` en Nothing OS (`BUG-004`).
3. Hardware real de linterna multinivel (`turnOnTorchWithStrengthLevel`), micrófono (`AudioRecord`), `Visualizer` sobre audio real y recepción IPC en vivo de `NotificationListenerService` / `MediaSessionManager`.
4. Diálogo del sistema `RecognizerIntent` y descarga/instalación real de APK vía GitHub OTA.
5. Cancelación física de gestos por el sistema en `CalibratorScreen` (`BUG-015`) y verificación visual directa en `BehaviorScreen`/`AppsScreen` para `BUG-016`.
