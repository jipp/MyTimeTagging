package de.wobilix.mytimetagging

enum class PlatformType { Android, IOS, Desktop }

expect fun getPlatformType(): PlatformType

expect fun currentTimeMillis(): Long

expect fun startOfTodayMillis(): Long

expect fun formatTimestamp(millis: Long): String

expect fun formatTimestampExport(millis: Long): String

expect fun formatTime(millis: Long): String

/**
 * Formats time, showing "24:00" if millis is exactly midnight and isEndOfSession is true.
 */
expect fun formatTimeWith24h(millis: Long, isEndOfSession: Boolean): String

expect fun formatDate(millis: Long): String

expect fun formatDateYYYYMMDD(millis: Long): String

expect fun formatDateWithWeekday(millis: Long): String

expect fun parseDateToMillis(formatted: String): Long?

expect fun parseTimestamp(formatted: String, contextYear: Int?, contextMonth: Int?): Long?

expect fun saveFileToExportFolder(fileName: String, content: String, folderPath: String?): String?

data class FileData(val name: String, val content: String)
expect suspend fun pickFileAndReadContent(): FileData?

expect suspend fun pickFolder(): String?

expect fun isWeekday(millis: Long): Boolean

expect fun getHourOfDay(millis: Long): Int

expect fun getMinuteOfHour(millis: Long): Int

expect fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long

fun dayStartMillis(millis: Long): Long = combineDateAndTime(millis, 0, 0)

fun isSameDay(millis1: Long, millis2: Long): Boolean {
    val day1Start = dayStartMillis(millis1)
    val day2Start = dayStartMillis(millis2)
    return day1Start == day2Start
}

fun isSameDayForSession(start: Long, end: Long): Boolean {
    if (isSameDay(start, end)) return true
    val startDayStart = dayStartMillis(start)
    return end == startDayStart + 24 * 3600 * 1000L
}

expect fun startOfMonthMillis(): Long

expect fun endOfMonthMillis(): Long

fun startOfMonthFor(millis: Long): Long = combineDateAndTime(millis, 0, 0).let { 
    // This is not quite right as it doesn't set day to 1.
    // We need the platform-specific Calendar/NSDate logic for this.
    it // placeholder
}

expect fun startOfMonthForPlatform(millis: Long): Long
expect fun endOfMonthForPlatform(millis: Long): Long

expect fun getWeekOfYear(millis: Long): Int

expect fun getWeekYear(millis: Long): Int

expect fun getYear(millis: Long): Int

expect fun getMonth(millis: Long): Int

expect fun getDayOfMonth(millis: Long): Int