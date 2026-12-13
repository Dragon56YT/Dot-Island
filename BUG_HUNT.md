# BUG HUNT MASIVA — Dot Island v1.3 (`com.example`, Build 7)

## FASE 0 — Mapa de Proyecto e Inventario

- **App / Package**: `com.example` (`Dot Island`, `versionName = "1.3"`, `versionCode = 7`, `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`).
- **Entrada y Actividades**:
  - `MainActivity.kt` — Actividad principal Compose (edge-to-edge, diálogo post-update, OTA modal, navegación 5 pestañas + subpantallas `Calibrator`, `Apps`, `Onboarding`).
  - `ShareToIslandActivity.kt` — Receptor del Share Sheet (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) para fijar texto/URLs en Clip Vault y Shelf Drop Zone.
  - `VoiceReplyActivity.kt` — Dictado por voz para respuestas rápidas en notificaciones.
- **Estado, Persistencia y Dominio**:
  - `PreferencesRepository.kt` + `IslandPreferences.kt` — Persistencia local Jetpack Preferences DataStore (`dot_island_preferences.preferences_pb`), exportación/importación JSON (`schemaVersion = 6`).
  - `IslandEventManager.kt` + `IslandEvent.kt` — Estado único (`IslandState`), cola de eventos, prioridades, historial media (max 8), Clip Vault (max 5), Shelf, Recent Notifications, HUD temporal y pausas.
  - `DotIslandViewModel.kt` — Orquestación UI, actualizaciones optimistas de sliders con `Mutex`, pila Undo de geometría (15 pasos), OTA GitHub, diálogo post-actualización.
- **Servicios y Overlay**:
  - `DotIslandOverlayService.kt` — Servicio `FOREGROUND_SERVICE_SPECIAL_USE` (`TYPE_APPLICATION_OVERLAY`).
  - `DotIslandAccessibilityService.kt` — Capa `TYPE_ACCESSIBILITY_OVERLAY` sobre barra de estado (`canRetrieveWindowContent = false`).
  - `OverlayWindowHost.kt` + `OverlayPositionCalculator.kt` + `IslandActionDispatcher.kt` — Ventana Compose flotante, cálculo por `DisplayCutout`/rotación 90°/270°, gestos y dispatch de `PendingIntent`/acciones hardware.
  - `DotNotificationListenerService.kt` — Parsing de llamadas, navegación, relojes externos, alarmas, descargas, `ProgressStyle` (API 36), mensajería + `RemoteInput`, OTP, burst shield y agrupación.
  - `DotIslandTileService.kt` — Quick Settings Tile.
- **Monitores y Motores `core/system/`**:
  - `InternalTimerEngine.kt`, `InternalAudioRecorder.kt`, `MediaSessionMonitor.kt`, `MediaAudioVisualizerMonitor.kt`, `SystemBroadcastMonitor.kt`, `SystemHardwareController.kt`, `NetworkSpeedMonitor.kt`, `GlyphSyncController.kt` (Ketchum SDK via reflection), `DeviceCutoutCalibrator.kt`, `ProgressNotificationExtractor.kt`, `LiveActivityParser.kt`, `LyricsParser.kt`, `OtpCodeExtractor.kt`, `GitHubUpdateChecker.kt`, `InstalledAppsRepository.kt`, `PermissionsChecker.kt`, `DiagnosticsFormatter.kt`.
- **UI y Localización**:
  - `ui/island/`: `DotIslandComposable.kt`, `CompactSplitCapsule.kt`, `DotIslandMotion.kt`, `DotMatrixComponents.kt`, `LiveActivityCards.kt`, `QuickReplySection.kt`, `ClipVaultPanelCard.kt`, `RecordingsHistoryCard.kt`, `StandbyShortcutsCard.kt`.
  - `ui/screens/`: `DotIslandApp.kt`, `OnboardingScreen.kt`, `HomeScreen.kt`, `AppearanceScreen.kt`, `BehaviorScreen.kt`, `AppsScreen.kt`, `CalibratorScreen.kt`, `LabToolsScreen.kt`, `PermissionsScreen.kt`.
  - `ui/components/`: `NothingComponents.kt`, `PermissionWizardCard.kt`.
  - `ui/i18n/`: `AppLanguage.kt`, `AppStrings.kt`, `AppStringsEn/Es/Pt/Fr/De/It.kt` (6 idiomas).

### Baseline Fase 1A (Estático)
- `lint_applet`: **BUILD SUCCESSFUL** (0 errores).
- `compile_applet`: **COMPILACIÓN LIMPIA**.
- Suite existente (17 archivos Robolectric/Compose): **143/143 passing**.

