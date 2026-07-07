package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

data class TimeSession(
    val clockIn: TimeEntry? = null,
    val clockOut: TimeEntry? = null,
    val singleEntry: TimeEntry? = null
) {
    val durationMillis: Long
        get() = if (clockIn != null && clockOut != null) maxOf(0L, clockOut.timestamp - clockIn.timestamp) else 0L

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
