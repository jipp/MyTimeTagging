package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

data class TimeSession(
    val clockIn: TimeEntry? = null,
    val clockOut: TimeEntry? = null,
    val singleEntry: TimeEntry? = null
) {
    val durationMillis: Long
        get() = if (clockIn != null && clockOut != null) {
            val startMin = (clockIn.timestamp / 60_000) * 60_000
            val endMin = (clockOut.timestamp / 60_000) * 60_000
            maxOf(0L, endMin - startMin)
        } else 0L

    val id: String
        get() = "session_${clockIn?.id}_${clockOut?.id}_${singleEntry?.id}"

    val timestamp: Long
        get() = clockIn?.timestamp ?: clockOut?.timestamp ?: singleEntry?.timestamp ?: 0L
}

data class WeekGroup(
    val year: Int,
    val week: Int,
    val sessions: List<TimeSession>
)

/**
 * Lunch break window: 12:00 to 12:45 (45 minutes).
 * If a session overlaps with this window, the overlap duration is deducted.
 */
private const val LUNCH_START_HOUR = 12
private const val LUNCH_START_MINUTE = 0
private const val LUNCH_END_HOUR = 12
private const val LUNCH_END_MINUTE = 45

/**
 * Calculates the overlap in milliseconds between a work session and the lunch break window (12:00–12:45).
 * Returns 0 if there is no overlap, if clockIn/clockOut is null, or if the session is on a weekend.
 */
internal fun calculateLunchOverlapMillis(session: TimeSession): Long {
    val rawStart = session.clockIn?.timestamp ?: return 0L
    val rawEnd = session.clockOut?.timestamp ?: return 0L

    // Truncate to minute precision to match displayed time
    val startMillis = (rawStart / 60_000) * 60_000
    val endMillis = (rawEnd / 60_000) * 60_000

    if (endMillis <= startMillis) return 0L

    // Lunch deduction only applies on weekdays (Mon-Fri)
    if (!isWeekday(startMillis)) return 0L

    // Get lunch window for the same day as clockIn
    val lunchStart = combineDateAndTime(startMillis, LUNCH_START_HOUR, LUNCH_START_MINUTE)
    val lunchEnd = combineDateAndTime(startMillis, LUNCH_END_HOUR, LUNCH_END_MINUTE)

    // Calculate overlap: max(0, min(sessionEnd, lunchEnd) - max(sessionStart, lunchStart))
    val overlapStart = maxOf(startMillis, lunchStart)
    val overlapEnd = minOf(endMillis, lunchEnd)
    return maxOf(0L, overlapEnd - overlapStart)
}

/**
 * Returns the effective duration of a session, optionally deducting the lunch break overlap.
 */
internal fun TimeSession.effectiveDurationMillis(deductLunch: Boolean): Long {
    if (!deductLunch) return durationMillis
    val overlap = calculateLunchOverlapMillis(this)
    return maxOf(0L, durationMillis - overlap)
}
