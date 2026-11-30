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
    private var pendingSpeech: Pair<String, Float>? = null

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
                        if (res != null &&
                            res != TextToSpeech.LANG_MISSING_DATA &&
                            res != TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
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
                    }
                })

                isReady = true
                pendingSpeech?.let { (text, rate) ->
                    pendingSpeech = null
                    speakInternal(text, rate, silentErrors = true)
                }
            } else {
                initError = "Sprachausgabe nicht verfügbar (Status $status)"
                pendingSpeech = null
            }
        }
    }

    fun speak(text: String, speechRate: Float, silentErrors: Boolean = false) {
        if (text.isBlank()) return
        val clampedRate = speechRate.coerceIn(0.60f, 1.00f)
        if (!isReady) {
            if (initError != null) {
                if (!silentErrors) showToast(initError!!)
            } else {
                pendingSpeech = text to clampedRate
            }
            return
        }
        speakInternal(text, clampedRate, silentErrors)
    }

    private fun speakInternal(text: String, rate: Float, silentErrors: Boolean) {
        if (!silentErrors) {
            initError?.let { showToast(it) }
        }
        tts?.setSpeechRate(rate)
        val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        if (result == TextToSpeech.ERROR && !silentErrors) {
            showToast("Vorlesen fehlgeschlagen – bitte Sprachausgabe in den Handy-Einstellungen prüfen.")
        }
    }

    fun stop() {
        pendingSpeech = null
        tts?.stop()
        notifySpeaking(false)
    }

    fun shutdown() {
        pendingSpeech = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
