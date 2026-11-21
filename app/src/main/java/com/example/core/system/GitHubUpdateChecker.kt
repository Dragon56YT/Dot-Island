package com.example.core.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseUrl: String,
        val releaseNotes: String,
        val directApkUrl: String? = null,
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Comprueba nuevas versiones en GitHub Releases y abre la página oficial en el navegador.
 * Cumple con Google Play Policy al delegar la descarga al navegador del usuario sin REQUEST_INSTALL_PACKAGES.
 */
object GitHubUpdateChecker {

    suspend fun checkLatestRelease(
        repoSlug: String,
        currentVersionName: String,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val cleanSlug = repoSlug.trim().trim('/')
        if (!cleanSlug.contains('/')) {
            return@withContext UpdateCheckResult.Error("Repositorio inválido (usa usuario/repo)")
        }

        val latestObj = fetchJsonObject("https://api.github.com/repos/$cleanSlug/releases/latest")
            ?: fetchFirstReleaseFromList("https://api.github.com/repos/$cleanSlug/releases?per_page=3")
            ?: return@withContext UpdateCheckResult.Error("No se encontraron releases publicados en $cleanSlug")

        val tagName = latestObj.optString("tag_name").trim()
        val releaseTitle = latestObj.optString("name").trim()
        val htmlUrl = latestObj.optString("html_url").trim()
        val body = latestObj.optString("body").trim()

        val remoteVersionToken = extractVersionToken(tagName)
            ?: extractVersionToken(releaseTitle)
            ?: tagName.ifBlank { currentVersionName }

        val apkAssetUrl = latestObj.optJSONArray("assets")?.let { assets ->
            (0 until assets.length())
                .mapNotNull { idx -> assets.optJSONObject(idx) }
                .firstOrNull { asset ->
                    asset.optString("name").endsWith(".apk", ignoreCase = true)
                }
                ?.optString("browser_download_url")
                ?.takeIf { it.isNotBlank() }
        }

        val isNewer = compareVersions(remoteVersionToken, currentVersionName) > 0
        if (isNewer && htmlUrl.isNotBlank()) {
            UpdateCheckResult.UpdateAvailable(
                latestVersion = remoteVersionToken,
                releaseUrl = htmlUrl,
                releaseNotes = body.take(280),
                directApkUrl = apkAssetUrl,
            )
        } else {
            UpdateCheckResult.UpToDate(currentVersionName)
        }
    }

    fun openReleaseInBrowser(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun fetchJsonObject(endpoint: String): JSONObject? = runCatching {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DotIsland-Android")
        }
        try {
            if (conn.responseCode in 200..299) {
                val payload = conn.inputStream.bufferedReader().use { it.readText() }
                JSONObject(payload)
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchFirstReleaseFromList(endpoint: String): JSONObject? = runCatching {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6_000
            readTimeout = 6_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "DotIsland-Android")
        }
        try {
            if (conn.responseCode in 200..299) {
                val payload = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONArray(payload)
                if (arr.length() > 0) arr.optJSONObject(0) else null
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
        val rParts = remote.removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val lParts = local.removePrefix("v").removePrefix("V")
            .split('.').mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        if (rParts.isEmpty() || lParts.isEmpty()) return 0
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }
}
