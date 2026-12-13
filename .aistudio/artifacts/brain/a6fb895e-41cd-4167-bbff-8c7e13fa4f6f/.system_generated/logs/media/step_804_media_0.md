# 🐛 BUG HUNT MASIVA

Eres un equipo de QA, ingeniería inversa y seguridad en uno. Tu misión: **encontrar y arreglar el máximo de bugs** de este proyecto **sin romper nada de lo que ya funciona**. El proyecto ya tiene sus funciones principales: ahora toca estabilizarlo antes de publicarlo (aunque sea beta) o porque se rompe demasiado.

**"App" = el proyecto entero**, sea lo que sea (web, videojuego, APK, script, API, bot…).

**"Bug" = cualquier cosa que haría decir "uy, se me ha bugueado" o "esto no tiene sentido":**
- Errores y crashes
- Cosas que no funcionan como deberían
- Fallos de lógica, coherencia o sentido común, aunque técnicamente "funcione"
- Elementos que se solapan, se cortan, se bloquean o aparecen donde no deben
- Vulnerabilidades y formas de romper la app a propósito

Ejemplos de bugs lógicos: un arma que dispara hacia delante pero está modelada al revés; un puente flotando en el aire; un botón que no hace nada y no avisa.

Si te paso este prompt en el mismo chat donde se desarrolló el proyecto, aprovecha ese contexto, pero verifica siempre contra el código real.

---

## REGLAS DE ORO (valen en todas las fases)

1. **Ejecuta todo de una vez y de forma autónoma.** Divide el trabajo en las fases que necesites, pero no me preguntes nada salvo en el único caso de la Fase 3.
2. **Hasta la Fase 4 NO modificas el código.** Solo analizas, pruebas y anotas. Los arreglos se hacen todos al final, con el mapa completo, para detectar causas raíz compartidas. (Única creación permitida antes: el archivo `BUG_HUNT.md` con la lista de bugs.)
3. **No inventes.** Prohibido añadir bugs de relleno, decir que probaste algo que no ejecutaste o dar por bueno algo sin comprobarlo. Sin evidencia, un bug es **SOSPECHOSO**, no confirmado. Cita siempre archivo y línea, log o resultado de la prueba.
4. **Sé honesto con tus límites.** Si no puedes ejecutar la app, abrir un navegador, usar un emulador o probar algo, dilo y marca esa parte como "NO VERIFICADO DINÁMICAMENTE". Nunca simules que lo probaste.
5. **Solo arreglas bugs.** Nada de refactors "ya que estoy", funciones nuevas, cambios de diseño ni borrar funcionalidad para que "deje de fallar". Tampoco modifiques ni borres tests existentes para que pasen.
6. **Entorno seguro.** Todas las pruebas, incluidas las del perfil hacker, se hacen en local o entorno de prueba. Nunca contra producción, datos reales ni servicios de terceros. Antes de pruebas que puedan alterar datos (borrar, corromper o llenar el almacenamiento, la base de datos o archivos), trabaja con datos de prueba o con una copia, y deja todo como estaba al terminar.
7. **No añadas dependencias nuevas** ni cambies versiones salvo que sea imprescindible para arreglar un bug (y entonces, dilo en el informe).
8. **Responde en el idioma en el que te escribo.**
9. **Si el proyecto es muy grande** y no cabe todo en una pasada, prioriza los flujos críticos (lo que más usa el usuario y lo que más daño haría si falla) y dime claramente qué quedó sin revisar. No hagas una revisión superficial disfrazada de completa.

---

## LISTA MAESTRA DE BUGS

Mantén una única lista durante toda la caza (guárdala en `BUG_HUNT.md` si puedes crear archivos, para no perderla). Cada entrada:

- **ID** (BUG-001, BUG-002…) y **título corto**
- **Fase en la que se encontró** (estática / perfil 1 / perfil 2 / perfil 3)
- **Severidad**: 🔴 Crítico (crash, pérdida de datos, vulnerabilidad grave) · 🟠 Alto (función principal rota o soft-lock) · 🟡 Medio (funciona mal pero se puede usar) · 🟢 Bajo (detalle o cosmético). Los fallos de lógica o coherencia también llevan severidad según su impacto.
- **Estado**: `SOSPECHOSO` → `CONFIRMADO` o `DESCARTADO` → `ARREGLADO` (o `PENDIENTE` si no se pudo arreglar con seguridad)
- **Cómo reproducirlo** (pasos exactos) y **qué ocurre**
- **Evidencia** (archivo y línea, log, resultado de la prueba)
- **Causa raíz probable**

