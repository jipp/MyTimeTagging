package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataInputScreen(viewModel: TimeTaggingViewModel) {
    val lastCheckAction by viewModel.lastCheckAction.collectAsState()
    val onclUsedToday by viewModel.onclUsedToday.collectAsState()
    val illUsedToday by viewModel.illUsedToday.collectAsState()

    val checkInEnabled = lastCheckAction == null || lastCheckAction == Action.CHECK_OUT
    val checkOutEnabled = lastCheckAction == Action.CHECK_IN

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Button(
            onClick = { viewModel.insertEntry(Action.CHECK_IN) },
            enabled = checkInEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_check_in)) }

        Button(
            onClick = { viewModel.insertEntry(Action.CHECK_OUT) },
            enabled = checkOutEnabled,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_check_out)) }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.insertEntry(Action.ONCL) },
            enabled = !onclUsedToday,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_oncl)) }

        Button(
            onClick = { viewModel.insertEntry(Action.ILL) },
            enabled = !illUsedToday,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) { Text(stringResource(Res.string.action_ill)) }
    }
}
