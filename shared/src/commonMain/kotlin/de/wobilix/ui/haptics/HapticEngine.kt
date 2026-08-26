package de.wobilix.ui.haptics

import androidx.compose.runtime.Composable

/**
 * Platform-agnostic haptic feedback engine.
 * Each platform provides its own implementation via expect/actual.
 */
interface HapticEngine {
    /** Haptic feedback for a successful action. */
    fun success()

    /** Haptic feedback for a confirmation/context click. */
    fun confirm()

    /** Haptic feedback for a warning/error. */
    fun warning()
}

/**
 * Remember a platform-specific [HapticEngine] instance.
 */
@Composable
expect fun rememberHapticEngine(): HapticEngine
