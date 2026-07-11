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
fun DataShowScreen(viewModel: TimeTaggingViewModel, settingsViewModel: SettingsViewModel) {
    val weekGroups by viewModel.weekGroups.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val onclCount by viewModel.onclCount.collectAsState()
    val illCount by viewModel.illCount.collectAsState()
    val vacationCount by viewModel.vacationCount.collectAsState()
    val deductLunch by settingsViewModel.deductLunchBreak.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()
    val totalMillis = remember(sessions, deductLunch) { sessions.sumOf { it.effectiveDurationMillis(deductLunch) } }
    val selectedYear by viewModel.selectedYear.collectAsState()
    
    // Collect expandedWeeks for Show screen
    val expandedWeeks by viewModel.showExpandedWeeks.collectAsState()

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
                Text(stringResource(Res.string.label_no_entries), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                weekGroups.forEach { group ->
                    val isExpanded = expandedWeeks["${group.year}-${group.week}"] ?: (group == weekGroups.firstOrNull())
                    
                    // Week header
                    item(key = "header_${group.year}_${group.week}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleShowWeekExpansion(group.year, group.week) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) stringResource(Res.string.label_collapse) else stringResource(Res.string.label_expand),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (selectedYear == null) stringResource(Res.string.label_week_year, group.week, group.year)
                                else stringResource(Res.string.label_week, group.week),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                formatDuration(group.sessions.sumOf { it.effectiveDurationMillis(deductLunch) }, durationFormat),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider()
                    }

                    if (isExpanded) {
                        // Column Headers
                        item(key = "cols_${group.year}_${group.week}") {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(stringResource(Res.string.label_date), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                                Text(stringResource(Res.string.label_clock_in), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                Text(stringResource(Res.string.label_clock_out), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
                            }
                        }

                        items(group.sessions, key = { it.id }) { session ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Date Column
                                Row(modifier = Modifier.weight(1.8f), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatDateWithWeekday(session.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1
                                    )
                                    val labelAction = when {
                                        session.singleEntry != null -> {
                                            val id = session.singleEntry.button_id
                                            if (id == Action.TRAV_IN || id == Action.TRAV_OUT || !id.lowercase().let { it.contains("in") || it.contains("out") }) id else null
                                        }
                                        session.clockIn?.button_id == Action.TRAV_IN -> Action.TRAV_IN
                                        session.clockOut?.button_id == Action.TRAV_OUT -> Action.TRAV_OUT
                                        else -> null
                                    }
                                    if (labelAction != null) {
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            "(${getActionLabel(labelAction)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // In Column
                                Text(
                                    text = when {
                                        session.clockIn != null -> formatTime(session.clockIn.timestamp)
                                        session.singleEntry != null -> formatTime(session.singleEntry.timestamp)
                                        else -> "-"
                                    },
                                    modifier = Modifier.weight(1.2f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // Out Column
                                Text(
                                    text = if (session.clockOut != null) formatTime(session.clockOut.timestamp) else "-",
                                    modifier = Modifier.weight(1.2f),
                                    style = MaterialTheme.typography.bodySmall
                                )

                                // Duration Column
                                Text(
                                    text = if (session.effectiveDurationMillis(deductLunch) > 0) formatDuration(session.effectiveDurationMillis(deductLunch), durationFormat) else "-",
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
            Text(formatDuration(totalMillis, durationFormat), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.1f))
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
