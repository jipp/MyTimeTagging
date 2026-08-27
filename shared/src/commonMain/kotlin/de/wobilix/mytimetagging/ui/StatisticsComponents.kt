package de.wobilix.mytimetagging.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wobilix.mytimetagging.*
import de.wobilix.ui.components.GlassSurface
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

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
            StatChip(getActionLabel(Action.ONCL), formatCount(totalOncl) + " d", MaterialTheme.colorScheme.primary)
            StatChip(getActionLabel(Action.ILL), formatCount(totalIll) + " d", MaterialTheme.colorScheme.primary)
            StatChip(getActionLabel(Action.VAC), formatCount(totalVac) + " d", MaterialTheme.colorScheme.primary)
            StatChip(getActionLabel(Action.FLX), formatCount(totalFlx) + " d", MaterialTheme.colorScheme.primary)
            StatChip(getActionLabel(Action.TRAV_IN), formatDuration(totalTrav, durationFormat) + " h", MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun StatChip(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
