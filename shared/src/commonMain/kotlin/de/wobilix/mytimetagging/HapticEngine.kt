package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable

@Composable
expect fun rememberHapticEngine(): HapticEngine

interface HapticEngine {
    fun success()
    fun confirm()
    fun warning()
}
