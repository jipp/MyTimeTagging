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
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
fun Modifier.bouncyClick(interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }): Modifier {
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
fun Modifier.clickableWithHaptics(
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val haptic = rememberHapticEngine()
    return this
        .bouncyClick(interactionSource)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = {
                haptic.confirm()
                onClick()
            }
        )
}

@Composable
fun StatusHeader(viewModel: TimeTaggingViewModel) {
    val activeCheckInTs by viewModel.activeCheckInTimestamp.collectAsState()
    val activeTravelTs by viewModel.activeTravelTimestamp.collectAsState()

    var currentTime by remember { mutableStateOf(currentTimeMillis()) }

    LaunchedEffect(activeCheckInTs != null || activeTravelTs != null) {
        if (activeCheckInTs != null || activeTravelTs != null) {
            while (true) {
                delay(1000)
                currentTime = currentTimeMillis()
            }
        }
    }

    if (activeCheckInTs != null || activeTravelTs != null) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Pulse Animation
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .graphicsLayer {
                            val pulse = ((currentTime / 1000) % 2).toInt()
                            alpha = if (pulse == 0) 0.4f else 1f
                            scaleX = if (pulse == 0) 0.9f else 1.1f
                            scaleY = scaleX
                        }
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )

                Column {
                    if (activeCheckInTs != null) {
                        val duration = maxOf(0L, currentTime - activeCheckInTs!!)
                        Text(
                            stringResource(Res.string.label_active_session) + ": " + formatDuration(duration),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (activeTravelTs != null) {
                        val duration = maxOf(0L, currentTime - activeTravelTs!!)
                        Text(
                            stringResource(Res.string.label_on_travel) + ": " + formatDuration(duration),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DataInputScreen(viewModel: TimeTaggingViewModel) {
    val haptic = rememberHapticEngine()
    val lastCheckAction by viewModel.lastCheckAction.collectAsState()
    val lastTravelAction by viewModel.lastTravelAction.collectAsState()
    val onclUsedToday by viewModel.onclUsedToday.collectAsState()
    val illUsedToday by viewModel.illUsedToday.collectAsState()
    val vacationUsedToday by viewModel.vacationUsedToday.collectAsState()
    val flxUsedToday by viewModel.flxUsedToday.collectAsState()
    val exclusiveActionUsedToday by viewModel.exclusiveActionUsedToday.collectAsState()
    val isWeekdayToday by viewModel.isWeekdayToday.collectAsState()

    val clockInteractionSource = remember { MutableInteractionSource() }
    val isClockedIn = lastCheckAction == Action.CLOCK_IN

    val travelInteractionSource = remember { MutableInteractionSource() }
    val isTraveling = lastTravelAction == Action.TRAV_IN

    val screenPadding = 16.dp
    val cardSpacing = 16.dp

    Column(
        modifier = Modifier.fillMaxSize().padding(screenPadding).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(cardSpacing),
    ) {
        StatusHeader(viewModel)

        // Main Work Session Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge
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
                        viewModel.insertEntry(if (isClockedIn) Action.CLOCK_OUT else Action.CLOCK_IN)
                    },
                    interactionSource = clockInteractionSource,
                    modifier = Modifier.fillMaxWidth().height(64.dp).bouncyClick(clockInteractionSource),
                    shape = MaterialTheme.shapes.large,
                    colors = if (isClockedIn) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Icon(
                        if (isClockedIn) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (isClockedIn) Res.string.action_clock_out else Res.string.action_clock_in),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Travel Actions Card
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large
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

                FilledTonalButton(
                    onClick = {
                        haptic.confirm()
                        viewModel.insertEntry(if (isTraveling) Action.TRAV_OUT else Action.TRAV_IN)
                    },
                    interactionSource = travelInteractionSource,
                    modifier = Modifier.fillMaxWidth().height(52.dp).bouncyClick(travelInteractionSource),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        if (isTraveling) Icons.Default.Home else Icons.Default.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(if (isTraveling) Res.string.action_trav_out else Res.string.action_trav_in),
                        fontSize = 13.sp
                    )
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
                checked = onclUsedToday,
                onClick = { viewModel.insertEntry(Action.ONCL) },
                modifier = Modifier.weight(1f),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_ill),
                icon = Icons.Default.MedicalServices,
                enabled = !exclusiveActionUsedToday && isWeekdayToday,
                checked = illUsedToday,
                onClick = { viewModel.insertEntry(Action.ILL) },
                modifier = Modifier.weight(1f),
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_vacation),
                icon = Icons.Default.BeachAccess,
                enabled = !exclusiveActionUsedToday && isWeekdayToday,
                checked = vacationUsedToday,
                onClick = { viewModel.insertEntry(Action.VAC) },
                modifier = Modifier.weight(1f),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            SpecialActionButton(
                label = stringResource(Res.string.action_flx),
                icon = Icons.Default.CalendarToday,
                enabled = !exclusiveActionUsedToday && isWeekdayToday,
                checked = flxUsedToday,
                onClick = { viewModel.insertEntry(Action.FLX) },
                modifier = Modifier.weight(1f),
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
    checked: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor: Color = contentColor
) {
    val interactionSource = remember { MutableInteractionSource() }
    val baseColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
    val color = if (checked) iconColor.copy(alpha = 0.12f) else baseColor

    GlassSurface(
        modifier = modifier.height(80.dp),
        shape = MaterialTheme.shapes.large,
        color = color
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .clickableWithHaptics(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    onClick = onClick
                )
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
