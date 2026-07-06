package de.wobilix.mytimetagging

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDataScreen(viewModel: TimeTaggingViewModel) {
    val weekGroups by viewModel.weekGroups.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val showAddDialogRequested by viewModel.showAddDialogRequested.collectAsState()
    val expandedWeeks by viewModel.editExpandedWeeks.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()

    var editingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }
    var isAddingEntry by remember { mutableStateOf(false) }
    var editAction by remember { mutableStateOf("") }
    var deletingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }

    LaunchedEffect(showAddDialogRequested) {
        if (showAddDialogRequested) {
            isAddingEntry = true
            viewModel.consumeAddDialogRequest()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        if (weekGroups.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.label_no_entries), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                weekGroups.forEach { group ->
                    val isExpanded = expandedWeeks["${group.year}-${group.week}"] ?: (group == weekGroups.firstOrNull())

                    // Week header
                    item(key = "edit_header_${group.year}_${group.week}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleEditWeekExpansion(group.year, group.week) }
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
                            val completedDays = group.sessions
                                .filter { it.checkIn != null && it.checkOut != null }
                                .map { formatDate(it.timestamp) }
                                .toSet()
                                .size
                            Text(
                                stringResource(Res.string.label_days_count, completedDays),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        HorizontalDivider()
                    }

                    // Entries within the week
                    if (isExpanded) {
                        item(key = "edit_columns_${group.year}_${group.week}") {
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(stringResource(Res.string.label_date), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                                Text(stringResource(Res.string.label_check_in), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                                Text(stringResource(Res.string.label_check_out), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                            }
                        }

                        items(group.sessions, key = { "edit_${it.id}" }) { session ->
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
                                        session.checkIn?.button_id == Action.TRAV_IN -> Action.TRAV_IN
                                        session.checkOut?.button_id == Action.TRAV_OUT -> Action.TRAV_OUT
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
                                EditEntryCell(
                                    entry = session.checkIn ?: session.singleEntry,
                                    modifier = Modifier.weight(1.2f),
                                    onEdit = { entry ->
                                        editingEntry = entry
                                        editAction = entry.button_id
                                    },
                                    onDelete = { entry -> deletingEntry = entry }
                                )

                                // Out Column
                                EditEntryCell(
                                    entry = session.checkOut,
                                    modifier = Modifier.weight(1.2f),
                                    onEdit = { entry ->
                                        editingEntry = entry
                                        editAction = entry.button_id
                                    },
                                    onDelete = { entry -> deletingEntry = entry }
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
            Text(stringResource(Res.string.label_total), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            val totalMillis = remember(sessions) { sessions.sumOf { it.durationMillis } }
            Text(formatDuration(totalMillis), fontWeight = FontWeight.Bold)
        }

        // Delete confirmation dialog
        val entryToDelete = deletingEntry
        if (entryToDelete != null) {
            AlertDialog(
                onDismissRequest = { deletingEntry = null },
                title = { Text(stringResource(Res.string.delete_confirm_title)) },
                text = {
                    Text(stringResource(Res.string.delete_confirm_message,
                        getActionLabel(entryToDelete.button_id),
                        formatTimestamp(entryToDelete.timestamp)
                    ))
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteEntry(entryToDelete.id)
                        deletingEntry = null
                    }) { Text(stringResource(Res.string.button_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { deletingEntry = null }) { Text(stringResource(Res.string.button_cancel)) }
                }
            )
        }

        // Edit/Add dialog with DatePicker + TimePicker
        if (editingEntry != null || isAddingEntry) {
            val allEntries by viewModel.entries.collectAsState()
            EntryDialog(
                title = stringResource(if (isAddingEntry) Res.string.add_entry_title else Res.string.edit_entry_title),
                initialAction = if (isAddingEntry) (allEntries.firstOrNull()?.button_id ?: Action.CHECK_IN) else editAction,
                initialTimestamp = if (isAddingEntry) currentTimeMillis() else editingEntry!!.timestamp,
                onDismiss = {
                    editingEntry = null
                    isAddingEntry = false
                },
                onSave = { action, timestamp ->
                    if (isAddingEntry) {
                        viewModel.insertEntry(action, timestamp)
                    } else {
                        viewModel.updateEntry(editingEntry!!.id, action, timestamp)
                    }
                    editingEntry = null
                    isAddingEntry = false
                }
            )
        }
    }
}

@Composable
private fun EditEntryCell(
    entry: de.wobilix.mytimetagging.db.TimeEntry?,
    modifier: Modifier = Modifier,
    onEdit: (de.wobilix.mytimetagging.db.TimeEntry) -> Unit,
    onDelete: (de.wobilix.mytimetagging.db.TimeEntry) -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (entry != null) {
            IconButton(
                onClick = { onEdit(entry) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = stringResource(Res.string.edit_entry_title),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(
                onClick = { onDelete(entry) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = stringResource(Res.string.button_delete),
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = formatTime(entry.timestamp),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Text("-", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDialog(
    title: String,
    initialAction: String,
    initialTimestamp: Long,
    onDismiss: () -> Unit,
    onSave: (action: String, timestamp: Long) -> Unit
) {
    var editAction by remember { mutableStateOf(initialAction) }
    var actionMenuExpanded by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialTimestamp)
    val timePickerState = rememberTimePickerState(
        initialHour = getHourOfDay(initialTimestamp),
        initialMinute = getMinuteOfHour(initialTimestamp),
        is24Hour = true
    )

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Track selected date/time for display
    var selectedDateMillis by remember { mutableStateOf(initialTimestamp) }
    var selectedHour by remember { mutableStateOf(getHourOfDay(initialTimestamp)) }
    var selectedMinute by remember { mutableStateOf(getMinuteOfHour(initialTimestamp)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Action dropdown
                ExposedDropdownMenuBox(
                    expanded = actionMenuExpanded,
                    onExpandedChange = { actionMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = getActionLabel(editAction),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(Res.string.label_action)) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = actionMenuExpanded,
                        onDismissRequest = { actionMenuExpanded = false }
                    ) {
                        Action.all.forEach { action ->
                            DropdownMenuItem(
                                text = { Text(getActionLabel(action)) },
                                onClick = { editAction = action; actionMenuExpanded = false }
                            )
                        }
                    }
                }

                // Date picker button
                OutlinedTextField(
                    value = formatDate(selectedDateMillis),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(Res.string.label_date)) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarToday, contentDescription = stringResource(Res.string.label_date))
                        }
                    }
                )

                // Time picker button
                OutlinedTextField(
                    value = "${selectedHour.toString().padStart(2, '0')}:${selectedMinute.toString().padStart(2, '0')}",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(Res.string.label_time)) },
                    modifier = Modifier.fillMaxWidth(),
                    trailingIcon = {
                        IconButton(onClick = { showTimePicker = true }) {
                            Icon(Icons.Default.AccessTime, contentDescription = stringResource(Res.string.label_time))
                        }
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val combined = combineDateAndTime(selectedDateMillis, selectedHour, selectedMinute)
                onSave(editAction, combined)
            }) { Text(stringResource(Res.string.button_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.button_cancel)) }
        }
    )

    // Date picker dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                    showDatePicker = false
                }) { Text(stringResource(Res.string.button_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(Res.string.button_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Time picker dialog
    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text(stringResource(Res.string.label_time)) },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = timePickerState.hour
                    selectedMinute = timePickerState.minute
                    showTimePicker = false
                }) { Text(stringResource(Res.string.button_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text(stringResource(Res.string.button_cancel)) }
            }
        )
    }
}
