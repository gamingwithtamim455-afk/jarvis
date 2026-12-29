package com.guddu.assistant.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFF3BA3F0)
val Bg = Color(0xFF0A0E14)
val SurfaceDark = Color(0xFF121A24)
val SurfaceHi = Color(0xFF1B2735)

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF04121E),
    background = Bg,
    onBackground = Color(0xFFE6F0FA),
    surface = SurfaceDark,
    onSurface = Color(0xFFE6F0FA),
    surfaceVariant = SurfaceHi,
    onSurfaceVariant = Color(0xFFB7C6D6),
)

@Composable
fun GudduTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
