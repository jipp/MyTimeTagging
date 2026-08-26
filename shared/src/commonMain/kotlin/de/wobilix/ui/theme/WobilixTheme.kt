package de.wobilix.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * CompositionLocal for accessing the current dark theme state.
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * Wobilix shared theme wrapper.
 *
 * Each app provides its own [colorScheme] (different brand colors) while sharing
 * the same typography, shapes, and spacing tokens for a consistent look and feel.
 *
 * @param colorScheme The app-specific Material 3 color scheme.
 * @param typography The typography scale. Defaults to [WobilixTypography].
 * @param shapes The shape system. Defaults to [WobilixShapes].
 * @param darkTheme Whether the app is in dark theme mode.
 * @param content The composable content.
 */
@Composable
fun WobilixTheme(
    colorScheme: ColorScheme,
    typography: Typography = WobilixTypography,
    shapes: Shapes = WobilixShapes,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
