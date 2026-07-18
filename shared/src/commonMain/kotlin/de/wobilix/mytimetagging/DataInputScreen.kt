package de.wobilix.mytimetagging

import androidx.compose.foundation.clickable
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun Modifier.bouncyClick(): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    )
    return this.then(
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    )
}

@Composable
fun DataInputScreen(viewModel: TimeTaggingViewModel, darkTheme: Boolean) {
    val haptic = rememberHapticEngine()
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
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            darkTheme = darkTheme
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
                    onClick = {
                        haptic.confirm()
                        viewModel.insertEntry(Action.CLOCK_IN)
                    },
                    enabled = checkInEnabled,
                    modifier = Modifier.fillMaxWidth().height(64.dp).bouncyClick(),
                    shape = MaterialTheme.shapes.large,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.action_clock_in), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        haptic.confirm()
                        viewModel.insertEntry(Action.CLOCK_OUT)
                    },
                    enabled = checkOutEnabled,
                    modifier = Modifier.fillMaxWidth().height(64.dp).bouncyClick(),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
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
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            darkTheme = darkTheme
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
                        onClick = {
                            haptic.confirm()
                            viewModel.insertEntry(Action.TRAV_IN)
                        },
                        enabled = travInEnabled,
                        modifier = Modifier.weight(1f).height(52.dp).bouncyClick(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.action_trav_in), fontSize = 13.sp)
                    }

                    FilledTonalButton(
                        onClick = {
                            haptic.confirm()
                            viewModel.insertEntry(Action.TRAV_OUT)
                        },
                        enabled = travOutEnabled,
                        modifier = Modifier.weight(1f).height(52.dp).bouncyClick(),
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
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_ill),
                icon = Icons.Default.MedicalServices,
                enabled = !illUsedToday,
                onClick = { viewModel.insertEntry(Action.ILL) },
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_vacation),
                icon = Icons.Default.BeachAccess,
                enabled = !vacationUsedToday,
                onClick = { viewModel.insertEntry(Action.VAC) },
                darkTheme = darkTheme,
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconColor = MaterialTheme.colorScheme.primary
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
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor: Color = contentColor
) {
    val haptic = rememberHapticEngine()
    GlassSurface(
        modifier = modifier.height(80.dp).bouncyClick().clickable(enabled = enabled, onClick = {
            haptic.confirm()
            onClick()
        }),
        shape = MaterialTheme.shapes.large,
        darkTheme = darkTheme
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = if (enabled) iconColor else iconColor.copy(alpha = 0.38f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.38f)
            )
        }
    }
}
