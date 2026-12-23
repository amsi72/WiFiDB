package com.amsi72.wifidb.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8FF),
    onPrimaryContainer = Color(0xFF001C3B),
    secondary = Color(0xFF00838F),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF131B26),
    surface = Color.White,
    onSurface = Color(0xFF131B26),
    surfaceVariant = Color(0xFFE7ECF4),
    onSurfaceVariant = Color(0xFF4B586B),
    outline = Color(0xFFB5C2D4),
    error = Color(0xFFC62828)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF00264D),
    primaryContainer = Color(0xFF0D3B6E),
    onPrimaryContainer = Color(0xFFD7E8FF),
    secondary = Color(0xFF4DD0E1),
    onSecondary = Color(0xFF00363D),
    background = Color(0xFF0E141D),
    onBackground = Color(0xFFEDF2F7),
    surface = Color(0xFF182230),
    onSurface = Color(0xFFEDF2F7),
    surfaceVariant = Color(0xFF233042),
    onSurfaceVariant = Color(0xFFA9B7C9),
    outline = Color(0xFF3E4F66),
    error = Color(0xFFEF5350)
)

@Composable
fun WiFiDBTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
