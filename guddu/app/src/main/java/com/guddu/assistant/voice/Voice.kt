package com.guddu.assistant.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

/** Text-to-speech wrapper with pitch / rate / voice selection. */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var voiceName = ""
    private var pitch = 1.0f
    private var rate = 1.0f

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (ready) {
            val r = tts?.setLanguage(Locale.getDefault())
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.ENGLISH
            }
            applyConfig()
            try { cachedVoices = tts?.voices?.mapNotNull { it.name }?.sorted() ?: emptyList() }
            catch (_: Exception) {}
        }
    }

    fun configure(voice: String, pitch: Float, rate: Float) {
        this.voiceName = voice
        this.pitch = pitch
        this.rate = rate
        if (ready) applyConfig()
    }

    private fun applyConfig() {
        tts?.setPitch(pitch.coerceIn(0.5f, 2.0f))
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        if (voiceName.isNotBlank()) {
            try { tts?.voices?.firstOrNull { it.name == voiceName }?.let { tts?.voice = it } }
            catch (_: Exception) {}
        }
    }

    fun speak(text: String) {
        if (ready && text.isNotBlank()) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guddu")
        }
    }

    fun stop() { tts?.stop() }

    fun shutdown() {
        tts?.stop(); tts?.shutdown(); tts = null
    }

    companion object {
        /** Filled after the first TTS init; read by the settings screen. */
        @Volatile var cachedVoices: List<String> = emptyList()
    }
}

/** Speech-to-text wrapper using the device's SpeechRecognizer. */
class Listener(private val context: Context) {
    private var sr: SpeechRecognizer? = null

    fun available(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start(onResult: (String) -> Unit, onError: (String) -> Unit) {
        if (!available()) { onError("not available"); return }
        sr?.destroy()
        sr = SpeechRecognizer.createSpeechRecognizer(context)
        sr?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { onError("error $error") }
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                onResult(list?.firstOrNull().orEmpty())
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        sr?.startListening(intent)
    }

    fun stop() { sr?.stopListening() }
    fun destroy() { sr?.destroy(); sr = null }
}
