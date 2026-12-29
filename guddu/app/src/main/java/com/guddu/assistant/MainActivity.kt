package com.guddu.assistant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.guddu.assistant.ui.ChatScreen
import com.guddu.assistant.ui.GudduTheme
import com.guddu.assistant.ui.SettingsScreen
import com.guddu.assistant.voice.Listener

class MainActivity : ComponentActivity() {

    private val vm: AssistantViewModel by viewModels()
    private lateinit var listener: Listener
    private val listening = mutableStateOf(false)

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        listener = Listener(this)
        setContent {
            GudduTheme {
                var showSettings by remember { mutableStateOf(false) }
                val isListening by listening
                if (showSettings) {
                    SettingsScreen(vm) { showSettings = false }
                } else {
                    ChatScreen(
                        vm = vm,
                        listening = isListening,
                        onMic = { onMicClick() },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    private fun onMicClick() {
        if (listening.value) {
            listener.stop()
            listening.value = false
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startListening()
        } else {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        listening.value = true
        listener.start(
            onResult = { text ->
                listening.value = false
                if (text.isNotBlank()) vm.send(text)
            },
            onError = { listening.value = false }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        listener.destroy()
    }
}