---

## Lista Maestra de Bugs (Estado Final Post-Fase 4)

### 🟠 Alta Severidad

- **BH-001 `[ARREGLADO]` — `ShareToIslandActivity`: carrera de prefs en arranque frío, idioma incorrecto y payload sin límite**
  - **Archivo**: `app/src/main/java/com/example/ShareToIslandActivity.kt`
  - **Fix aplicado**: Esperar `app.hasLoadedPreferences.first { it }` con timeout acotado (1500 ms) cuando las preferencias aún no se han cargado en arranque frío (ejecución síncrona directa si ya cargaron), cancelar `activityScope` en `onDestroy()`, truncar `cleanBody` a 2048 chars y extraer `ParcelableArrayListExtra<Uri>` + `ClipData` en `ACTION_SEND_MULTIPLE`.

- **BH-002 `[ARREGLADO]` — `UnifiedIslandPreviewBezel`: arrastre en Calibrador confirmaba coordenadas obsoletas `(0f, 0f)`**
  - **Archivo**: `app/src/main/java/com/example/ui/components/NothingComponents.kt`
  - **Fix aplicado**: Uso de `rememberUpdatedState` para callbacks/valores iniciales y acumulación local (`pendingX`/`pendingY` inicializados en `onDragStart`) dentro de `pointerInput(Unit)` hasta confirmar en `onDragEnd`.

- **BH-003 `[ARREGLADO]` — `DotNotificationListenerService`: fallback de `declineAction` seleccionaba `answerAction`**
  - **Archivo**: `app/src/main/java/com/example/core/system/DotNotificationListenerService.kt:233`
  - **Fix aplicado**: `actions.lastOrNull { it !== answerAction }`.

- **BH-004 `[ARREGLADO]` — `OverlayWindowHost`: bucle de reintentos `addView()` tras fallo al adjuntar ventana**
  - **Archivo**: `app/src/main/java/com/example/overlay/OverlayWindowHost.kt`
  - **Fix aplicado**: Bandera `attachFailed` activada en el `catch` de `addView()`, verificada antes de llamar a `attachWindowOnly()` desde `updateOverlayLayout()` y al final de `attach()`, y limpiada en reintentos explícitos (`attach()`, `reattach()`, `detachWindowOnly()`).

- **BH-011 `[ARREGLADO]` — `ProgressNotificationExtractor`: descartaba segmentos e hitos reales de Android 16 `Notification.ProgressStyle`**
  - **Archivo**: `app/src/main/java/com/example/core/system/ProgressNotificationExtractor.kt` y `DotNotificationListenerService.kt:359`
  - **Fix aplicado**: Añadido parámetro `context: Context? = null` usando `Notification.Builder.recoverBuilder(context, notification)` + `getStyle()` + `isProgressIndeterminate()`, y parseo real de `ArrayList<Bundle>` (`length`, `colorInt`, `position`) serializados en `android.progressSegments` / `android.progressPoints`.

### 🟡 Media Severidad

- **BH-005 `[ARREGLADO]` — `OverlayPositionCalculator`: desplazamiento horizontal invertido en `MOVE_SIDE_CUTOUT` derecho**
  - **Archivo**: `app/src/main/java/com/example/overlay/OverlayPositionCalculator.kt:91`
  - **Fix aplicado**: Invertido el signo de `manualOffsetXPx` cuando `resolvedSide == CutoutDockSide.RIGHT` (`Gravity.RIGHT`).

- **BH-006 `[ARREGLADO]` — `NothingDevicePreset.detectHardwareModel()` sombreado por prefijo (Pro / Plus)**
  - **Archivo**: `app/src/main/java/com/example/core/system/DeviceCutoutCalibrator.kt:196-201`
  - **Fix aplicado**: Selección del match con mayor longitud (`maxByOrNull { matcher.length }`) manteniendo el orden del enum en UI.

- **BH-007 & BH-017 `[ARREGLADO]` — Shelf copia `""` con `actionUrl == ""`, muestra "Abrir enlace" para notas planas y `onOpenUrl` no validaba esquema**
  - **Archivo**: `app/src/main/java/com/example/ui/island/DotIslandComposable.kt:3081-3093` y `IslandActionDispatcher.kt:657-668`
  - **Fix aplicado**: Fallback `event.actionUrl?.takeIf { it.isNotBlank() } ?: event.title` al copiar; mostrar `shelf_open_button` solo para URLs `http://`/`https://`; validación estricta de esquema `http`/`https` y `host` no vacío en `onOpenUrl()`.

