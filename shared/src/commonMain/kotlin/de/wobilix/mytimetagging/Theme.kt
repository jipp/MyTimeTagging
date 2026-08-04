package de.wobilix.mytimetagging

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalDarkTheme = staticCompositionLocalOf { false }

// Professional "Modern Enterprise" Palette
internal val LightColors = lightColorScheme(
    primary = Color(0xFF007AFF), // System Blue
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E5EA), // Neutral System Gray 6
    onPrimaryContainer = Color.Black,
    secondary = Color(0x4D3C3C43), // Tertiary Label (30% alpha)
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF007AFF), // Map to System Blue for unified look
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE5E5EA),
    onTertiaryContainer = Color.Black,
    error = Color(0xFFFF3B30), // System Red
    onError = Color.White,
    errorContainer = Color(0xFFE5E5EA),
    onErrorContainer = Color.Black,
    background = Color.White,
    surface = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFF2F2F7), // Secondary System Background
    onSurfaceVariant = Color(0x993C3C43), // Secondary Label (60% alpha)
    outline = Color(0x4D3C3C43) // Separator
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF), // System Blue Dark
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1C1C1E), // Neutral Secondary System Background Dark
    onPrimaryContainer = Color.White,
    secondary = Color(0x4DEBEBF5), // Tertiary Label Dark (30% alpha)
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1C1C1E),
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF0A84FF), // Map to System Blue Dark
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1C1C1E),
    onTertiaryContainer = Color.White,
    error = Color(0xFFFF453A), // System Red Dark
    onError = Color.White,
    errorContainer = Color(0xFF1C1C1E),
    onErrorContainer = Color.White,
    background = Color.Black,
    surface = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0x99EBEBF5), // Secondary Label Dark (60% alpha)
    outline = Color(0x4DEBEBF5) // Separator Dark
)

internal val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(24.dp), // Unified large corners for Expressive look
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun provideColorScheme(darkTheme: Boolean): ColorScheme = if (darkTheme) DarkColors else LightColors

@Composable
fun provideShapes(): Shapes = AppShapes

@Composable
fun MyTimeTaggingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = provideColorScheme(darkTheme)
    val shapes = provideShapes()

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = AppTypography,
            content = content
        )
    }
}
