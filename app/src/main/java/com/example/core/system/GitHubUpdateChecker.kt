package com.example.core.system

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.jar.JarFile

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
        val expectedApkSha256: String? = null,
        val sha256AssetUrl: String? = null,
        val expectedSigningCertSha256: String? = null,
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

enum class SigningCertOrigin {
    GITHUB_OTA_COMPATIBLE,
    EXTERNAL_KEY,
    UNKNOWN,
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
        val apkFileSha256: String = "",
    ) : OtaDownloadState
    data class PermissionRequired(
        val apkFile: File,
        val versionName: String,
        val apkFileSha256: String = "",
    ) : OtaDownloadState
    data class SignatureMismatch(
        val apkCertSha256: String,
        val installedCertSha256: String,
        val detailMessage: String,
        val apkFile: File? = null,
        val versionName: String = "",
        val apkFileSha256: String = "",
    ) : OtaDownloadState
    data class Error(val message: String) : OtaDownloadState
}

/**
 * Checks new releases on GitHub Releases, downloads the APK in-app,
 * validates file SHA-256 checksums + multi-cert APK signing identities,
 * and allows both seamless updates and guided recovery on keystore rotation.
 */
object GitHubUpdateChecker {

    const val CANONICAL_GITHUB_OTA_CERT_SHA256 =
        "89D269D95F9C77A13A368BB862A2A4DDA7EF6D4D52EFCACA72D9687D56082015"

    private const val MAX_REDIRECTS = 5
    private const val BUFFER_BYTES = 16 * 1024

    private val REPO_SLUG_REGEX = Regex("""^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$""")
    private val SHA256_HEX_REGEX = Regex("""^[0-9a-fA-F]{64}$""")

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersionName: String,
        githubToken: String = "",
        language: AppLanguage = AppLanguage.ENGLISH,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val otaStrings = AppStringsCatalog.forLanguage(language).ota
        val cleanSlug = repoSlug.trim().trim('/')
        if (!REPO_SLUG_REGEX.matches(cleanSlug) || cleanSlug.contains("..")) {
            return@withContext UpdateCheckResult.Error(otaStrings.repoInvalid)
        }

        val token = githubToken.trim()
        val latestAttempt = fetchJsonObject("https://api.github.com/repos/$cleanSlug/releases/latest", token)
        val releaseObj = latestAttempt.json
            ?: fetchFirstReleaseFromList("https://api.github.com/repos/$cleanSlug/releases?per_page=5", token)

