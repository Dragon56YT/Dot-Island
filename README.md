# Dot Island v1.0

**Dynamic Island nativa para Nothing Phone (3a)** inspirada en **Nothing OS 5.0**, construida 100% en **Kotlin + Jetpack Compose** con procesamiento local en el dispositivo (sin servidores ni telemetría externa).

Autor: **Alejandro Arbós Gómez**

---

## Novedades principales de v1.0

- **Actualizador OTA integrado dentro de la app:** detecta automáticamente nuevas versiones en GitHub Releases (con diálogo de **«Instalar ahora»** / **«Más tarde»**), descarga el APK directamente en la app y verifica la firma antes de lanzar el instalador del sistema.
- **Atajos Standby personalizables por ranura (`01`–`04`):** configura cualquier app instalada o herramienta integrada desde **Reglas → Atajos fijados** y úsalos desde la cápsula.
- **Pomodoro real multiciclo + No Molestar automático:** lanza ciclos `25/5` desde *Lab & Tools* o el Panel Completo, alternando Focus/Descanso automáticamente y restaurando tu perfil de sonido al finalizar.
- **Conmutador rápido Sonido / Vibración / Silencio / DND:** barra limpia de 4 botones en el Panel Standby de la isla.
- **Detector inteligente de códigos OTP (2FA):** extrae códigos de verificación bancaria/SMS/apps y añade un botón rápido **«Copiar»** que copia al portapapeles y limpia el aviso (estrictamente oculto en pantalla bloqueada por privacidad).
- **Puente líquido orgánico (Metaball) + Espectro FFT real:** animación orgánica entre nodos en *Split Pill* y ecualizador dot-matrix conectado en vivo a la sesión de audio.
- **5 temas visuales + 3 densidades de cápsula (`Mini`, `Estándar`, `XL`)** con vista previa fija y aislada en *Diseño*.
- **Respuestas rápidas de texto + dictado por voz:** chips editables de 1 toque, teclado inline y ventana translúcida de respuesta por voz.
- **Agrupación de chats (+N) y acciones de descarte configurables:** agrupa mensajes consecutivos por remitente y elige entre *Isla + Sistema*, *Solo Isla* o *Posponer 10 min*.
- **Bluetooth Audio + selector rápido:** muestra el auricular conectado y su batería dentro de la tarjeta multimedia y abre el selector nativo de salida al tocarlo.
- **Modo horizontal e inmersivo inteligente:** oculta automáticamente la cápsula cuando Android esconde la barra superior (vídeos/juegos) y permite elegir en *Reglas* entre **Ocultar**, **Junto a la cámara lateral** o **Mantener arriba**.
- **SDK real Nothing Glyph (Phone 3a / 24111):** sincronización LED trasera por reflexión segura para progreso, llamadas y alertas.
- **Filtro por palabras clave:** silencia en la isla frases repetitivas como *"escribiendo"*, *"en línea"* o *"copia de seguridad"*.

---

## Cómo instalar y actualizar SIN perder datos ni configuración

A partir de la firma consistente incluida en el repositorio (`debug.keystore.base64`), cada versión genera **un único APK firmado con la misma clave** (`DotIsland-v1.0.apk`, `DotIsland-v1.1.apk`, etc.) y soporte de **Android Auto Backup** + **Exportar/Importar JSON**.

1. **Actualizar directamente desde la app (OTA):** si hay una versión más reciente en GitHub Releases, Dot Island te avisará al abrirla o al pulsar **Sistema → Buscar actualización**, descargará el APK y abrirá **«Actualizar»** conservando tus permisos y ajustes.
2. **Importante si ves «App no instalada» la primera vez:** si el APK que tenías antes en el móvil se compiló fuera de tu GitHub Actions (con otro keystore distinto), Android impide sobreescribirlo por seguridad. Haz **Exportar JSON** en **Sistema**, desinstala esa compilación antigua una única vez, instala el APK generado por GitHub Actions e **Importa tu JSON**. A partir de ahí todas las siguientes actualizaciones se instalarán encima sin borrar nada.
3. **Copia de seguridad manual:** en **Sistema → Exportar JSON** puedes guardar un respaldo portátil (excluyendo el token opcional de GitHub por seguridad).

---

## Compilar el APK automáticamente en GitHub (sin PC)

1. Sube tus cambios a tu repositorio de GitHub (`main` o `master`) o crea un tag `v*` (por ejemplo `v1.1`).
2. Entra en **Actions → Build Dot Island APK** (se ejecuta automáticamente al hacer push o manualmente pulsando *Run workflow*).
3. El workflow lee automáticamente `versionName` desde `app/build.gradle.kts`, compila **`DotIsland-vX.Y.apk`** y lo publica en **Releases** bajo el tag `vX.Y`.

> **Firma `release` propia (opcional):** Si prefieres firmar tus APKs con tu propio certificado privado en lugar del `debug.keystore.base64` incluido en el repo, añade en **Settings → Secrets and variables → Actions** los secretos `KEYSTORE_BASE64`, `STORE_PASSWORD` y `KEY_PASSWORD` (alias `upload`).

---

## Permisos y solución de «Ajuste restringido» en Android 13–17

Al instalar mediante `.apk` fuera de Google Play, Android restringe inicialmente **Accesibilidad** y **Acceso a notificaciones**:

1. Mantén pulsado el icono de **Dot Island** en el cajón de aplicaciones.
2. Pulsa el botón de información (**ⓘ Info de la app**).
3. Toca los tres puntos (**⋮**) en la esquina superior derecha.
4. Selecciona **«Permitir ajustes restringidos»**.
5. Vuelve a **Dot Island → Sistema** y activa Accesibilidad, Acceso a notificaciones y, opcionalmente, **Control de No Molestar (DND)** para el modo Pomodoro.
