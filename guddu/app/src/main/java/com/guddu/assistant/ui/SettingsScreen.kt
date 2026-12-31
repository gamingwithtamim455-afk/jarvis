package com.guddu.assistant.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guddu.assistant.AssistantViewModel
import com.guddu.assistant.data.Settings
import com.guddu.assistant.voice.Speaker

@Composable
fun SettingsScreen(
    vm: AssistantViewModel,
    onBack: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onAllowOverlay: () -> Unit,
    onOpenControl: () -> Unit
) {
    val s = vm.settings.value
    var name by remember { mutableStateOf(s.assistantName) }
    var provider by remember { mutableStateOf(s.provider) }
    var apiKey by remember { mutableStateOf(s.apiKey) }
    var model by remember { mutableStateOf(s.model) }
    var baseUrl by remember { mutableStateOf(s.baseUrl) }
    var speak by remember { mutableStateOf(s.speakReplies) }
    var character by remember { mutableStateOf(s.character) }
    var sysPrompt by remember { mutableStateOf(s.systemPrompt) }
    var pitch by remember { mutableStateOf(s.ttsPitch) }
    var rate by remember { mutableStateOf(s.ttsRate) }
    var voice by remember { mutableStateOf(s.ttsVoice) }
    var menuOpen by remember { mutableStateOf(false) }
    var voiceMenu by remember { mutableStateOf(false) }

    fun persist() {
        vm.updateSettings(
            Settings(
                assistantName = name.ifBlank { "GUDDU" },
                provider = provider,
                apiKey = apiKey.trim(),
                model = model.trim().ifBlank { defaultModel(provider) },
                baseUrl = baseUrl.trim().ifBlank { "http://127.0.0.1:11434" },
                speakReplies = speak,
                character = character,
                ttsVoice = voice,
                ttsPitch = pitch,
                ttsRate = rate,
                systemPrompt = sysPrompt
            )
        )
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().background(SurfaceDark).padding(8.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { persist(); onBack() }) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("Settings", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Label("Assistant name (users can change this)")
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true)

            SectionTitle("Character")
            Text("Pick a face — each has its own voice.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Characters.all.forEach { c ->
                    val selected = c.id == character
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(66.dp).clickable { character = c.id }) {
                        Box(
                            Modifier.size(60.dp).clip(RoundedCornerShape(50))
                                .background(SurfaceHi)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Accent else Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(50)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (c.id == "guddu") {
                                Box(Modifier.size(18.dp).background(Accent, RoundedCornerShape(50)))
                            } else {
                                Image(
                                    painter = painterResource(c.avatar),
                                    contentDescription = c.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(50))
                                )
                            }
                        }
                        Text(c.name, fontSize = 11.sp,
                            color = if (selected) Accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 3.dp))
                    }
                }
            }

            Label("Model provider")
            Row(
                Modifier.fillMaxWidth().background(SurfaceHi, MaterialTheme.shapes.small)
                    .clickable { menuOpen = true }.padding(16.dp, 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(provider, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    Settings.PROVIDERS.forEach { p ->
                        DropdownMenuItem(text = { Text(p) }, onClick = {
                            provider = p; menuOpen = false; model = defaultModel(p)
                        })
                    }
                }
            }

            Label("Model name")
            OutlinedTextField(model, { model = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(defaultModel(provider)) })

            if (provider == "Local") {
                Label("Local server URL (Ollama / llama.cpp)")
                OutlinedTextField(baseUrl, { baseUrl = it }, Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("http://127.0.0.1:11434") })
            } else {
                Label("API key")
                OutlinedTextField(apiKey, { apiKey = it }, Modifier.fillMaxWidth(), singleLine = true)
            }

            SectionTitle("Phone control")
            Text("Give GUDDU only the access you want — each permission has its own button.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            Button(onClick = onOpenControl, modifier = Modifier.fillMaxWidth()) {
                Text("Open Control Center (permissions)")
            }
            OutlinedButton(onClick = onEnableAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text("Enable phone control (Accessibility)")
            }
            OutlinedButton(onClick = onAllowOverlay, modifier = Modifier.fillMaxWidth()) {
                Text("Allow floating orb (overlay)")
            }

            SectionTitle("Voice")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Speak replies aloud", color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f))
                Switch(checked = speak, onCheckedChange = { speak = it })
            }

            Label("Voice")
            Row(
                Modifier.fillMaxWidth().background(SurfaceHi, MaterialTheme.shapes.small)
                    .clickable { voiceMenu = true }.padding(16.dp, 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (voice.isBlank()) "Default" else voice,
                    color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false },
                    modifier = Modifier.heightIn(max = 320.dp)) {
                    DropdownMenuItem(text = { Text("Default") }, onClick = { voice = ""; voiceMenu = false })
                    Speaker.cachedVoices.forEach { v ->
                        DropdownMenuItem(text = { Text(v, fontSize = 12.sp) }, onClick = { voice = v; voiceMenu = false })
                    }
                }
            }
            Label("Pitch  ${"%.1f".format(pitch)}")
            Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.5f..2.0f)
            Label("Speed  ${"%.1f".format(rate)}")
            Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.5f..2.0f)

            SectionTitle("Personality")
            Label("System prompt  ({name} = assistant name)")
            OutlinedTextField(sysPrompt, { sysPrompt = it }, Modifier.fillMaxWidth(), minLines = 3)

            Button(onClick = { persist(); onBack() }, modifier = Modifier.fillMaxWidth()) { Text("Save") }

            Text("Tip: for a model on this phone, pick \"Local\" and run Ollama (port 11434) — works with no internet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

private fun defaultModel(provider: String): String = when (provider) {
    "Gemini" -> "gemini-2.5-flash"
    "Groq" -> "llama-3.3-70b-versatile"
    "OpenRouter" -> "openai/gpt-4o-mini"
    "Local" -> "qwen2.5"
    else -> ""
}

@Composable
private fun Label(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp))
}
