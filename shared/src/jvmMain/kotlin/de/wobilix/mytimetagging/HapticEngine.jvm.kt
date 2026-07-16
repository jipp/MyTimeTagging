package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberHapticEngine(): HapticEngine {
    return remember {
        object : HapticEngine {
            override fun success() {}
            override fun confirm() {}
            override fun warning() {}
        }
    }
}
