package de.wobilix.mytimetagging

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
actual fun provideColorScheme(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) {
        DarkColors.copy(
            surface = Color.Transparent,
            background = Color.Transparent
        )
    } else {
        LightColors.copy(
            surface = Color.Transparent,
            background = Color.Transparent
        )
    }
}