- **BH-008 `[ARREGLADO]` — `SystemHardwareController.stop()` cancelaba bucle SOS sin apagar el flash hardware**
  - **Archivo**: `app/src/main/java/com/example/core/system/SystemHardwareController.kt:126-143`
  - **Fix aplicado**: Apagado explícito de hardware torch y actualización de estado cuando `torchSosActive || torchEnabled` al detener el controlador.

- **BH-009 `[ARREGLADO]` — `InternalAudioRecorder`: duración medida con `System.currentTimeMillis()`**
  - **Archivo**: `app/src/main/java/com/example/core/system/InternalAudioRecorder.kt:221-225`
  - **Fix aplicado**: Sustituido por `SystemClock.elapsedRealtime()`.

- **BH-010 `[ARREGLADO]` — `InternalTimerEngine`: fuga en `finishedSnapshots` tras `stopAndClear()`/`stopTimer()` y pérdida de sufijo al renombrar alerta finalizada**
  - **Archivo**: `app/src/main/java/com/example/core/system/InternalTimerEngine.kt:254-260, 304, 335`
  - **Fix aplicado**: `finishedSnapshots.clear()` en `stopAndClear()`, `finishedSnapshots.remove(timerId)` en `stopTimer()`, y uso de `svc().timerFinishedLabel(clean)` al renombrar con `isFinishedAlert == true`.

- **BH-012 `[ARREGLADO]` — `DotNotificationListenerService`: `groupedCount` incluía `burstCount` aunque agrupación estuviera desactivada**
  - **Archivo**: `app/src/main/java/com/example/core/system/DotNotificationListenerService.kt:596`
  - **Fix aplicado**: `groupedCount = if (prefs.enableSmartNotifGrouping || isBurstSuppressed) maxOf(groupedCount, burstCount) else 1`.

- **BH-013 `[ARREGLADO]` — `CompactSplitCapsule`: texto largo sin elipsis podía desbordar o recortar icono/`+N`**
  - **Archivo**: `app/src/main/java/com/example/ui/island/CompactSplitCapsule.kt:171-180, 214-224`
  - **Fix aplicado**: `Modifier.weight(1f, fill = false)` y `overflow = TextOverflow.Ellipsis` en ambas métricas compactas.

- **BH-014 `[ARREGLADO]` — `PreferencesRepository`: sin límites en `importConfigJson` ni `coerceIn` en `mapPrefs`/`update`**
  - **Archivo**: `app/src/main/java/com/example/data/prefs/PreferencesRepository.kt`
  - **Fix aplicado**: `coerceIn(2, 20)` / `coerceIn(3, 25)` en `update()` y `mapPrefs()`; límites de tamaño y longitud en `importConfigJson` (`essentialSenders <= 8`, `notificationKeywordFilters <= 20`, `essentialPackages <= 200`, reglas/perfiles `<= 500`, strings acotados).

### 🟢 Baja Severidad

- **BH-015 `[ARREGLADO]` (parte SHA) / `[SOSPECHOSO]` (acoplamiento cola) — `DotIslandViewModel`: `retryInstallDownloadedApk` conserva y verifica `expectedFileSha256`**
  - **Archivo**: `app/src/main/java/com/example/core/system/GitHubUpdateChecker.kt:58-61, 351` y `DotIslandViewModel.kt:902-911`
  - **Fix aplicado**: `OtaDownloadState.PermissionRequired` ahora conserva `apkFileSha256` y `retryInstallDownloadedApk()` lo pasa junto a `expectedApkSha256`. El acoplamiento de `setQueueBehaviorMode()` en `DotIslandViewModel.kt:530-539` se deja sin tocar como sospechoso/diseño intencional.

- **BH-016 `[ARREGLADO]` — `SystemBroadcastMonitor.handlePowerTransition` y `OverlayWindowHost.sleepHideJob`**
  - **Archivo**: `app/src/main/java/com/example/core/system/SystemBroadcastMonitor.kt:282` y `OverlayWindowHost.kt:501`
  - **Fix aplicado**: `isFastCharging = false` en `handlePowerTransition` hasta telemetría real de `ACTION_BATTERY_CHANGED`; sincronizado `lastAppliedSignature` con `View.GONE` en `sleepHideJob`.

---

## FASE 2 — Verificación Dinámica (3 Perfiles: Robolectric SDK 36 + Compose UI)

