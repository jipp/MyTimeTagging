package de.wobilix.mytimetagging

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun currentTimeMillis(): Long

expect fun startOfTodayMillis(): Long

expect fun formatTimestamp(millis: Long): String

expect fun formatTime(millis: Long): String

expect fun formatDate(millis: Long): String

expect fun formatDateWithWeekday(millis: Long): String

expect fun parseDateToMillis(formatted: String): Long?

expect fun parseTimestamp(formatted: String, contextYear: Int? = null, contextMonth: Int? = null): Long?

expect fun saveFileToExportFolder(fileName: String, content: String): String?

data class FileData(val name: String, val content: String)
expect suspend fun pickFileAndReadContent(): FileData?

expect fun isWeekday(millis: Long): Boolean

expect fun getHourOfDay(millis: Long): Int

expect fun getMinuteOfHour(millis: Long): Int

expect fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long

expect fun startOfMonthMillis(): Long

expect fun endOfMonthMillis(): Long

expect fun getWeekOfYear(millis: Long): Int

expect fun getYear(millis: Long): Int