package de.wobilix.mytimetagging

import androidx.compose.material3.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
actual fun provideColorScheme(darkTheme: Boolean): ColorScheme {
    return if (darkTheme) DarkColors else LightColors
}

@Composable
actual fun provideShapes(): Shapes {
    return Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(12.dp), // iOS usually doesn't have M3's massive 24dp corners
        extraLarge = RoundedCornerShape(20.dp)
    )
}
