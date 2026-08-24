package de.wobilix.mytimetagging

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import de.wobilix.ui.components.GlassSurface
import de.wobilix.ui.LocalIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wobilix.ui.theme.LocalDarkTheme
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataShowScreen(viewModel: TimeTaggingViewModel, settingsViewModel: SettingsViewModel) {
    val weekGroups by viewModel.filteredWeekGroups.collectAsState()
    val onclCount by viewModel.onclCount.collectAsState()
    val illCount by viewModel.illCount.collectAsState()
    val vacationCount by viewModel.vacationCount.collectAsState()
    val flxCount by viewModel.flxCount.collectAsState()
    val totalTravelMillis by viewModel.totalTravelMillis.collectAsState()
    val deductLunch by settingsViewModel.deductLunchBreak.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()
    val totalMillis by viewModel.filteredTotalMillis.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()
    val selectedFilters by viewModel.selectedFilters.collectAsState()
    
    // Collect expandedWeeks for Show screen
    val expandedWeeks by viewModel.showExpandedWeeks.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        // Summary Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val itemModifier = Modifier.weight(1f).fillMaxHeight()
            SummaryItem(
                label = stringResource(Res.string.action_oncl),
                count = onclCount,
                unit = "d",
                isSelected = selectedFilters.contains(Action.ONCL),
                onClick = { viewModel.toggleFilter(Action.ONCL) },
                modifier = itemModifier
            )
            SummaryItem(
                label = stringResource(Res.string.action_ill),
                count = illCount,
                unit = "d",
                isSelected = selectedFilters.contains(Action.ILL),
                onClick = { viewModel.toggleFilter(Action.ILL) },
                modifier = itemModifier
            )
            SummaryItem(
                label = stringResource(Res.string.action_vacation),
                count = vacationCount,
                unit = "d",
                isSelected = selectedFilters.contains(Action.VAC),
                onClick = { viewModel.toggleFilter(Action.VAC) },
                modifier = itemModifier
            )
            SummaryItem(
                label = stringResource(Res.string.action_flx),
                count = flxCount,
                unit = "d",
                isSelected = selectedFilters.contains(Action.FLX),
                onClick = { viewModel.toggleFilter(Action.FLX) },
                modifier = itemModifier
            )
            SummaryItem(
                label = stringResource(Res.string.label_travel),
                displayText = formatDuration(totalTravelMillis, durationFormat),
                unit = "h",
                isSelected = selectedFilters.contains(Action.TRAV_IN),
                onClick = { viewModel.toggleFilter(Action.TRAV_IN) },
                modifier = itemModifier
            )
        }

        if (weekGroups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.label_no_entries), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekGroups.forEach { group ->
                    val isExpanded = expandedWeeks["${group.year}-${group.week}"] ?: (group == weekGroups.firstOrNull())
                    
                    // Week header
                    item(key = "header_${group.year}_${group.week}", span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleShowWeekExpansion(group.year, group.week) },
                            color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isExpanded) LocalIcons.ExpandLess else LocalIcons.ExpandMore,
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
                                    text = formatDuration(group.sessions.sumOf { it.effectiveDurationMillis(deductLunch) }, durationFormat) + " h",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (isExpanded) {
                        items(group.sessions, key = { it.id }) { session ->
                            SessionCardInGrid(session, deductLunch, durationFormat)
                        }
                    }
                }
            }
        }
        
        HorizontalDivider(thickness = 2.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(Res.string.label_total),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                formatDuration(totalMillis, durationFormat) + " h",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SessionCardInGrid(session: TimeSession, deductLunch: Boolean, durationFormat: DurationFormat) {
    var isPressed by remember { mutableStateOf(false) }
    val cardShape = if (isPressed) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large
    
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            },
        shape = cardShape
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        formatDateWithWeekday(session.timestamp),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val duration = session.effectiveDurationMillis(deductLunch)
                    if (duration > 0) {
                        Text(
                            text = formatDuration(duration, durationFormat) + " h",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val isDark = LocalDarkTheme.current
                val labelWeight = if (isDark) FontWeight.SemiBold else FontWeight.Normal
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(
                            stringResource(Res.string.label_clock_in),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = labelWeight,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = when {
                                session.clockIn != null -> {
                                    if (session.clockIn.button_id in Action.specialActions) "-"
                                    else formatTime(session.clockIn.timestamp)
                                }
                                session.singleEntry != null -> {
                                    if (session.singleEntry.button_id in Action.specialActions) "-"
                                    else formatTime(session.singleEntry.timestamp)
                                }
                                else -> "-"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            stringResource(Res.string.label_clock_out),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = labelWeight,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = if (session.clockOut != null && session.clockOut.button_id !in Action.specialActions) {
                                formatTimeWith24h(session.clockOut.timestamp, isEndOfSession = true)
                            } else "-",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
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
                    Spacer(Modifier.height(8.dp))
                    AssistChip(
                        onClick = {},
                        label = { Text(getActionLabel(labelAction), style = MaterialTheme.typography.labelSmall) },
                        enabled = true // Use true to show it normally but maybe just non-clickable
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryItem(
    label: String,
    count: Double = 0.0,
    displayText: String? = null,
    unit: String = "",
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
        ),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val value = displayText ?: if (count % 1.0 == 0.0) count.toInt().toString() else count.toString()
            
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    softWrap = false
                )
                if (unit.isNotEmpty()) {
                    Text(
                        text = " $unit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 2.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
