package de.wobilix.mytimetagging

data class MonthStats(
    val year: Int,
    val month: Int,
    val totalMillis: Long,
    val workDays: Int,
    val onclCount: Double,
    val illCount: Double,
    val vacCount: Double,
    val flxCount: Double,
    val travMillis: Long
) {
    val avgMillisPerDay: Long get() = if (workDays > 0) totalMillis / workDays else 0L
}

internal fun computeMonthlyStats(
    entries: List<de.wobilix.mytimetagging.db.TimeEntry>,
    sessions: List<TimeSession>,
    deductLunch: Boolean,
    halfDayDates: String = ""
): List<MonthStats> {
    val halfDayList = halfDayDates.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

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
            .map { dayStartMillis(it.clockIn!!.timestamp) }
            .toSet()
            .size
        
        fun countAction(actionId: String): Double {
            return monthEntries.filter { it.button_id == actionId }.sumOf { entry ->
                if (actionId == Action.VAC || actionId == Action.FLX) {
                    val monthVal = getMonth(entry.timestamp)
                    val dayVal = getDayOfMonth(entry.timestamp)
                    val dateKey = "${monthVal.toString().padStart(2, '0')}-${dayVal.toString().padStart(2, '0')}"
                    if (dateKey in halfDayList) 0.5 else 1.0
                } else {
                    1.0
                }
            }
        }
        
        val onclCount = countAction(Action.ONCL)
        val illCount = countAction(Action.ILL)
        val vacCount = countAction(Action.VAC)
        val flxCount = countAction(Action.FLX)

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
