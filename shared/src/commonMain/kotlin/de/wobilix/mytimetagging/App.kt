package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

enum class Screen { DataInput, ShowData, EditData, Settings }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(databaseHelper: DatabaseHelper) {
    var currentScreen by remember { mutableStateOf(Screen.DataInput) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    var startDateMillis by remember { mutableStateOf(startOfTodayMillis()) }
    var endDateMillis by remember { mutableStateOf(currentTimeMillis() + 86400000) }
    var refreshTrigger by remember { mutableStateOf(0) }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            snackbarMessage = null
        }
    }

    MaterialTheme {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Text(stringResource(Res.string.app_name), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider()
                    NavigationDrawerItem(
                        label = { Text(stringResource(Res.string.nav_data_input)) },
                        selected = currentScreen == Screen.DataInput,
                        onClick = { currentScreen = Screen.DataInput; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(Res.string.nav_show_data)) },
                        selected = currentScreen == Screen.ShowData,
                        onClick = { currentScreen = Screen.ShowData; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(Res.string.nav_edit_data)) },
                        selected = currentScreen == Screen.EditData,
                        onClick = { currentScreen = Screen.EditData; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(Res.string.nav_settings)) },
                        selected = currentScreen == Screen.Settings,
                        onClick = { currentScreen = Screen.Settings; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(Res.string.nav_export)) },
                        selected = false,
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                val entries = databaseHelper.getEntriesInRange(startDateMillis, endDateMillis)
                                val json = buildJsonExport(entries)
                                saveFileWithPicker("timetagging_export.json", json) { path ->
                                    scope.launch {
                                        snackbarMessage = if (path != null) {
                                            getString(Res.string.export_success).replace("%s", path)
                                        } else {
                                            getString(Res.string.export_cancelled)
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(stringResource(Res.string.app_name)) },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Text("☰")
                            }
                        }
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    key(currentScreen) {
                        when (currentScreen) {
                            Screen.DataInput -> DataInputScreen(databaseHelper, startDateMillis, endDateMillis, refreshTrigger) { refreshTrigger++ }
                            Screen.ShowData -> DataShowScreen(databaseHelper, startDateMillis, endDateMillis, refreshTrigger)
                            Screen.EditData -> EditDataScreen(databaseHelper, startDateMillis, endDateMillis, refreshTrigger) { refreshTrigger++ }
                            Screen.Settings -> SettingsScreen(startDateMillis, endDateMillis, onStartChanged = { startDateMillis = it }, onEndChanged = { endDateMillis = it })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DataInputScreen(
    databaseHelper: DatabaseHelper,
    startMillis: Long,
    endMillis: Long,
    refreshTrigger: Int,
    onRefresh: () -> Unit
) {
    var lastAction by remember { mutableStateOf<String?>(null) }
    var onclUsedInRange by remember { mutableStateOf(false) }

    LaunchedEffect(startMillis, endMillis, refreshTrigger) {
        val entries = databaseHelper.getEntriesInRange(startMillis, endMillis)
        lastAction = entries.firstOrNull { it.button_id != "oncl" }?.button_id
        onclUsedInRange = databaseHelper.hasOnclInRange(startMillis, endMillis)
    }

    val checkInEnabled = lastAction == null || lastAction == "check-out"
    val checkOutEnabled = lastAction == "check-in" || lastAction == "oncl"
    val onclEnabled = !onclUsedInRange

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Button(
            onClick = {
                databaseHelper.insertEntry("check-in", currentTimeMillis())
                onRefresh()
            },
            enabled = checkInEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_check_in)) }

        Button(
            onClick = {
                databaseHelper.insertEntry("check-out", currentTimeMillis())
                onRefresh()
            },
            enabled = checkOutEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_check_out)) }

        Button(
            onClick = {
                databaseHelper.insertEntry("oncl", currentTimeMillis())
                onRefresh()
            },
            enabled = onclEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_oncl)) }
    }
}

