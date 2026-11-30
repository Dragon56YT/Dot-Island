# ✨ Auditoría y Plan de Pulido — Dot Island v1.0

> **Restricción del entorno comprobada:** Este entorno en la nube no dispone de emulador Android ni ADB para captura visual en pantalla ni de repositorio `.git` inicializado. Todas las inspecciones y decisiones se justifican mediante lectura directa del código real, verificando compilación, Android Lint y la suite Robolectric existente (81 tests).

---

## FASE 0 — Resumen del proyecto e intención de diseño

- **Stack técnico:** Kotlin + Jetpack Compose + Material 3 + Navigation Compose + DataStore Preferences (`compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`, `applicationId = com.aistudio.dotisland.nx3a7q`).
- **Intención de diseño:** Utilidad técnica de alto contraste inspirada en **Nothing OS 5.0**, diseñada específicamente para rodear el recorte de cámara perforado del **Nothing Phone (3a)** y sincronizarse con los LEDs traseros Glyph (`Ketchum SDK 24111`). Combina superficies negro puro/obsidiana (`NothingObsidian`, `NothingPitchBlack`, `NothingCharcoal`), bordes finos (`NothingBorder`), tipografía dot-matrix (`Doto`), etiquetas técnicas monoespaciadas (`JetBrains Mono`), cuerpo limpio (`Space Grotesk`), acentos vibrantes (`NothingRed`, `NothingEmerald`) y animaciones basadas en física spring.
- **Inventario principal:**
  - `OnboardingScreen` (2 pasos: bienvenida + permisos esenciales y guía de ajustes restringidos).
  - Barra inferior flotante (`NothingBottomNavigationBar`) con 5 pestañas: `Inicio` (`HomeScreen`), `Diseño` (`AppearanceScreen`), `Reglas` (`BehaviorScreen` con 4 subpestañas), `Lab` (`LabToolsScreen`), `Sistema` (`PermissionsScreen`).
  - 2 subpantallas sin barra inferior: `CalibratorScreen` y `AppsScreen`.
  - Diálogo OTA al inicio (`OtaUpdatePromptDialog`) y sistema completo de cápsula flotante (`DotIslandCapsule`, `CompactSplitCapsuleContent`, `LiveActivityCards`, `QuickReplySection`, `StandbyShortcutsCard`, `ClipVaultPanelCard`, `DotMatrixComponents`, `DotIslandMotion`).

---

## FASE 2 — Lista priorizada de mejoras y propuestas

### ✅ Mejoras de pulido (se aplicarán una a una en Fase 3)

Ordenadas de **mayor impacto y menor riesgo** a menor impacto:

