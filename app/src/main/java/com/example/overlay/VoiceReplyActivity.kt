package com.example.overlay

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.DotIslandApplication

/**
 * Actividad transparente de puente para lanzar el reconocimiento de voz del sistema
 * desde la cápsula flotante y devolver la transcripción como respuesta rápida.
 */
class VoiceReplyActivity : ComponentActivity() {

    private var targetEventId: String? = null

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
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as? DotIslandApplication
        val kg = getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        val locked = app?.eventManager?.state?.value?.isDeviceLocked == true || (kg?.isKeyguardLocked == true)
        if (locked && app?.eventManager?.preferences?.value?.privacyMaskOnLockscreen == true) {
            finish()
            return
        }
        targetEventId = intent.getStringExtra(EXTRA_EVENT_ID)
        val prompt = intent.getStringExtra(EXTRA_PROMPT) ?: "Dicta tu respuesta rápida..."

        if (targetEventId.isNullOrBlank()) {
            finish()
            return
        }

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

    companion object {
        const val EXTRA_EVENT_ID = "extra_voice_reply_event_id"
        const val EXTRA_PROMPT = "extra_voice_reply_prompt"

        fun createIntent(context: Context, eventId: String, senderLabel: String): Intent {
            return Intent(context, VoiceReplyActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                putExtra(EXTRA_EVENT_ID, eventId)
                putExtra(EXTRA_PROMPT, "Responder a $senderLabel")
            }
        }
    }
}
