package de.wobilix.mytimetagging

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun VibrantBackground(content: @Composable () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()
    
    val animValue by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(10000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize().blur(100.dp)) {
            val width = size.width
            val height = size.height
            
            drawCircle(
                color = Color(0xFFADC6FF).copy(alpha = 0.4f),
                radius = width * 0.6f,
                center = androidx.compose.ui.geometry.Offset(
                    x = width * (0.2f + 0.2f * animValue),
                    y = height * (0.2f + 0.1f * animValue)
                )
            )
            
            drawCircle(
                color = Color(0xFF53DBCC).copy(alpha = 0.3f),
                radius = width * 0.5f,
                center = androidx.compose.ui.geometry.Offset(
                    x = width * (0.8f - 0.3f * animValue),
                    y = height * (0.7f - 0.2f * animValue)
                )
            )
            
            drawCircle(
                color = Color(0xFFD8E2FF).copy(alpha = 0.2f),
                radius = width * 0.7f,
                center = androidx.compose.ui.geometry.Offset(
                    x = width * (0.5f + 0.1f * animValue),
                    y = height * (0.5f + 0.3f * animValue)
                )
            )
        }
        content()
    }
}