1. **Respetar la preferencia de movimiento reducido del sistema (`ANIMATOR_DURATION_SCALE == 0f`)**
   - **Qué es:** Detectar si las animaciones del sistema están desactivadas (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`) y usar `snap()` / `EnterTransition.None` / `ExitTransition.None` / pausar animaciones infinitas decorativas cuando esté activo.
   - **Dónde:** `DotIslandMotion.kt`, `DotIslandApp.kt`, `DotMatrixComponents.kt`.
   - **Por qué mejora:** Respeta la preferencia de accesibilidad del usuario en Android y evita animaciones forzadas en dispositivos con movimiento reducido.
   - **Impacto:** Alto | **Esfuerzo:** Bajo | **Riesgo:** Bajo.

2. **Eliminar espacios iniciales manuales en etiquetas de botones**
   - **Qué es:** Reemplazar `Text(" Texto")` junto a iconos por `Spacer(Modifier.width(6.dp))` + `Text("Texto")` limpio.
   - **Dónde:** `DotIslandApp.kt` (diálogo OTA), `BehaviorScreen.kt` (botones de respuestas rápidas, atajos y pulso Glyph), `PermissionsScreen.kt` (botones JSON y OTA), `AppearanceScreen.kt` (botón de restablecer con icono de reinicio).
   - **Por qué mejora:** Corrige el centrado visual respecto a Material 3 y unifica todos los botones con el estilo de `CalibratorScreen` y `LabToolsScreen`.
   - **Impacto:** Alto | **Esfuerzo:** Bajo | **Riesgo:** Muy bajo.

3. **Mejorar contraste de textos secundarios de `NothingGray` (`#777777`) a `NothingGrayLight` (`#A3A3A3`)**
   - **Qué es:** Sustituir `NothingGray` por `NothingGrayLight` (ambos ya pertenecientes a la paleta oficial en `Color.kt`) en textos legibles de métricas, subtítulos, etiquetas de tiempo y estados secundarios sobre `NothingCharcoal`/`NothingSurfaceElevated` (donde `#777777` queda por debajo de 4.5:1 WCAG AA y `#A3A3A3` supera 6.5:1).
   - **Dónde:** `HomeScreen.kt`, `LabToolsScreen.kt`, `AppsScreen.kt`, `BehaviorScreen.kt`, `PermissionsScreen.kt`, `OnboardingScreen.kt`, `DotIslandComposable.kt`.
   - **Por qué mejora:** Mejora drásticamente la legibilidad en exteriores o brillo bajo manteniendo intacta la paleta Nothing OS.
   - **Impacto:** Alto | **Esfuerzo:** Bajo | **Riesgo:** Muy bajo.

4. **Evitar desbordamientos y recortes en marcadores deportivos Live Activity, tarjetas rápidas y barra inferior**
   - **Qué es:** Añadir `Modifier.weight(1f)` + `textAlign` + `TextOverflow.Ellipsis` a `teamAName`/`teamBName` en `LiveActivityCards.kt`; añadir `TextOverflow.Ellipsis` en las tarjetas rápidas de `HomeScreen` y `CalibratorScreen` (`ARRASTRA` -> `9.sp`, `maxLines = 1`, `Ellipsis`); subir el texto de `NothingBottomNavigationBar` de `9.sp` a `10.sp` con `Ellipsis`; y hacer `CreditRow` proporcional en `PermissionsScreen`.
   - **Dónde:** `LiveActivityCards.kt`, `HomeScreen.kt`, `CalibratorScreen.kt`, `DotIslandApp.kt`, `PermissionsScreen.kt`.
   - **Por qué mejora:** Previene que nombres largos de equipos o fuentes grandes del sistema desalineen la interfaz.
   - **Impacto:** Alto | **Esfuerzo:** Bajo | **Riesgo:** Bajo.

5. **Añadir acciones de teclado (`ImeAction.Done` / `Search`) en campos de texto inline**
   - **Qué es:** Permitir enviar con la tecla Intro/Listo del teclado en el input de contacto VIP (`BehaviorScreen`), filtro de palabras (`AppsScreen`), notas rápidas (`LabToolsScreen` y `ClipVaultPanelCard`), y marcar `ImeAction.Search` en el buscador de apps.
   - **Dónde:** `BehaviorScreen.kt`, `AppsScreen.kt`, `LabToolsScreen.kt`, `ClipVaultPanelCard.kt`.
   - **Por qué mejora:** Flujo mucho más ágil en móvil sin obligar a buscar el botón de confirmar tras escribir.
   - **Impacto:** Alto | **Esfuerzo:** Bajo | **Riesgo:** Muy bajo.

6. **Mejorar objetivos táctiles (48dp) y semántica TalkBack / `contentDescription`**
   - **Qué es:** Garantizar `heightIn(min = 48.dp)` en `NothingSwitchRow`, `NothingOptionChips`, píldoras de etapa de vista previa (`LiveIslandPhoneBezelPreview`) y `keyword_filter_add_button` (`48.dp`); ampliar la zona táctil de las flechas de evento anterior/siguiente en `ExpandedHeaderHandleStrip`; enriquecer `contentDescription` específicas en botones de acción por fila (`Subir prioridad de…`, `Descartar…`, `Copiar…`, `Eliminar…`).
   - **Dónde:** `NothingComponents.kt`, `AppsScreen.kt`, `HomeScreen.kt`, `BehaviorScreen.kt`, `LabToolsScreen.kt`, `DotIslandComposable.kt`.
   - **Por qué mejora:** Cumple los estándares de accesibilidad Android y evita toques fallidos (sin modificar ningún `testTag` ni romper tests existentes).
   - **Impacto:** Medio-Alto | **Esfuerzo:** Bajo | **Riesgo:** Bajo.

7. **Feedback visual inmediato y estados vacíos claros**
   - **Qué es:**
     - Añadir estado vacío descriptivo en `Clip Vault` dentro de `LabToolsScreen` cuando no hay clips.
     - Mostrar breve confirmación visual (`"Copiado ✓"` / `"Pulso enviado ✓"`) al copiar un clip en `LabToolsScreen` o probar el pulso Glyph en `BehaviorScreen` y `LabToolsScreen`.
     - Indicar visualmente en `HomeScreen` (`ActiveEventRow`) qué evento está activo en la cápsula además del borde, y añadir chevron `KeyboardArrowRight` en los dos banners clicables de `HomeScreen`.
   - **Dónde:** `LabToolsScreen.kt`, `BehaviorScreen.kt`, `HomeScreen.kt`.
   - **Por qué mejora:** Elimina incertidumbre tras acciones instantáneas y hace evidente qué elementos navegan.
   - **Impacto:** Medio-Alto | **Esfuerzo:** Bajo | **Riesgo:** Bajo.

8. **Coherencia y ortografía de microcopy en español**
   - **Qué es:** Unificar `"Preview"` -> `"Mostrar"` en `AppearanceScreen.kt`, `"Compact"` -> `"Compacta"` en el banco de física de `LabToolsScreen.kt`, mejorar claridad de `"Mejora la respuesta táctil sobre la cámara"` en `HomeScreen.kt`, y actualizar el texto introductorio de `OnboardingScreen.kt` para reflejar también las capacidades de Phone (3a) Glyph / Live Activities sin cambiar tono ni identidad.
   - **Dónde:** `AppearanceScreen.kt`, `LabToolsScreen.kt`, `HomeScreen.kt`, `OnboardingScreen.kt`.
   - **Por qué mejora:** Elimina mezclas puntuales inglés/español y mantiene toda la app coherente en tono y lenguaje.
   - **Impacto:** Medio | **Esfuerzo:** Bajo | **Riesgo:** Muy bajo.

---

### 🐛 Bugs detectados de pasada (NO se arreglan en este pulido — se documentan para Fase 5)

1. **`CalibratorScreen.kt` (`onDragCancel` ausente):** En `detectDragGestures`, si el gesto del usuario es cancelado por el sistema, `dragX`/`dragY` conservan el desplazamiento intermedio visualmente sin restaurarse ni guardarse.
2. **`DotIslandComposable.kt` (`onSkipPomodoroPhase()` sin ID):** La interfaz `IslandActionCallbacks` no pasa `event.id` al saltar fase Pomodoro (a diferencia de `LabToolsScreen`), lo que en múltiples temporizadores simultáneos depende del temporizador por defecto.
3. **`DotIslandComposable.kt` (`FullPanelContent` al desactivar `Clip Vault`):** Si el usuario tiene seleccionada la pestaña `CLIPS` y desactiva `enableClipVault`, `activeSubTab` no se reinicia a `EVENT` (solo se reinicia ante `redactLockscreen`), pudiendo reabrir directamente en `CLIPS` al volver a activarlo.
4. **Límites silenciosos en `essentialSenders` (máx. 8) y `notificationKeywordFilters` (máx. 20):** Al llegar al máximo, pulsar añadir limpia el campo de texto en `BehaviorScreen`/`AppsScreen` mientras el `ViewModel` descarta silenciosamente el nuevo elemento sin avisar al usuario.
5. **`LiveIslandPhoneBezelPreview` vs `DotIslandCapsule` (`maxAvailableHeightDp`):** La vista previa fija `390f` (que tras restar `8f` resulta en `382.dp` máximos), 10dp menos que los `392.dp` de `FULL_PANEL` en la cápsula real.

---

### 🟡 Cambios grandes (NO aplicados — requieren autorización en Fase 5, máx. 5)

1. **Ajustar el token `NothingGray` (`#777777` → `#8E8E93`) en `Color.kt`** para garantizar contraste ≥ 4.5:1 en toda la jerarquía terciaria sin depender de sustituciones locales.
2. **Dividir `LabToolsScreen` y añadir buscador/secciones colapsables en `BehaviorScreen`:** separar utilidades diarias (Timers, Linterna, Clip Vault, Grabadora) de las herramientas de pruebas/física para reducir densidad vertical.
3. **Unificar motor geométrico entre `LiveIslandPhoneBezelPreview` y `CalibratorScreen`** para mostrar la misma escala 1:1 de cámara perforada, offsets y altura máxima real.
4. **Layout adaptativo de dos columnas para tablets/plegables (`WindowSizeClass.Expanded`)** mostrando la vista previa fija en un panel y los controles en el otro.
5. **Reordenación drag-and-drop en listas de prioridad y ranuras Standby** sustituyendo o complementando los botones de flecha actuales.

---

### 💡 Ideas nuevas (NO aplicadas — requieren autorización en Fase 5, máx. 8)

1. **Perfiles contextuales de 1 toque (Trabajo / Gaming / Noche)** que ajusten DND, modo horizontal y filtros de golpe.
2. **Chips de temporizador rápido personalizables** (elegir duraciones favoritas en lugar de solo `1m / 5m / 10m / 15m`).
3. **Confirmación efímera dentro de la propia cápsula al copiar OTP o clip** (`"Copiado ✓"` durante 1.5s).
4. **Temporizador de autoapagado de seguridad para linterna/SOS** (ej. 5–10 minutos) para proteger batería.
5. **Botón directo de exportación JSON en el diálogo OTA** antes de instalar una actualización mayor.
6. **Estadísticas locales de enfoque Pomodoro y ráfagas silenciadas** en una tarjeta resumen opcional.
7. **Segundo mosaico rápido (Quick Settings Tile) para Modo Privacidad estricto** en 1 toque.
8. **Soporte de acceso rápido a notas rápidas desde el propio panel de `Lab & Tools` con etiquetas de color**.
