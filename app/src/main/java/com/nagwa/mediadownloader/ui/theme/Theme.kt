package com.nagwa.mediadownloader.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = NagwaBluePrimary,
    onPrimary = Color.White,
    primaryContainer = NagwaBlueContainer,
    onPrimaryContainer = NagwaBlueDark,
    secondary = NagwaMagentaAccent,
    secondaryContainer = NagwaMagentaContainer,
    background = NeutralBackgroundLight,
    surface = NeutralSurfaceLight,
    onBackground = NeutralTextPrimary,
    onSurface = NeutralTextPrimary,
    onSurfaceVariant = NeutralTextSecondary,
    outlineVariant = NeutralBorderLight
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF66B2FF),
    onPrimary = Color(0xFF00325A),
    primaryContainer = NagwaBlueDark,
    onPrimaryContainer = NagwaBlueContainer,
    secondary = Color(0xFFFF80AB),
    background = NeutralBackgroundDark,
    surface = NeutralSurfaceDark,
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155)
)

@Composable
fun NagwaMediaDownloaderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}