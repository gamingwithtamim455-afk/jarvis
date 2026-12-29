package com.guddu.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.guddu.assistant.MainActivity
import com.guddu.assistant.control.Brain
import com.guddu.assistant.data.Prefs
import com.guddu.assistant.model.ChatMsg
import com.guddu.assistant.voice.Speaker
import java.util.Locale

/**
 * Always-on GUDDU: a floating orb + continuous voice listening in the background.
 * Start once; it keeps listening until stopped. Orb: drag to move, tap to pause/resume
 * listening, long-press to stop.
 */
class GudduService : Service() {

    private val main = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var orb: OrbView? = null
    private var orbParams: WindowManager.LayoutParams? = null

    private var recognizer: SpeechRecognizer? = null
    private var speaker: Speaker? = null
    @Volatile private var listening = false
    @Volatile private var voiceOn = true
    @Volatile private var working = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        speaker = Speaker(this)
        startForegroundSelf()
        showOrb()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopSelf(); return START_NOT_STICKY }
            ACTION_VOICE_OFF -> setVoice(false)
            ACTION_VOICE_ON -> setVoice(true)
            else -> setVoice(true)
        }
        return START_STICKY
    }

    private fun setVoice(on: Boolean) {
        voiceOn = on
        orb?.setActive(on)
        if (on) main.post { startListening() } else { recognizer?.cancel(); listening = false }
    }

    // ---- continuous speech ----
    private fun startListening() {
        if (!voiceOn || listening || working) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        listening = true
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p0: android.os.Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(p0: Float) {}
            override fun onBufferReceived(p0: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { listening = false; restartSoon() }
            override fun onResults(results: android.os.Bundle?) {
                listening = false
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (text.isNotBlank()) process(text) else restartSoon()
            }
            override fun onPartialResults(p0: android.os.Bundle?) {}
            override fun onEvent(p0: Int, p1: android.os.Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        try { recognizer?.startListening(i) } catch (e: Exception) { listening = false; restartSoon() }
    }

    private fun restartSoon() {
        if (voiceOn && !working) main.postDelayed({ startListening() }, 700)
    }

    private fun process(text: String) {
        working = true
        orb?.setThinking(true)
        Thread {
            val settings = Prefs(this).load()
            val reply = try {
                Brain.handle(this, settings, listOf(ChatMsg("user", text)), text)
            } catch (e: Exception) { "" }
            main.post {
                orb?.setThinking(false)
                if (reply.isNotBlank() && !reply.startsWith("\u26A0")) speaker?.speak(reply)
                working = false
                restartSoon()
            }
        }.start()
    }

    // ---- overlay orb ----
    private fun showOrb() {
        if (!Settings.canDrawOverlays(this)) return
        if (orb != null) return
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val p = WindowManager.LayoutParams(
            dp(64), dp(64), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = dp(12); p.y = dp(120)
        orbParams = p
        val view = OrbView(this)
        orb = view
        attachDrag(view, p)
        wm?.addView(view, p)
        view.setActive(voiceOn)
    }

    private fun attachDrag(view: OrbView, p: WindowManager.LayoutParams) {
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
        var downTime = 0L; var moved = false
        view.setOnTouchListener { _, e ->
            when (e.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = p.x; startY = p.y
                    downTime = System.currentTimeMillis(); moved = false; true
                }
                android.view.MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt(); val dy = (e.rawY - downY).toInt()
                    if (kotlin.math.abs(dx) > 12 || kotlin.math.abs(dy) > 12) moved = true
                    p.x = startX + dx; p.y = startY + dy
                    wm?.updateViewLayout(view, p); true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    val held = System.currentTimeMillis() - downTime
                    if (!moved) {
                        if (held > 650) stopSelf()           // long-press = hide/stop
                        else setVoice(!voiceOn)              // tap = pause/resume listening
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun startForegroundSelf() {
        val chId = "guddu_live"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(chId) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(chId, "GUDDU Live", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif: Notification = NotificationCompat.Builder(this, chId)
            .setContentTitle("GUDDU is listening")
            .setContentText("Tap the orb to pause · long-press to stop")
            .setSmallIcon(com.guddu.assistant.R.drawable.ic_launcher)
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        ServiceCompat.startForeground(this, 1, notif, type)
    }

    override fun onDestroy() {
        voiceOn = false
        recognizer?.destroy(); recognizer = null
        orb?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        orb = null
        speaker?.shutdown(); speaker = null
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_STOP = "guddu.STOP"
        const val ACTION_VOICE_ON = "guddu.VOICE_ON"
        const val ACTION_VOICE_OFF = "guddu.VOICE_OFF"

        fun start(ctx: Context) {
            val i = Intent(ctx, GudduService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(i)
            else ctx.startService(i)
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, GudduService::class.java))
        }
    }
}
