package de.wobilix.mytimetagging

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

private data class TimeSession(
    val checkIn: de.wobilix.mytimetagging.db.TimeEntry? = null,
    val checkOut: de.wobilix.mytimetagging.db.TimeEntry? = null,
    val singleEntry: de.wobilix.mytimetagging.db.TimeEntry? = null
) {
    val durationMillis: Long
        get() = if (checkIn != null && checkOut != null) checkOut.timestamp - checkIn.timestamp else 0L

    val id: String
        get() = "session_${checkIn?.id}_${checkOut?.id}_${singleEntry?.id}"

    val timestamp: Long
        get() = checkIn?.timestamp ?: checkOut?.timestamp ?: singleEntry?.timestamp ?: 0L
}

private data class WeekGroup(
    val year: Int,
    val week: Int,
    val sessions: List<TimeSession>
)

@Composable
fun DataShowScreen(viewModel: TimeTaggingViewModel) {
    val entries by viewModel.entries.collectAsState()

    // Pair entries into sessions (exclude ONCL from duration calculation)
    val sessions = remember(entries) {
        val sorted = entries.sortedBy { it.timestamp }
        val result = mutableListOf<TimeSession>()
        var lastCheckIn: de.wobilix.mytimetagging.db.TimeEntry? = null

        for (entry in sorted) {
            // ONCL/ILL entries are displayed but don't participate in duration pairing
            if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL) {
                result.add(TimeSession(singleEntry = entry))
                continue
            }
            val action = entry.button_id.lowercase()
            when {
                action.contains("in") -> {
                    if (lastCheckIn != null) result.add(TimeSession(checkIn = lastCheckIn))
                    lastCheckIn = entry
                }
                action.contains("out") -> {
                    result.add(TimeSession(checkIn = lastCheckIn, checkOut = entry))
                    lastCheckIn = null
                }
                else -> {
                    if (lastCheckIn != null) {
                        result.add(TimeSession(checkIn = lastCheckIn))
                        lastCheckIn = null
                    }
                    result.add(TimeSession(singleEntry = entry))
                }
            }
        }
        if (lastCheckIn != null) result.add(TimeSession(checkIn = lastCheckIn))
        result
    }

    // Group sessions by week
    val weekGroups = remember(sessions) {
        sessions
            .groupBy {
                val ts = it.timestamp
                Pair(getYear(ts), getWeekOfYear(ts))
            }
            .map { (key, groupSessions) -> 
                WeekGroup(key.first, key.second, groupSessions.sortedByDescending { it.timestamp }) 
            }
            .sortedByDescending { it.year * 100 + it.week }
    }

    val totalMillis = remember(sessions) { sessions.sumOf { it.durationMillis } }

    // Track which weeks are expanded (all expanded by default)
    val expandedWeeks = remember { mutableStateMapOf<Pair<Int, Int>, Boolean>() }

    // Ensure new weeks are expanded by default without resetting existing ones
    LaunchedEffect(weekGroups) {
        weekGroups.forEach { group ->
            val key = Pair(group.year, group.week)
            if (!expandedWeeks.containsKey(key)) {
                expandedWeeks[key] = true
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (weekGroups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No entries found for this period.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                weekGroups.forEach { group ->
                    val weekKey = Pair(group.year, group.week)
                    val isExpanded = expandedWeeks[weekKey] != false
                    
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
                                formatDuration(group.sessions.sumOf { it.durationMillis }),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider()
                    }

                    if (isExpanded) {
                        // Column Headers
                        item(key = "cols_${group.year}_${group.week}") {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Text(stringResource(Res.string.label_date), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                                Text(stringResource(Res.string.label_check_in), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(stringResource(Res.string.label_check_out), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                            }
                        }

                        items(group.sessions, key = { it.id }) { session ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Date Column
                                Column(modifier = Modifier.weight(1.8f)) {
                                    Text(formatDateWithWeekday(session.timestamp), style = MaterialTheme.typography.bodySmall)
                                    if (session.singleEntry != null && !session.singleEntry.button_id.lowercase().let { it.contains("in") || it.contains("out") }) {
                                        Text(session.singleEntry.button_id, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }

                                // In Column
                                Text(
                                    text = when {
                                        session.checkIn != null -> formatTime(session.checkIn.timestamp)
                                        session.singleEntry != null -> formatTime(session.singleEntry.timestamp)
                                        else -> "-"
                                    },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // Out Column
                                Text(
                                    text = if (session.checkOut != null) formatTime(session.checkOut.timestamp) else "-",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // Duration Column
                                Text(
                                    text = if (session.durationMillis > 0) formatDuration(session.durationMillis) else "-",
                                    modifier = Modifier.weight(1.1f),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
        
        HorizontalDivider(thickness = 2.dp)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(Res.string.label_total), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3.8f))
            Text(formatDuration(totalMillis), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
        }
    }
}
