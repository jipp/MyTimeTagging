package de.wobilix.mytimetagging

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

private data class WeekGroup(
    val year: Int,
    val week: Int,
    val entries: List<de.wobilix.mytimetagging.db.TimeEntry>
)

@Composable
fun DataShowScreen(viewModel: TimeTaggingViewModel) {
    val entries by viewModel.entries.collectAsState()

    // Compute durations by pairing check-ins with check-outs
    val durations = remember(entries) {
        val sorted = entries.sortedBy { it.timestamp }
        val durationMap = mutableMapOf<Long, Long>()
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

    // Group entries by week (sorted chronologically, newest week first)
    val weekGroups = remember(entries) {
        entries
            .sortedByDescending { it.timestamp }
            .groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .map { (key, groupEntries) -> WeekGroup(key.first, key.second, groupEntries) }
    }

    val totalMillis = remember(durations) { durations.values.sum() }

    // Track which weeks are expanded (all expanded by default)
    val expandedWeeks = remember(weekGroups) {
        mutableStateMapOf<Pair<Int, Int>, Boolean>().apply {
            weekGroups.forEach { put(Pair(it.year, it.week), true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            weekGroups.forEach { group ->
                val weekKey = Pair(group.year, group.week)
                val isExpanded = expandedWeeks[weekKey] != false

                // Week totals
                val weekDurationMillis = group.entries
                    .mapNotNull { durations[it.id] }
                    .sum()

                // Week header
                item(key = "header_${group.year}_${group.week}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedWeeks[weekKey] = !isExpanded }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(Res.string.label_week, group.week),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            formatDuration(weekDurationMillis),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    HorizontalDivider()
                }

                // Entries within the week
                if (isExpanded) {
                    item(key = "columns_${group.year}_${group.week}") {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp, top = 4.dp)) {
                            Text(stringResource(Res.string.label_action), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                            Text(stringResource(Res.string.label_timestamp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
                            Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                        }
                    }

                    items(group.entries, key = { "show_${it.id}" }) { entry ->
                        val duration = durations[entry.id]?.let { formatDuration(it) } ?: ""
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(getActionLabel(entry.button_id), modifier = Modifier.weight(2f))
                            Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                            Text(duration, modifier = Modifier.weight(2f))
                        }
                        HorizontalDivider()
                    }
                }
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
                formatDuration(totalMillis),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(2f)
            )
        }
    }
}
