package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = GeoPrimary,
    secondary = GeoSecondary,
    tertiary = GeoTertiary,
    background = GeoBackground,
    surface = GeoSurface,
    onPrimary = GeoDeepPurple,
    onSecondary = GeoDarkText,
    onTertiary = GeoDarkText,
    onBackground = GeoTertiary,
    onSurface = GeoTertiary,
    outline = GeoOutline
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force retro-dark layout
    dynamicColor: Boolean = false, // Disable wallpaper sync to preserve retro branding
    content: @Composable () -> Unit,
) {
    val colorScheme = DarkColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
