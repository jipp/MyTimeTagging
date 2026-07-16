package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformAppContainer(content: @Composable () -> Unit) {
    VibrantBackground {
        content()
    }
}
