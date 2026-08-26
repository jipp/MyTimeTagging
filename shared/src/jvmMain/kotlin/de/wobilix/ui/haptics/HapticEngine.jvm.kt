package de.wobilix.ui.haptics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberHapticEngine(): HapticEngine {
    return remember {
        object : HapticEngine {
            override fun success() { /* No haptic feedback on desktop */ }
            override fun confirm() { /* No haptic feedback on desktop */ }
            override fun warning() { /* No haptic feedback on desktop */ }
        }
    }
}
