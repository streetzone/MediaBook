package com.mediabook.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mediabook.app.data.ThemeMode

val AccentBlue = Color(0xFF3B82F6)
val AccentCyan = Color(0xFF22D3EE)

private val DarkScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentCyan,
    background = Color(0xFF0D0F14),
    surface = Color(0xFF161A23),
    surfaceVariant = Color(0xFF212633),
    onPrimary = Color.White,
    onBackground = Color(0xFFF3F4F6),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val AmoledScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentCyan,
    background = Color(0xFF000000),
    surface = Color(0xFF0D0F14),
    surfaceVariant = Color(0xFF181C26),
    onPrimary = Color.White,
    onBackground = Color(0xFFF9FAFB),
    onSurface = Color(0xFFF9FAFB),
    onSurfaceVariant = Color(0xFF9CA3AF)
)

private val LightScheme = lightColorScheme(
    primary = AccentBlue,
    secondary = AccentCyan,
    background = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE5E9F2),
    onPrimary = Color.White,
    onBackground = Color(0xFF111827),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF4B5563)
)

@Composable
fun MediaBookTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val scheme = when (mode) {
        ThemeMode.DARK -> DarkScheme
        ThemeMode.AMOLED -> AmoledScheme
        ThemeMode.LIGHT -> LightScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
