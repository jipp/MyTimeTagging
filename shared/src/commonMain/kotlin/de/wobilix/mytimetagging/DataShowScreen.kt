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

@Composable
fun DataShowScreen(viewModel: TimeTaggingViewModel) {
    val weekGroups by viewModel.weekGroups.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val onclCount by viewModel.onclCount.collectAsState()
    val illCount by viewModel.illCount.collectAsState()
    val vacationCount by viewModel.vacationCount.collectAsState()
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
        // Summary Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryItem(
                label = stringResource(Res.string.action_oncl),
                count = onclCount,
                modifier = Modifier.weight(1f)
            )
            SummaryItem(
                label = stringResource(Res.string.action_ill),
                count = illCount,
                modifier = Modifier.weight(1f)
            )
            SummaryItem(
                label = stringResource(Res.string.action_vacation),
                count = vacationCount,
                modifier = Modifier.weight(1f)
            )
        }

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
                                Text(stringResource(Res.string.label_check_in), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                Text(stringResource(Res.string.label_check_out), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                            }
                        }

                        items(group.sessions, key = { it.id }) { session ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Date Column
                                Column(modifier = Modifier.weight(1.8f)) {
                                    Text(formatDateWithWeekday(session.timestamp), style = MaterialTheme.typography.bodySmall)
                                    if (session.singleEntry != null && !session.singleEntry.button_id.lowercase().let { it.contains("in") || it.contains("out") }) {
                                        Text(getActionLabel(session.singleEntry.button_id), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }

                                // In Column
                                Text(
                                    text = when {
                                        session.checkIn != null -> formatTime(session.checkIn.timestamp)
                                        session.singleEntry != null -> formatTime(session.singleEntry.timestamp)
                                        else -> "-"
                                    },
                                    modifier = Modifier.weight(1.2f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // Out Column
                                Text(
                                    text = if (session.checkOut != null) formatTime(session.checkOut.timestamp) else "-",
                                    modifier = Modifier.weight(1.2f),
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
            Text(stringResource(Res.string.label_total), fontWeight = FontWeight.Bold, modifier = Modifier.weight(4.2f))
            Text(formatDuration(totalMillis), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
        }
    }
}

@Composable
private fun SummaryItem(label: String, count: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(
                count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
