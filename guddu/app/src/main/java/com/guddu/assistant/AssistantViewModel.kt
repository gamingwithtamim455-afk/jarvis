package com.guddu.assistant

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.guddu.assistant.control.Brain
import com.guddu.assistant.data.Prefs
import com.guddu.assistant.data.Settings
import com.guddu.assistant.model.ChatMsg
import com.guddu.assistant.ui.Characters
import com.guddu.assistant.voice.Speaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AssistantViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val speaker = Speaker(app)

    val settings = mutableStateOf(prefs.load())
    val messages = mutableStateListOf<ChatMsg>()
    val busy = mutableStateOf(false)

    init {
        applyVoice()
    }

    fun updateSettings(s: Settings) {
        settings.value = s
        prefs.save(s)
        applyVoice()
    }

    private fun applyVoice() {
        val s = settings.value
        val ch = Characters.byId(s.character)
        val pitch = if (ch.id == "guddu") s.ttsPitch else ch.pitch
        speaker.configure(s.ttsVoice, pitch, s.ttsRate)
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || busy.value) return
        messages.add(ChatMsg("user", t))
        busy.value = true
        viewModelScope.launch {
            val reply = withContext(Dispatchers.IO) {
                Brain.handle(getApplication(), settings.value, messages.toList(), t)
            }
            messages.add(ChatMsg("assistant", reply))
            busy.value = false
            if (settings.value.speakReplies && !reply.startsWith("\u26A0")) speaker.speak(reply)
        }
    }

    fun stopSpeaking() = speaker.stop()

    fun clear() = messages.clear()

    override fun onCleared() {
        speaker.shutdown()
    }
}
