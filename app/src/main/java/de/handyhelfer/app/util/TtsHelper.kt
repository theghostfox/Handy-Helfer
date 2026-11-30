package de.handyhelfer.app.util

import android.content.Context
import android.media.AudioAttributes
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import java.util.Locale
import java.util.UUID

class TtsHelper(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false
    private var initError: String? = null

    private fun notifySpeaking(speaking: Boolean) {
        mainHandler.post { onSpeakingChanged(speaking) }
    }

    private fun showToast(message: String) {
        mainHandler.post {
            Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
        }
    }

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )

                val langResult = listOf(Locale.GERMANY, Locale.GERMAN, Locale.getDefault())
                    .firstNotNullOfOrNull { locale ->
                        val res = tts?.setLanguage(locale)
                        if (res != null && res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                            res
                        } else null
                    }

                if (langResult == null) {
                    initError = "Kein deutsches Sprachpaket installiert"
                }

                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        notifySpeaking(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        notifySpeaking(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        notifySpeaking(false)
                        showToast("TTS-Wiedergabefehler")
                    }
                })
                isReady = true
            } else {
                initError = "TTS-Engine nicht erreichbar (Status $status)"
            }
        }
    }

    fun speak(text: String, slow: Boolean) {
        if (text.isBlank()) return
        if (!isReady) {
            showToast(initError ?: "Sprachausgabe wird noch geladen...")
            return
        }
        initError?.let { showToast(it) }
        tts?.setSpeechRate(if (slow) 0.80f else 0.92f)
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (result == TextToSpeech.ERROR) {
            showToast("Vorlesen fehlgeschlagen (TTS ERROR)")
        }
    }

    fun stop() {
        tts?.stop()
        notifySpeaking(false)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
