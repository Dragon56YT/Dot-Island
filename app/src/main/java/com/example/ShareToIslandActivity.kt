package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.example.ui.i18n.AppStringsCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Lightweight Share-Sheet receiver ("Send to Dot Island Vault") that captures shared
 * text, URLs, or boarding-pass snippets into Clip Vault and pins a persistent Shelf
 * Drop Zone card inside Dot Island so the user can reference or copy it across apps.
 */
class ShareToIslandActivity : Activity() {

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        processIntentAndFinish(intent)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        processIntentAndFinish(intent)
    }

    override fun onDestroy() {
        activityScope.cancel()
        super.onDestroy()
    }

    private fun processIntentAndFinish(targetIntent: Intent?) {
        val app = application as? DotIslandApplication
        if (app == null || app.hasLoadedPreferences.value) {
            handleShareIntent(targetIntent)
            finish()
            return
        }
        activityScope.launch {
            withTimeoutOrNull(PREFS_LOAD_TIMEOUT_MS) {
                app.hasLoadedPreferences.first { it }
            }
            if (!isFinishing && !isDestroyed) {
                handleShareIntent(targetIntent)
                finish()
            }
        }
    }

    private fun handleShareIntent(intent: Intent?) {
        val app = application as? DotIslandApplication ?: return
        val prefs = app.eventManager.preferences.value
        val strings = AppStringsCatalog.forLanguage(prefs.appLanguage).service

        if (!prefs.enableShareShelf) {
            Toast.makeText(this, strings.shelfDisabledNotice, Toast.LENGTH_SHORT).show()
            return
        }

        val extracted = extractSharedPayload(intent)
        if (extracted == null) {
            Toast.makeText(this, strings.shelfNothingToPin, Toast.LENGTH_SHORT).show()
            return
        }

        val (subject, body) = extracted
        val cleanBody = body.trim().take(MAX_SHARED_BODY_CHARS)
        val displayTitle = subject?.trim()?.takeIf { it.isNotBlank() && it != cleanBody }?.take(64)
            ?: cleanBody.lineSequence().firstOrNull().orEmpty().take(48)
        val displaySubtitle = cleanBody.take(96)

        if (prefs.enableClipVault) {
            app.eventManager.recordClipVaultItem(
                text = cleanBody,
                sourceLabel = strings.shelfVaultSource,
                isOtp = Regex("""^\d{4,8}$""").matches(cleanBody),
                isQuickNote = true,
            )
        }

        app.eventManager.upsertShelfItem(
            title = displayTitle.ifBlank { strings.shelfDefaultTitle },
            subtitle = displaySubtitle,
            fullTextOrUrl = cleanBody,
            autoExpand = true,
        )

        Toast.makeText(this, strings.shelfPinnedToast, Toast.LENGTH_SHORT).show()
    }

    private fun extractSharedPayload(intent: Intent?): Pair<String?, String>? {
        if (intent == null) return null
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                    ?: extractUriFallback(intent)
                    ?: extractClipDataTexts(intent).firstOrNull()
                val clean = text?.trim()?.takeIf { it.isNotBlank() } ?: return null
                return subject to clean
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val texts = intent.getStringArrayListExtra(Intent.EXTRA_TEXT)
                    ?.mapNotNull { it?.trim()?.takeIf(String::isNotBlank) }
                    .orEmpty()
                val uris = extractMultipleUris(intent)
                val clips = extractClipDataTexts(intent)
                val combined = (texts + uris + clips)
                    .distinct()
                    .take(MAX_MULTI_ITEMS)
                    .joinToString("\n")
                if (combined.isBlank()) return null
                return subject to combined
            }
            else -> return null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractUriFallback(intent: Intent): String? {
        val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        return uri?.toString()?.takeIf { it.isNotBlank() }
    }

    @Suppress("DEPRECATION")
    private fun extractMultipleUris(intent: Intent): List<String> {
        val uris: List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
        val parsed = uris.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotBlank) }
        if (parsed.isNotEmpty()) return parsed
        return listOfNotNull(extractUriFallback(intent))
    }

    private fun extractClipDataTexts(intent: Intent): List<String> {
        val clip = intent.clipData ?: return emptyList()
        val items = mutableListOf<String>()
        val count = clip.itemCount.coerceAtMost(MAX_MULTI_ITEMS)
        for (i in 0 until count) {
            val item = clip.getItemAt(i) ?: continue
            val value = item.text?.toString()?.trim()?.takeIf(String::isNotBlank)
                ?: item.uri?.toString()?.trim()?.takeIf(String::isNotBlank)
            if (value != null) items += value
        }
        return items
    }

    private companion object {
        const val PREFS_LOAD_TIMEOUT_MS = 1500L
        const val MAX_SHARED_BODY_CHARS = 2048
        const val MAX_MULTI_ITEMS = 16
    }
}
