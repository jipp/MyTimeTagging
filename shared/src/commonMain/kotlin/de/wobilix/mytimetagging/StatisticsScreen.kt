package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wobilix.ui.components.GlassSurface
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(viewModel: TimeTaggingViewModel, settingsViewModel: SettingsViewModel) {
    val monthStats by viewModel.monthlyStats.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()

    val totalMillis by viewModel.totalWorkMillis.collectAsState()
    val totalWorkDays by viewModel.totalWorkDays.collectAsState()
    val totalOncl by viewModel.onclCount.collectAsState()
    val totalIll by viewModel.illCount.collectAsState()
    val totalVac by viewModel.vacationCount.collectAsState()
    val totalFlx by viewModel.flxCount.collectAsState()
    val totalTrav by viewModel.totalTravelMillis.collectAsState()

    val screenPadding = 16.dp

    Column(modifier = Modifier.fillMaxSize().padding(screenPadding)) {
        // Overall summary card
        GlassSurface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    stringResource(Res.string.stats_overview),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(12.dp))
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

        // Monthly breakdown
        if (monthStats.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.stats_no_data), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(300.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(monthStats, key = { "${it.year}-${it.month}" }) { stats ->
                    MonthStatsCard(stats, durationFormat)
                }
            }
        }
    }
}

@Composable
private fun MonthStatsCard(stats: MonthStats, durationFormat: DurationFormat) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                formatMonthYear(stats.month, stats.year),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(stringResource(Res.string.stats_hours), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(formatDuration(stats.totalMillis, durationFormat) + " h", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(Res.string.stats_avg), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(if (stats.workDays > 0) formatDuration(stats.avgMillisPerDay, durationFormat) + " h" else "-", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallStat(stringResource(Res.string.stats_days), stats.workDays.toString() + " d")
                SmallStat(getActionLabel(Action.ONCL), formatCount(stats.onclCount) + " d")
                SmallStat(getActionLabel(Action.ILL), formatCount(stats.illCount) + " d")
                SmallStat(getActionLabel(Action.VAC), formatCount(stats.vacCount) + " d")
                SmallStat(getActionLabel(Action.FLX), formatCount(stats.flxCount) + " d")
                SmallStat(getActionLabel(Action.TRAV_IN), formatDuration(stats.travMillis, durationFormat) + " h")
            }
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String) {
    Column {
        val parts = value.split(" ")
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = parts[0],
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            if (parts.size > 1) {
                Text(
                    text = " ${parts[1]}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 1.dp)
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

private fun formatCount(value: Double): String {
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}

@Composable
private fun StatChip(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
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
