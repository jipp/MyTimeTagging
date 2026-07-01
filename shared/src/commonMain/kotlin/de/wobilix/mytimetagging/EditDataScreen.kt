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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDataScreen(viewModel: TimeTaggingViewModel) {
    val entries by viewModel.entries.collectAsState()

    var editingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }
    var editAction by remember { mutableStateOf("") }
    var deletingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }

    // Group entries by week (newest week first)
    val weekGroups = remember(entries) {
        entries
            .sortedByDescending { it.timestamp }
            .groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .map { (key, groupEntries) -> Triple(key.first, key.second, groupEntries) }
    }

    // Track which weeks are expanded (all expanded by default)
    val expandedWeeks = remember(weekGroups) {
        mutableStateMapOf<Pair<Int, Int>, Boolean>().apply {
            weekGroups.forEach { put(Pair(it.first, it.second), true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            weekGroups.forEach { (year, week, groupEntries) ->
                val weekKey = Pair(year, week)
                val isExpanded = expandedWeeks[weekKey] != false

                // Week header
                item(key = "edit_header_${year}_${week}") {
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
                            stringResource(Res.string.label_week, week),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${groupEntries.size}",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    HorizontalDivider()
                }

                // Entries within the week
                if (isExpanded) {
                    item(key = "edit_columns_${year}_${week}") {
                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp, top = 4.dp)) {
                            Text(stringResource(Res.string.label_action), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
                            Text(stringResource(Res.string.label_timestamp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
                            Text("", modifier = Modifier.weight(2f))
                        }
                    }

                    items(groupEntries, key = { "edit_${it.id}" }) { entry ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(getActionLabel(entry.button_id), modifier = Modifier.weight(2f))
                            Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                            Row(modifier = Modifier.weight(2f)) {
                                TextButton(onClick = {
                                    editingEntry = entry
                                    editAction = entry.button_id
                                }) { Text("✎") }
                                TextButton(onClick = {
                                    deletingEntry = entry
                                }) { Text("✕") }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Delete confirmation dialog
        if (deletingEntry != null) {
            AlertDialog(
                onDismissRequest = { deletingEntry = null },
                title = { Text(stringResource(Res.string.delete_confirm_title)) },
                text = {
                    Text(stringResource(Res.string.delete_confirm_message,
                        getActionLabel(deletingEntry!!.button_id),
                        formatTimestamp(deletingEntry!!.timestamp)
                    ))
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.deleteEntry(deletingEntry!!.id)
                        deletingEntry = null
                    }) { Text(stringResource(Res.string.button_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { deletingEntry = null }) { Text(stringResource(Res.string.button_cancel)) }
                }
            )
        }

        // Edit dialog with DatePicker + TimePicker
        if (editingEntry != null) {
            EditEntryDialog(
                entry = editingEntry!!,
                initialAction = editAction,
                onDismiss = { editingEntry = null },
                onSave = { action, timestamp ->
                    viewModel.updateEntry(editingEntry!!.id, action, timestamp)
                    editingEntry = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditEntryDialog(
    entry: de.wobilix.mytimetagging.db.TimeEntry,
    initialAction: String,
    onDismiss: () -> Unit,
    onSave: (action: String, timestamp: Long) -> Unit
) {
    var editAction by remember { mutableStateOf(initialAction) }
    var actionMenuExpanded by remember { mutableStateOf(false) }

    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = entry.timestamp)
    val timePickerState = rememberTimePickerState(
        initialHour = getHourOfDay(entry.timestamp),
        initialMinute = getMinuteOfHour(entry.timestamp),
        is24Hour = true
    )

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Track selected date/time for display
    var selectedDateMillis by remember { mutableStateOf(entry.timestamp) }
    var selectedHour by remember { mutableStateOf(getHourOfDay(entry.timestamp)) }
    var selectedMinute by remember { mutableStateOf(getMinuteOfHour(entry.timestamp)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_entry_title)) },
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
                            Text("📅")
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
                            Text("🕐")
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
