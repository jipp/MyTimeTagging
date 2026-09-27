package de.wobilix.mytimetagging

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import de.wobilix.ui.components.GlassSurface
import de.wobilix.ui.LocalIcons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataShowScreen(
    viewModel: TimeTaggingViewModel,
    settingsViewModel: SettingsViewModel,
    appViewModel: AppViewModel
) {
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
    val isExpanded by appViewModel.isExpanded.collectAsState()
    
    val expandedWeeks by viewModel.showExpandedWeeks.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        // Summary Row - Hide if expanded
        if (!isExpanded) {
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
                    icon = getActionIcon(Action.ONCL),
                    count = onclCount,
                    unit = "d",
                    isSelected = selectedFilters.contains(Action.ONCL),
                    onClick = { viewModel.toggleFilter(Action.ONCL) },
                    modifier = itemModifier
                )
                SummaryItem(
                    label = stringResource(Res.string.action_ill),
                    icon = getActionIcon(Action.ILL),
                    count = illCount,
                    unit = "d",
                    isSelected = selectedFilters.contains(Action.ILL),
                    onClick = { viewModel.toggleFilter(Action.ILL) },
                    modifier = itemModifier
                )
                SummaryItem(
                    label = stringResource(Res.string.action_vacation),
                    icon = getActionIcon(Action.VAC),
                    count = vacationCount,
                    unit = "d",
                    isSelected = selectedFilters.contains(Action.VAC),
                    onClick = { viewModel.toggleFilter(Action.VAC) },
                    modifier = itemModifier
                )
                SummaryItem(
                    label = stringResource(Res.string.action_flx),
                    icon = getActionIcon(Action.FLX),
                    count = flxCount,
                    unit = "d",
                    isSelected = selectedFilters.contains(Action.FLX),
                    onClick = { viewModel.toggleFilter(Action.FLX) },
                    modifier = itemModifier
                )
                SummaryItem(
                    label = stringResource(Res.string.label_travel),
                    icon = getActionIcon(Action.TRAV_IN),
                    displayText = formatDuration(totalTravelMillis, durationFormat),
                    unit = "h",
                    isSelected = selectedFilters.contains(Action.TRAV_IN),
                    onClick = { viewModel.toggleFilter(Action.TRAV_IN) },
                    modifier = itemModifier
                )
            }
        }

        if (weekGroups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.label_no_entries), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekGroups.forEach { group ->
                    val isExpandedWeek = expandedWeeks["${group.year}-${group.week}"] ?: (group == weekGroups.firstOrNull())
                    
                    item(key = "header_${group.year}_${group.week}") {
                        WeekHeader(
                            group = group,
                            isExpanded = isExpandedWeek,
                            selectedYear = selectedYear,
                            deductLunch = deductLunch,
                            durationFormat = durationFormat,
                            onToggle = { viewModel.toggleShowWeekExpansion(group.year, group.week) }
                        )
                    }

                    if (isExpandedWeek) {
                        item(key = "table_header_${group.year}_${group.week}") {
                            TableHeader()
                        }
                        items(group.sessions, key = { it.id }) { session ->
                            SessionRow(session, deductLunch, durationFormat)
                        }
                    }
                }
            }
        }
        
        HorizontalDivider(thickness = 2.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(Res.string.label_total),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                formatDuration(totalMillis, durationFormat) + " h",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun WeekHeader(
    group: WeekGroup,
    isExpanded: Boolean,
    selectedYear: Int?,
    deductLunch: Boolean,
    durationFormat: DurationFormat,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onToggle() },
        color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isExpanded) LocalIcons.ExpandLess else LocalIcons.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(12.dp))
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
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val headerStyle = MaterialTheme.typography.labelSmall.copy(
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold
        )
        Text(stringResource(Res.string.label_date), modifier = Modifier.weight(1.5f), style = headerStyle)
        Text(stringResource(Res.string.label_action), modifier = Modifier.weight(1f), style = headerStyle, textAlign = TextAlign.Center)
        Text(stringResource(Res.string.label_clock_in), modifier = Modifier.weight(1f), style = headerStyle, textAlign = TextAlign.Center)
        Text(stringResource(Res.string.label_clock_out), modifier = Modifier.weight(1f), style = headerStyle, textAlign = TextAlign.Center)
        Text(stringResource(Res.string.label_working_time), modifier = Modifier.weight(1.2f), style = headerStyle, textAlign = TextAlign.End)
    }
}

@Composable
private fun SessionRow(session: TimeSession, deductLunch: Boolean, durationFormat: DurationFormat) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        shape = RoundedCornerShape(4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cellStyle = MaterialTheme.typography.bodyMedium
            
            // Date
            Text(
                text = formatDateWithWeekday(session.timestamp),
                modifier = Modifier.weight(1.5f),
                style = cellStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Action / Icon
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val actionId = session.singleEntry?.button_id 
                    ?: session.clockIn?.button_id 
                    ?: session.clockOut?.button_id
                
                if (actionId != null && actionId != Action.CLOCK_IN && actionId != Action.CLOCK_OUT) {
                    val icon = getActionIcon(actionId)
                    if (icon != null) {
                        Icon(icon, contentDescription = getActionLabel(actionId), modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    } else {
                        Text(getActionLabel(actionId).take(3), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // In
            val clockInText = when {
                session.clockIn != null -> {
                    if (session.clockIn.button_id in Action.specialActions) "-"
                    else formatTime(session.clockIn.timestamp)
                }
                session.singleEntry != null -> {
                    if (session.singleEntry.button_id in Action.specialActions) "-"
                    else formatTime(session.singleEntry.timestamp)
                }
                else -> "-"
            }
            Text(clockInText, modifier = Modifier.weight(1f), style = cellStyle, textAlign = TextAlign.Center)

            // Out
            val clockOutText = if (session.clockOut != null && session.clockOut.button_id !in Action.specialActions) {
                formatTimeWith24h(session.clockOut.timestamp, isEndOfSession = true)
            } else "-"
            Text(clockOutText, modifier = Modifier.weight(1f), style = cellStyle, textAlign = TextAlign.Center)

            // Duration
            val duration = session.effectiveDurationMillis(deductLunch)
            Text(
                text = if (duration > 0) formatDuration(duration, durationFormat) else "",
                modifier = Modifier.weight(1.2f),
                style = cellStyle.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
private fun SummaryItem(
    label: String,
    icon: ImageVector? = null,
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
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