        if (releaseObj == null) {
            val statusCode = latestAttempt.httpCode
            val msg = when (statusCode) {
                401, 403 -> otaStrings.accessDenied
                404 -> otaStrings.noReleaseInRepo(cleanSlug)
                else -> otaStrings.githubConnectFailed(cleanSlug)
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
        var expectedApkSha256: String? = null
        var sha256AssetUrl: String? = null

        releaseObj.optJSONArray("assets")?.let { assets ->
            val assetList = (0 until assets.length()).mapNotNull { idx -> assets.optJSONObject(idx) }
            val apkAssets = assetList.filter { asset ->
                asset.optString("name").endsWith(".apk", ignoreCase = true)
            }
            val apkAsset = apkAssets.firstOrNull { asset ->
                val n = asset.optString("name")
                !n.contains("unsigned", ignoreCase = true) && n.contains("DotIsland", ignoreCase = true)
            } ?: apkAssets.firstOrNull { asset ->
                !asset.optString("name").contains("unsigned", ignoreCase = true)
            } ?: apkAssets.firstOrNull()
            if (apkAsset != null) {
                directApkUrl = apkAsset.optString("browser_download_url").takeIf { it.isNotBlank() }
                apiAssetUrl = apkAsset.optString("url").takeIf { it.isNotBlank() }
                assetName = apkAsset.optString("name").takeIf { it.isNotBlank() }
                assetSizeBytes = apkAsset.optLong("size", 0L).coerceAtLeast(0L)
                expectedApkSha256 = parseDigestSha256(apkAsset.optString("digest"))
            }
            val shaAsset = assetList.firstOrNull { asset ->
                val name = asset.optString("name")
                name.endsWith(".sha256", ignoreCase = true) || name.endsWith(".sha256sum", ignoreCase = true)
            }
            if (shaAsset != null) {
                sha256AssetUrl = if (token.isNotBlank()) {
                    shaAsset.optString("url").takeIf { it.isNotBlank() }
                        ?: shaAsset.optString("browser_download_url").takeIf { it.isNotBlank() }
                } else {
                    shaAsset.optString("browser_download_url").takeIf { it.isNotBlank() }
                        ?: shaAsset.optString("url").takeIf { it.isNotBlank() }
                }
            }
        }

        if (expectedApkSha256 == null) {
            expectedApkSha256 = extractSha256FromText(body)
        }
        val expectedSigningCertSha256 = extractSigningCertSha256FromText(body)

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
                expectedApkSha256 = expectedApkSha256,
                sha256AssetUrl = sha256AssetUrl,
                expectedSigningCertSha256 = expectedSigningCertSha256,
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersionName)
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        update: UpdateCheckResult.UpdateAvailable,
        githubToken: String = "",
        language: AppLanguage = AppLanguage.ENGLISH,
        onProgress: (percent: Int, bytesRead: Long, totalBytes: Long) -> Unit = { _, _, _ -> },
    ): OtaDownloadState = withContext(Dispatchers.IO) {
        val otaStrings = AppStringsCatalog.forLanguage(language).ota
        val cleanToken = githubToken.trim()
        val useApiAsset = cleanToken.isNotBlank() && !update.apiAssetUrl.isNullOrBlank()
        val downloadUrl = when {
            useApiAsset -> update.apiAssetUrl!!
            !update.directApkUrl.isNullOrBlank() -> update.directApkUrl!!
            !update.apiAssetUrl.isNullOrBlank() -> update.apiAssetUrl!!
            else -> return@withContext OtaDownloadState.Error(otaStrings.noApkAttached)
        }

        val resolvedExpectedSha256 = update.expectedApkSha256
            ?: update.sha256AssetUrl?.let { fetchSha256Asset(it, cleanToken) }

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
                        401, 403, 404 -> otaStrings.downloadHttpPrivate(code)
                        else -> otaStrings.downloadHttpError(code)
                    }
                }
                val total = conn.contentLengthLong.takeIf { it > 0L } ?: update.assetSizeBytes
                var bytesRead = 0L
                var lastReportedPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(BUFFER_BYTES)
                        while (true) {
                            coroutineContext.ensureActive()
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
            if (err is CancellationException) throw err
            otaStrings.downloadNetworkError(err.localizedMessage ?: err::class.java.simpleName)
        }

        if (downloadResult != null) {
            runCatching { partFile.delete() }
            return@withContext OtaDownloadState.Error(downloadResult)
        }

        if (!partFile.exists() || partFile.length() < 1024L || !isValidZipApkHeader(partFile)) {
            runCatching { partFile.delete() }
            return@withContext OtaDownloadState.Error(otaStrings.invalidDownloadedApk)
        }

        if (!partFile.renameTo(targetFile)) {
            partFile.copyTo(targetFile, overwrite = true)
            partFile.delete()
        }

        val verifiedState = verifyDownloadedApk(
            context = context,
            apkFile = targetFile,
            fallbackVersionName = update.latestVersion,
            language = language,
            expectedFileSha256 = resolvedExpectedSha256,
        )
        if (verifiedState is OtaDownloadState.Error) {
            runCatching { targetFile.delete() }
        }
        verifiedState
    }

    fun verifyDownloadedApk(
        context: Context,
        apkFile: File,
        fallbackVersionName: String,
        language: AppLanguage = AppLanguage.ENGLISH,
        expectedFileSha256: String? = null,
    ): OtaDownloadState {
        val otaStrings = AppStringsCatalog.forLanguage(language).ota
        if (!apkFile.exists() || !isValidZipApkHeader(apkFile)) {
            return OtaDownloadState.Error(otaStrings.apkFileMissingOrCorrupt)
        }

        val actualFileSha256 = computeFileSha256(apkFile)
        val cleanExpectedSha = parseDigestSha256(expectedFileSha256) ?: expectedFileSha256?.trim()?.takeIf { SHA256_HEX_REGEX.matches(it) }
        if (!cleanExpectedSha.isNullOrBlank() && !cleanExpectedSha.equals(actualFileSha256, ignoreCase = true)) {
            return OtaDownloadState.Error(otaStrings.checksumMismatch)
        }

        val archiveInfo = readApkPackageInfo(context, apkFile.absolutePath)
            ?: return OtaDownloadState.Error(otaStrings.apkInspectFailed)

        if (archiveInfo.packageName != context.packageName) {
            return OtaDownloadState.Error(
                otaStrings.apkPackageMismatch(archiveInfo.packageName ?: "", context.packageName),
            )
        }

        val apkVersionCode = packageVersionCode(archiveInfo)
        val installedVersionCode = BuildConfig.VERSION_CODE.toLong()
        if (apkVersionCode in 1 until installedVersionCode) {
            return OtaDownloadState.Error(
                otaStrings.apkDowngradeError(apkVersionCode, installedVersionCode),
            )
        }

        val versionName = archiveInfo.versionName?.takeIf { it.isNotBlank() } ?: fallbackVersionName

        val installedCerts = getInstalledSigningCertSha256Set(context)
        val apkCerts = getAllPackageSigningCertSha256(archiveInfo)
            .ifEmpty { extractApkJarCertSha256(apkFile) }

        if (installedCerts.isNotEmpty() && apkCerts.isNotEmpty()) {
            val sharesAnyCert = areSigningCertSetsCompatible(installedCerts, apkCerts)
            if (!sharesAnyCert) {
                val apkCertDisplay = apkCerts.first()
                val installedCertDisplay = installedCerts.first()
                return OtaDownloadState.SignatureMismatch(
                    apkCertSha256 = apkCertDisplay,
                    installedCertSha256 = installedCertDisplay,
                    detailMessage = otaStrings.apkSignatureMismatchDetail(
                        apkCertDisplay.take(12),
                        installedCertDisplay.take(12),
                    ),
                    apkFile = apkFile,
                    versionName = versionName,
                    apkFileSha256 = actualFileSha256,
                )
            }
        }

        return if (canInstallPackages(context)) {
            OtaDownloadState.ReadyToInstall(
                apkFile = apkFile,
                versionName = versionName,
                versionCode = apkVersionCode,
                apkFileSha256 = actualFileSha256,
            )
        } else {
            OtaDownloadState.PermissionRequired(
                apkFile = apkFile,
                versionName = versionName,
                apkFileSha256 = actualFileSha256,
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

    fun saveApkToDownloads(context: Context, apkFile: File, versionName: String = ""): String? {
        if (!apkFile.exists()) return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val safeVer = versionName.trim().replace(Regex("""[^A-Za-z0-9._-]"""), "")
        val fileName = if (safeVer.isNotBlank()) "DotIsland-v$safeVer.apk" else "DotIsland-update.apk"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        val copied = runCatching {
            resolver.openOutputStream(uri)?.use { output ->
                apkFile.inputStream().use { input -> input.copyTo(output) }
                output.flush()
            } ?: error("Null output stream")
            true
        }.getOrDefault(false)

        if (!copied) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }

        val finalizeValues = ContentValues().apply {
            put(MediaStore.Downloads.IS_PENDING, 0)
        }
        runCatching { resolver.update(uri, finalizeValues, null, null) }
        return fileName
    }

    fun saveJsonBackupToDownloads(
        context: Context,
        jsonContent: String,
        versionName: String = "",
    ): String? {
        if (jsonContent.isBlank()) return null
        val safeVer = versionName.trim().replace(Regex("""[^A-Za-z0-9._-]"""), "")
        val fileName = if (safeVer.isNotBlank()) "DotIsland-backup-v$safeVer.json" else "DotIsland-backup.json"
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return runCatching {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: return@runCatching null
                dir.mkdirs()
                File(dir, fileName).writeText(jsonContent, Charsets.UTF_8)
                fileName
            }.getOrNull()
        }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/json")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        val written = runCatching {
            resolver.openOutputStream(uri)?.use { output ->
                output.write(jsonContent.toByteArray(Charsets.UTF_8))
                output.flush()
            } ?: error("Null output stream")
            true
        }.getOrDefault(false)

        if (!written) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }

        val finalizeValues = ContentValues().apply {
            put(MediaStore.Downloads.IS_PENDING, 0)
        }
        runCatching { resolver.update(uri, finalizeValues, null, null) }
        return fileName
    }

    fun launchAppUninstall(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareApkFile(context: Context, apkFile: File, versionName: String = ""): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    if (versionName.isNotBlank()) "DotIsland-v$versionName.apk" else "DotIsland-update.apk",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Dot Island APK").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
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

    fun getInstalledSigningCertSha256(context: Context): String? =
        getInstalledSigningCertSha256Set(context).firstOrNull()

    fun getInstalledSigningCertSha256Set(context: Context): Set<String> {
        return runCatching {
            val pm = context.packageManager
            val modern = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(context.packageName, flags)
                }
                getAllPackageSigningCertSha256(pkgInfo)
            } else {
                emptySet()
            }
            if (modern.isNotEmpty()) return@runCatching modern

            @Suppress("DEPRECATION")
            val legacyFlags = PackageManager.GET_SIGNATURES
            val legacyInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(legacyFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, legacyFlags)
            }
            getAllPackageSigningCertSha256(legacyInfo)
        }.getOrDefault(emptySet())
    }

    private fun readApkPackageInfo(context: Context, apkPath: String): PackageInfo? {
        val pm = context.packageManager
        var modernInfo: PackageInfo? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            modernInfo = runCatching {
                val flags = PackageManager.GET_SIGNING_CERTIFICATES
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(flags.toLong()))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageArchiveInfo(apkPath, flags)
                }
            }.getOrNull()
            if (modernInfo != null && getAllPackageSigningCertSha256(modernInfo).isNotEmpty()) {
                return modernInfo
            }
        }
        val legacyInfo = runCatching {
            @Suppress("DEPRECATION")
            val legacyFlags = PackageManager.GET_SIGNATURES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.PackageInfoFlags.of(legacyFlags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkPath, legacyFlags)
            }
        }.getOrNull()
        return legacyInfo ?: modernInfo
    }

    internal fun getPackageSigningCertSha256(pkgInfo: PackageInfo): String? =
        getAllPackageSigningCertSha256(pkgInfo).firstOrNull()

    internal fun getAllPackageSigningCertSha256(pkgInfo: PackageInfo): Set<String> {
        val out = linkedSetOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.signingInfo?.apkContentsSigners?.forEach { sig ->
                sig?.toByteArray()?.let { out.add(sha256Hex(it)) }
            }
            pkgInfo.signingInfo?.signingCertificateHistory?.forEach { sig ->
                sig?.toByteArray()?.let { out.add(sha256Hex(it)) }
            }
        }
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.forEach { sig ->
            sig?.toByteArray()?.let { out.add(sha256Hex(it)) }
        }
        return out
    }

    internal fun extractApkJarCertSha256(apkFile: File): Set<String> {
        val out = linkedSetOf<String>()
        runCatching {
            val certFactory = CertificateFactory.getInstance("X.509")
            JarFile(apkFile).use { jar ->
                val entries = jar.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name.uppercase()
                    if (name.startsWith("META-INF/") &&
                        (name.endsWith(".RSA") || name.endsWith(".DSA") || name.endsWith(".EC"))
                    ) {
                        jar.getInputStream(entry).use { stream ->
                            val certs = runCatching { certFactory.generateCertificates(stream) }.getOrNull().orEmpty()
                            certs.forEach { cert ->
                                val encoded = (cert as? X509Certificate)?.encoded ?: cert.encoded
                                if (encoded != null && encoded.isNotEmpty()) {
                                    out.add(sha256Hex(encoded))
                                }
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    internal fun areSigningCertSetsCompatible(installed: Set<String>, incoming: Set<String>): Boolean {
        if (installed.isEmpty() || incoming.isEmpty()) return true
        val normInstalled = installed.map { it.trim().uppercase() }.toSet()
        return incoming.any { it.trim().uppercase() in normInstalled }
    }

    internal fun parseDigestSha256(raw: String?): String? {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return null
        val hex = if (clean.startsWith("sha256:", ignoreCase = true)) {
            clean.substringAfter(':').trim()
        } else {
            clean
        }
        return hex.takeIf { SHA256_HEX_REGEX.matches(it) }?.uppercase()
    }

    fun classifySigningCert(sha256: String?): SigningCertOrigin {
        val clean = normalizeHexDigest(sha256) ?: return SigningCertOrigin.UNKNOWN
        return if (clean.equals(CANONICAL_GITHUB_OTA_CERT_SHA256, ignoreCase = true)) {
            SigningCertOrigin.GITHUB_OTA_COMPATIBLE
        } else {
            SigningCertOrigin.EXTERNAL_KEY
        }
    }

    fun formatSha256Colon(sha256: String?): String {
        val clean = normalizeHexDigest(sha256) ?: return ""
        return clean.chunked(2).joinToString(":")
    }

    internal fun normalizeHexDigest(raw: String?): String? {
        val clean = raw?.replace(":", "")?.trim().orEmpty()
        return clean.takeIf { SHA256_HEX_REGEX.matches(it) }?.uppercase()
    }

    internal fun extractSigningCertSha256FromText(text: String): String? {
        if (text.isBlank()) return null
        val certPattern = Regex(
            """(?:signing|cert|certificate|certificado|firma|fingerprint|huella|keystore)[^\r\n]{0,40}sha-?256[^\da-fA-F]*([0-9a-fA-F]{64}|(?:[0-9a-fA-F]{2}:){31}[0-9a-fA-F]{2})""",
            RegexOption.IGNORE_CASE,
        )
        val match = certPattern.find(text) ?: return null
        return normalizeHexDigest(match.groupValues[1])
    }

    internal fun extractSha256FromText(text: String): String? {
        if (text.isBlank()) return null
        val certKeywords = Regex("""\b(cert|certificate|certificado|signing|firma|fingerprint|huella|keystore)\b""", RegexOption.IGNORE_CASE)
        val explicitApkMatch = Regex(
            """(?:apk[^\r\n]{0,32}sha-?256|sha-?256[^\r\n]{0,24}apk)[^\da-fA-F]*([0-9a-fA-F]{64})""",
            RegexOption.IGNORE_CASE,
        ).findAll(text).firstOrNull { match ->
            !certKeywords.containsMatchIn(match.value)
        }
        if (explicitApkMatch != null) {
            return explicitApkMatch.groupValues[1].uppercase()
        }
        val candidatePattern = Regex("""([^\r\n]{0,64}SHA-?256)[^\da-fA-F]*([0-9a-fA-F]{64})""", RegexOption.IGNORE_CASE)
        for (match in candidatePattern.findAll(text)) {
            val contextPrefix = match.groupValues[1]
            if (!certKeywords.containsMatchIn(contextPrefix)) {
                return match.groupValues[2].uppercase()
            }
        }
        return null
    }

    internal fun computeFileSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(BUFFER_BYTES)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                if (read > 0) md.update(buf, 0, read)
            }
        }
        return md.digest().joinToString("") { "%02X".format(it) }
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

    private fun fetchSha256Asset(url: String, githubToken: String): String? = runCatching {
        val isApiAsset = url.contains("api.github.com/")
        val conn = openUrlWithRedirects(
            rawUrl = url,
            githubToken = githubToken,
            acceptHeader = if (isApiAsset && githubToken.isNotBlank()) "application/octet-stream" else "*/*",
        )
        try {
            if (conn.responseCode in 200..299) {
                val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                val token = text.split(Regex("""\s+""")).firstOrNull().orEmpty()
                parseDigestSha256(token) ?: extractSha256FromText(text)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    internal fun isTrustedHttpsUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URL(rawUrl.trim()) }.getOrNull() ?: return false
        return parsed.protocol.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    private fun openUrlWithRedirects(
        rawUrl: String,
        githubToken: String,
        acceptHeader: String,
    ): HttpURLConnection {
        var currentUrl = rawUrl.trim()
        var redirects = 0
        while (true) {
            require(isTrustedHttpsUrl(currentUrl)) { "OTA requires HTTPS URL: $currentUrl" }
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
                val nextUrl = URL(url, location).toString()
                require(isTrustedHttpsUrl(nextUrl)) { "OTA redirect refused non-HTTPS target" }
                currentUrl = nextUrl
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
            require(isTrustedHttpsUrl(endpoint)) { "OTA API requires HTTPS endpoint" }
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7_000
                readTimeout = 7_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "DotIsland-Android/${BuildConfig.VERSION_NAME}")
                if (githubToken.isNotBlank() && shouldAttachGithubAuthHeader(url.host)) {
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
        require(isTrustedHttpsUrl(endpoint)) { "OTA API requires HTTPS endpoint" }
        val url = URL(endpoint)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 7_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DotIsland-Android/${BuildConfig.VERSION_NAME}")
            if (githubToken.isNotBlank() && shouldAttachGithubAuthHeader(url.host)) {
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
