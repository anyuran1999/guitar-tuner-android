package com.xtgxiso.guitartuner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7E8FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = AccentBlueLight,
    surface = Color(0xFFF7F9FC),
    onSurface = Color(0xFF12181F),
    surfaceVariant = GaugeTrackLight,
    onSurfaceVariant = Color(0xFF4A5561),
    outline = Color(0xFF8A96A3),
    background = Color(0xFFF7F9FC),
    error = OffRed
)

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlueLight,
    onPrimary = Color(0xFF0B1A2B),
    primaryContainer = Color(0xFF1B4166),
    onPrimaryContainer = Color(0xFFD7E8FF),
    secondary = Color(0xFF90CAF9),
    surface = Color(0xFF10151B),
    onSurface = Color(0xFFE8EDF2),
    surfaceVariant = GaugeTrackDark,
    onSurfaceVariant = Color(0xFFAAB6C2),
    outline = Color(0xFF6B7885),
    background = Color(0xFF10151B),
    error = Color(0xFFEF9A9A)
)

/** 主题入口：darkTheme 由设置页（跟随系统/强制浅色/强制深色）决定 */
@Composable
fun GuitarTunerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = TunerTypography,
        content = content
    )
}
