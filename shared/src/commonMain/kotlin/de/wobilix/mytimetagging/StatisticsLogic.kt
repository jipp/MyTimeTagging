package de.wobilix.mytimetagging

data class MonthStats(
    val year: Int,
    val month: Int,
    val totalMillis: Long,
    val workDays: Int,
    val onclCount: Int,
    val illCount: Int,
    val vacCount: Int,
    val flxCount: Int,
    val travMillis: Long
) {
    val avgMillisPerDay: Long get() = if (workDays > 0) totalMillis / workDays else 0L
}

internal fun computeMonthlyStats(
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
            .map { combineDateAndTime(it.timestamp, 0, 0) }
            .toSet()
            .size
        val onclCount = monthEntries.count { it.button_id == Action.ONCL }
        val illCount = monthEntries.count { it.button_id == Action.ILL }
        val vacCount = monthEntries.count { it.button_id == Action.VAC }
        val flxCount = monthEntries.count { it.button_id == Action.FLX }
        val travMillis = monthSessions
            .filter { it.clockIn?.button_id == Action.TRAV_IN }
            .sumOf { it.effectiveDurationMillis(deductLunch) }

        MonthStats(year, month, totalMillis, workDays, onclCount, illCount, vacCount, flxCount, travMillis)
    }
}

internal fun formatMonthYear(month: Int, year: Int): String {
    val millis = parseDateToMillis("$year-${month.toString().padStart(2, '0')}-15")
    return if (millis != null) {
        // formatDate gives localized date, extract month abbreviation would be complex
        // Use simple universal format: MM/YYYY
        "${month.toString().padStart(2, '0')}/$year"
    } else {
        "$month/$year"
    }
}
