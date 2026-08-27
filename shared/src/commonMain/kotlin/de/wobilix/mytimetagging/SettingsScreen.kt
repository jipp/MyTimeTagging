package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.wobilix.ui.LocalIcons
import kotlinx.coroutines.launch
import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.button_ok
import mytimetagging.shared.generated.resources.nav_settings
import mytimetagging.shared.generated.resources.settings_deduct_lunch
import mytimetagging.shared.generated.resources.settings_deduct_lunch_hint
import mytimetagging.shared.generated.resources.settings_duration_format
import mytimetagging.shared.generated.resources.settings_export_folder
import mytimetagging.shared.generated.resources.settings_export_format
import mytimetagging.shared.generated.resources.settings_export_hint
import mytimetagging.shared.generated.resources.settings_folder_android
import mytimetagging.shared.generated.resources.settings_folder_icloud
import mytimetagging.shared.generated.resources.settings_format_csv
import mytimetagging.shared.generated.resources.settings_format_decimal
import mytimetagging.shared.generated.resources.settings_format_hhmm
import mytimetagging.shared.generated.resources.settings_format_json
import mytimetagging.shared.generated.resources.settings_half_day_dates
import mytimetagging.shared.generated.resources.settings_half_day_dates_hint
import mytimetagging.shared.generated.resources.settings_select_folder
import mytimetagging.shared.generated.resources.settings_theme
import mytimetagging.shared.generated.resources.settings_theme_dark
import mytimetagging.shared.generated.resources.settings_theme_light
import mytimetagging.shared.generated.resources.settings_theme_system
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    settingsViewModel: SettingsViewModel,
    onDismiss: () -> Unit
) {
    val currentTheme by settingsViewModel.themeMode.collectAsState()
    val exportFolder by settingsViewModel.exportFolder.collectAsState()
    val exportFormat by settingsViewModel.exportFormat.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()
    val deductLunchBreak by settingsViewModel.deductLunchBreak.collectAsState()
    val folderICloud = stringResource(Res.string.settings_folder_icloud)
    val folderAndroid = stringResource(Res.string.settings_folder_android)
    val displayFolder = remember(exportFolder, folderICloud, folderAndroid) {
        when {
            exportFolder.startsWith("ios-bookmark:") -> folderICloud
            exportFolder.startsWith("content://") -> folderAndroid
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

                // Lunch break deduction toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(Res.string.settings_deduct_lunch),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            stringResource(Res.string.settings_deduct_lunch_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = deductLunchBreak,
                        onCheckedChange = { settingsViewModel.setDeductLunchBreak(it) }
                    )
                }

                HorizontalDivider()

                // Export format picker
                ExportFormatDropdown(
                    currentFormat = exportFormat,
                    onFormatChanged = { settingsViewModel.setExportFormat(it) }
                )

                HorizontalDivider()

                // Duration format picker
                DurationFormatDropdown(
                    currentFormat = durationFormat,
                    onFormatChanged = { settingsViewModel.setDurationFormat(it) }
                )

                HorizontalDivider()

                // Half-day dates setting
                val halfDayDates by settingsViewModel.halfDayDates.collectAsState()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = halfDayDates,
                        onValueChange = { settingsViewModel.setHalfDayDates(it) },
                        label = { Text(stringResource(Res.string.settings_half_day_dates)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = stringResource(Res.string.settings_half_day_dates_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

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
                                    imageVector = LocalIcons.Folder,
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
private fun DurationFormatDropdown(
    currentFormat: DurationFormat,
    onFormatChanged: (DurationFormat) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = when (currentFormat) {
                DurationFormat.HHMM -> stringResource(Res.string.settings_format_hhmm)
                DurationFormat.Decimal -> stringResource(Res.string.settings_format_decimal)
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.settings_duration_format)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DurationFormat.entries.forEach { format ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (format) {
                                DurationFormat.HHMM -> stringResource(Res.string.settings_format_hhmm)
                                DurationFormat.Decimal -> stringResource(Res.string.settings_format_decimal)
                            }
                        )
                    },
                    onClick = { onFormatChanged(format); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportFormatDropdown(
    currentFormat: ExportFormat,
    onFormatChanged: (ExportFormat) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = when (currentFormat) {
                ExportFormat.JSON -> stringResource(Res.string.settings_format_json)
                ExportFormat.CSV -> stringResource(Res.string.settings_format_csv)
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.settings_export_format)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ExportFormat.entries.forEach { format ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (format) {
                                ExportFormat.JSON -> stringResource(Res.string.settings_format_json)
                                ExportFormat.CSV -> stringResource(Res.string.settings_format_csv)
                            }
                        )
                    },
                    onClick = { onFormatChanged(format); expanded = false }
                )
            }
        }
    }
}
