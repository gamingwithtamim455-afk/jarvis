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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.guddu.assistant.accessibility.GudduAccessibility
import com.guddu.assistant.service.GudduService
import com.guddu.assistant.ui.ChatScreen
import com.guddu.assistant.ui.ControlCenterScreen
import com.guddu.assistant.ui.GudduTheme
import com.guddu.assistant.ui.Perm
import com.guddu.assistant.ui.SettingsScreen
import com.guddu.assistant.voice.Listener

class MainActivity : ComponentActivity() {

    private val vm: AssistantViewModel by viewModels()
    private lateinit var listener: Listener
    private val listening = mutableStateOf(false)
    private val liveOn = mutableStateOf(false)
    private val refreshKey = mutableIntStateOf(0)

    private fun bump() { refreshKey.intValue++ }

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { bump(); if (it) startListening() }
    private val contactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { bump() }
    private val callPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { bump() }
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { bump() }
    private val overlayResult =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            bump(); if (Settings.canDrawOverlays(this)) startLive()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        listener = Listener(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            GudduTheme {
                var screen by remember { mutableStateOf("chat") }
                val isListening by listening
                val live by liveOn
                val rk by refreshKey
                when (screen) {
                    "settings" -> SettingsScreen(
                        vm = vm,
                        onBack = { screen = "chat" },
                        onEnableAccessibility = { openAccessibilitySettings() },
                        onAllowOverlay = { requestOverlay() },
                        onOpenControl = { screen = "control" }
                    )
                    "control" -> {
                        val perms = remember(rk) { buildPerms() }
                        ControlCenterScreen(perms = perms, onBack = { screen = "chat" })
                    }
                    else -> ChatScreen(
                        vm = vm,
                        listening = isListening,
                        liveOn = live,
                        onMic = { onMicClick() },
                        onToggleLive = { toggleLive() },
                        onOpenControl = { screen = "control" },
                        onOpenSettings = { screen = "settings" }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        bump()
    }

    private fun buildPerms(): List<Perm> {
        fun has(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            has(Manifest.permission.POST_NOTIFICATIONS) else true
        return listOf(
            Perm("Microphone", "Hear your voice", has(Manifest.permission.RECORD_AUDIO)) {
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            },
            Perm("Floating orb", "Show GUDDU over other apps", Settings.canDrawOverlays(this)) {
                requestOverlay()
            },
            Perm("Phone control (Accessibility)", "Back, home, scroll on any app", GudduAccessibility.isReady()) {
                openAccessibilitySettings()
            },
            Perm("Contacts", "Call people by name", has(Manifest.permission.READ_CONTACTS)) {
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            },
            Perm("Phone calls", "Place calls directly", has(Manifest.permission.CALL_PHONE)) {
                callPermission.launch(Manifest.permission.CALL_PHONE)
            },
            Perm("Notifications", "Status + alerts", notifGranted) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        )
    }

    // ---- push-to-talk mic ----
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

    // ---- live orb + voice ----
    private fun toggleLive() {
        if (liveOn.value) { GudduService.stop(this); liveOn.value = false; return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) { micPermission.launch(Manifest.permission.RECORD_AUDIO); return }
        if (!Settings.canDrawOverlays(this)) { requestOverlay(); return }
        startLive()
    }

    private fun startLive() { GudduService.start(this); liveOn.value = true }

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
