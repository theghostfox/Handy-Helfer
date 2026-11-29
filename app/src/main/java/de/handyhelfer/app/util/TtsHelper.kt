package de.handyhelfer.app.util

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class TtsHelper(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var isReady = false

    private fun notifySpeaking(speaking: Boolean) {
        mainHandler.post { onSpeakingChanged(speaking) }
    }

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.GERMAN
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
            }
        }
    }

    fun speak(text: String, slow: Boolean) {
        if (!isReady || text.isBlank()) return
        tts?.setSpeechRate(if (slow) 0.80f else 0.92f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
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
