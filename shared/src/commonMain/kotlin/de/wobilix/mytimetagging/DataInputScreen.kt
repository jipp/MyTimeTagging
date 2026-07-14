package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Main Work Session Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    stringResource(Res.string.label_working_time),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = { viewModel.insertEntry(Action.CLOCK_IN) },
                    enabled = checkInEnabled,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = MaterialTheme.shapes.large,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.action_clock_in), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.insertEntry(Action.CLOCK_OUT) },
                    enabled = checkOutEnabled,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.action_clock_out), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Travel Actions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    stringResource(Res.string.label_business_trip),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.insertEntry(Action.TRAV_IN) },
                        enabled = travInEnabled,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.action_trav_in), fontSize = 13.sp)
                    }

                    FilledTonalButton(
                        onClick = { viewModel.insertEntry(Action.TRAV_OUT) },
                        enabled = travOutEnabled,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.action_trav_out), fontSize = 13.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Special Actions Section
        Text(
            stringResource(Res.string.label_special),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.outline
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
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_ill),
                icon = Icons.Default.MedicalServices,
                enabled = !illUsedToday,
                onClick = { viewModel.insertEntry(Action.ILL) },
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_vacation),
                icon = Icons.Default.BeachAccess,
                enabled = !vacationUsedToday,
                onClick = { viewModel.insertEntry(Action.VAC) },
                modifier = Modifier.weight(1f),
                containerColor = Color(0xFFE8F5E9), // Light Green 50
                contentColor = Color(0xFF2E7D32)  // Green 800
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
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(80.dp),
        shape = MaterialTheme.shapes.large,
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        shadowElevation = if (enabled) 1.dp else 0.dp
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
