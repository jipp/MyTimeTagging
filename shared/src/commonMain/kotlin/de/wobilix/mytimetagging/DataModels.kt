package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

data class TimeSession(
    val checkIn: TimeEntry? = null,
    val checkOut: TimeEntry? = null,
    val singleEntry: TimeEntry? = null
) {
    val durationMillis: Long
        get() = if (checkIn != null && checkOut != null) checkOut.timestamp - checkIn.timestamp else 0L

    val id: String
        get() = "session_${checkIn?.id}_${checkOut?.id}_${singleEntry?.id}"

    val timestamp: Long
        get() = checkIn?.timestamp ?: checkOut?.timestamp ?: singleEntry?.timestamp ?: 0L
}

data class WeekGroup(
    val year: Int,
    val week: Int,
    val sessions: List<TimeSession>
)
