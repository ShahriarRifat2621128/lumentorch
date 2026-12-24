package com.lumentorch.flashlight.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val VoidBlack = Color(0xFF080A0F)
val SurfaceDark = Color(0xFF111520)
val SurfaceElevated = Color(0xFF1A2030)
val BorderSubtle = Color(0xFF262E42)
val TextPrimary = Color(0xFFF3F6FC)
val TextSecondary = Color(0xFF94A0B8)
val AccentGold = Color(0xFFFFD166)
val AccentCyan = Color(0xFF38BDF8)
val AccentRed = Color(0xFFFF5454)

private val LumenColorScheme = darkColorScheme(
    primary = AccentGold,
    onPrimary = Color(0xFF1A1405),
    secondary = AccentCyan,
    onSecondary = Color(0xFF061A26),
    error = AccentRed,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle
)

@Composable
fun LumenTorchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumenColorScheme,
        content = content
    )
}
