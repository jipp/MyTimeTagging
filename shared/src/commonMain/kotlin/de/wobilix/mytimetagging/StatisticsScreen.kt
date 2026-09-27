package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.wobilix.mytimetagging.ui.StatisticsOverview
import de.wobilix.ui.components.GlassSurface
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(
    viewModel: TimeTaggingViewModel,
    settingsViewModel: SettingsViewModel,
    appViewModel: AppViewModel
) {
    val monthStats by viewModel.monthlyStats.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()
    val isExpanded by appViewModel.isExpanded.collectAsState()

    val totalMillis by viewModel.totalWorkMillis.collectAsState()
    val totalWorkDays by viewModel.totalWorkDays.collectAsState()
    val totalOncl by viewModel.onclCount.collectAsState()
    val totalIll by viewModel.illCount.collectAsState()
    val totalVac by viewModel.vacationCount.collectAsState()
    val totalFlx by viewModel.flxCount.collectAsState()
    val totalTrav by viewModel.totalTravelMillis.collectAsState()

    val screenPadding = 16.dp

    Column(modifier = Modifier.fillMaxSize().padding(screenPadding)) {
        // Overall summary card - hide if expanded since it's in the supporting pane
        if (!isExpanded) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                shape = MaterialTheme.shapes.large
            ) {
                StatisticsOverview(
                    totalMillis = totalMillis,
                    totalWorkDays = totalWorkDays,
                    totalOncl = totalOncl,
                    totalIll = totalIll,
                    totalVac = totalVac,
                    totalFlx = totalFlx,
                    totalTrav = totalTrav,
                    durationFormat = durationFormat,
                    modifier = Modifier.padding(16.dp)
                )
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
                SmallStat(getActionLabel(Action.ONCL), formatCount(stats.onclCount) + " d", getActionIcon(Action.ONCL))
                SmallStat(getActionLabel(Action.ILL), formatCount(stats.illCount) + " d", getActionIcon(Action.ILL))
                SmallStat(getActionLabel(Action.VAC), formatCount(stats.vacCount) + " d", getActionIcon(Action.VAC))
                SmallStat(getActionLabel(Action.FLX), formatCount(stats.flxCount) + " d", getActionIcon(Action.FLX))
                SmallStat(getActionLabel(Action.TRAV_IN), formatDuration(stats.travMillis, durationFormat) + " h", getActionIcon(Action.TRAV_IN))
            }
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String, icon: ImageVector? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(14.dp),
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


