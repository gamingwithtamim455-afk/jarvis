package com.guddu.assistant.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.guddu.assistant.model.ChatMsg

@Composable
fun ChatScreen(
    vm: AssistantViewModel,
    listening: Boolean,
    liveOn: Boolean,
    onMic: () -> Unit,
    onToggleLive: () -> Unit,
    onOpenControl: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val name = vm.settings.value.assistantName
    val busy by vm.busy
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(vm.messages.size, busy) {
        if (vm.messages.isNotEmpty()) listState.animateScrollToItem(vm.messages.size - 1)
    }

    Column(Modifier.fillMaxSize().background(Bg)) {

        // Header
        Row(
            Modifier.fillMaxWidth().background(SurfaceDark).padding(16.dp, 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val character = Characters.byId(vm.settings.value.character)
            if (character.id == "guddu") {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(SurfaceHi),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(13.dp).background(Accent, RoundedCornerShape(50)))
                }
            } else {
                Image(
                    painter = painterResource(character.avatar),
                    contentDescription = character.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(50))
                )
            }
            Text(
                name,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 10.dp).weight(1f)
            )
            IconButton(onClick = onToggleLive) {
                Icon(
                    Icons.Filled.Bolt,
                    "Live",
                    tint = if (liveOn) Accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onOpenControl) {
                Icon(Icons.Filled.Security, "Control Center", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { vm.clear() }) {
                Icon(Icons.Filled.Delete, "Clear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Messages
        if (vm.messages.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    "Say or type something to $name",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(vm.messages) { m -> Bubble(m) }
            }
        }

        if (busy) {
            Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
                Text("  thinking…", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            }
        }

        // Input
        Row(
            Modifier.fillMaxWidth().background(SurfaceDark).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message") },
                maxLines = 5
            )
            IconButton(onClick = onMic) {
                Icon(
                    Icons.Filled.Mic,
                    "Mic",
                    tint = if (listening) Accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = {
                val t = input.trim()
                if (t.isNotEmpty()) { vm.send(t); input = "" }
            }) {
                Icon(Icons.Filled.Send, "Send", tint = Accent)
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMsg) {
    val user = m.role == "user"
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (user) Accent else SurfaceHi,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                m.content,
                color = if (user) Color(0xFF04121E) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp, 9.dp),
                fontSize = 15.sp
            )
        }
    }
}