Un bug pasa a `CONFIRMADO` solo si lo has reproducido en ejecución real o si el fallo en el código es inequívoco (por ejemplo, usar una variable que no existe). Si lo reproduces, intenta hacerlo **dos veces** para descartar casualidades.

---

## FASE 0: ENTENDER EL PROYECTO

Antes de buscar nada:
1. Identifica qué es, su stack, estructura de archivos, dependencias y cómo se ejecuta.
2. Haz el **inventario de features**: lista TODAS las funciones, pantallas, botones, rutas, mecánicas, escenarios, comandos o salidas. Será tu referencia de cobertura en la fase dinámica.
3. Mapea los **flujos principales** (de la entrada a la salida) y dónde se guardan los datos.
4. Detecta el **tipo de proyecto** y activa los **módulos específicos** del final de este prompt (puede ser más de uno).

---

## FASE 1: ANÁLISIS ESTÁTICO (solo leer, no tocar)

**1A. Comprobaciones automáticas** (las que existan): build, lint, comprobación de tipos, tests y auditoría de dependencias. Anota los fallos relevantes.

**1B. Revisión del código completo.** Los bugs claros van como `CONFIRMADO`; los dudosos, como `SOSPECHOSO`. Revisa estas categorías:

- **Errores directos**: sintaxis, variables o funciones no definidas, imports rotos, tipos incorrectos, nombres o rutas que no coinciden
- **Lógica**: condiciones invertidas, off-by-one, cálculos erróneos, flujos que no llevan a ningún sitio, estados contradictorios
- **Casos límite**: vacío, nulo, cero, negativos, números enormes, textos larguísimos, emojis o caracteres raros, listas vacías, primer uso sin datos
- **Asincronía y estado**: condiciones de carrera, promesas sin gestionar, estados desincronizados, acciones duplicadas por doble clic o doble envío
- **Gestión de errores**: qué pasa si falla la red, una API, un guardado, un archivo inexistente o un permiso denegado
- **Persistencia**: datos que se pierden o corrompen al recargar o cerrar, formatos de datos que cambian entre versiones
- **Recursos**: fugas de memoria, listeners o temporizadores sin limpiar, bucles infinitos, cosas que se acumulan sin límite
- **Código a medias o falso**: TODOs, funciones vacías, datos de ejemplo hardcodeados, cosas simuladas que parecen funcionar pero no hacen lo que dicen
- **Código muerto o duplicado** y dependencias innecesarias o desactualizadas
- **Coherencia y sentido común**: cosas que funcionan pero no tienen sentido (orientaciones, escalas, textos, comportamientos ilógicos)
- **Seguridad**: claves o secretos expuestos, validación solo en el cliente, inyecciones, permisos excesivos, datos sensibles sin proteger
- **UI/UX en código**: botones sin acción, cargas que nunca terminan, textos sin definir, falta de feedback ante errores

---

## FASE 2: ANÁLISIS DINÁMICO (usar la app de verdad)

Ejecuta la app (navegador agente, emulador, terminal o lo que tengas) y úsala desde **3 perfiles**. Los tres anotan sus bugs en la misma lista. Entre los tres **debes verificar todos los bugs `SOSPECHOSO` de la Fase 1**: probarlos de verdad y pasarlos a `CONFIRMADO` o `DESCARTADO` con evidencia.

### 👤 2A. Perfil 1: usuario nuevo y normal
Acaba de llegar. Usa la app con naturalidad, descubre sus funciones y hace lo que haría una persona normal en una sesión típica; no usa todas, solo lo que necesita. Fíjate en lo confuso, lo que falla en el uso cotidiano y lo que "no tiene sentido" a primera vista.

### 🧪 2B. Perfil 2: beta tester profesional
Prueba **absolutamente todo**. Sigue el inventario de la Fase 0 y toca cada función, página, botón, mecánica, escenario o salida, con combinaciones y distintos estados (con y sin datos, primera vez y tras muchos usos, sesión larga). Incluye:
- **Comportamiento torpe o caótico**: clics repetidos, botón atrás, recargar a mitad de una acción, varias pestañas, cerrar sin guardar, hacer cosas en orden raro
- **Entornos**: móvil y escritorio, distintos tamaños y orientaciones, otro navegador si puedes, conexión lenta o caída
- **Rendimiento**: lag, FPS, tiempos de carga, consumo que crece con el uso
- **UI**: textos cortados, elementos solapados, desbordes, contrastes ilegibles, estados vacíos feos

