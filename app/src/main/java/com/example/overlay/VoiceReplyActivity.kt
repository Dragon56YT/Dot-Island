package com.example.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.DotIslandApplication
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStringsCatalog

/**
 * Actividad transparente de puente para lanzar el reconocimiento de voz del sistema
 * desde la cápsula flotante y devolver la transcripción como respuesta rápida.
 */
class VoiceReplyActivity : ComponentActivity() {

    private var targetEventId: String? = null
    private var launchedSpeech: Boolean = false

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val id = targetEventId
        val app = application as? DotIslandApplication
        if (result.resultCode == Activity.RESULT_OK && id != null && app != null) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            if (transcript.isNotBlank()) {
                app.submitVoiceQuickReply(id, transcript)
            }
        }
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LAUNCHED_SPEECH, launchedSpeech)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launchedSpeech = savedInstanceState?.getBoolean(KEY_LAUNCHED_SPEECH, false) == true
        val app = application as? DotIslandApplication
        val kg = getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        val locked = app?.eventManager?.state?.value?.isDeviceLocked == true || (kg?.isKeyguardLocked == true)
        if (locked && app?.eventManager?.preferences?.value?.privacyMaskOnLockscreen == true) {
            finish()
            return
        }
        targetEventId = intent.getStringExtra(EXTRA_EVENT_ID)
        val lang = app?.eventManager?.preferences?.value?.appLanguage ?: AppLanguage.ENGLISH
        val prompt = intent.getStringExtra(EXTRA_PROMPT)
            ?: AppStringsCatalog.forLanguage(lang).island.voiceReplyHint

        if (targetEventId.isNullOrBlank()) {
            finish()
            return
        }

        if (savedInstanceState == null && !launchedSpeech) {
            launchedSpeech = true
            val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            runCatching {
                speechLauncher.launch(speechIntent)
            }.onFailure {
                (application as? DotIslandApplication)?.eventManager?.triggerFeedbackShake()
                finish()
            }
        }
    }

    companion object {
        private const val KEY_LAUNCHED_SPEECH = "key_launched_speech"
        const val EXTRA_EVENT_ID = "extra_voice_reply_event_id"
        const val EXTRA_PROMPT = "extra_voice_reply_prompt"

        fun createIntent(
            context: Context,
            eventId: String,
            senderLabel: String,
            language: AppLanguage = AppLanguage.ENGLISH,
        ): Intent {
            val title = AppStringsCatalog.forLanguage(language).island.voiceReplyTitle(senderLabel)
            return Intent(context, VoiceReplyActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_PROMPT, title)
            }
        }
    }
}
