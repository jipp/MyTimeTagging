package de.wobilix.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.wobilix.ui.modifiers.clickableWithHaptics

/**
 * A standardized bar for playback or process controls (Previous, Play/Pause, Next).
 *
 * @param isPlaying Whether the process is currently running.
 * @param onTogglePlay Callback for play/pause toggle.
 * @param onPrevious Callback for previous action.
 * @param onNext Callback for next action.
 * @param modifier Modifier for the bar.
 * @param enabled Whether controls are interactive.
 */
@Composable
fun WobilixControlBar(
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = enabled,
            modifier = Modifier.clickableWithHaptics(onClick = onPrevious)
        ) {
            Icon(Icons.Default.FastRewind, contentDescription = "Previous")
        }

        FilledIconButton(
            onClick = onTogglePlay,
            enabled = enabled,
            modifier = Modifier
                .size(56.dp)
                .clickableWithHaptics(onClick = onTogglePlay)
        ) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                modifier = Modifier.size(32.dp)
            )
        }

        IconButton(
            onClick = onNext,
            enabled = enabled,
            modifier = Modifier.clickableWithHaptics(onClick = onNext)
        ) {
            Icon(Icons.Default.FastForward, contentDescription = "Next")
        }
    }
}
