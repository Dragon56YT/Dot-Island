package com.example.core.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val releaseNotes: String,
        val directApkUrl: String? = null,
        val apiAssetUrl: String? = null,
        val assetName: String? = null,
        val assetSizeBytes: Long = 0L,
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

sealed interface OtaDownloadState {
    data object Idle : OtaDownloadState
    data class Downloading(
        val progressPercent: Int,
        val bytesRead: Long,
        val totalBytes: Long,
    ) : OtaDownloadState
    data object Verifying : OtaDownloadState
    data class ReadyToInstall(
        val apkFile: File,
        val versionName: String,
        val versionCode: Long,
    ) : OtaDownloadState
    data class PermissionRequired(
        val apkFile: File,
        val versionName: String,
    ) : OtaDownloadState
    data class SignatureMismatch(
        val apkCertSha256: String,
        val installedCertSha256: String,
        val detailMessage: String,
    ) : OtaDownloadState
    data class Error(val message: String) : OtaDownloadState
}

/**
 * Comprueba nuevas versiones en GitHub Releases, descarga el APK dentro de la app,
 * verifica la firma SHA-256 antes de lanzar el instalador (evitando el error críptico
 * "App no instalada") y abre el diálogo nativo de actualización en un toque.
 */
object GitHubUpdateChecker {

