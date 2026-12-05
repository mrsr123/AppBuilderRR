package com.appbuilderrr.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7C4DFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF311B92),
    onPrimaryContainer = Color(0xFFE8DDFF),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color(0xFF002026),
    secondaryContainer = Color(0xFF004F58),
    onSecondaryContainer = Color(0xFF97F0FF),
    background = Color(0xFF0B0E1A),
    onBackground = Color(0xFFECEEF8),
    surface = Color(0xFF13182B),
    onSurface = Color(0xFFECEEF8),
    surfaceVariant = Color(0xFF1D243E),
    onSurfaceVariant = Color(0xFFB4BCD6),
    outline = Color(0xFF374166),
    error = Color(0xFFFF5370),
    onError = Color.White
)

@Composable
fun AppBuilderRRTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
