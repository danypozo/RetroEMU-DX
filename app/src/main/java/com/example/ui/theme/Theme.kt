package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GbPrimary,
    secondary = GbSecondary,
    tertiary = GbTertiary,
    background = GbBackgroundDark,
    surface = GbSurfaceDark,
    onPrimary = Color(0xFF1E222A),
    onSecondary = Color.White,
    onTertiary = Color(0xFF1E222A),
    onBackground = Color(0xFFECEFF4),
    onSurface = Color(0xFFECEFF4)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
