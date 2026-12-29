package com.guddu.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.guddu.assistant.service.GudduService
import com.guddu.assistant.ui.ChatScreen
import com.guddu.assistant.ui.GudduTheme
import com.guddu.assistant.ui.SettingsScreen
import com.guddu.assistant.voice.Listener

class MainActivity : ComponentActivity() {

    private val vm: AssistantViewModel by viewModels()
    private lateinit var listener: Listener
    private val listening = mutableStateOf(false)
    private val liveOn = mutableStateOf(false)

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startListening()
        }

    private val overlayResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(this)) startLive()
        }

    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        listener = Listener(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            GudduTheme {
                var showSettings by remember { mutableStateOf(false) }
                val isListening by listening
                val live by liveOn
                if (showSettings) {
                    SettingsScreen(
                        vm = vm,
                        onBack = { showSettings = false },
                        onEnableAccessibility = { openAccessibilitySettings() },
                        onAllowOverlay = { requestOverlay() }
                    )
                } else {
                    ChatScreen(
                        vm = vm,
                        listening = isListening,
                        liveOn = live,
                        onMic = { onMicClick() },
                        onToggleLive = { toggleLive() },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    // ---- push-to-talk mic (chat screen) ----
    private fun onMicClick() {
        if (listening.value) { listener.stop(); listening.value = false; return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) startListening() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun startListening() {
        listening.value = true
        listener.start(
            onResult = { text -> listening.value = false; if (text.isNotBlank()) vm.send(text) },
            onError = { listening.value = false }
        )
    }

    // ---- always-on live orb + voice ----
    private fun toggleLive() {
        if (liveOn.value) {
            GudduService.stop(this); liveOn.value = false
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) { micPermission.launch(Manifest.permission.RECORD_AUDIO); return }
            if (!Settings.canDrawOverlays(this)) { requestOverlay(); return }
            startLive()
        }
    }

    private fun startLive() {
        GudduService.start(this)
        liveOn.value = true
    }

    private fun requestOverlay() {
        overlayResult.launch(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
        )
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    override fun onDestroy() {
        super.onDestroy()
        listener.destroy()
    }
}
