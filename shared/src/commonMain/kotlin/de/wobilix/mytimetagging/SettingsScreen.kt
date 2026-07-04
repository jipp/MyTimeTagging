package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    viewModel: TimeTaggingViewModel,
    settingsViewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    val startMillis by viewModel.startDateMillis.collectAsState()
    val endMillis by viewModel.endDateMillis.collectAsState()
    val currentTheme by settingsViewModel.themeMode.collectAsState()
    val exportFolder by settingsViewModel.exportFolder.collectAsState()
    val displayFolder = remember(exportFolder) {
        when {
            exportFolder.startsWith("ios-bookmark:") -> "iCloud / External Folder"
            exportFolder.startsWith("content://") -> "Android Shared Folder"
            else -> exportFolder
        }
    }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.nav_settings)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Theme picker
                ThemeDropdown(
                    currentTheme = currentTheme,
                    onThemeChanged = { settingsViewModel.setThemeMode(it) }
                )

                HorizontalDivider()

                // Export folder preference
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = displayFolder,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(Res.string.settings_export_folder)) },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            IconButton(onClick = {
                                scope.launch {
                                    val selected = pickFolder()
                                    if (selected != null) {
                                        settingsViewModel.setExportFolder(selected)
                                    }
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.Folder,
                                    contentDescription = stringResource(Res.string.settings_select_folder)
                                )
                            }
                        }
                    )
                    Text(
                        text = stringResource(Res.string.settings_export_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                HorizontalDivider()

                // Date range settings
                DatePickerField(
                    label = stringResource(Res.string.label_start_date),
                    initialMillis = startMillis,
                    modifier = Modifier.fillMaxWidth(),
                    onDateSelected = { viewModel.setStartDate(it) }
                )
                DatePickerField(
                    label = stringResource(Res.string.label_end_date),
                    initialMillis = endMillis,
                    modifier = Modifier.fillMaxWidth(),
                    onDateSelected = { viewModel.setEndDate(it) }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.button_ok))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeDropdown(
    currentTheme: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = when (currentTheme) {
                ThemeMode.Light -> stringResource(Res.string.settings_theme_light)
                ThemeMode.Dark -> stringResource(Res.string.settings_theme_dark)
                ThemeMode.System -> stringResource(Res.string.settings_theme_system)
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.settings_theme)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ThemeMode.entries.forEach { mode ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (mode) {
                                ThemeMode.Light -> stringResource(Res.string.settings_theme_light)
                                ThemeMode.Dark -> stringResource(Res.string.settings_theme_dark)
                                ThemeMode.System -> stringResource(Res.string.settings_theme_system)
                            }
                        )
                    },
                    onClick = { onThemeChanged(mode); expanded = false }
                )
            }
        }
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
