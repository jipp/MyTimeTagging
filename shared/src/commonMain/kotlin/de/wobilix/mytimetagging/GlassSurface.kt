package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import de.wobilix.ui.components.GlassSurface as SharedGlassSurface

/**
 * Re-export the shared GlassSurface so existing code still compiles.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    color: Color? = null,
    content: @Composable () -> Unit
) = SharedGlassSurface(modifier = modifier, shape = shape, color = color, content = content)
