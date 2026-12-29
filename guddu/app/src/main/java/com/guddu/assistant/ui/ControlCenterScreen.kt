package com.guddu.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One permission the user can grant on its own. */
data class Perm(
    val title: String,
    val desc: String,
    val granted: Boolean,
    val onGrant: () -> Unit
)

@Composable
fun ControlCenterScreen(perms: List<Perm>, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().background(SurfaceDark).padding(8.dp, 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("Control Center", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Give GUDDU only the access you want. Each one is separate.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

            perms.forEach { p -> PermCard(p) }

            Text("Tip: for full A-to-Z control of any app (back, home, scroll), " +
                "turn on \"Phone control\" (Accessibility).",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun PermCard(p: Perm) {
    Surface(color = SurfaceHi, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.title, color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(p.desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            if (p.granted) {
                Icon(Icons.Filled.CheckCircle, "Granted",
                    tint = Color(0xFF3CCB7F), modifier = Modifier.padding(start = 8.dp))
            } else {
                Button(onClick = p.onGrant) { Text("Allow") }
            }
        }
    }
}
