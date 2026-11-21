# Dot Island v0.3 Beta

**Dynamic Island nativa para Nothing Phone (3a)** inspirada en **Nothing OS 5.0**, construida 100% en **Kotlin + Jetpack Compose** con procesamiento local en el dispositivo (sin servidores ni telemetría externa).

Autor: **Alejandro Arbós Gómez**

---

## Novedades principales de v0.3

- **Pomodoro real multiciclo + No Molestar automático:** lanza ciclos `25/5` desde *Lab & Tools* o el Panel Completo, alternando Focus/Descanso automáticamente y restaurando tu perfil de sonido al finalizar.
- **Conmutador rápido Sonido / Vibración / Silencio / DND:** barra limpia de 4 botones en el Panel Standby de la isla.
- **Detector inteligente de códigos OTP (2FA):** extrae códigos de verificación bancaria/SMS/apps y añade un botón rápido **«Copiar»** que copia al portapapeles y limpia el aviso (strictly oculto en pantalla bloqueada por privacidad).
- **Puente líquido orgánico (Metaball) + Espectro FFT real:** animación orgánica entre nodos en *Split Pill* y ecualizador dot-matrix conectado en vivo a la sesión de audio.
- **5 temas visuales + 3 densidades de cápsula (`Mini`, `Estándar`, `XL`)** con vista previa fija colapsable en *Diseño*.
- **Respuestas rápidas de texto + dictado por voz:** chips editables de 1 toque, teclado inline y ventana translúcida de respuesta por voz.
- **Agrupación de chats (+N) y acciones de descarte configurables:** agrupa mensajes consecutivos por remitente y elige entre *Isla + Sistema*, *Solo Isla* o *Posponer 10 min*.
- **Bluetooth Audio + selector rápido:** muestra el auricular conectado y su batería dentro de la tarjeta multimedia y abre el selector nativo de salida al tocarlo.
- **Modo horizontal e inmersivo inteligente:** oculta automáticamente la cápsula cuando Android esconde la barra superior (vídeos/juegos) y permite elegir en *Reglas* entre **Ocultar**, **Junto a la cámara lateral** o **Mantener arriba**.
- **SDK real Nothing Glyph (Phone 3a / 24111):** sincronización LED trasera por reflexión segura para progreso, llamadas y alertas.
- **Filtro por palabras clave (`[S2]`):** silencia en la isla frases repetitivas como *"escribiendo"*, *"en línea"* o *"copia de seguridad"*.

---

## Cómo instalar y actualizar SIN perder datos ni configuración

A partir de esta versión **v0.3**, Dot Island genera **un único APK con firma consistente** (`DotIsland-v0.3.apk`) y soporte automático de **Android Auto Backup** + **Exportar/Importar JSON**.

1. **Actualizar encima:** descarga el último `DotIsland-v0.3.apk` desde **Releases** en este repositorio y tócalo en tu móvil: Android te mostrará **«Actualizar»** directamente sobre la versión instalada, conservando tus permisos y preferencias (nota: si vienes de una compilación antigua con distinta firma, esa única vez deberás desinstalar la previa o exportar primero tu configuración JSON).
2. **Comprobar actualizaciones desde la app:** abre **Sistema → Actualización fácil** y pulsa **«Buscar actualización en GitHub Releases»** (te lleva directo al navegador para descargar el nuevo APK).
3. **Copia de seguridad manual (opcional):** en **Sistema → Exportar JSON** puedes guardar un respaldo portátil de todos tus ajustes, atajos, temas y palabras filtradas.

---

## Compilar el APK automáticamente en GitHub (sin PC)

1. Sube tus cambios a tu repositorio de GitHub (`main` o `master`) o usa un tag `v0.3`.
2. Entra en **Actions → Build Dot Island APK** (se ejecuta automáticamente o pulsando *Run workflow*).
3. Descarga **`DotIsland-v0.3.apk`** directamente desde **Releases** (sin ZIP) o desde **Artifacts**.

> **Firma `release` propia (opcional):** Si quieres firmar todos tus APKs con tu propio certificado privado en lugar del keystore consistente del repositorio, añade en **Settings → Secrets and variables → Actions** los secretos `KEYSTORE_BASE64`, `STORE_PASSWORD` y `KEY_PASSWORD`.

---

## Permisos y solución de «Ajuste restringido» en Android 13–17

Al instalar mediante `.apk` fuera de Google Play, Android restringe inicialmente **Accesibilidad** y **Acceso a notificaciones**:

1. Mantén pulsado el icono de **Dot Island** en el cajón de aplicaciones.
2. Pulsa el botón de información (**ⓘ Info de la app**).
3. Toca los tres puntos (**⋮**) en la esquina superior derecha.
4. Selecciona **«Permitir ajustes restringidos»**.
5. Vuelve a **Dot Island → Sistema** y activa Accesibilidad, Acceso a notificaciones y, opcionalmente, **Control de No Molestar (DND)** para el modo Pomodoro.
