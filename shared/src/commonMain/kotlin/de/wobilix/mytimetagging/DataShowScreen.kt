package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataShowScreen(viewModel: TimeTaggingViewModel) {
    val entries by viewModel.entries.collectAsState()

    // Pair check-ins with check-outs chronologically (each check-in used only once)
    val durations = remember(entries) {
        val sorted = entries.sortedBy { it.timestamp }
        val durationMap = mutableMapOf<Long, Long>() // entry.id -> duration millis
        var lastCheckIn: de.wobilix.mytimetagging.db.TimeEntry? = null
        for (entry in sorted) {
            when (entry.button_id) {
                Action.CHECK_IN -> lastCheckIn = entry
                Action.CHECK_OUT -> {
                    if (lastCheckIn != null) {
                        durationMap[entry.id] = entry.timestamp - lastCheckIn.timestamp
                        lastCheckIn = null
                    }
                }
            }
        }
        durationMap
    }

    val totalMillis = remember(durations) { durations.values.sum() }

    val lunchMinutes = viewModel.lunchMinutes
    val lunchMillis = lunchMinutes * 60_000L
    val weekdayCheckOuts = entries.count { it.button_id == Action.CHECK_OUT && isWeekday(it.timestamp) }
    val netMillis = (totalMillis - lunchMillis * weekdayCheckOuts).coerceAtLeast(0L)

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(stringResource(Res.string.label_action), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
            Text(stringResource(Res.string.label_timestamp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
            Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(entries) { entry ->
                val duration = durations[entry.id]?.let { formatDuration(it) } ?: ""

                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(getActionLabel(entry.button_id), modifier = Modifier.weight(2f))
                    Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                    Text(duration, modifier = Modifier.weight(2f))
                }
                HorizontalDivider()
            }
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(
                stringResource(Res.string.label_total),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(5f)
            )
            Text(
                formatDuration(netMillis),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(2f)
            )
        }
    }
}