    private const val MAX_REDIRECTS = 5
    private const val BUFFER_BYTES = 16 * 1024

    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersionName: String,
        githubToken: String = "",
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!REPO_SLUG_REGEX.matches(cleanSlug) || cleanSlug.contains("..")) {
            return@withContext UpdateCheckResult.Error("Repositorio inválido (usa usuario/repo)")
        }

        val token = githubToken.trim()
        val latestAttempt = fetchJsonObject("https://api.github.com/repos/$cleanSlug/releases/latest", token)
        val releaseObj = latestAttempt.json
            ?: fetchFirstReleaseFromList("https://api.github.com/repos/$cleanSlug/releases?per_page=5", token)

        if (releaseObj == null) {
            val statusCode = latestAttempt.httpCode
            val msg = when (statusCode) {
                401, 403 -> "Acceso denegado (si el repo es privado, añade tu token GitHub en Sistema)"
                404 -> "No se encontraron releases publicados en $cleanSlug (si es privado, añade token)"
                else -> "No se pudo conectar con GitHub Releases en $cleanSlug"
            }
            return@withContext UpdateCheckResult.Error(msg)
        }

        val tagName = releaseObj.optString("tag_name").trim()
        val releaseTitle = releaseObj.optString("name").trim()
        val htmlUrl = releaseObj.optString("html_url").trim()
        val body = releaseObj.optString("body").trim()

        val remoteVersionToken = extractVersionToken(tagName)
            ?: extractVersionToken(releaseTitle)
            ?: tagName.ifBlank { currentVersionName }

        var directApkUrl: String? = null
        var apiAssetUrl: String? = null
        var assetName: String? = null
        var assetSizeBytes = 0L

        releaseObj.optJSONArray("assets")?.let { assets ->
            val apkAsset = (0 until assets.length())
                .mapNotNull { idx -> assets.optJSONObject(idx) }
                .firstOrNull { asset ->
                    asset.optString("name").endsWith(".apk", ignoreCase = true)
                }
            if (apkAsset != null) {
                directApkUrl = apkAsset.optString("browser_download_url").takeIf { it.isNotBlank() }
                apiAssetUrl = apkAsset.optString("url").takeIf { it.isNotBlank() }
                assetName = apkAsset.optString("name").takeIf { it.isNotBlank() }
                assetSizeBytes = apkAsset.optLong("size", 0L).coerceAtLeast(0L)
            }
        }

        val isNewer = compareVersions(remoteVersionToken, currentVersionName) > 0
        if (isNewer && (htmlUrl.isNotBlank() || directApkUrl != null || apiAssetUrl != null)) {
            UpdateCheckResult.UpdateAvailable(
                latestVersion = remoteVersionToken,
                releaseUrl = htmlUrl,
                releaseNotes = body.take(400),
                directApkUrl = directApkUrl,
                apiAssetUrl = apiAssetUrl,
                assetName = assetName,
                assetSizeBytes = assetSizeBytes,
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersionName)
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        update: UpdateCheckResult.UpdateAvailable,
        githubToken: String = "",
        onProgress: (percent: Int, bytesRead: Long, totalBytes: Long) -> Unit = { _, _, _ -> },
    ): OtaDownloadState = withContext(Dispatchers.IO) {
        val cleanToken = githubToken.trim()
        val useApiAsset = cleanToken.isNotBlank() && !update.apiAssetUrl.isNullOrBlank()
        val downloadUrl = when {
            useApiAsset -> update.apiAssetUrl!!
            !update.directApkUrl.isNullOrBlank() -> update.directApkUrl!!
            !update.apiAssetUrl.isNullOrBlank() -> update.apiAssetUrl!!
            else -> return@withContext OtaDownloadState.Error("El release no incluye ningún archivo .apk adjunto.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val partFile = File(updatesDir, "DotIsland-update.apk.part")
        val targetFile = File(updatesDir, "DotIsland-update.apk")
        runCatching {
            if (partFile.exists()) partFile.delete()
            if (targetFile.exists()) targetFile.delete()
        }

        val downloadResult = runCatching {
            val conn = openUrlWithRedirects(
                rawUrl = downloadUrl,
                githubToken = cleanToken,
                acceptHeader = if (useApiAsset) "application/octet-stream" else "*/*",
            )
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@runCatching when (code) {
                        401, 403, 404 -> "Error HTTP $code al descargar APK. Si el repo es privado, revisa tu token GitHub."
                        else -> "Error HTTP $code al descargar la actualización."
                    }
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: update.assetSizeBytes
                var bytesRead = 0L
                var lastReportedPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                            bytesRead += read
                            val pct = if (total > 0L) {
                                ((bytesRead * 100L) / total).toInt().coerceIn(0, 100)
                            } else {
                                -1
                            }
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(pct, bytesRead, total)
                            }
                        }
                        output.flush()
                    }
                }
                null
            } finally {
                conn.disconnect()
            }
        }.getOrElse { err ->
            "Error de red descargando el APK: ${err.localizedMessage ?: err::class.java.simpleName}"
        }

        if (downloadResult != null) {
            runCatching { partFile.delete() }
            return@withContext OtaDownloadState.Error(downloadResult)
        }

        if (!partFile.exists() || partFile.length() < 1024L || !isValidZipApkHeader(partFile)) {
            runCatching { partFile.delete() }
            return@withContext OtaDownloadState.Error(
                "El archivo descargado no es un APK válido (posible bloqueo de repo privado o enlace HTML).",
            )
        }

        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }

        verifyDownloadedApk(context, targetFile, update.latestVersion)
    }

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        fallbackVersionName: String,
    ): OtaDownloadState {
        if (!apkFile.exists() || !isValidZipApkHeader(apkFile)) {
            return OtaDownloadState.Error("Archivo APK no encontrado o corrupto.")
        }

        val archiveInfo = readApkPackageInfo(context, apkFile.absolutePath)
            ?: return OtaDownloadState.Error("No se pudo inspeccionar el paquete APK descargado.")

        if (archiveInfo.packageName != context.packageName) {
            return OtaDownloadState.Error(
                "El APK descargado (${archiveInfo.packageName}) no coincide con esta app (${context.packageName}).",
            )
        }

        val apkVersionCode = packageVersionCode(archiveInfo)
        val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
        if (apkVersionCode in 1 until installedVersionCode) {
            return OtaDownloadState.Error(
                "El APK tiene un build inferior ($apkVersionCode < $installedVersionCode). Sube versionCode para actualizar.",
            )
        }

        val installedCert = getInstalledSigningCertSha256(context)
        val apkCert = getPackageSigningCertSha256(archiveInfo)
        if (!installedCert.isNullOrBlank() && !apkCert.isNullOrBlank() && !installedCert.equals(apkCert, ignoreCase = true)) {
            return OtaDownloadState.SignatureMismatch(
                apkCertSha256 = apkCert,
                installedCertSha256 = installedCert,
                detailMessage = "La firma del APK nuevo (${apkCert.take(12)}…) difiere de la versión instalada (${installedCert.take(12)}…). Android mostraría «App no instalada» al intentar sobrescribir.",
            )
        }

        val versionName = archiveInfo.versionName?.takeIf { it.isNotBlank() } ?: fallbackVersionName
        return if (canInstallPackages(context)) {
            OtaDownloadState.ReadyToInstall(
                apkFile = apkFile,
                versionName = versionName,
                versionCode = apkVersionCode,
            )
        } else {
            OtaDownloadState.PermissionRequired(
                apkFile = apkFile,
                versionName = versionName,
            )
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
            true
        }.getOrDefault(false)
    }

    fun openUnknownSourcesSettings(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun getInstalledSigningCertSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, flags)
            }
            getPackageSigningCertSha256(pkgInfo)
        }.getOrNull()
    }

    private fun readApkPackageInfo(context: Context, apkPath: String): PackageInfo? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, flags)
            }
        }.getOrNull()
    }

    internal fun getPackageSigningCertSha256(pkgInfo: PackageInfo): String? {
        val sig: Signature? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()
                ?: pkgInfo.signingInfo?.signingCertificateHistory?.firstOrNull()
                ?: @Suppress("DEPRECATION") pkgInfo.signatures?.firstOrNull()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures?.firstOrNull()
        }
        val rawBytes = sig?.toByteArray() ?: return null
        return sha256Hex(rawBytes)
    }

    internal fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02X".format(it) }
    }

    internal fun isValidZipApkHeader(file: File): Boolean {
        val header = runCatching {
            file.inputStream().use { input ->
                val buf = ByteArray(4)
                val n = input.read(buf)
                if (n >= 2) buf.copyOf(n) else ByteArray(0)
            }
        }.getOrDefault(ByteArray(0))
        return isValidApkMagic(header)
    }

    internal fun isValidApkMagic(header: ByteArray): Boolean =
        header.size >= 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()

    private fun packageVersionCode(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }

    fun openReleaseInBrowser(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        val parsed = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https" && scheme != "http") return false
        val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    internal fun shouldAttachGithubAuthHeader(host: String?): Boolean {
        val normalized = host?.trim()?.lowercase() ?: return false
        return normalized == "github.com" || normalized.endsWith(".github.com")
    }

    private fun openUrlWithRedirects(
        rawUrl: String,
        githubToken: String,
        acceptHeader: String,
    ): HttpURLConnection {
        var currentUrl = rawUrl
        var redirects = 0
        while (true) {
            val url = URL(currentUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                requestMethod = "GET"
                connectTimeout = 12_000
                readTimeout = 30_000
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("User-Agent", "DotIsland-Android/${BuildConfig.VERSION_NAME}")
                if (githubToken.isNotBlank() && shouldAttachGithubAuthHeader(url.host)) {
                    setRequestProperty("Authorization", "Bearer $githubToken")
                }
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308) && redirects < MAX_REDIRECTS) {
                val location = conn.getHeaderField("Location")
                if (location.isNullOrBlank()) return conn
                conn.disconnect()
                currentUrl = URL(url, location).toString()
                redirects++
            } else {
                return conn
            }
        }
    }

    private data class JsonFetchResult(
        val json: JSONObject?,
        val httpCode: Int,
    )

    private fun fetchJsonObject(endpoint: String, githubToken: String): JsonFetchResult {
        var code = -1
        val obj = runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DotIsland-Android/${BuildConfig.VERSION_NAME}")
                if (githubToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $githubToken")
                }
            }
            try {
                code = conn.responseCode
                if (code in 200..299) {
                    val payload = conn.inputStream.bufferedReader().use { it.readText() }
                    JSONObject(payload)
                } else {
                    null
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
        return JsonFetchResult(obj, code)
    }

    private fun fetchFirstReleaseFromList(endpoint: String, githubToken: String): JSONObject? = runCatching {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DotIsland-Android/${BuildConfig.VERSION_NAME}")
            if (githubToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $githubToken")
            }
        }
        try {
            if (conn.responseCode in 200..299) {
                val payload = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(payload)
                (0 until arr.length())
                    .mapNotNull { arr.optJSONObject(it) }
                    .firstOrNull { !it.optBoolean("draft", false) }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    internal fun extractVersionToken(raw: String): String? {
        val match = Regex("""v?(\d+(?:\.\d+)+)""", RegexOption.IGNORE_CASE).find(raw)
        return match?.groupValues?.get(1)
    }

    internal fun compareVersions(remote: String, local: String): Int {
        val rClean = remote.trim().removePrefix("v").removePrefix("V")
        val lClean = local.trim().removePrefix("v").removePrefix("V")
        val rCore = rClean.substringBefore('-').substringBefore('+')
        val lCore = lClean.substringBefore('-').substringBefore('+')
        val leadingDigits = Regex("""^(\d+)""")
        val rParts = rCore.split('.').mapNotNull { leadingDigits.find(it)?.groupValues?.get(1)?.toIntOrNull() }
        val lParts = lCore.split('.').mapNotNull { leadingDigits.find(it)?.groupValues?.get(1)?.toIntOrNull() }
        if (rParts.isEmpty() || lParts.isEmpty()) return 0
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        val rPre = rClean.substringAfter('-', "")
        val lPre = lClean.substringAfter('-', "")
        return when {
            rPre.isEmpty() && lPre.isNotEmpty() -> 1
            rPre.isNotEmpty() && lPre.isEmpty() -> -1
            else -> rPre.compareTo(lPre, ignoreCase = true)
        }
    }
}
