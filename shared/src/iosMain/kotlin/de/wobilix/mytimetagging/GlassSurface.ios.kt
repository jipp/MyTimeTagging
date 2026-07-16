package de.wobilix.mytimetagging

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.interop.UIKitView
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIBlurEffect
import platform.UIKit.UIBlurEffectStyle
import platform.UIKit.UIVisualEffectView
import androidx.compose.ui.graphics.graphicsLayer
import platform.UIKit.*

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun GlassSurface(
    modifier: Modifier,
    shape: Shape?,
    content: @Composable () -> Unit
) {
    val cornerRadius = 16.dp
    val effectiveShape = shape ?: RoundedCornerShape(cornerRadius)

    Box(modifier = modifier) {
        UIKitView(
            factory = {
                val blurEffect = UIBlurEffect.effectWithStyle(UIBlurEffectStyle.UIBlurEffectStyleSystemUltraThinMaterial)
                UIVisualEffectView(effect = blurEffect).apply {
                    layer.cornerRadius = cornerRadius.value.toDouble()
                    layer.masksToBounds = true
                }
            },
            modifier = Modifier
                .matchParentSize()
                .clip(effectiveShape)
                .graphicsLayer {
                    // Subtle magnification for optical lensing
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 0.5.dp,
                    color = Color.White.copy(alpha = 0.2f),
                    shape = effectiveShape
                )
        )
        content()
    }
}
