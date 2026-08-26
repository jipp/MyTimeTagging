package de.wobilix.ui.modifiers

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import de.wobilix.ui.haptics.rememberHapticEngine

/**
 * Adds a bouncy scale animation on press to the composable.
 * The element scales down to 95% when pressed and springs back on release.
 *
 * @param interactionSource The interaction source to track press state.
 */
@Composable
fun Modifier.bouncyClick(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )
    return this.then(
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

/**
 * Combines [bouncyClick] animation with haptic feedback on click.
 * Provides both visual and tactile feedback for interactive elements.
 *
 * @param interactionSource The interaction source to track press state.
 * @param enabled Whether the click is enabled.
 * @param onClick The callback when clicked.
 */
@Composable
fun Modifier.clickableWithHaptics(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val haptic = rememberHapticEngine()
    return this
        .bouncyClick(interactionSource)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = {
                haptic.confirm()
                onClick()
            }
        )
}
