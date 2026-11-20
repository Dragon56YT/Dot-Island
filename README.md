# Dot Island v0.2

Dynamic Island nativa para **Nothing Phone (3a)** inspirada en **Nothing OS 5.0**, desarrollada en Kotlin y Jetpack Compose.

Créditos: **Alejandro Arbós Gómez**

## Compilar y descargar el APK desde GitHub (sin PC ni cable USB)

Este repositorio incluye el flujo automático de **GitHub Actions** (`Build Dot Island APK`) preparado para compilar el `.apk` directamente en la nube usando **Gradle 9.3.1** y el certificado de firma incluido (`debug.keystore.base64`), sin necesidad de `gradlew` ni de configurar secretos adicionales.

### Pasos desde el móvil o navegador:
1. Sube el proyecto a tu repositorio en **GitHub** (o usa **Push to GitHub** desde Google AI Studio).
2. En GitHub, entra a la pestaña **Actions** → **Build Dot Island APK** (si es la primera vez, acepta activar los workflows).
3. El flujo se ejecutará automáticamente al hacer *push* a `main`/`master`, o manualmente pulsando **Run workflow**.
4. Al terminar (2–3 minutos), puedes descargar el APK de dos formas:
   - **Directo sin descomprimir (.apk):** entra en la sección **Releases** del repositorio y abre **Dot Island v0.1 (APK)** → descarga `DotIsland-v0.1-debug.apk`.
   - **Desde Actions (ZIP):** al final de la ejecución en **Artifacts** → descarga `DotIsland-APK` y descomprímelo en la app Archivos.

### Si quieres compilar un APK `release` firmado con tu propia clave:
Añade estos tres secretos en **Settings → Secrets and variables → Actions** de tu repositorio:
- `KEYSTORE_BASE64`: tu archivo `.jks` convertido a Base64.
- `STORE_PASSWORD`: contraseña del keystore.
- `KEY_PASSWORD`: contraseña del alias `upload`.

### Solución si Android bloquea la instalación:
- Si aparece **Play Protect**, toca **Más detalles → Instalar de todas formas**.
- Activa **Instalar aplicaciones desconocidas** para tu navegador o gestor de archivos en **Ajustes → Apps → Acceso especial a apps**.
- Si tenías instalada una compilación anterior con otra firma, desinstálala primero antes de instalar el nuevo APK.