@Composable
fun DataShowScreen(
    databaseHelper: DatabaseHelper,
    startMillis: Long,
    endMillis: Long,
    refreshTrigger: Int
) {
    val entries = remember(startMillis, endMillis, refreshTrigger) {
        databaseHelper.getEntriesInRange(startMillis, endMillis)
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(stringResource(Res.string.label_action), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
            Text(stringResource(Res.string.label_timestamp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
            Text(stringResource(Res.string.label_duration), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
        }
        HorizontalDivider()
        LazyColumn {
            items(entries) { entry ->
                val duration = if (entry.button_id == "check-out") {
                    val checkIn = entries
                        .firstOrNull { it.timestamp < entry.timestamp && it.button_id == "check-in" }
                    checkIn?.let { formatDuration(entry.timestamp - it.timestamp) } ?: ""
                } else ""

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

@Composable
fun SettingsScreen(
    startMillis: Long,
    endMillis: Long,
    onStartChanged: (Long) -> Unit,
    onEndChanged: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DatePickerField(
            label = stringResource(Res.string.label_start_date),
            initialMillis = startMillis,
            modifier = Modifier.fillMaxWidth(),
            onDateSelected = onStartChanged
        )
        DatePickerField(
            label = stringResource(Res.string.label_end_date),
            initialMillis = endMillis,
            modifier = Modifier.fillMaxWidth(),
            onDateSelected = onEndChanged
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    label: String,
    initialMillis: Long,
    modifier: Modifier = Modifier,
    onDateSelected: (Long) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    OutlinedTextField(
        value = formatDate(initialMillis),
        onValueChange = {},
        label = { Text(label) },
        readOnly = true,
        modifier = modifier,
        trailingIcon = {
            IconButton(onClick = { showDialog = true }) {
                Text("📅")
            }
        }
    )

    if (showDialog) {
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { onDateSelected(it) }
                    showDialog = false
                }) { Text(stringResource(Res.string.button_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(Res.string.button_cancel)) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun getActionLabel(actionId: String): String {
    return when (actionId) {
        "check-in" -> stringResource(Res.string.action_check_in)
        "check-out" -> stringResource(Res.string.action_check_out)
        "oncl" -> stringResource(Res.string.action_oncl)
        else -> actionId
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60

    fun pad(n: Long) = n.toString().padStart(2, '0')
    return "${pad(h)}:${pad(m)}:${pad(s)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDataScreen(
    databaseHelper: DatabaseHelper,
    startMillis: Long,
    endMillis: Long,
    refreshTrigger: Int,
    onRefresh: () -> Unit
) {
    var editingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }
    var editAction by remember { mutableStateOf("") }
    var editTimestamp by remember { mutableStateOf("") }

    val entries = remember(startMillis, endMillis, refreshTrigger) {
        databaseHelper.getEntriesInRange(startMillis, endMillis)
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text(stringResource(Res.string.label_action), fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
            Text(stringResource(Res.string.label_timestamp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
            Text("", modifier = Modifier.weight(2f))
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(entries, key = { it.id }) { entry ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(getActionLabel(entry.button_id), modifier = Modifier.weight(2f))
                    Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                    Row(modifier = Modifier.weight(2f)) {
                        TextButton(onClick = {
                            editingEntry = entry
                            editAction = entry.button_id
                            editTimestamp = formatTimestamp(entry.timestamp)
                        }) { Text("✎") }
                        TextButton(onClick = {
                            databaseHelper.deleteEntry(entry.id)
                            onRefresh()
                        }) { Text("✕") }
                    }
                }
                HorizontalDivider()
            }
        }

        // Edit dialog
        if (editingEntry != null) {
            var actionMenuExpanded by remember { mutableStateOf(false) }
            AlertDialog(
                onDismissRequest = { editingEntry = null },
                title = { Text(stringResource(Res.string.edit_entry_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                listOf("check-in", "check-out", "oncl").forEach { action ->
                                    DropdownMenuItem(
                                        text = { Text(getActionLabel(action)) },
                                        onClick = { editAction = action; actionMenuExpanded = false }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = editTimestamp,
                            onValueChange = { editTimestamp = it },
                            label = { Text(stringResource(Res.string.label_timestamp)) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val parsed = parseTimestamp(editTimestamp)
                        if (parsed != null) {
                            databaseHelper.updateEntry(editingEntry!!.id, editAction, parsed)
                            onRefresh()
                        }
                        editingEntry = null
                    }) { Text(stringResource(Res.string.button_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { editingEntry = null }) { Text(stringResource(Res.string.button_cancel)) }
                }
            )
        }
    }
}

private fun buildJsonExport(entries: List<de.wobilix.mytimetagging.db.TimeEntry>): String {
    val items = entries.sortedBy { it.timestamp }.joinToString(",\n    ") { entry ->
        """{"action":"${entry.button_id}","timestamp":"${formatTimestamp(entry.timestamp)}"}"""
    }
    return "[\n    $items\n]"
}
