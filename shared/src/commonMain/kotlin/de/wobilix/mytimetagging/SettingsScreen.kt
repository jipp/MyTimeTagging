package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: TimeTaggingViewModel) {
    val startMillis by viewModel.startDateMillis.collectAsState()
    val endMillis by viewModel.endDateMillis.collectAsState()

    var lunchMinutes by remember {
        mutableStateOf(viewModel.lunchMinutes.toString())
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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
        OutlinedTextField(
            value = lunchMinutes,
            onValueChange = { newValue ->
                val filtered = newValue.filter { it.isDigit() }
                lunchMinutes = filtered
                val minutes = filtered.toIntOrNull() ?: 0
                viewModel.setLunchMinutes(minutes)
            },
            label = { Text(stringResource(Res.string.label_lunch_minutes)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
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
