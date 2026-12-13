# ✨ PULIDO GENERAL DE LA APP — Dot Island

Auditoría de producto, UX/UI, accesibilidad y *game feel* realizada sobre el código actual de **Dot Island** (Jetpack Compose + Material 3 + estética Nothing OS).

---

## ✅ Mejoras de pulido (aplicables directamente — Alto impacto / Bajo riesgo)

Ordenadas de mayor impacto + menor riesgo a menor impacto:

1. **Áreas táctiles mínimas de 48 dp (Accesibilidad Material 3)**
   - **Qué es**: Ampliar a `heightIn(min = 48.dp)` (centrando el contenido internamente para conservar la proporción visual) los chips, píldoras de estado, filas desplegables y botones compactos que actualmente miden entre 28 dp y 44 dp de alto.
   - **Dónde**:
     - `OnboardingScreen.kt` (botón "Open App Info" y botones de permisos en `OnboardingPermissionTile`).
     - `NothingComponents.kt` (`LiveIslandPhoneBezelPreview`, píldoras selectoras de etapa de 44 dp → 48 dp).
     - `AppearanceScreen.kt` (`AppearanceSectionJumpBar` 38 dp → 48 dp, `AppearanceCollapsedStageBar` 36 dp → 48 dp).
     - `LabToolsScreen.kt` (`lab_section_jump_bar`, botones de Timer/Torch/Clip/Recorder, píldoras de escenarios `demo_*`, botones Combo/Glyph y píldoras selectoras de `Live Motion Physics Testbed`).
     - `AppsScreen.kt` (botón de restablecer reglas, chips de filtros por palabra clave y preajustes).
     - `BehaviorScreen.kt` (chips de remitentes VIP, botones de acción secundaria, ranuras de Standby y elementos del diálogo `StandbyShortcutPickerDialog`).
     - `PermissionsScreen.kt` (cabeceras desplegables de Ajustes Restringidos / Token de GitHub y botones de acciones OTA).
   - **Por qué**: Evita pulsaciones fallidas en controles pequeños y cumple la pauta mínima de accesibilidad táctil de Android (`48.dp x 48.dp`) sin alterar la estructura de pantalla ni el presupuesto vertical de la cápsula flotante.
   - **Impacto**: Alto | **Esfuerzo**: Bajo | **Riesgo**: Bajo

2. **Ergonomía de teclado e IME (`ImeAction.Search` / `onDone` con cierre de foco)**
   - **Qué es**: Conectar `KeyboardActions(onSearch = { focusManager.clearFocus() })` en los buscadores que declaran `ImeAction.Search` pero no reaccionan al pulsar buscar, y limpiar el foco al confirmar entradas rápidas (`onDone`).
   - **Dónde**:
     - `AppsScreen.kt` (buscador de aplicaciones y campo `keywordDraft`).
     - `BehaviorScreen.kt` (buscador de comportamiento, campo `essentialSenderDraft` y buscador en `StandbyShortcutPickerDialog`).
     - `PermissionsScreen.kt` (buscador de `SystemHeaderBlock`).
     - `LabToolsScreen.kt` (campo de nota rápida `clipDraft`).
   - **Por qué**: Actualmente pulsar la lupa o "Listo" en el teclado deja el foco atrapado y el teclado abierto tapando los resultados filtrados o chips recién añadidos.
   - **Impacto**: Alto | **Esfuerzo**: Bajo | **Riesgo**: Bajo

3. **Respeto integral a la preferencia del sistema de Movimiento Reducido (`DotIslandMotion.rememberReducedMotion()`)**
   - **Qué es**: Aplicar `snap()` / `EnterTransition.None` / `ExitTransition.None` en transiciones de color y paneles `AnimatedVisibility` que aún animaban por defecto cuando "Quitar animaciones" está activo en Android.
   - **Dónde**:
     - `NothingComponents.kt` (`NothingOptionChips` `animateColorAsState`).
     - `AppearanceScreen.kt` (secciones `AnimatedVisibility` colapsables y de vista previa).
     - `PermissionsScreen.kt` (acordeones `AnimatedVisibility` de Ajustes Restringidos y Token GitHub).
     - `DotIslandComposable.kt` (`glowTint`, `borderColor` y `AdjustmentHudOverlayPill`).
   - **Por qué**: Garantiza coherencia total de accesibilidad vestibular con el resto del motor de movimiento (`DotMatrixComponents` ya lo respetaba).
   - **Impacto**: Medio-Alto | **Esfuerzo**: Bajo | **Riesgo**: Bajo

4. **Coherencia visual del acento dinámico y bordes en selectores de vista previa**
   - **Qué es**: Usar `LocalIslandAccent.current` en los índices `"01"`, `"02"`, `"03"` de `OnboardingScreen` en lugar de `NothingRed` fijo, y añadir un borde explícito consistente (`BorderStroke(1.dp, ...)`) en las píldoras selectoras del *Physics Testbed* de `LabToolsScreen` para igualar a `LiveIslandPhoneBezelPreview`.
   - **Dónde**:
     - `OnboardingScreen.kt` (`FeatureBullet`).
     - `LabToolsScreen.kt` (selector de 4 etapas en `Live Motion Physics Testbed`).
   - **Por qué**: Mantiene la cohesión visual de la estética Nothing OS y del tema elegido en toda la app.
   - **Impacto**: Medio | **Esfuerzo**: Bajo | **Riesgo**: Bajo

