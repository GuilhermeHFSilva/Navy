package com.example.navy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NavyDarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = NavyOnPrimaryDark,
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = NavySecondaryDark,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF134E4A),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = NavyTertiaryDark,
    background = NavyBackgroundDark,
    onBackground = NavyTextPrimaryDark,
    surface = NavySurfaceDark,
    onSurface = NavyTextPrimaryDark,
    surfaceVariant = NavySurfaceElevatedDark,
    onSurfaceVariant = NavyTextSecondaryDark,
    outline = NavyBorderDark,
    outlineVariant = Color(0xFF1E2D4A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

private val NavyLightColorScheme = lightColorScheme(
    primary = NavyPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6F7),
    onPrimaryContainer = Color(0xFF0B2F52),
    secondary = NavySecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF0F3F3C),
    tertiary = Color(0xFF4F46E5),
    background = NavyBackgroundLight,
    onBackground = NavyTextPrimaryLight,
    surface = NavySurfaceLight,
    onSurface = NavyTextPrimaryLight,
    surfaceVariant = NavySurfaceElevatedLight,
    onSurfaceVariant = NavyTextSecondaryLight,
    outline = NavyBorderLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White
)

@Composable
fun NavyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NavyDarkColorScheme else NavyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
