package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataInputScreen(viewModel: TimeTaggingViewModel) {
    val lastCheckAction by viewModel.lastCheckAction.collectAsState()
    val lastTravelAction by viewModel.lastTravelAction.collectAsState()
    val onclUsedToday by viewModel.onclUsedToday.collectAsState()
    val illUsedToday by viewModel.illUsedToday.collectAsState()
    val vacationUsedToday by viewModel.vacationUsedToday.collectAsState()

    val checkInEnabled = lastCheckAction == null || lastCheckAction == Action.CLOCK_OUT
    val checkOutEnabled = lastCheckAction == Action.CLOCK_IN

    val travInEnabled = lastTravelAction == null || lastTravelAction == Action.TRAV_OUT
    val travOutEnabled = lastTravelAction == Action.TRAV_IN

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        // Main Actions
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { viewModel.insertEntry(Action.CLOCK_IN) },
                enabled = checkInEnabled,
                modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
            ) {
                Text(stringResource(Res.string.action_clock_in), fontSize = 18.sp)
            }

            Button(
                onClick = { viewModel.insertEntry(Action.CLOCK_OUT) },
                enabled = checkOutEnabled,
                modifier = Modifier.fillMaxWidth(0.7f).height(56.dp)
            ) {
                Text(stringResource(Res.string.action_clock_out), fontSize = 18.sp)
            }
        }

        // Travel Actions
        Row(
            modifier = Modifier.fillMaxWidth(0.7f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { viewModel.insertEntry(Action.TRAV_IN) },
                enabled = travInEnabled,
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Text(stringResource(Res.string.action_trav_in), fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Button(
                onClick = { viewModel.insertEntry(Action.TRAV_OUT) },
                enabled = travOutEnabled,
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Text(stringResource(Res.string.action_trav_out), fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        HorizontalDivider(modifier = Modifier.fillMaxWidth(0.8f), thickness = 1.dp)

        // Special Actions Row
        Text(
            stringResource(Res.string.label_special),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.secondary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            SpecialActionButton(
                label = stringResource(Res.string.action_oncl),
                icon = Icons.Default.Bolt,
                enabled = !onclUsedToday,
                onClick = { viewModel.insertEntry(Action.ONCL) },
                modifier = Modifier.weight(1f)
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_ill),
                icon = Icons.Default.MedicalServices,
                enabled = !illUsedToday,
                onClick = { viewModel.insertEntry(Action.ILL) },
                modifier = Modifier.weight(1f)
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_vacation),
                icon = Icons.Default.BeachAccess,
                enabled = !vacationUsedToday,
                onClick = { viewModel.insertEntry(Action.VAC) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SpecialActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(72.dp),
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(4.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
