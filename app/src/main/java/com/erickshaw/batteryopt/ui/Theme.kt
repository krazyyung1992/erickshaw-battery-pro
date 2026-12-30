package com.erickshaw.batteryopt.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EvBg = Color(0xFF0A1210)
val EvCard = Color(0xFF12201C)
val EvSurface = Color(0xFF1A2E28)
val EvBorder = Color(0xFF254239)
val EvGreen = Color(0xFF10B981)
val EvMint = Color(0xFF34D399)
val EvAmber = Color(0xFFF59E0B)
val EvRed = Color(0xFFEF4444)
val EvYellow = Color(0xFFFACC15)
val EvText = Color(0xFFF0FDF4)
val EvMuted = Color(0xFF94A8A1)

private val EvColorScheme = darkColorScheme(
    primary = EvGreen,
    onPrimary = Color(0xFF042419),
    secondary = EvMint,
    onSecondary = Color(0xFF052B1E),
    background = EvBg,
    onBackground = EvText,
    surface = EvCard,
    onSurface = EvText,
    surfaceVariant = EvSurface,
    onSurfaceVariant = EvMuted,
    outline = EvBorder,
    error = EvRed,
    onError = Color.White
)

@Composable
fun ERickshawTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EvColorScheme,
        content = content
    )
}
