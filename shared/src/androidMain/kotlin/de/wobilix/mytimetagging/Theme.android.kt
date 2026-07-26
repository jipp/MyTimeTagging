package de.wobilix.mytimetagging

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

@Composable
actual fun provideColorScheme(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) DarkColors else LightColors
}

@Composable
actual fun provideShapes(): Shapes {
    return AppShapes
}
