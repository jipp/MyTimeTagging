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
import kotlinx.coroutines.launch

enum class Screen { DataInput, ShowData, EditData }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(databaseHelper: DatabaseHelper) {
    var currentScreen by remember { mutableStateOf(Screen.DataInput) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var snackbarMessage by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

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
                    Text("MyTimeTagging", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider()
                    NavigationDrawerItem(
                        label = { Text("Data Input") },
                        selected = currentScreen == Screen.DataInput,
                        onClick = { currentScreen = Screen.DataInput; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("Show Data") },
                        selected = currentScreen == Screen.ShowData,
                        onClick = { currentScreen = Screen.ShowData; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("Edit Data") },
                        selected = currentScreen == Screen.EditData,
                        onClick = { currentScreen = Screen.EditData; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("Export") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            val entries = databaseHelper.getAllEntries()
                            val json = buildJsonExport(entries)
                            saveFileWithPicker("timetagging_export.json", json) { path ->
                                snackbarMessage = if (path != null) "Exported to $path" else "Export cancelled"
                            }
                        }
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("MyTimeTagging") },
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
                            Screen.DataInput -> DataInputScreen(databaseHelper)
                            Screen.ShowData -> DataShowScreen(databaseHelper)
                            Screen.EditData -> EditDataScreen(databaseHelper)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DataInputScreen(databaseHelper: DatabaseHelper) {
    var lastAction by remember { mutableStateOf<String?>(null) }
    var onclUsedToday by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        lastAction = databaseHelper.getAllEntries().firstOrNull { it.button_id != "oncl" }?.button_id
        onclUsedToday = databaseHelper.hasOnclToday(startOfTodayMillis())
    }

    val checkInEnabled = lastAction == null || lastAction == "check-out"
    val checkOutEnabled = lastAction == "check-in" || lastAction == "oncl"
    val onclEnabled = !onclUsedToday

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Button(
            onClick = {
                databaseHelper.insertEntry("check-in", currentTimeMillis())
                lastAction = "check-in"
            },
            enabled = checkInEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text("check-in") }

        Button(
            onClick = {
                databaseHelper.insertEntry("check-out", currentTimeMillis())
                lastAction = "check-out"
            },
            enabled = checkOutEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text("check-out") }

        Button(
            onClick = {
                databaseHelper.insertEntry("oncl", currentTimeMillis())
                onclUsedToday = true
            },
            enabled = onclEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text("oncl") }
    }
}

@Composable
fun DataShowScreen(databaseHelper: DatabaseHelper) {
    val entries = remember { mutableStateOf(databaseHelper.getAllEntries()) }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text("Action", fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
            Text("Timestamp", fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
            Text("Duration", fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
        }
        HorizontalDivider()
        LazyColumn {
            items(entries.value) { entry ->
                val duration = if (entry.button_id == "check-out") {
                    val checkIn = entries.value
                        .firstOrNull { it.timestamp < entry.timestamp && it.button_id == "check-in" }
                    checkIn?.let { formatDuration(entry.timestamp - it.timestamp) } ?: ""
                } else ""

                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(entry.button_id, modifier = Modifier.weight(2f))
                    Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                    Text(duration, modifier = Modifier.weight(2f))
                }
                HorizontalDivider()
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return "%02d:%02d:%02d".format(h, m, s)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditDataScreen(databaseHelper: DatabaseHelper) {
    var entries by remember { mutableStateOf(databaseHelper.getAllEntries()) }
    var editingEntry by remember { mutableStateOf<de.wobilix.mytimetagging.db.TimeEntry?>(null) }
    var editAction by remember { mutableStateOf("") }
    var editTimestamp by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            Text("Action", fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f))
            Text("Timestamp", fontWeight = FontWeight.Bold, modifier = Modifier.weight(3f))
            Text("", modifier = Modifier.weight(2f))
        }
        HorizontalDivider()
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(entries, key = { it.id }) { entry ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.button_id, modifier = Modifier.weight(2f))
                    Text(formatTimestamp(entry.timestamp), modifier = Modifier.weight(3f))
                    Row(modifier = Modifier.weight(2f)) {
                        TextButton(onClick = {
                            editingEntry = entry
                            editAction = entry.button_id
                            editTimestamp = formatTimestamp(entry.timestamp)
                        }) { Text("✎") }
                        TextButton(onClick = {
                            databaseHelper.deleteEntry(entry.id)
                            entries = databaseHelper.getAllEntries()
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
                title = { Text("Edit Entry") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = actionMenuExpanded,
                            onExpandedChange = { actionMenuExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = editAction,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Action") },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = actionMenuExpanded,
                                onDismissRequest = { actionMenuExpanded = false }
                            ) {
                                listOf("check-in", "check-out", "oncl").forEach { action ->
                                    DropdownMenuItem(
                                        text = { Text(action) },
                                        onClick = { editAction = action; actionMenuExpanded = false }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = editTimestamp,
                            onValueChange = { editTimestamp = it },
                            label = { Text("Timestamp") }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val parsed = parseTimestamp(editTimestamp)
                        if (parsed != null) {
                            databaseHelper.updateEntry(editingEntry!!.id, editAction, parsed)
                            entries = databaseHelper.getAllEntries()
                        }
                        editingEntry = null
                    }) { Text("Save") }
                },
                dismissButton = {
                    TextButton(onClick = { editingEntry = null }) { Text("Cancel") }
                }
            )
        }
    }
}

private fun buildJsonExport(entries: List<de.wobilix.mytimetagging.db.TimeEntry>): String {
    val items = entries.joinToString(",\n    ") { entry ->
        """{"action":"${entry.button_id}","timestamp":"${formatTimestamp(entry.timestamp)}"}"""
    }
    return "[\n    $items\n]"
}
