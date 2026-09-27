package de.wobilix.mytimetagging.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wobilix.mytimetagging.Action
import de.wobilix.mytimetagging.DurationFormat
import de.wobilix.mytimetagging.formatCount
import de.wobilix.mytimetagging.formatDuration
import de.wobilix.mytimetagging.getActionLabel
import mytimetagging.shared.generated.resources.Res
import mytimetagging.shared.generated.resources.stats_avg_per_day
import mytimetagging.shared.generated.resources.stats_days
import mytimetagging.shared.generated.resources.stats_overview
import mytimetagging.shared.generated.resources.stats_total_hours
import org.jetbrains.compose.resources.stringResource

import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.vector.ImageVector
import de.wobilix.mytimetagging.getActionIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsOverview(
    totalMillis: Long,
    totalWorkDays: Int,
    totalOncl: Double,
    totalIll: Double,
    totalVac: Double,
    totalFlx: Double,
    totalTrav: Long,
    durationFormat: DurationFormat,
    modifier: Modifier = Modifier,
    title: String? = stringResource(Res.string.stats_overview)
) {
    Column(modifier = modifier) {
        if (title != null) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(
                    stringResource(Res.string.stats_total_hours),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    formatDuration(totalMillis, durationFormat) + " h",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(Res.string.stats_avg_per_day),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    if (totalWorkDays > 0) formatDuration(totalMillis / totalWorkDays, durationFormat) + " h" else "-",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatChip(stringResource(Res.string.stats_days), totalWorkDays.toString() + " d", MaterialTheme.colorScheme.primary)
            StatChip(getActionLabel(Action.ONCL), formatCount(totalOncl) + " d", MaterialTheme.colorScheme.primary, getActionIcon(Action.ONCL))
            StatChip(getActionLabel(Action.ILL), formatCount(totalIll) + " d", MaterialTheme.colorScheme.primary, getActionIcon(Action.ILL))
            StatChip(getActionLabel(Action.VAC), formatCount(totalVac) + " d", MaterialTheme.colorScheme.primary, getActionIcon(Action.VAC))
            StatChip(getActionLabel(Action.FLX), formatCount(totalFlx) + " d", MaterialTheme.colorScheme.primary, getActionIcon(Action.FLX))
            StatChip(getActionLabel(Action.TRAV_IN), formatDuration(totalTrav, durationFormat) + " h", MaterialTheme.colorScheme.primary, getActionIcon(Action.TRAV_IN))
        }
    }
}

@Composable
fun StatChip(
    label: String,
    value: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    icon: ImageVector? = null
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val parts = value.split(" ")
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = parts[0],
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1,
                softWrap = false
            )
            if (parts.size > 1) {
                Text(
                    text = " ${parts[1]}",
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.secondary
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