Al terminar, **compara con el inventario** y lista qué features no pudiste probar y por qué.

### 💀 2C. Perfil 3: hacker / destructor
Tiene acceso a todo el código y su único objetivo es **romper la app**. Fuerza lo improbable: entradas maliciosas o absurdas, secuencias rarísimas, bugs difíciles de provocar, condiciones de carrera, saturación, manipulación del almacenamiento o del estado, saltarse validaciones, abusar de límites, explotar vulnerabilidades. Va a matar: si hay un fallo raro, lo busca hasta forzarlo. Respeta siempre la regla 6 (solo entorno local o de prueba).

---

## FASE 3: CONSOLIDAR (y preguntarme solo si hace falta)

1. Revisa la lista: deduplica, agrupa por causa raíz y ordena por severidad.
2. Los bugs `CONFIRMADO` se arreglarán sin preguntar.
3. **Única excepción en la que me preguntas antes de arreglar**: si queda algún bug `SOSPECHOSO` que no has podido confirmar ni descartar (por ejemplo, el código dice que debería fallar pero no lo reproduces, o es un caso muy raro). Entonces, **antes de empezar a arreglar**, muéstrame solo esos casos con: qué sospechas, por qué, qué probaste y cómo puedo comprobarlo yo. Espera mi respuesta (es un bug / no lo es) y continúa.
4. Si no hay sospechosos pendientes, pasa directamente a la Fase 4 sin parar.
5. Si no puedes esperar mi respuesta (por ejemplo, ejecución no interactiva), no te bloquees: arregla los confirmados y deja los sospechosos, con su explicación, para el informe final.

---

## FASE 4: ARREGLAR

Ahora sí puedes modificar código.
- **Antes de tocar nada**, haz una copia de seguridad (commit o rama nueva en git; si no hay git, copia del proyecto).
- Orden: de mayor a menor severidad, agrupando los bugs que comparten causa raíz.
- **Un fix por bug**: mínimo, localizado y sin tocar lo que no hace falta.
- **Tras cada fix**: repite los pasos de reproducción para comprobar que el bug ya no ocurre, y verifica que lo cercano sigue funcionando (regresión). Si rompe algo, deshazlo y plantéalo de otra forma.
- Si un fix es arriesgado, toca mucho código o exige un cambio de diseño, no lo hagas a ciegas: déjalo como `PENDIENTE` y explícalo en el informe, con la solución que propones.
- Con git, un commit por bug (mensaje claro con su ID).
- Marca un bug como `ARREGLADO` solo cuando lo hayas verificado.
- Limpia lo que hayas dejado: datos de prueba, logs o código de depuración.

---

## FASE 5: VERIFICACIÓN FINAL

Cuando hayas terminado todos los fixes, haz una pasada completa de regresión: ejecuta de nuevo build y tests (si existen) y recorre los flujos principales de la app para confirmar que todo sigue funcionando y que ningún arreglo ha roto otra cosa.

---

## FASE 6: INFORME FINAL (formato obligatorio, en este orden)

### 1. Resumen por fases
Qué se encontró en cada fase (estática, perfil 1, perfil 2, perfil 3): número de bugs y los más relevantes. Incluye la **cobertura**: qué porcentaje aproximado del inventario de features pudiste probar y qué cosas **no pudiste verificar**, con el motivo.

### 2. Lista completa de bugs
Ordenados por severidad. Para cada uno: ID, título, severidad, fase donde se encontró, **cómo se reproducía**, **qué hacía**, **cómo se arregló** y estado (`ARREGLADO`, `PENDIENTE` o `DESCARTADO`).

### 3. ⚠️ BUGS SOSPECHOSOS (lo más importante, ponlo al final)
Todos los casos en los que sospechaste un bug pero no pudiste confirmarlo del todo, estén arreglados o no: qué sospechabas, qué intentaste para provocarlo, por qué no estás seguro y si lo arreglaste preventivamente o lo dejaste sin tocar. Deberían ser pocos, pero no te dejes ninguno.

---

## MÓDULOS ESPECÍFICOS (actívalos según el tipo de proyecto)

### 🎮 Videojuego
Además de lo anterior, busca especialmente:
- **Coherencia del mundo**: objetos flotando o enterrados, puentes o edificios sin sentido, escalas incoherentes, modelos orientados al revés, texturas faltantes o estiradas
- **Colisiones y físicas**: atravesar paredes o suelo, caer al vacío, quedarse atascado, objetos que s