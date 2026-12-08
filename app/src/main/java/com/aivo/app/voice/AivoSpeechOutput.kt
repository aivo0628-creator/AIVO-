package com.aivo.app.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class AivoSpeechOutput(
    private val context: Context,
    private val languageTag: String,
    private val onStatus: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var initialized = false
    private var pendingText: String? = null
    private var closed = false

    fun speak(text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || closed) return
        pendingText = cleanText
        val current = engine
        if (current != null && initialized) {
            speakNow(current, cleanText)
            return
        }
        if (current == null) {
            onStatus("Preparing the device speech engine…")
            engine = TextToSpeech(context.applicationContext) { result ->
                mainHandler.post {
                    val created = engine
                    if (closed) return@post
                    if (result != TextToSpeech.SUCCESS || created == null) {
                        onStatus("Speech output is unavailable on this device.")
                        return@post
                    }
                    initialized = true
                    created.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post { if (!closed) onStatus("Speaking notification…") }
                        }
                        override fun onDone(utteranceId: String?) {
                            mainHandler.post { if (!closed) onStatus("Announcement finished.") }
                        }
                        override fun onError(utteranceId: String?) {
                            mainHandler.post { if (!closed) onStatus("Speech output failed.") }
                        }
                    })
                    pendingText?.let { speakNow(created, it) }
                }
            }
        }
    }

    fun stop() {
        pendingText = null
        engine?.stop()
        if (!closed) onStatus("Announcement stopped.")
    }

    fun close() {
        closed = true
        pendingText = null
        engine?.stop()
        engine?.shutdown()
        engine = null
        initialized = false
    }

    private fun speakNow(current: TextToSpeech, text: String) {
        val locale = when (languageTag) {
            "ur" -> Locale("ur", "PK")
            "hi" -> Locale("hi", "IN")
            else -> Locale.US
        }
        val languageResult = current.setLanguage(locale)
        if (languageResult == TextToSpeech.LANG_MISSING_DATA
            || languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            onStatus("The selected language voice is not installed or supported.")
            return
        }
        val result = current.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aivo-${System.nanoTime()}")
        if (result == TextToSpeech.ERROR) onStatus("The device speech engine could not start playback.")
    }
}