---

## 🟡 Cambios grandes (propuestos — requieren autorización)

1. **Unificar los componentes de vista previa interactiva en 4 etapas (`Calibrator`, `Appearance` y `LabTools`)**
   - **Qué es**: Consolidar las tres implementaciones similares de maqueta de teléfono/cápsula (`LiveIslandPhoneBezelPreview`, `CalibratorScreen` preview y `LabTools` Physics Testbed) en un único componente configurable reutilizable.
   - **Dónde**: `NothingComponents.kt`, `CalibratorScreen.kt`, `AppearanceScreen.kt`, `LabToolsScreen.kt`.
   - **Por qué**: Reduce divergencias visuales entre pantallas (por ejemplo, barras de estado fijas vs. dinámicas y estilos de bordes) y simplifica el mantenimiento futuro.
   - **Impacto**: Alto | **Esfuerzo**: Alto | **Riesgo**: Medio

2. **Diseño adaptativo de doble panel (List-Detail / Supporting Pane) en pantallas `Expanded` (tablets y plegables)**
   - **Qué es**: Sustituir la columna única centrada a `600.dp` por una disposición de dos columnas paralelas en pantallas anchas (vista previa fija en un panel + controles con scroll en el otro en `Appearance` / `Calibrator` / `LabTools`).
   - **Dónde**: `HomeScreen.kt`, `AppearanceScreen.kt`, `CalibratorScreen.kt`, `LabToolsScreen.kt`.
   - **Por qué**: Aprovecha la pantalla en tablets y modo escritorio para editar parámetros sin perder de vista la cápsula en tiempo real.
   - **Impacto**: Alto | **Esfuerzo**: Alto | **Riesgo**: Medio

3. **Reorganización de las tarjetas por aplicación en `AppsScreen` mediante acordeón expandible**
   - **Qué es**: Mostrar por defecto nombre, paquete y estado resumido en cada fila de aplicación y desplegar la matriz completa de interruptores/reglas solo al tocarla.
   - **Dónde**: `AppsScreen.kt` (`AppRuleCard`).
   - **Por qué**: Reduce drásticamente la densidad visual y el scroll cuando hay decenas de apps instaladas.
   - **Impacto**: Alto | **Esfuerzo**: Medio | **Riesgo**: Medio

4. **Catálogo i18n completo para las etiquetas rápidas de renombrado de temporizador**
   - **Qué es**: Mover los chips `"Pasta"`, `"Horno"`, `"Café"` a `AppStrings` en los 6 idiomas soportados (ES, EN, DE, FR, PT, JA) junto con sus `testTag` asociados.
   - **Dónde**: `DotIslandComposable.kt` (`TimerEvent` rename chips) y `AppStrings.kt`.
   - **Por qué**: Elimina texto en español incrustado cuando el usuario usa la app en otro idioma.
   - **Impacto**: Medio | **Esfuerzo**: Medio | **Riesgo**: Medio

5. **Barra de búsqueda global con filtros rápidos de categoría y contador de resultados**
   - **Qué es**: Unificar la UX de búsqueda en `Apps`, `Behavior` y `System` con chips de filtro rápido (activos/modificados/alertas) y recuento en vivo de coincidencias.
   - **Dónde**: `AppsScreen.kt`, `BehaviorScreen.kt`, `PermissionsScreen.kt`.
   - **Por qué**: Acelera encontrar ajustes específicos sin cambiar los datos subyacentes ni las reglas existentes.
   - **Impacto**: Medio | **Esfuerzo**: Medio | **Riesgo**: Medio

---

## 💡 Ideas nuevas (propuestas — requieren autorización)

1. **Confirmación háptica y visual diferenciada por escenario al lanzar demos en `LabTools`** (pulso breve distinto para llamada, música, alarma o VIP).
2. **Preajustes rápidos de calibración de recorte por modelos populares de Nothing / Android** (Phone (1), Phone (2), Phone (2a), CMF Phone, etc.) sin borrar el ajuste manual fino.
3. **Indicador de historial reciente de cambios de ajuste con botón "Deshacer último cambio"** en `Calibrator` y `Appearance`.
4. **Vista de comparación rápida de modos de ecualizador** (Barras FFT vs. Dot Matrix vs. Glow) directamente desde la vista previa de `Appearance` con audio simulado seguro para previsualización.
5. **Etiqueta de "Solo lectura / Vista previa segura" con estado real de permisos en vivo** en la parte superior de `LabTools` cuando faltan permisos del servicio de accesibilidad.
6. **Acceso rápido desde el menú contextual del temporizador en la isla para repetir el último preset usado con un toque**.
7. **Modo de contraste reforzado opcional para exteriores** en la cápsula flotante (borde de 1.5 dp y texto de mayor contraste sobre fondo claro/solar).
8. **Resumen visual de diagnóstico exportable en tarjeta compartible** (estado de permisos, versión, recorte y servicios activos) dentro de `System` para facilitar reportes de soporte.
