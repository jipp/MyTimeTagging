package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import de.wobilix.ui.haptics.HapticEngine as SharedHapticEngine
import de.wobilix.ui.haptics.rememberHapticEngine as sharedRememberHapticEngine

/**
 * Re-export the shared HapticEngine so existing code still compiles.
 */
typealias HapticEngine = SharedHapticEngine

@Composable
fun rememberHapticEngine(): HapticEngine = sharedRememberHapticEngine()