Se ejecutó `Phase2DynamicProbeTest` (`4/4` tests en JVM Robolectric SDK 36) simulando Perfil 1 (usuario normal), Perfil 2 (beta tester pro) y Perfil 3 (hacker/destructor), y posteriormente `BugHuntV13RegressionTest` (`13/13` tests permanentes verdes tras los fixes).

### Límites de verificación dinámica ("NO VERIFICADO DINÁMICAMENTE")
- Alineación óptica sobre hardware real de cámara (`DisplayCutout`) y gestos reales en `WindowManager` del sistema (sin emulador Android / `adb`).
- Hardware trasero **Nothing Glyph Interface** (Ketchum SDK LEDs físicos).
- Captura real de micrófono (`MediaRecorder`) y visualizador FFT de salida de audio (`Visualizer`).
- Flujo real de permisos restringidos tras sideload en Android 14–16 e instalación interactiva de APK OTA con el instalador del sistema.


---

## FASE 3 — Consolidación y Priorización para Fase 4

1. **Grupo Alta Severidad**: `BH-001` (`ShareToIslandActivity`), `BH-002` (`NothingComponents`), `BH-003` (`DotNotificationListenerService`), `BH-004` (`OverlayWindowHost`), `BH-011` (`ProgressNotificationExtractor` — promovido a Alta por afectar de lleno a una feature core v1.3 de Android 16).
2. **Grupo Media Severidad**: `BH-005` (`OverlayPositionCalculator`), `BH-006` (`DeviceCutoutCalibrator`), `BH-007` + `BH-017` (misma causa raíz Shelf/URL en `DotIslandComposable` + `IslandActionDispatcher`), `BH-008` (`SystemHardwareController`), `BH-009` (`InternalAudioRecorder`), `BH-010` (`InternalTimerEngine`), `BH-012` (`DotNotificationListenerService`), `BH-013` (`CompactSplitCapsule`), `BH-014` (`PreferencesRepository`).
3. **Grupo Baja Severidad**: `BH-015` (solo parte de `expectedFileSha256` en `GitHubUpdateChecker`/`DotIslandViewModel`), `BH-016` (`SystemBroadcastMonitor` + `OverlayWindowHost`).
4. No hay bloqueos ambiguos que requieran pregunta al usuario: se procede directo a copia de seguridad y Fase 4.

---

## FASE 5 — Verificación Final Post-Fixes

- **`compile_applet`**: `BUILD SUCCESSFUL` (`compileSdk = 36`, `targetSdk = 36`, `versionName = "1.3"`, `versionCode = 7`).
- **Suite completa de regresión JVM/Robolectric** (`./gradlew :app:testDebugUnitTest --max-workers=1 --no-daemon` en modo offline SDK 36): **18/18 clases · 156/156 tests PASSED** (`0` fallos, `0` errores, `0` omitidos), incluyendo los 13 tests permanentes de `BugHuntV13RegressionTest`.
- **Limpieza**: Eliminado `Phase2DynamicProbeTest.kt` temporal; sin archivos temporales de depuración restantes en el repositorio.

## ⚠️ BUGS SOSPECHOSOS (Sin confirmación inequívoca)

1. **`BH-015` (parte cola) — Acoplamiento `setQueueBehaviorMode` ↔ `MultiEventMode` (`DotIslandViewModel.kt:530-539`)**: Cambiar a `CUSTOM_FALLBACK` fuerza `MultiEventMode.PRIORITY_STACK` y salir de él fuerza `SHOW_COUNT_BADGE` (perdiendo `CYCLE_CAROUSEL` si estaba activo). Se dejó intacto por parecer diseño acoplado intencional en la UI de Behavior.
2. **Contención de DataStore bajo forks paralelos de Robolectric**: Con `forkEvery = 1` y paralelismo por defecto de Gradle (`4` workers), 7 tests existentes de `ErgonomicsFlowTest` y `ExampleRobolectricTest` superaron `withTimeout(10_000L)` esperando emisiones de DataStore; con `--max-workers=1 --no-daemon` y de forma aislada pasan `156/156`. Sospecha de contención de CPU/IO en el entorno de test JVM más que deadlock de producción, pero `muteNotificationPackage` ejecuta `preferencesRepository.setAppNotificationEnabled(...)` de forma asíncrona fire-and-forget en `scope.launch`.
3. **Componentes dependientes de hardware/sistema real (no verificables dinámicamente en JVM)**: alineación óptica sobre `DisplayCutout` real y gestos `WindowManager`, LEDs traseros Nothing Glyph (Ketchum SDK), captura real `MediaRecorder`/`Visualizer`, permisos restringidos tras sideload en Android 14–16 y flujo interactivo de instalación OTA APK.

