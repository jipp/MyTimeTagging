package de.wobilix.mytimetagging

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mytimetagging.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

data class MonthStats(
    val year: Int,
    val month: Int,
    val totalMillis: Long,
    val workDays: Int,
    val onclCount: Int,
    val illCount: Int,
    val vacCount: Int,
    val travMillis: Long
) {
    val avgMillisPerDay: Long get() = if (workDays > 0) totalMillis / workDays else 0L
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatisticsScreen(viewModel: TimeTaggingViewModel, settingsViewModel: SettingsViewModel, darkTheme: Boolean) {
    val platform = LocalPlatform.current
    val entries by viewModel.entries.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val deductLunch by settingsViewModel.deductLunchBreak.collectAsState()
    val durationFormat by settingsViewModel.durationFormat.collectAsState()

    val monthStats = remember(entries, sessions, deductLunch) {
        computeMonthlyStats(entries, sessions, deductLunch)
    }

    val totalMillis = remember(sessions, deductLunch) { sessions.sumOf { it.effectiveDurationMillis(deductLunch) } }
    val totalWorkDays = remember(monthStats) { monthStats.sumOf { it.workDays } }
    val totalOncl = remember(entries) { entries.count { it.button_id == Action.ONCL } }
    val totalIll = remember(entries) { entries.count { it.button_id == Action.ILL } }
    val totalVac = remember(entries) { entries.count { it.button_id == Action.VAC } }
    val totalTrav = remember(sessions, deductLunch) {
        sessions.filter { it.clockIn?.button_id == Action.TRAV_IN }.sumOf { it.effectiveDurationMillis(deductLunch) }
    }

    val screenPadding = if (platform == PlatformType.IOS) 16.dp else 8.dp

    Column(modifier = Modifier.fillMaxSize().padding(screenPadding)) {
        // Overall summary card
        GlassSurface(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = MaterialTheme.shapes.large,
            darkTheme = darkTheme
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
                            formatDuration(totalMillis, durationFormat),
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
                            if (totalWorkDays > 0) formatDuration(totalMillis / totalWorkDays, durationFormat) else "-",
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
                    StatChip(stringResource(Res.string.stats_days), totalWorkDays.toString(), MaterialTheme.colorScheme.primary)
                    StatChip(getActionLabel(Action.ONCL), totalOncl.toString(), MaterialTheme.colorScheme.primary)
                    StatChip(getActionLabel(Action.ILL), totalIll.toString(), MaterialTheme.colorScheme.primary)
                    StatChip(getActionLabel(Action.VAC), totalVac.toString(), MaterialTheme.colorScheme.primary)
                    StatChip(getActionLabel(Action.TRAV_IN), formatDuration(totalTrav, durationFormat), MaterialTheme.colorScheme.primary)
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
                    MonthStatsCard(stats, durationFormat, darkTheme)
                }
            }
        }
    }
}

@Composable
private fun MonthStatsCard(stats: MonthStats, durationFormat: DurationFormat, darkTheme: Boolean) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        darkTheme = darkTheme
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
                    Text(formatDuration(stats.totalMillis, durationFormat), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(Res.string.stats_avg), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(if (stats.workDays > 0) formatDuration(stats.avgMillisPerDay, durationFormat) else "-", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallStat(stringResource(Res.string.stats_days_short), stats.workDays.toString())
                SmallStat(getActionLabel(Action.ONCL), stats.onclCount.toString())
                SmallStat(getActionLabel(Action.ILL), stats.illCount.toString())
                SmallStat(getActionLabel(Action.VAC), stats.vacCount.toString())
                SmallStat(getActionLabel(Action.TRAV_IN), formatDuration(stats.travMillis, durationFormat))
            }
        }
    }
}

@Composable
private fun SmallStat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}

private fun computeMonthlyStats(
    entries: List<de.wobilix.mytimetagging.db.TimeEntry>,
    sessions: List<TimeSession>,
    deductLunch: Boolean
): List<MonthStats> {
    // Group sessions by year-month
    val sessionsByMonth = sessions.groupBy { Pair(getYear(it.timestamp), getMonth(it.timestamp)) }
    // Group entries by year-month for ONCL/ILL/VAC counts
    val entriesByMonth = entries.groupBy { Pair(getYear(it.timestamp), getMonth(it.timestamp)) }

    val allMonths = (sessionsByMonth.keys + entriesByMonth.keys).distinct().sortedByDescending { it.first * 100 + it.second }

    return allMonths.map { (year, month) ->
        val monthSessions = sessionsByMonth[Pair(year, month)] ?: emptyList()
        val monthEntries = entriesByMonth[Pair(year, month)] ?: emptyList()

        val totalMillis = monthSessions.sumOf { it.effectiveDurationMillis(deductLunch) }
        val workDays = monthSessions
            .filter { it.clockIn != null && it.clockOut != null }
            .map { formatDate(it.timestamp) }
            .toSet()
            .size
        val onclCount = monthEntries.count { it.button_id == Action.ONCL }
        val illCount = monthEntries.count { it.button_id == Action.ILL }
        val vacCount = monthEntries.count { it.button_id == Action.VAC }
        val travMillis = monthSessions
            .filter { it.clockIn?.button_id == Action.TRAV_IN }
            .sumOf { it.effectiveDurationMillis(deductLunch) }

        MonthStats(year, month, totalMillis, workDays, onclCount, illCount, vacCount, travMillis)
    }
}

private fun formatMonthYear(month: Int, year: Int): String {
    val millis = parseDateToMillis("$year-${month.toString().padStart(2, '0')}-15")
    return if (millis != null) {
        // formatDate gives localized date, extract month abbreviation would be complex
        // Use simple universal format: MM/YYYY
        "${month.toString().padStart(2, '0')}/$year"
    } else {
        "$month/$year"
    }
}
