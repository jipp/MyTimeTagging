package de.wobilix.mytimetagging

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    color: androidx.compose.ui.graphics.Color? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape ?: MaterialTheme.shapes.medium,
        color = color ?: MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
        content = content
    )
}
