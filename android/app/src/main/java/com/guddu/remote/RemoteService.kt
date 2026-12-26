package com.guddu.remote

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.os.Bundle

/**
 * Keeps the mic open and sends every finished sentence to the PC.
 * Android's recognizer stops after each sentence, so we restart it at once — that is
 * what makes it "listen until you turn it off". (Screen-off reliability varies by phone;
 * step 2 will move to a fully offline recognizer if needed.)
 */
class RemoteService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private var sr: SpeechRecognizer? = null
    private var running = false
    private var wl: PowerManager.WakeLock? = null
    private var lang = "hi-IN"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        channel()
        startForeground(1, note("চালু — বলুন"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lang = getSharedPreferences("guddu", Context.MODE_PRIVATE).getString("lang", "hi-IN") ?: "hi-IN"
        if (!running) {
            running = true
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "guddu:remote").also {
                it.setReferenceCounted(false); it.acquire()
            }
            if (SpeechRecognizer.isRecognitionAvailable(this)) main.post { listen() }
            else update("এই ফোনে ভয়েস রিকগনিশন নেই")
        }
        return START_STICKY
    }

    private fun listen() {
        if (!running) return
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this).apply { setRecognitionListener(listener) }
        }
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra("android.speech.extra.DICTATION_MODE", true)
        }
        try { sr?.startListening(i) } catch (_: Exception) { restart(600) }
    }

    private fun restart(delay: Long) {
        if (!running) return
        main.postDelayed({ if (running) listen() }, delay)
    }

    private val listener = object : RecognitionListener {
        override fun onResults(results: Bundle?) {
            val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = list?.firstOrNull { it.isNotBlank() }?.trim()
            if (!text.isNullOrEmpty()) {
                update("“" + text + "”")
                Net.send(this@RemoteService, text)
            }
            restart(150)
        }
        override fun onError(error: Int) {
            // busy or dead: rebuild the recognizer; otherwise just listen again
            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                error == SpeechRecognizer.ERROR_CLIENT) {
                try { sr?.destroy() } catch (_: Exception) {}
                sr = null
                restart(500)
            } else {
                restart(300)
            }
        }
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun update(text: String) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(1, note(text))
    }

    private fun channel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel("guddu", "GUDDU Remote", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }

    private fun note(text: String): Notification {
        val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, "guddu") else @Suppress("DEPRECATION") Notification.Builder(this)
        return b.setContentTitle("GUDDU Remote")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        running = false
        main.removeCallbacksAndMessages(null)
        try { sr?.destroy() } catch (_: Exception) {}
        sr = null
        try { wl?.release() } catch (_: Exception) {}
        wl = null
        super.onDestroy()
    }
}
