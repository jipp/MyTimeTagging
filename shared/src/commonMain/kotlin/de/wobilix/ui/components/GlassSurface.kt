package de.wobilix.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * A subtle elevated surface with tonal coloring.
 * Used as the primary card/container component across all wobilix apps.
 *
 * @param modifier Modifier for the surface.
 * @param shape Shape of the surface. Defaults to [MaterialTheme.shapes.medium].
 * @param color Background color. Defaults to surfaceColorAtElevation(1.dp) for subtle tonal elevation.
 * @param content The composable content.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    color: Color? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape ?: MaterialTheme.shapes.medium,
        color = color ?: MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
        content = content
    )
}
