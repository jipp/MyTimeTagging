package de.wobilix.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * A standardized row containing an icon, a slider, and a percentage label.
 *
 * @param value Current value (0.0 to 1.0).
 * @param onValueChange Callback when slider value changes.
 * @param onValueChangeFinished Callback when slider is released.
 * @param icon The icon to display on the left.
 * @param iconContentDescription Content description for the icon.
 * @param onIconClick Optional callback when the icon is clicked (useful for resetting the value).
 * @param sliderColors Custom colors for the slider.
 * @param modifier Modifier for the row.
 */
@Composable
fun WobilixSliderRow(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    icon: ImageVector,
    iconContentDescription: String?,
    onIconClick: (() -> Unit)? = null,
    sliderColors: SliderColors = SliderDefaults.colors(),
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = { onIconClick?.invoke() },
            enabled = onIconClick != null,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.weight(1f),
            colors = sliderColors
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${(value * 100).toInt()}%",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(36.dp)
        )
    }
}
