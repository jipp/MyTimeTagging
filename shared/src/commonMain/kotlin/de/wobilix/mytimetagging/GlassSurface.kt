package de.wobilix.mytimetagging

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

@Composable
expect fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    content: @Composable () -> Unit
)
