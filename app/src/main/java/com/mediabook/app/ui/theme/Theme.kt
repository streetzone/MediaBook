package com.mediabook.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0D0F14)
val SurfaceDark = Color(0xFF171B24)
val SurfaceElevated = Color(0xFF212633)
val AccentBlue = Color(0xFF3B82F6)
val AccentCyan = Color(0xFF22D3EE)
val TextPrimary = Color(0xFFF3F4F6)
val TextSecondary = Color(0xFF9CA3AF)

private val MediaBookDarkScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentCyan,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceElevated,
    onPrimary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun MediaBookTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MediaBookDarkScheme,
        content = content
    )
}
